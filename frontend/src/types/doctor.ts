import { localDateOffset, todayLocal } from '../utils/date';

export type DoctorAvailabilityStatus =
  | 'AVAILABLE_TODAY'
  | 'NEXT_DAY_AVAILABLE'
  | 'FULLY_BOOKED_TODAY'
  | 'NO_SCHEDULE';

/** Availability & next-slot metadata attached by backend DoctorMatchDto. */
export interface DoctorAvailabilityFields {
  nextAvailableSlot?: string | null;
  nextAvailableSlotLabel?: string | null;
  availabilityStatus?: DoctorAvailabilityStatus | null;
  availableSlotsToday?: number | null;
  fullyBookedToday?: boolean;
  availabilityWarning?: string | null;
}

/** Shapes returned by /triage/assess matchedDoctors and /triage/search/semantic (mirrors backend DoctorMatchDto). */
export interface DoctorMatchDto extends DoctorAvailabilityFields {
  doctorId: string;
  fullName: string;
  bio: string;
  licenseNumber: string;
  yearsOfExperience: number;
  consultationFee: number | null;
  similarityScore: number;
  specialties: string[];
  academicTitle?: string;
  hospitalAffiliation?: string;
  rating?: number;
  reviewCount?: number;
  aiRecommended?: boolean;
  aiRecommendationReason?: string;
  city?: string;
  distanceKm?: number | null;
}

export interface DoctorAvailabilityDisplay {
  nextSlotText: string | null;
  slotsTodayText: string | null;
  warningBadgeText: string | null;
  warningTone: 'amber' | 'rose' | null;
  slotTone: 'emerald' | 'sky';
  detailWarning: string | null;
}

const VI_WEEKDAYS = ['CN', 'T2', 'T3', 'T4', 'T5', 'T6', 'T7'] as const;

/**
 * Format backend `nextAvailableSlot` ("yyyy-MM-dd'T'HH:mm") into readable Vietnamese date/time,
 * preferring the backend-provided `nextAvailableSlotLabel` when present.
 */
export function formatNextAvailableSlot(
  isoSlot?: string | null,
  backendLabel?: string | null,
): string | null {
  const trimmedLabel = backendLabel?.trim();
  if (trimmedLabel) return trimmedLabel;

  const raw = isoSlot?.trim();
  if (!raw) return null;

  const match = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}:\d{2})/.exec(raw);
  if (!match) return raw;

  const [, yearStr, monthStr, dayStr, timeStr] = match;
  const datePart = `${yearStr}-${monthStr}-${dayStr}`;

  if (datePart === todayLocal()) {
    return `Hôm nay, ${timeStr}`;
  }
  if (datePart === localDateOffset(1)) {
    return `Ngày mai, ${timeStr}`;
  }

  const localDate = new Date(Number(yearStr), Number(monthStr) - 1, Number(dayStr));
  if (Number.isNaN(localDate.getTime())) {
    return `${dayStr}/${monthStr}, ${timeStr}`;
  }
  const weekday = VI_WEEKDAYS[localDate.getDay()];
  return `${weekday} ${dayStr}/${monthStr}, ${timeStr}`;
}

/** Resolve unified badge metadata for a doctor card from DoctorMatchDto availability fields. */
export function getDoctorAvailabilityDisplay(
  doc: DoctorAvailabilityFields,
): DoctorAvailabilityDisplay | null {
  const nextSlotText = formatNextAvailableSlot(doc.nextAvailableSlot, doc.nextAvailableSlotLabel);
  const status = doc.availabilityStatus ?? null;
  const warningText = doc.availabilityWarning?.trim() || null;
  const hasSlotsCount = doc.availableSlotsToday !== null && doc.availableSlotsToday !== undefined;

  const hasAvailabilityInfo =
    status !== null ||
    nextSlotText !== null ||
    doc.fullyBookedToday === true ||
    warningText !== null ||
    hasSlotsCount;

  if (!hasAvailabilityInfo) return null;

  const slotsTodayText =
    doc.availableSlotsToday != null && doc.availableSlotsToday > 0
      ? `Còn ${doc.availableSlotsToday} slot hôm nay`
      : null;

  if (status === 'AVAILABLE_TODAY') {
    return {
      nextSlotText,
      slotsTodayText,
      warningBadgeText: null,
      warningTone: null,
      slotTone: 'emerald',
      detailWarning: null,
    };
  }

  if (status === 'NEXT_DAY_AVAILABLE') {
    return {
      nextSlotText,
      slotsTodayText: null,
      warningBadgeText: 'Kín lịch hôm nay',
      warningTone: 'amber',
      slotTone: 'sky',
      detailWarning: warningText,
    };
  }

  if (status === 'FULLY_BOOKED_TODAY') {
    return {
      nextSlotText: null,
      slotsTodayText: null,
      warningBadgeText: 'Kín lịch hôm nay · Tạm hết lịch trống',
      warningTone: 'rose',
      slotTone: 'sky',
      detailWarning: warningText,
    };
  }

  if (status === 'NO_SCHEDULE') {
    return {
      nextSlotText: null,
      slotsTodayText: null,
      warningBadgeText: 'Tạm hết lịch trống',
      warningTone: 'amber',
      slotTone: 'sky',
      detailWarning: warningText,
    };
  }

  // Fallback when status is omitted but partial availability fields are present
  if (doc.fullyBookedToday) {
    return {
      nextSlotText,
      slotsTodayText: null,
      warningBadgeText: nextSlotText ? 'Kín lịch hôm nay' : 'Kín lịch hôm nay · Tạm hết lịch trống',
      warningTone: nextSlotText ? 'amber' : 'rose',
      slotTone: 'sky',
      detailWarning: warningText,
    };
  }

  return {
    nextSlotText,
    slotsTodayText,
    warningBadgeText: !nextSlotText ? warningText : null,
    warningTone: !nextSlotText && warningText ? 'amber' : null,
    slotTone: 'emerald',
    detailWarning: warningText,
  };
}
