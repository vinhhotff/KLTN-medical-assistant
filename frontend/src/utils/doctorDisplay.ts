import type { SyntheticEvent } from 'react';

export const MALE_FALLBACK_AVATARS = [
  '/avatars/doctors/default-male-1.svg',
  '/avatars/doctors/default-male-2.svg',
  '/avatars/doctors/default-male-3.svg',
] as const;

export const FEMALE_FALLBACK_AVATARS = [
  '/avatars/doctors/default-female-1.svg',
  '/avatars/doctors/default-female-2.svg',
  '/avatars/doctors/default-female-3.svg',
] as const;

const LEGACY_BLOCKED_AVATAR_HOSTS = [
  'supabase.co',
  'photo-1594824813576-a4c330df3d85',
];

/** Check if an image URL points to legacy deprecated Supabase storage or broken Unsplash assets. */
export function isLegacyBlockedAvatarUrl(url?: string | null): boolean {
  const normalized = url?.trim().toLowerCase();
  if (!normalized) return true;
  if (!(normalized.startsWith('http://') || normalized.startsWith('https://') || normalized.startsWith('/'))) {
    return true;
  }
  return LEGACY_BLOCKED_AVATAR_HOSTS.some((blocked) => normalized.includes(blocked));
}

export function isLikelyFemaleDoctorName(fullName?: string | null): boolean {
  if (!fullName) return false;
  const normalized = fullName.toLowerCase();
  return /(?:^|\s)(thị|hương|thảo|yến|lan|mai|hà|ngọc|linh|thủy|bích|hồng|châu|trang|tâm)(?:\s|$)/i.test(
    normalized,
  );
}

export function getFallbackDoctorAvatar(fullName?: string | null, index = 0): string {
  const pool = isLikelyFemaleDoctorName(fullName) ? FEMALE_FALLBACK_AVATARS : MALE_FALLBACK_AVATARS;
  const safeIndex = Math.abs(index) % pool.length;
  return pool[safeIndex];
}

export function getDoctorAvatar(
  doc?: { avatarUrl?: string | null; fullName?: string | null } | null,
  index = 0,
): string {
  const raw = doc?.avatarUrl?.trim();
  if (raw && !isLegacyBlockedAvatarUrl(raw)) {
    return raw;
  }
  return getFallbackDoctorAvatar(doc?.fullName, index);
}

/** Swap broken remote avatar images once onto a local clinical SVG portrait. */
export function handleDoctorAvatarError(
  event: SyntheticEvent<HTMLImageElement>,
  fullName?: string | null,
  index = 0,
): void {
  const img = event.currentTarget;
  if (img.dataset.fallbackApplied === '1') return;
  img.dataset.fallbackApplied = '1';
  img.src = getFallbackDoctorAvatar(fullName, index);
}

function escapeRegex(value: string): string {
  return value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

function stripSpecificTitlePrefix(name: string, title: string): string {
  const tokens = title
    .trim()
    .split(/[\s.]+/)
    .filter(Boolean);
  if (tokens.length === 0) return name;

  const prefixRegex = new RegExp(
    `^[\\s.]*${tokens.map(escapeRegex).join('[\\s.]*')}\\.?(?:\\s+|$)`,
    'i',
  );
  let current = name.trim();
  while (prefixRegex.test(current)) {
    const stripped = current.replace(prefixRegex, '').trim();
    if (!stripped || stripped === current) break;
    current = stripped;
  }
  return current;
}

/**
 * Remove duplicate leading academic title when fullName already embeds academicTitle
 * (e.g., academicTitle="BS.CKII" + fullName="BS.CKII Le Hoang Quan" -> "Le Hoang Quan").
 */
export function stripDuplicateAcademicTitle(
  fullName?: string | null,
  academicTitle?: string | null,
): string {
  const trimmedName = (fullName || '').trim();
  if (!trimmedName) return '';
  if (!academicTitle || !academicTitle.trim()) return trimmedName;
  return stripSpecificTitlePrefix(trimmedName, academicTitle);
}

/** Format "[academicTitle] [fullName]" safely without duplicating the academic title prefix. */
export function formatDoctorDisplayName(
  fullName?: string | null,
  academicTitle?: string | null,
): string {
  const title = (academicTitle || '').trim();
  const cleanName = stripDuplicateAcademicTitle(fullName, title);
  return [title, cleanName].filter(Boolean).join(' ');
}
