package com.mediassist.service;

import com.mediassist.common.AppException;
import io.minio.BucketExistsArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.StatObjectArgs;
import io.minio.errors.ErrorResponseException;
import io.minio.http.Method;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Lưu trữ tệp y tế và hình ảnh trên MinIO Object Storage & Local Storage Fallback.
 * - Hỗ trợ upload ảnh đại diện (avatar bác sĩ, bệnh nhân), chứng chỉ hành nghề (license) và tài liệu cận lâm sàng.
 * - Upload trả về FileUploadResult gồm URL và storage path (object key).
 * - Xem / tải tệp cận lâm sàng bảo mật qua MinIO presigned GET URL ngắn hạn (mặc định 900 giây).
 * - Tự động tạo bucket private nếu chưa tồn tại và fallback an toàn lưu local "/uploads/..." khi MinIO chưa bật hoặc gián đoạn.
 */
@Service
public class MinioStorageService implements StorageService {

    private static final Logger log = LoggerFactory.getLogger(MinioStorageService.class);
    private static final String DEFAULT_REGION = "us-east-1";
    private static final Set<String> NOT_FOUND_ERROR_CODES = Set.of("NoSuchKey", "NoSuchBucket", "NoSuchObject");

    /** Abstraction over MinioClient calls so unit tests run without a live MinIO server. */
    interface MinioOperations {
        boolean bucketExists(String bucket) throws Exception;

        void makeBucket(String bucket) throws Exception;

        void putObject(String bucket, String objectKey, byte[] data, String contentType) throws Exception;

        void statObject(String bucket, String objectKey) throws Exception;

        String getPresignedGetUrl(String bucket, String objectKey, int expirySeconds, String contentDisposition) throws Exception;

        void removeObject(String bucket, String objectKey) throws Exception;
    }

    private final String minioEndpoint;
    private final String minioPublicUrl;
    private final String minioAccessKey;
    private final String minioSecretKey;
    private final String minioBucket;
    private final boolean minioEnabled;
    private final int signedUrlTtlSeconds;
    private final MinioOperations operations;
    private volatile boolean bucketEnsured = false;

    @Autowired
    public MinioStorageService(
            @Value("${minio.endpoint:http://localhost:9000}") String minioEndpoint,
            @Value("${minio.public-url:}") String minioPublicUrl,
            @Value("${minio.access-key:}") String minioAccessKey,
            @Value("${minio.secret-key:}") String minioSecretKey,
            @Value("${minio.bucket:medical-documents}") String minioBucket,
            @Value("${minio.enabled:false}") boolean minioEnabled,
            @Value("${app.storage.signed-url-ttl-seconds:900}") int signedUrlTtlSeconds) {
        this(minioEndpoint, minioPublicUrl, minioAccessKey, minioSecretKey, minioBucket, minioEnabled,
                signedUrlTtlSeconds, null);
    }

    MinioStorageService(
            String minioEndpoint,
            String minioPublicUrl,
            String minioAccessKey,
            String minioSecretKey,
            String minioBucket,
            boolean minioEnabled,
            int signedUrlTtlSeconds,
            MinioOperations operations) {
        this.minioEndpoint = trimBase(minioEndpoint);
        String trimmedPublic = trimBase(minioPublicUrl);
        this.minioPublicUrl = trimmedPublic.isEmpty() ? this.minioEndpoint : trimmedPublic;
        this.minioAccessKey = minioAccessKey != null ? minioAccessKey : "";
        this.minioSecretKey = minioSecretKey != null ? minioSecretKey : "";
        this.minioBucket = (minioBucket != null && !minioBucket.isBlank()) ? minioBucket.trim() : "medical-documents";
        this.minioEnabled = minioEnabled;
        this.signedUrlTtlSeconds = signedUrlTtlSeconds > 0 ? signedUrlTtlSeconds : 900;
        this.operations = operations != null
                ? operations
                : buildDefaultOperations(this.minioEndpoint, this.minioPublicUrl, this.minioAccessKey, this.minioSecretKey, this.minioEnabled);
    }

