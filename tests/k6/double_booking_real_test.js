import http from 'k6/http';
import { check } from 'k6';
import { Counter } from 'k6/metrics';

/**
 * Real PostgreSQL Concurrency Double-Booking Test (T24)
 *
 * Fires 2 simultaneous POST /api/v1/appointments requests in parallel (http.batch)
 * for the exact same (doctorId, scheduledStart) slot against a live Spring Boot
 * backend + PostgreSQL 16 (REPEATABLE_READ + partial unique index
 * idx_appointment_unique_active_slot).
 *
 * Required env vars:
 *   BASE_URL        - e.g. http://localhost:8080
 *   TOKEN_1         - JWT Bearer token for verified patient #1
 *   TOKEN_2         - JWT Bearer token for verified patient #2 (optional; defaults to TOKEN_1)
 *   DOCTOR_ID       - UUID of a verified active doctor
 *   SCHEDULED_START - Valid open slot LocalDateTime ISO string (e.g. 2026-12-07T09:00:00)
 */
export const createdCounter = new Counter('booking_201_created');
export const conflictCounter = new Counter('booking_409_slot_conflict');
export const unexpectedCounter = new Counter('booking_unexpected_status');

export const options = {
  scenarios: {
    concurrent_double_booking: {
      executor: 'shared-iterations',
      vus: 1,
      iterations: 1,
      maxDuration: '30s',
    },
  },
  thresholds: {
    booking_201_created: ['count==1'],
    booking_409_slot_conflict: ['count==1'],
    booking_unexpected_status: ['count==0'],
    http_req_failed: ['rate==0'],
    checks: ['rate==1'],
  },
};

const BASE_URL = (__ENV.BASE_URL || 'http://localhost:8080').replace(/\/$/, '');
const TOKEN_1 = __ENV.TOKEN_1 || '';
const TOKEN_2 = __ENV.TOKEN_2 || TOKEN_1;
const DOCTOR_ID = __ENV.DOCTOR_ID || '';
const SCHEDULED_START = __ENV.SCHEDULED_START || '';
const CONSULTATION_TYPE = __ENV.CONSULTATION_TYPE || 'IN_PERSON';

export default function () {
  if (!TOKEN_1 || !DOCTOR_ID || !SCHEDULED_START) {
    throw new Error('Missing required env vars: TOKEN_1, DOCTOR_ID, SCHEDULED_START');
  }

  const expectedStatusCallback = http.expectedStatuses(201, 409);

  const payload1 = JSON.stringify({
    doctorId: DOCTOR_ID,
    scheduledStart: SCHEDULED_START,
    consultationType: CONSULTATION_TYPE,
    notes: 'k6 concurrent double-booking probe #1 (patient 1)',
  });

  const payload2 = JSON.stringify({
    doctorId: DOCTOR_ID,
    scheduledStart: SCHEDULED_START,
    consultationType: CONSULTATION_TYPE,
    notes: 'k6 concurrent double-booking probe #2 (patient 2)',
  });

  const requests = [
    [
      'POST',
      `${BASE_URL}/api/v1/appointments`,
      payload1,
      {
        headers: {
          'Content-Type': 'application/json',
          Accept: 'application/json',
          Authorization: `Bearer ${TOKEN_1}`,
        },
        responseCallback: expectedStatusCallback,
        tags: { name: 'concurrent_book_req_1' },
      },
    ],
    [
      'POST',
      `${BASE_URL}/api/v1/appointments`,
      payload2,
      {
        headers: {
          'Content-Type': 'application/json',
          Accept: 'application/json',
          Authorization: `Bearer ${TOKEN_2}`,
        },
        responseCallback: expectedStatusCallback,
        tags: { name: 'concurrent_book_req_2' },
      },
    ],
  ];

  // Dispatch both HTTP POST requests simultaneously in parallel Go goroutines
  const responses = http.batch(requests);

  let createdCount = 0;
  let slotConflictCount = 0;

  responses.forEach((res, idx) => {
    let parsed = null;
    try {
      parsed = res.json();
    } catch (_) {
      parsed = null;
    }

    if (res.status === 201 && parsed && parsed.success === true) {
      createdCount += 1;
      createdCounter.add(1);
      console.log(
        `[Req ${idx + 1}] HTTP 201 Created | appointmentId=${parsed.data?.id} | code=${parsed.data?.appointmentCode}`
      );
    } else if (
      res.status === 409 &&
      ((parsed && parsed.errorCode === 'SLOT_CONFLICT') ||
        (res.body && res.body.includes('SLOT_CONFLICT')))
    ) {
      slotConflictCount += 1;
      conflictCounter.add(1);
      console.log(
        `[Req ${idx + 1}] HTTP 409 Conflict | errorCode=${parsed?.errorCode} | message=${parsed?.message}`
      );
    } else {
      unexpectedCounter.add(1);
      console.error(
        `[Req ${idx + 1}] UNEXPECTED HTTP ${res.status} | body=${res.body}`
      );
    }
  });

  check(responses, {
    'both requests returned 201 or 409': () =>
      responses.every((r) => r.status === 201 || r.status === 409),
    'exactly 1 request returned HTTP 201 Created': () => createdCount === 1,
    'exactly 1 request returned HTTP 409 SLOT_CONFLICT': () => slotConflictCount === 1,
  });
}
