package com.mediassist.service;

import com.mediassist.common.AppException;
import io.minio.errors.ErrorResponseException;
import io.minio.messages.ErrorResponse;
import okhttp3.MediaType;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for MinioStorageService covering upload, presigned URL generation,
 * bucket auto-creation, error handling, delete + path-traversal guards, and local /uploads/ fallback.
 */
class MinioStorageServiceTest {

    private static final String ENDPOINT = "http://minio:9000";
    private static final String PUBLIC_URL = "http://localhost:9000";
    private static final String ACCESS_KEY = "minioadmin";
    private static final String SECRET_KEY = "minioadmin123";
    private static final String BUCKET = "medical-documents";
    private static final String KEY = "patients/u1/abcd1234_xet_nghiem.pdf";

    private static class FakeMinioOperations implements MinioStorageService.MinioOperations {
        boolean bucketExists = true;
        boolean makeBucketCalled = false;
        final List<String> putKeys = new ArrayList<>();
        final List<String> removedKeys = new ArrayList<>();
        String lastDisposition;
        int lastExpiry;
        Exception statException;
        Exception putException;
        Exception presignException;

        @Override
        public boolean bucketExists(String bucket) {
            return bucketExists;
        }

        @Override
        public void makeBucket(String bucket) {
            makeBucketCalled = true;
            bucketExists = true;
        }

        @Override
        public void putObject(String bucket, String objectKey, byte[] data, String contentType) throws Exception {
            if (putException != null) {
                throw putException;
            }
            putKeys.add(objectKey);
        }

        @Override
        public void statObject(String bucket, String objectKey) throws Exception {
            if (statException != null) {
                throw statException;
            }
        }

        @Override
        public String getPresignedGetUrl(String bucket, String objectKey, int expirySeconds, String contentDisposition) throws Exception {
            if (presignException != null) {
                throw presignException;
            }
            this.lastExpiry = expirySeconds;
            this.lastDisposition = contentDisposition;
            return PUBLIC_URL + "/" + bucket + "/" + objectKey + "?X-Amz-Expires=" + expirySeconds;
        }

        @Override
        public void removeObject(String bucket, String objectKey) {
            removedKeys.add(objectKey);
        }
    }

    private MinioStorageService service(boolean enabled, String publicUrl, FakeMinioOperations ops) {
        return new MinioStorageService(ENDPOINT, publicUrl, ACCESS_KEY, SECRET_KEY, BUCKET, enabled, 900, ops);
    }

    private static ErrorResponseException errorResponse(String code, int httpStatus) {
        ErrorResponse err = new ErrorResponse(code, "err", BUCKET, KEY, "req", "host", "trace");
        Response resp = new Response.Builder()
                .request(new Request.Builder().url(ENDPOINT + "/" + BUCKET + "/" + KEY).build())
                .protocol(Protocol.HTTP_1_1)
                .code(httpStatus)
                .message("error")
                .body(ResponseBody.create("", MediaType.parse("application/xml")))
                .build();
        return new ErrorResponseException(err, resp, null);
    }

    @Test
    @DisplayName("uploadDocument tự tạo bucket private nếu chưa có và trả về objectKey")
    void uploadDocument_AutoCreatesBucketAndReturnsObjectKey() {
        FakeMinioOperations ops = new FakeMinioOperations();
        ops.bucketExists = false;
        MinioStorageService svc = service(true, PUBLIC_URL, ops);
        UUID userId = UUID.randomUUID();

        String key = svc.uploadDocument("pdf-bytes".getBytes(StandardCharsets.UTF_8), "xet nghiem.pdf", "application/pdf", userId);

        assertTrue(ops.makeBucketCalled, "makeBucket must be called when bucket does not exist");
        assertTrue(key.matches("patients/" + userId + "/[0-9a-f]{8}_xet_nghiem\\.pdf"), key);
        assertFalse(key.startsWith("http"));
        assertEquals(List.of(key), ops.putKeys);
    }