    private static MinioOperations buildDefaultOperations(
            String endpoint,
            String publicUrl,
            String accessKey,
            String secretKey,
            boolean enabled) {
        if (!enabled || endpoint.isEmpty() || accessKey.isBlank() || secretKey.isBlank()) {
            return null;
        }
        MinioClient internalClient = MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .region(DEFAULT_REGION)
                .build();
        MinioClient signingClient = publicUrl.equals(endpoint)
                ? internalClient
                : MinioClient.builder()
                        .endpoint(publicUrl)
                        .credentials(accessKey, secretKey)
                        .region(DEFAULT_REGION)
                        .build();

        return new MinioOperations() {
            @Override
            public boolean bucketExists(String bucket) throws Exception {
                return internalClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
            }

            @Override
            public void makeBucket(String bucket) throws Exception {
                internalClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }

            @Override
            public void putObject(String bucket, String objectKey, byte[] data, String contentType) throws Exception {
                try (ByteArrayInputStream bais = new ByteArrayInputStream(data)) {
                    internalClient.putObject(
                            PutObjectArgs.builder()
                                    .bucket(bucket)
                                    .object(objectKey)
                                    .stream(bais, data.length, -1)
                                    .contentType(contentType)
                                    .build());
                }
            }

            @Override
            public void statObject(String bucket, String objectKey) throws Exception {
                internalClient.statObject(StatObjectArgs.builder().bucket(bucket).object(objectKey).build());
            }

            @Override
            public String getPresignedGetUrl(String bucket, String objectKey, int expirySeconds, String contentDisposition) throws Exception {
                return signingClient.getPresignedObjectUrl(
                        GetPresignedObjectUrlArgs.builder()
                                .method(Method.GET)
                                .bucket(bucket)
                                .object(objectKey)
                                .expiry(expirySeconds, TimeUnit.SECONDS)
                                .extraQueryParams(Map.of("response-content-disposition", contentDisposition))
                                .build());
            }

            @Override
            public void removeObject(String bucket, String objectKey) throws Exception {
                internalClient.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(objectKey).build());
            }
        };
    }

    boolean isMinioConfigured() {
        return minioEnabled
                && operations != null
                && !minioEndpoint.isEmpty()
                && !minioAccessKey.isBlank()
                && !minioSecretKey.isBlank();
    }

    @Override
    public int getSignedUrlTtlSeconds() {
        return signedUrlTtlSeconds;
    }

    /** Kiểm tra và tự tạo bucket private khi ứng dụng khởi động. */
    @EventListener(ApplicationReadyEvent.class)
    public void verifyOrCreatePrivateBucket() {
        if (!isMinioConfigured()) {
            log.info("ℹ️ MinIO Object Storage chưa bật (minio.enabled=false hoặc thiếu credentials) → tệp y tế lưu local '/uploads/'.");
            return;
        }
        try {
            ensureBucketExists();
            log.info("🔒 MinIO bucket '{}' sẵn sàng (private, presigned URL TTL={}s).", minioBucket, signedUrlTtlSeconds);
        } catch (Exception e) {
            log.warn("⚠️ Không thể kết nối MinIO bucket '{}' khi khởi động: {}", minioBucket, e.getMessage());
        }
    }

    private void ensureBucketExists() throws Exception {
        if (bucketEnsured) {
            return;
        }
        if (!operations.bucketExists(minioBucket)) {
            operations.makeBucket(minioBucket);
            log.info("🪣 Đã tạo MinIO private bucket '{}'", minioBucket);
        }
        bucketEnsured = true;
    }

    @Override
    public String uploadDocument(byte[] fileBytes, String fileName, String contentType, UUID userId) {
        String sanitizedName = sanitizeFileName(fileName, "doc.pdf");
        String userPrefix = userId != null ? userId.toString() : "anonymous";
        String objectKey = "patients/" + userPrefix + "/" + UUID.randomUUID().toString().substring(0, 8) + "_" + sanitizedName;
        String resolvedContentType = (contentType != null && !contentType.isBlank()) ? contentType : "application/octet-stream";

        if (isMinioConfigured()) {
            try {
                ensureBucketExists();
                operations.putObject(minioBucket, objectKey, fileBytes, resolvedContentType);
                log.info("✅ Document stored in MinIO bucket '{}' at '{}'", minioBucket, objectKey);
                return objectKey;
            } catch (Exception e) {
                bucketEnsured = false;
                log.warn("⚠️ MinIO upload encountered transient error ({}). Falling back to local storage.", e.getMessage());
            }
        }

        return saveToLocalStorage(fileBytes, userPrefix, sanitizedName);
    }

    @Override
    public FileUploadResult uploadFile(byte[] fileBytes, String fileName, String contentType, String folder, UUID userId) {
        String sanitizedName = sanitizeFileName(fileName, "file.bin");
        String userPrefix = userId != null ? userId.toString() : "general";
        String cleanFolder = (folder != null && !folder.isBlank()) ? folder.replaceAll("[^a-zA-Z0-9_-]", "") : "general";
        String objectKey = cleanFolder + "/" + userPrefix + "/" + UUID.randomUUID().toString().substring(0, 8) + "_" + sanitizedName;
        String resolvedContentType = (contentType != null && !contentType.isBlank()) ? contentType : "application/octet-stream";

        if (isMinioConfigured()) {
            try {
                ensureBucketExists();
                operations.putObject(minioBucket, objectKey, fileBytes, resolvedContentType);
                log.info("✅ File '{}' stored in MinIO bucket '{}' at '{}'", sanitizedName, minioBucket, objectKey);
                String accessibleUrl = minioPublicUrl + "/" + minioBucket + "/" + objectKey;
                return new FileUploadResult(accessibleUrl, objectKey, sanitizedName, fileBytes.length, resolvedContentType);
            } catch (Exception e) {
                bucketEnsured = false;
                log.warn("⚠️ MinIO upload error ({}). Triggering local storage fallback.", e.getMessage());
            }
        }

        String localPath = saveToLocalStorageCustomFolder(fileBytes, cleanFolder, userPrefix, sanitizedName);
        return new FileUploadResult(localPath, localPath, sanitizedName, fileBytes.length, resolvedContentType);
    }

    @Override
    public SignedUrl createSignedUrl(String objectKey, boolean download, String downloadFileName) {
        if (objectKey == null || objectKey.isBlank() || objectKey.startsWith("/uploads/")) {
            throw fileNotAvailable();
        }
        if (!isMinioConfigured()) {
            log.warn("⚠️ Yêu cầu signed URL cho object MinIO nhưng MinIO chưa cấu hình hoặc minio.enabled=false.");
            throw storageUnavailable();
        }

        String key = toObjectKey(objectKey);
        if (key == null || key.isBlank() || isUnsafeKey(key)) {
            throw fileNotAvailable();
        }

        try {
            ensureBucketExists();
            operations.statObject(minioBucket, key);
        } catch (ErrorResponseException ere) {
            if (isNotFoundError(ere)) {
                log.warn("⚠️ MinIO object không tồn tại trong bucket '{}': {}", minioBucket, key);
                throw fileNotAvailable();
            }
            log.warn("⚠️ MinIO statObject error ({}): {}", ere.errorResponse().code(), ere.getMessage());
            throw storageUnavailable();
        } catch (Exception e) {
            log.warn("⚠️ MinIO statObject failed: {}", e.getClass().getSimpleName());
            throw storageUnavailable();
        }

        String disposition = buildContentDisposition(download, downloadFileName);
        try {
            String presignedUrl = operations.getPresignedGetUrl(minioBucket, key, signedUrlTtlSeconds, disposition);
            Instant expiresAt = Instant.now().plusSeconds(signedUrlTtlSeconds);
            log.debug("🔏 Issued MinIO presigned URL (ttl={}s, download={})", signedUrlTtlSeconds, download);
            return new SignedUrl(presignedUrl, expiresAt, signedUrlTtlSeconds);
        } catch (Exception e) {
            log.warn("⚠️ MinIO presigned URL generation failed: {}", e.getMessage());
            throw storageUnavailable();
        }
    }

    @Override
    public boolean deleteDocument(String storagePath) {
        if (storagePath == null || storagePath.isBlank()) {
            return false;
        }

        // 1. Local Storage File Deletion (Protected against Path Traversal)
        if (storagePath.startsWith("/uploads/")) {
            try {
                String relPath = storagePath.substring(1);
                Path baseUploadDir = Paths.get("uploads").toAbsolutePath().normalize();
                Path localPath = Paths.get(relPath).toAbsolutePath().normalize();

                if (!localPath.startsWith(baseUploadDir)) {
                    log.warn("🚨 [SECURITY - PATH TRAVERSAL DETECTED] Attempted deletion outside uploads directory: {}", storagePath);
                    return false;
                }

                boolean deleted = Files.deleteIfExists(localPath);
                log.info("💾 Local file deletion result for '{}': {}", localPath, deleted);
                return deleted;
            } catch (Exception e) {
                log.warn("⚠️ Failed to delete local file '{}': {}", storagePath, e.getMessage());
                return false;
            }
        }

        // 2. MinIO Object Deletion
        if (!isMinioConfigured()) {
            log.warn("⚠️ Không xóa được object MinIO: storage chưa cấu hình.");
            return false;
        }
        String key = toObjectKey(storagePath);
        if (key == null || key.isBlank() || isUnsafeKey(key)) {
            log.warn("🚨 [SECURITY - UNSAFE OBJECT KEY] Rejected deletion for key: {}", storagePath);
            return false;
        }
        try {
            operations.removeObject(minioBucket, key);
            log.info("🗑️ MinIO object deleted from bucket '{}': {}", minioBucket, key);
            return true;
        } catch (Exception e) {
            log.warn("⚠️ Failed to delete object from MinIO: {}", e.getMessage());
            return false;
        }
    }

    private String saveToLocalStorage(byte[] fileBytes, String userPrefix, String sanitizedName) {
        return saveToLocalStorageCustomFolder(fileBytes, "medical_documents", userPrefix, sanitizedName);
    }

    private String saveToLocalStorageCustomFolder(byte[] fileBytes, String folder, String userPrefix, String sanitizedName) {
        try {
            Path baseUploadDir = Paths.get("uploads").toAbsolutePath().normalize();
            Path uploadDir = baseUploadDir.resolve(folder).resolve(userPrefix).normalize();
            if (!uploadDir.startsWith(baseUploadDir)) {
                log.warn("🚨 [SECURITY - PATH TRAVERSAL DETECTED] Rejected local save outside uploads: {}/{}", folder, userPrefix);
                return null;
            }
            if (!Files.exists(uploadDir)) {
                Files.createDirectories(uploadDir);
            }
            String uniqueFileName = UUID.randomUUID().toString().substring(0, 8) + "_" + sanitizedName;
            Path filePath = uploadDir.resolve(uniqueFileName).normalize();
            if (!filePath.startsWith(uploadDir)) {
                return null;
            }
            Files.write(filePath, fileBytes);

            String localPath = "/uploads/" + folder + "/" + userPrefix + "/" + uniqueFileName;
            log.info("💾 File securely saved to local storage: {}", localPath);
            return localPath;
        } catch (Exception e) {
            log.error("❌ Failed to save file to local storage: {}", e.getMessage());
            return null;
        }
    }

    static String buildContentDisposition(boolean download, String downloadFileName) {
        String type = download ? "attachment" : "inline";
        if (downloadFileName == null || downloadFileName.isBlank()) {
            return type;
        }
        String safeName = downloadFileName.replaceAll("[\"\r\n\\\\]", "_").trim();
        return type + "; filename=\"" + safeName + "\"";
    }

    String toObjectKey(String storagePath) {
        if (storagePath == null) {
            return null;
        }
        String value = storagePath.trim();
        if (!(value.startsWith("http://") || value.startsWith("https://"))) {
            return value;
        }
        int q = value.indexOf('?');
        if (q >= 0) {
            value = value.substring(0, q);
        }
        String bucketMarker = "/" + minioBucket + "/";
        int idx = value.indexOf(bucketMarker);
        if (idx >= 0) {
            return value.substring(idx + bucketMarker.length());
        }
        return value;
    }

    private static boolean isUnsafeKey(String key) {
        return key.contains("..") || key.startsWith("/") || key.contains("\\");
    }

    private static boolean isNotFoundError(ErrorResponseException ere) {
        if (ere.errorResponse() != null && NOT_FOUND_ERROR_CODES.contains(ere.errorResponse().code())) {
            return true;
        }
        return ere.response() != null && ere.response().code() == 404;
    }

    private static String sanitizeFileName(String fileName, String defaultName) {
        if (fileName == null) {
            return defaultName;
        }
        return fileName.replaceAll("[^a-zA-Z0-9._-]", "_").replaceAll("\\.{2,}", "_");
    }

    private static String trimBase(String url) {
        if (url == null) {
            return "";
        }
        String base = url.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base;
    }

    private AppException fileNotAvailable() {
        return new AppException(HttpStatus.NOT_FOUND, ERROR_FILE_NOT_AVAILABLE,
                "Tệp gốc của tài liệu này không còn khả dụng trên hệ thống lưu trữ.");
    }

    private AppException storageUnavailable() {
        return new AppException(HttpStatus.SERVICE_UNAVAILABLE, ERROR_STORAGE_UNAVAILABLE,
                "Hệ thống lưu trữ tệp y tế tạm thời không khả dụng. Vui lòng thử lại sau ít phút.");
    }
}
