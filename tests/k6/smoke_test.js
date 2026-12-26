import http from 'k6/http';
import { check, sleep } from 'k6';

// k6 Smoke Test Configuration for MediAssist-AI
// Usage:
//   k6 run tests/k6/smoke_test.js
//   k6 run -e BASE_URL=http://localhost:5001 -e SMOKE_EMAIL=... -e SMOKE_PASSWORD=... tests/k6/smoke_test.js
export const options = {
  vus: 10,              // 10 concurrent virtual users
  duration: '30s',      // Run for 30 seconds
  thresholds: {
    http_req_duration: ['p(95)<200'], // 95% of requests must complete below 200ms
    http_req_failed: ['rate<0.01'],   // Error rate must be less than 1%
  },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:5001';

// Authenticate at most ONCE in setup() to avoid hitting the 5/min login rate limit (BR-20).
export function setup() {
  const email = __ENV.SMOKE_EMAIL;
  const password = __ENV.SMOKE_PASSWORD;
  if (!email || !password) {
    return { token: null };
  }

  const loginRes = http.post(
    `${BASE_URL}/api/v1/auth/login`,
    JSON.stringify({ email, password }),
    { headers: { 'Content-Type': 'application/json' } }
  );

  check(loginRes, {
    'setup login status is 200': (r) => r.status === 200,
  });

  if (loginRes.status === 200) {
    try {
      const body = loginRes.json();
      const token = body?.data?.accessToken || body?.accessToken || null;
      return { token };
    } catch (_) {
      return { token: null };
    }
  }

  return { token: null };
}

export default function (data) {
  // 1. Liveness Probe Check
  const liveRes = http.get(`${BASE_URL}/api/v1/health/live`);
  check(liveRes, {
    'liveness status is 200': (r) => r.status === 200,
  });

  // 2. Readiness Probe Check (DB + Redis + TwoLayerCache)
  const readyRes = http.get(`${BASE_URL}/api/v1/health/ready`);
  check(readyRes, {
    'readiness status is 200': (r) => r.status === 200,
    'database is UP': (r) => r.body.includes('"database":"UP"'),
    'redis is UP': (r) => r.body.includes('"redis":"UP"'),
    'twoLayerCache is UP': (r) => r.body.includes('"twoLayerCache":"UP"'),
  });

  // 3. Public Catalog Check
  const specialtiesRes = http.get(`${BASE_URL}/api/v1/specialties`);
  check(specialtiesRes, {
    'specialties status is 200': (r) => r.status === 200,
  });

  // 4. Authenticated Check (only when SMOKE_EMAIL & SMOKE_PASSWORD are supplied)
  if (data && data.token) {
    const meRes = http.get(`${BASE_URL}/api/v1/auth/me`, {
      headers: { Authorization: `Bearer ${data.token}` },
    });
    check(meRes, {
      'auth/me status is 200': (r) => r.status === 200,
    });
  }

  sleep(1);
}
