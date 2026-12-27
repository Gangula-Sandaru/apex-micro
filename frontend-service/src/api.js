import axios from 'axios';

// In-memory token store (avoids persisting sensitive JWTs in localStorage).
// The current auth-service returns accessToken and refreshToken in the JSON body
// rather than setting HttpOnly cookies, so keeping them in memory is the safest
// client-side option without modifying the backend.
let tokenStore = {
  accessToken: null,
  refreshToken: null,
  tokenType: 'Bearer',
  expiresIn: null,
};

let onTokensChanged = null;

export function subscribeTokenChanges(listener) {
  onTokensChanged = listener;
  return () => {
    onTokensChanged = null;
  };
}

function notifyTokensChanged() {
  if (typeof onTokensChanged === 'function') {
    onTokensChanged({ ...tokenStore });
  }
}

export function getAuthTokens() {
  return { ...tokenStore };
}

export function setAuthTokens(data) {
  tokenStore = {
    accessToken: data?.accessToken || null,
    refreshToken: data?.refreshToken || null,
    tokenType: data?.tokenType || 'Bearer',
    expiresIn: data?.expiresIn ?? null,
  };
  notifyTokensChanged();
}

export function clearAuthTokens() {
  tokenStore = {
    accessToken: null,
    refreshToken: null,
    tokenType: 'Bearer',
    expiresIn: null,
  };
  notifyTokensChanged();
}