    @Test
    @DisplayName("uploadFile trả về URL dựa trên minio.public-url (hoặc fallback về minio.endpoint)")
    void uploadFile_UsesPublicUrlOrFallsBackToEndpoint() {
        FakeMinioOperations ops = new FakeMinioOperations();
        UUID userId = UUID.randomUUID();

        MinioStorageService withPublic = service(true, PUBLIC_URL + "/", ops);
        StorageService.FileUploadResult res1 = withPublic.uploadFile(
                "img".getBytes(StandardCharsets.UTF_8), "avatar.png", "image/png", "avatars", userId);
        assertTrue(res1.url().startsWith(PUBLIC_URL + "/" + BUCKET + "/avatars/" + userId + "/"));
        assertTrue(res1.storagePath().startsWith("avatars/" + userId + "/"));

        MinioStorageService withoutPublic = service(true, "", ops);
        StorageService.FileUploadResult res2 = withoutPublic.uploadFile(
                "img".getBytes(StandardCharsets.UTF_8), "avatar.png", "image/png", "avatars", userId);
        assertTrue(res2.url().startsWith(ENDPOINT + "/" + BUCKET + "/avatars/" + userId + "/"));
    }

    @Test
    @DisplayName("uploadDocument fallback về /uploads/ khi MinIO tắt hoặc gặp lỗi")
    void uploadDocument_FallsBackToLocalWhenDisabledOrFailing() throws Exception {
        FakeMinioOperations ops = new FakeMinioOperations();
        ops.putException = new RuntimeException("connection refused");
        UUID userId = UUID.randomUUID();

        MinioStorageService disabledSvc = service(false, PUBLIC_URL, ops);
        String localPath1 = disabledSvc.uploadDocument("abc".getBytes(StandardCharsets.UTF_8), "a.pdf", "application/pdf", userId);
        assertNotNull(localPath1);
        assertTrue(localPath1.startsWith("/uploads/medical_documents/" + userId + "/"), localPath1);

        MinioStorageService failingSvc = service(true, PUBLIC_URL, ops);
        String localPath2 = failingSvc.uploadDocument("abc".getBytes(StandardCharsets.UTF_8), "b.pdf", "application/pdf", userId);
        assertNotNull(localPath2);
        assertTrue(localPath2.startsWith("/uploads/medical_documents/" + userId + "/"), localPath2);

        // Clean up local test files
        assertTrue(disabledSvc.deleteDocument(localPath1));
        assertTrue(failingSvc.deleteDocument(localPath2));
        Path userDir = Paths.get("uploads", "medical_documents", userId.toString());
        Files.deleteIfExists(userDir);
    }

    @Test
    @DisplayName("createSignedUrl tạo presigned GET URL với TTL=900 và response-content-disposition")
    void createSignedUrl_GeneratesPresignedUrlWithDisposition() {
        FakeMinioOperations ops = new FakeMinioOperations();
        MinioStorageService svc = service(true, PUBLIC_URL, ops);

        Instant before = Instant.now();
        StorageService.SignedUrl inline = svc.createSignedUrl(KEY, false, "ket_qua.pdf");
        assertTrue(inline.url().startsWith(PUBLIC_URL + "/" + BUCKET + "/" + KEY));
        assertEquals(900, inline.expiresInSeconds());
        assertEquals(900, ops.lastExpiry);
        assertEquals("inline; filename=\"ket_qua.pdf\"", ops.lastDisposition);
        long ttl = Duration.between(before, inline.expiresAt()).getSeconds();
        assertTrue(ttl >= 899 && ttl <= 901);
        assertFalse(inline.toString().contains("X-Amz"), "toString must not leak signed URL");

        svc.createSignedUrl(KEY, true, "ket\"qua.pdf");
        assertEquals("attachment; filename=\"ket_qua.pdf\"", ops.lastDisposition);
    }

    @Test
    @DisplayName("createSignedUrl: object không tồn tại (NoSuchKey / 404) → 404 FILE_NOT_AVAILABLE")
    void createSignedUrl_MissingObject_Throws404() {
        FakeMinioOperations ops = new FakeMinioOperations();
        ops.statException = errorResponse("NoSuchKey", 404);
        MinioStorageService svc = service(true, PUBLIC_URL, ops);

        AppException ex = assertThrows(AppException.class, () -> svc.createSignedUrl(KEY, false, "a.pdf"));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
        assertEquals("FILE_NOT_AVAILABLE", ex.getCode());
    }