// Same-origin proxy prefixes configured in vite.config.js (dev) and nginx.conf.template (Docker).
export const SERVICES = {
  auth: {
    key: 'auth',
    name: 'Auth Service',
    port: 8081,
    basePath: '/auth-api',
    note: 'No user-info (/me) endpoint exists in AuthController yet. All /api/v1/auth/** endpoints are public.',
    endpoints: [
      {
        label: 'Login',
        method: 'POST',
        path: '/api/v1/auth/login',
        authRequired: false,
        description: 'Authenticate with email & password and receive JWT access + refresh tokens.',
        body: JSON.stringify(
          {
            email: 'user@example.com',
            password: 'Password123!',
          },
          null,
          2
        ),
      },
      {
        label: 'Register',
        method: 'POST',
        path: '/api/v1/auth/register',
        authRequired: false,
        description: 'Register a new user (password must be 8–100 characters).',
        body: JSON.stringify(
          {
            email: 'newuser@example.com',
            password: 'Password123!',
            fullName: 'Jane Doe',
          },
          null,
          2
        ),
      },
      {
        label: 'Refresh Token',
        method: 'POST',
        path: '/api/v1/auth/refresh-token',
        authRequired: false,
        description: 'Exchange a valid refresh token for a new access & refresh token pair.',
        body: JSON.stringify(
          {
            refreshToken: '',
          },
          null,
          2
        ),
      },
      {
        label: 'Logout',
        method: 'POST',
        path: '/api/v1/auth/logout',
        authRequired: true,
        description: 'Revoke the active refresh token (returns 204 No Content).',
        body: JSON.stringify(
          {
            refreshToken: '',
          },
          null,
          2
        ),
      },
      {
        label: 'Health Check',
        method: 'GET',
        path: '/actuator/health',
        authRequired: false,
        description: 'Spring Boot Actuator health endpoint.',
        body: '',
      },
    ],
  },
  notification: {
    key: 'notification',
    name: 'Notification Service',
    port: 8082,
    basePath: '/notification-api',
    note: 'No "list all notifications" endpoint exists yet. SecurityConfig currently permits /api/v1/** without JWT validation.',
    endpoints: [
      {
        label: 'Send Notification',
        method: 'POST',
        path: '/api/v1/notifications/send',
        authRequired: true,
        description: 'Dispatch an immediate notification (EMAIL, SMS, or WEBHOOK).',
        body: JSON.stringify(
          {
            referenceId: 'ref-1001',
            recipientId: 'cust-1001',
            channel: 'EMAIL',
            eventType: 'PAYMENT_RECEIPT',
            destination: 'user@example.com',
            subject: 'Payment Received',
            message: 'Your payment has been processed successfully.',
            metadata: {
              source: 'apex-micro-ui',
            },
          },
          null,
          2
        ),
      },
      {
        label: 'Get Notification by ID',
        method: 'GET',
        path: '/api/v1/notifications/{notificationId}',
        authRequired: true,
        description: 'Retrieve a single notification and its status by UUID.',
        body: '',
      },
      {
        label: 'Get Notifications by Recipient',
        method: 'GET',
        path: '/api/v1/notifications/recipient/{recipientId}',
        authRequired: true,
        description: 'Retrieve all notifications sent to a recipientId.',
        body: '',
      },
      {
        label: 'Relay Outbox Events',
        method: 'POST',
        path: '/api/v1/outbox/relay',
        authRequired: true,
        description: 'Trigger relaying of unpublished outbox events.',
        body: '',
      },
      {
        label: 'Health Check',
        method: 'GET',
        path: '/actuator/health',
        authRequired: false,
        description: 'Spring Boot Actuator health endpoint.',
        body: '',
      },
    ],
  },
  ledger: {
    key: 'ledger',
    name: 'Account Ledger Service',
    port: 8083,
    basePath: '/ledger-api',
    note: 'No "list all accounts" or "list transactions" endpoint exists yet. SecurityConfig currently permits /api/v1/** without JWT validation.',
    endpoints: [
      {
        label: 'Create Account',
        method: 'POST',
        path: '/api/v1/accounts',
        authRequired: true,
        description: 'Create a ledger account (SAVINGS, CHECKING, or WALLET).',
        body: JSON.stringify(
          {
            customerId: 'cust-1001',
            accountType: 'CHECKING',
            currency: 'USD',
            initialDeposit: 1000.0,
          },
          null,
          2
        ),
      },
      {
        label: 'Get Account Balance',
        method: 'GET',
        path: '/api/v1/accounts/{accountId}/balance',
        authRequired: true,
        description: 'Retrieve current balance for an account UUID.',
        body: '',
      },
      {
        label: 'Create Ledger Posting',
        method: 'POST',
        path: '/api/v1/ledger/postings',
        authRequired: true,
        description: 'Create an idempotent double-entry posting between two accounts.',
        body: JSON.stringify(
          {
            referenceId: 'tx-1001',
            debitAccountId: '00000000-0000-0000-0000-000000000001',
            creditAccountId: '00000000-0000-0000-0000-000000000002',
            amount: 50.0,
            currency: 'USD',
            description: 'API tester transfer',
          },
          null,
          2
        ),
      },
      {
        label: 'Get Posting by ID',
        method: 'GET',
        path: '/api/v1/ledger/postings/{postingId}',
        authRequired: true,
        description: 'Retrieve a ledger posting by UUID.',
        body: '',
      },
      {
        label: 'Health Check',
        method: 'GET',
        path: '/actuator/health',
        authRequired: false,
        description: 'Spring Boot Actuator health endpoint.',
        body: '',
      },
    ],
  },
  loan: {
    key: 'loan',
    name: 'Micro Loan Service',
    port: 8084,
    basePath: '/loan-api',
    note: 'No "list all loans" endpoint exists yet. SecurityConfig currently permits /api/v1/** without JWT validation.',
    endpoints: [
      {
        label: 'Apply for Loan',
        method: 'POST',
        path: '/api/v1/loans/apply',
        authRequired: true,
        description: 'Submit a micro-loan application for instant credit score & DTI evaluation.',
        body: JSON.stringify(
          {
            applicantId: 'cust-1001',
            requestedAmount: 5000.0,
            monthlyIncome: 4000.0,
            existingMonthlyDebt: 500.0,
            creditScore: 720,
            termMonths: 12,
          },
          null,
          2
        ),
      },
      {
        label: 'Get Loan Status',
        method: 'GET',
        path: '/api/v1/loans/{loanId}',
        authRequired: true,
        description: 'Retrieve a micro-loan application decision and disbursement status by UUID.',
        body: '',
      },
      {
        label: 'Health Check',
        method: 'GET',
        path: '/actuator/health',
        authRequired: false,
        description: 'Spring Boot Actuator health endpoint.',
        body: '',
      },
    ],
  },
};

function normalizeAxiosError(error, durationMs, requestUrl, method) {
  if (error.response) {
    return {
      ok: false,
      status: error.response.status,
      statusText: error.response.statusText || 'Error',
      durationMs,
      headers: error.response.headers || {},
      data: error.response.data,
      url: requestUrl,
      method,
      errorMessage: extractErrorMessage(error.response.data, error.message),
    };
  }

  return {
    ok: false,
    status: 0,
    statusText: 'Network Error',
    durationMs,
    headers: {},
    data: null,
    url: requestUrl,
    method,
    errorMessage:
      error.message ||
      'Could not reach the microservice. Check that the service is running on the expected port.',
  };
}