    @Test
    @DisplayName("createSignedUrl: MinIO lỗi kết nối → 503 STORAGE_UNAVAILABLE")
    void createSignedUrl_ConnectionFailure_Throws503() {
        FakeMinioOperations ops = new FakeMinioOperations();
        ops.statException = new RuntimeException("MinIO unreachable");
        MinioStorageService svc = service(true, PUBLIC_URL, ops);

        AppException ex = assertThrows(AppException.class, () -> svc.createSignedUrl(KEY, false, "a.pdf"));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatus());
        assertEquals("STORAGE_UNAVAILABLE", ex.getCode());
    }

    @Test
    @DisplayName("createSignedUrl: MinIO tắt hoặc thiếu credentials → 503 STORAGE_UNAVAILABLE; /uploads/ hoặc path traversal → 404")
    void createSignedUrl_NotConfiguredOrInvalidKey() {
        FakeMinioOperations ops = new FakeMinioOperations();
        MinioStorageService disabled = service(false, PUBLIC_URL, ops);

        AppException ex503 = assertThrows(AppException.class, () -> disabled.createSignedUrl(KEY, false, "a.pdf"));
        assertEquals("STORAGE_UNAVAILABLE", ex503.getCode());

        MinioStorageService enabled = service(true, PUBLIC_URL, ops);
        assertEquals("FILE_NOT_AVAILABLE",
                assertThrows(AppException.class, () -> enabled.createSignedUrl("/uploads/medical_documents/u1/a.pdf", false, "a.pdf")).getCode());
        assertEquals("FILE_NOT_AVAILABLE",
                assertThrows(AppException.class, () -> enabled.createSignedUrl("../secret.pdf", false, "a.pdf")).getCode());
    }

    @Test
    @DisplayName("deleteDocument xóa object trên MinIO, hỗ trợ legacy URL và chặn path traversal")
    void deleteDocument_HandlesMinioAndPathTraversal() {
        FakeMinioOperations ops = new FakeMinioOperations();
        MinioStorageService svc = service(true, PUBLIC_URL, ops);

        assertTrue(svc.deleteDocument(KEY));
        assertTrue(svc.deleteDocument(PUBLIC_URL + "/" + BUCKET + "/" + KEY + "?X-Amz-Expires=900"));
        assertEquals(List.of(KEY, KEY), ops.removedKeys);

        assertFalse(svc.deleteDocument("/uploads/../../etc/passwd"));
        assertFalse(svc.deleteDocument("../etc/passwd"));
        assertFalse(svc.deleteDocument(""));
    }

    @Test
    @DisplayName("TTL mặc định = 900 giây khi cấu hình <= 0")
    void ttl_DefaultsTo900() {
        FakeMinioOperations ops = new FakeMinioOperations();
        MinioStorageService svc = new MinioStorageService(ENDPOINT, PUBLIC_URL, ACCESS_KEY, SECRET_KEY, BUCKET, false, 0, ops);
        assertEquals(900, svc.getSignedUrlTtlSeconds());
    }

    @Test
    @DisplayName("uploadFile giữ nguyên bucket sẵn có mà không gọi makeBucket dư thừa")
    void uploadFile_SkipsMakeBucketWhenBucketAlreadyExists() {
        FakeMinioOperations ops = new FakeMinioOperations();
        ops.bucketExists = true;
        MinioStorageService svc = service(true, PUBLIC_URL, ops);

        StorageService.FileUploadResult res = svc.uploadFile(
                "data".getBytes(StandardCharsets.UTF_8), "scan.pdf", "application/pdf", "licenses", UUID.randomUUID());

        assertFalse(ops.makeBucketCalled);
        assertEquals("scan.pdf", res.fileName());
        assertEquals(4, res.fileSizeBytes());
    }

    @Test
    @DisplayName("uploadFile lọc ký tự nguy hiểm trong tên tệp và thư mục chứa ký tự đặc biệt")
    void uploadFile_SanitizesUnsafeFilenameAndFolder() {
        FakeMinioOperations ops = new FakeMinioOperations();
        MinioStorageService svc = service(true, PUBLIC_URL, ops);
        UUID userId = UUID.randomUUID();

        StorageService.FileUploadResult res = svc.uploadFile(
                "data".getBytes(StandardCharsets.UTF_8), "../../evil script?.pdf", "application/pdf", "cchn/../docs", userId);

        assertFalse(res.storagePath().contains(".."));
        assertFalse(res.storagePath().contains(" "));
        assertFalse(res.storagePath().contains("?"));
        assertTrue(res.storagePath().startsWith("cchndocs/" + userId + "/"));
    }

    @Test
    @DisplayName("uploadFile chuẩn hóa folder rỗng và userId null sang general/general/")
    void uploadFile_BlankFolderAndNullUserDefaultToGeneral() {
        FakeMinioOperations ops = new FakeMinioOperations();
        MinioStorageService svc = service(true, PUBLIC_URL, ops);

        StorageService.FileUploadResult res = svc.uploadFile(
                "img".getBytes(StandardCharsets.UTF_8), null, null, "   ", null);

        assertTrue(res.storagePath().startsWith("general/general/"));
        assertTrue(res.fileName().equals("file.bin"));
        assertEquals("application/octet-stream", res.contentType());
    }

    @Test
    @DisplayName("uploadDocument với userId null và contentType rỗng vẫn lưu an toàn dưới patients/anonymous/")
    void uploadDocument_NullUserAndBlankContentType() {
        FakeMinioOperations ops = new FakeMinioOperations();
        MinioStorageService svc = service(true, PUBLIC_URL, ops);

        String key = svc.uploadDocument("pdf".getBytes(StandardCharsets.UTF_8), "don thuoc.pdf", " ", null);

        assertTrue(key.startsWith("patients/anonymous/"));
        assertTrue(key.endsWith("_don_thuoc.pdf"));
        assertEquals(1, ops.putKeys.size());
    }

    @Test
    @DisplayName("createSignedUrl từ chối objectKey null/rỗng và ký tự \\ hoặc bắt đầu bằng /")
    void createSignedUrl_RejectsBlankAndUnsafeSlashKeys() {
        FakeMinioOperations ops = new FakeMinioOperations();
        MinioStorageService svc = service(true, PUBLIC_URL, ops);

        assertEquals("FILE_NOT_AVAILABLE",
                assertThrows(AppException.class, () -> svc.createSignedUrl(null, false, "a.pdf")).getCode());
        assertEquals("FILE_NOT_AVAILABLE",
                assertThrows(AppException.class, () -> svc.createSignedUrl("   ", false, "a.pdf")).getCode());
        assertEquals("FILE_NOT_AVAILABLE",
                assertThrows(AppException.class, () -> svc.createSignedUrl("/patients/u1/a.pdf", false, "a.pdf")).getCode());
        assertEquals("FILE_NOT_AVAILABLE",
                assertThrows(AppException.class, () -> svc.createSignedUrl("patients\\u1\\a.pdf", false, "a.pdf")).getCode());
    }

    @Test
    @DisplayName("createSignedUrl nhận diện lỗi HTTP 404 kể cả khi code khác NoSuchKey → 404 FILE_NOT_AVAILABLE")
    void createSignedUrl_Http404NonNoSuchKeyThrows404() {
        FakeMinioOperations ops = new FakeMinioOperations();
        ops.statException = errorResponse("NoSuchBucket", 404);
        MinioStorageService svc = service(true, PUBLIC_URL, ops);

        AppException ex = assertThrows(AppException.class, () -> svc.createSignedUrl(KEY, false, "a.pdf"));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
        assertEquals("FILE_NOT_AVAILABLE", ex.getCode());
    }

    @Test
    @DisplayName("createSignedUrl: lỗi sinh presigned GET URL sau stat thành công → 503 STORAGE_UNAVAILABLE")
    void createSignedUrl_PresignFailureThrows503() {
        FakeMinioOperations ops = new FakeMinioOperations();
        ops.presignException = new RuntimeException("signing timeout");
        MinioStorageService svc = service(true, PUBLIC_URL, ops);

        AppException ex = assertThrows(AppException.class, () -> svc.createSignedUrl(KEY, false, "a.pdf"));
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatus());
        assertEquals("STORAGE_UNAVAILABLE", ex.getCode());
    }

    @Test
    @DisplayName("deleteDocument trả về false an toàn khi MinIO tắt hoặc gặp lỗi ngoại lệ")
    void deleteDocument_DisabledOrThrowingReturnsFalse() {
        FakeMinioOperations ops = new FakeMinioOperations();
        MinioStorageService disabled = service(false, PUBLIC_URL, ops);
        assertFalse(disabled.deleteDocument(KEY));
        assertFalse(disabled.deleteDocument(null));

        MinioStorageService failing = new MinioStorageService(ENDPOINT, PUBLIC_URL, ACCESS_KEY, SECRET_KEY, BUCKET, true, 900,
                new FakeMinioOperations() {
                    @Override
                    public void removeObject(String bucket, String objectKey) {
                        throw new RuntimeException("S3 remove failure");
                    }
                });
        assertFalse(failing.deleteDocument(KEY));
    }
}