function extractErrorMessage(data, fallback) {
  if (!data) return fallback;
  if (typeof data === 'string') return data;
  if (data.message) return data.message;
  if (data.error) return data.error;
  return fallback;
}

export async function sendApiRequest({
  serviceKey,
  method,
  path,
  body = null,
  attachToken = true,
  allowAutoRefresh = true,
}) {
  const service = SERVICES[serviceKey];
  const normalizedPath = path.startsWith('/') ? path : `/${path}`;
  const url = `${service.basePath}${normalizedPath}`;

  if (attachToken && serviceKey !== 'auth' && !tokenStore.accessToken) {
    return {
      ok: false,
      status: 401,
      statusText: 'Locked',
      durationMs: 0,
      headers: {},
      data: null,
      url,
      method,
      errorMessage: 'Sign in required to access this service.',
    };
  }

  const headers = {};
  if (body !== null && ['POST', 'PUT', 'PATCH', 'DELETE'].includes(method)) {
    headers['Content-Type'] = 'application/json';
  }
  if (attachToken && tokenStore.accessToken) {
    headers.Authorization = `${tokenStore.tokenType} ${tokenStore.accessToken}`;
  }

  const start = performance.now();

  try {
    const response = await axios({
      url,
      method,
      headers,
      data: body !== null ? body : undefined,
      timeout: 15000,
    });
    const durationMs = Math.round(performance.now() - start);

    return {
      ok: true,
      status: response.status,
      statusText: response.statusText || 'OK',
      durationMs,
      headers: response.headers || {},
      data: response.data,
      url,
      method,
      errorMessage: null,
    };
  } catch (error) {
    const status = error.response?.status;

    // If a protected call returns 401 and we have a refresh token, try refreshing once.
    if (
      status === 401 &&
      attachToken &&
      allowAutoRefresh &&
      tokenStore.refreshToken &&
      !normalizedPath.includes('/api/v1/auth/login') &&
      !normalizedPath.includes('/api/v1/auth/refresh-token')
    ) {
      const refreshed = await refreshAccessToken();
      if (refreshed.ok) {
        return sendApiRequest({
          serviceKey,
          method,
          path,
          body,
          attachToken,
          allowAutoRefresh: false,
        });
      }
    }

    const durationMs = Math.round(performance.now() - start);
    return normalizeAxiosError(error, durationMs, url, method);
  }
}

export async function loginUser(email, password) {
  const result = await sendApiRequest({
    serviceKey: 'auth',
    method: 'POST',
    path: '/api/v1/auth/login',
    body: { email, password },
    attachToken: false,
    allowAutoRefresh: false,
  });

  if (result.ok && result.data?.accessToken) {
    setAuthTokens(result.data);
  }

  return result;
}

export async function refreshAccessToken() {
  if (!tokenStore.refreshToken) {
    return {
      ok: false,
      status: 0,
      statusText: 'No Refresh Token',
      durationMs: 0,
      headers: {},
      data: null,
      url: '/auth-api/api/v1/auth/refresh-token',
      method: 'POST',
      errorMessage: 'No refresh token is available in memory. Please log in first.',
    };
  }

  const result = await sendApiRequest({
    serviceKey: 'auth',
    method: 'POST',
    path: '/api/v1/auth/refresh-token',
    body: { refreshToken: tokenStore.refreshToken },
    attachToken: false,
    allowAutoRefresh: false,
  });

  if (result.ok && result.data?.accessToken) {
    setAuthTokens(result.data);
  } else if (result.status === 401 || result.status === 403) {
    clearAuthTokens();
  }

  return result;
}

export async function logoutUser() {
  const currentRefreshToken = tokenStore.refreshToken;
  let result = null;

  if (currentRefreshToken) {
    result = await sendApiRequest({
      serviceKey: 'auth',
      method: 'POST',
      path: '/api/v1/auth/logout',
      body: { refreshToken: currentRefreshToken },
      attachToken: true,
      allowAutoRefresh: false,
    });
  }

  clearAuthTokens();
  return result;
}
