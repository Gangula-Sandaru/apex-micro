import React, { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import 'bootstrap/dist/css/bootstrap.min.css';
import './style.css';
import {
  SERVICES,
  getAuthTokens,
  loginUser,
  logoutUser,
  refreshAccessToken,
  sendApiRequest,
  subscribeTokenChanges,
} from './api.js';

const HTTP_METHODS = ['GET', 'POST', 'PUT', 'PATCH', 'DELETE'];

function formatJson(value) {
  if (value === null || value === undefined || value === '') {
    return '(empty response body)';
  }
  if (typeof value === 'string') {
    try {
      return JSON.stringify(JSON.parse(value), null, 2);
    } catch {
      return value;
    }
  }
  return JSON.stringify(value, null, 2);
}

function getStatusBadgeClass(status) {
  if (status >= 200 && status < 300) return 'text-bg-success';
  if (status === 0 || status >= 400) return 'text-bg-danger';
  return 'text-bg-warning';
}

function App() {
  // Authentication state
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [user, setUser] = useState(null);
  const [tokens, setTokens] = useState(getAuthTokens());
  const [authLoading, setAuthLoading] = useState(false);
  const [authMessage, setAuthMessage] = useState(null);

  // Active microservice tab & request builder state
  const [activeServiceKey, setActiveServiceKey] = useState('auth');
  const [selectedEndpointLabel, setSelectedEndpointLabel] = useState(
    SERVICES.auth.endpoints[0].label
  );
  const [method, setMethod] = useState(SERVICES.auth.endpoints[0].method);
  const [endpointPath, setEndpointPath] = useState(SERVICES.auth.endpoints[0].path);
  const [requestBody, setRequestBody] = useState(SERVICES.auth.endpoints[0].body);
  const [attachToken, setAttachToken] = useState(SERVICES.auth.endpoints[0].authRequired);
  const [bodyError, setBodyError] = useState('');

  // Response state
  const [pending, setPending] = useState(false);
  const [response, setResponse] = useState(null);
  const [showHeaders, setShowHeaders] = useState(false);

  useEffect(() => {
    return subscribeTokenChanges((nextTokens) => {
      setTokens(nextTokens);
      if (!nextTokens.accessToken) {
        setUser(null);
      }
    });
  }, []);

  const activeService = SERVICES[activeServiceKey];
  const isAuthenticated = Boolean(tokens.accessToken);

  function selectService(serviceKey) {
    setActiveServiceKey(serviceKey);
    const first = SERVICES[serviceKey].endpoints[0];
    applyEndpointPreset(first, tokens.refreshToken);
  }

  function applyEndpointPreset(endpoint, currentRefreshToken = tokens.refreshToken) {
    setSelectedEndpointLabel(endpoint.label);
    setMethod(endpoint.method);
    setEndpointPath(endpoint.path);
    setAttachToken(endpoint.authRequired);
    setBodyError('');

    // Auto-fill current refresh token for refresh-token and logout presets
    if (
      endpoint.path === '/api/v1/auth/refresh-token' ||
      endpoint.path === '/api/v1/auth/logout'
    ) {
      setRequestBody(
        JSON.stringify({ refreshToken: currentRefreshToken || '' }, null, 2)
      );
    } else {
      setRequestBody(endpoint.body || '');
    }
  }

  async function handleLogin(e) {
    e.preventDefault();
    setAuthLoading(true);
    setAuthMessage(null);
    setPending(true);

    const result = await loginUser(email.trim(), password);
    setPending(false);
    setAuthLoading(false);
    setResponse(result);

    if (result.ok && result.data?.accessToken) {
      setUser({
        email: result.data.email || email.trim(),
        fullName: result.data.fullName || '',
        role: result.data.role || '',
        userId: result.data.userId || '',
      });
      setPassword('');
      setAuthMessage({
        type: 'success',
        text: `Logged in as ${result.data.email || email.trim()}.`,
      });
    } else {
      setAuthMessage({
        type: 'danger',
        text: result.errorMessage || `Login failed (HTTP ${result.status}).`,
      });
    }
  }

  async function handleRefresh() {
    setAuthLoading(true);
    setAuthMessage(null);
    setPending(true);

    const result = await refreshAccessToken();
    setPending(false);
    setAuthLoading(false);
    setResponse(result);

    if (result.ok && result.data?.accessToken) {
      setUser({
        email: result.data.email || user?.email || '',
        fullName: result.data.fullName || user?.fullName || '',
        role: result.data.role || user?.role || '',
        userId: result.data.userId || user?.userId || '',
      });
      setAuthMessage({
        type: 'success',
        text: 'Access token refreshed.',
      });
    } else {
      setAuthMessage({
        type: 'danger',
        text: result.errorMessage || `Token refresh failed (HTTP ${result.status}).`,
      });
    }
  }

  async function handleLogout() {
    setAuthLoading(true);
    setAuthMessage(null);
    setPending(true);

    const result = await logoutUser();
    setPending(false);
    setAuthLoading(false);
    setUser(null);

    if (result) {
      setResponse(result);
    }

    if (!result || result.ok) {
      setAuthMessage({
        type: 'secondary',
        text: 'Logged out and cleared in-memory tokens.',
      });
    } else {
      setAuthMessage({
        type: 'warning',
        text: `Local tokens cleared, but backend logout returned HTTP ${result.status}: ${result.errorMessage}`,
      });
    }
  }

  function handleFormatBody() {
    if (!requestBody.trim()) {
      setBodyError('');
      return;
    }
    try {
      const parsed = JSON.parse(requestBody);
      setRequestBody(JSON.stringify(parsed, null, 2));
      setBodyError('');
    } catch (err) {
      setBodyError(`Invalid JSON: ${err.message}`);
    }
  }

  async function handleSendRequest(e) {
    e.preventDefault();
    setBodyError('');

    let parsedBody = null;
    const methodAllowsBody = ['POST', 'PUT', 'PATCH', 'DELETE'].includes(method);
    if (methodAllowsBody && requestBody.trim()) {
      try {
        parsedBody = JSON.parse(requestBody);
      } catch (err) {
        setBodyError(`Invalid JSON body: ${err.message}`);
        return;
      }
    }

    setPending(true);
    const result = await sendApiRequest({
      serviceKey: activeServiceKey,
      method,
      path: endpointPath.trim(),
      body: parsedBody,
      attachToken,
    });
    setPending(false);
    setResponse(result);

    // Keep auth bar in sync if the user called login/logout/refresh from the tester
    if (
      activeServiceKey === 'auth' &&
      endpointPath.includes('/api/v1/auth/login') &&
      result.ok &&
      result.data?.accessToken
    ) {
      setUser({
        email: result.data.email || '',
        fullName: result.data.fullName || '',
        role: result.data.role || '',
        userId: result.data.userId || '',
      });
    }
  }

  const headerEntries = response?.headers ? Object.entries(response.headers) : [];

  return (
    <div className="min-vh-100 pb-5">
      {/* Header */}
      <header className="app-header py-3 mb-4">
        <div className="container-xl d-flex flex-wrap align-items-center justify-content-between gap-2">
          <div>
            <h1 className="h4 mb-0 fw-semibold">ApexMicro API Testing UI</h1>
            <div className="small text-secondary">
              Lightweight REST client for Auth (8081), Notification (8082), and Account Ledger (8083)
            </div>
          </div>
          <div className="d-flex align-items-center gap-2">
            <span
              className={`badge ${
                isAuthenticated ? 'text-bg-success' : 'text-bg-secondary'
              }`}
            >
              {isAuthenticated ? 'Authenticated' : 'Not Authenticated'}
            </span>
            {user?.email && (
              <span className="small fw-medium text-dark">
                {user.fullName ? `${user.fullName} (${user.email})` : user.email}
              </span>
            )}
          </div>
        </div>
      </header>

      <main className="container-xl">
        {/* A. Authentication Section */}
        <section className="card shadow-sm mb-4">
          <div className="card-header bg-white d-flex flex-wrap justify-content-between align-items-center gap-2">
            <span className="fw-semibold">Authentication</span>
            <span className="small text-secondary">
              Tokens are stored in memory only (not <code className="mono">localStorage</code>)
            </span>
          </div>
          <div className="card-body">
            <form onSubmit={handleLogin} className="row g-2 align-items-end">
              <div className="col-md-4">
                <label htmlFor="auth-email" className="form-label small mb-1">
                  Email
                </label>
                <input
                  id="auth-email"
                  type="email"
                  className="form-control form-control-sm"
                  placeholder="user@example.com"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  required
                />
              </div>
              <div className="col-md-3">
                <label htmlFor="auth-password" className="form-label small mb-1">
                  Password
                </label>
                <input
                  id="auth-password"
                  type="password"
                  className="form-control form-control-sm"
                  placeholder="Enter password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  required
                />
              </div>
              <div className="col-md-5 d-flex flex-wrap gap-2">
                <button
                  type="submit"
                  className="btn btn-primary btn-sm"
                  disabled={authLoading}
                >
                  {authLoading ? 'Working...' : 'Login'}
                </button>
                <button
                  type="button"
                  className="btn btn-outline-secondary btn-sm"
                  onClick={handleRefresh}
                  disabled={authLoading || !tokens.refreshToken}
                >
                  Refresh Token
                </button>
                <button
                  type="button"
                  className="btn btn-outline-danger btn-sm"
                  onClick={handleLogout}
                  disabled={authLoading || !isAuthenticated}
                >
                  Logout
                </button>
              </div>
            </form>

            {authMessage && (
              <div className={`alert alert-${authMessage.type} py-2 px-3 small mt-3 mb-0`}>
                {authMessage.text}
              </div>
            )}

            {isAuthenticated && (
              <div className="small text-secondary mt-3 d-flex flex-wrap gap-3">
                <span>
                  <strong>User:</strong> {user?.email || 'Unknown'}
                </span>
                {user?.role && (
                  <span>
                    <strong>Role:</strong> {user.role}
                  </span>
                )}
                <span>
                  <strong>Token type:</strong> {tokens.tokenType}
                </span>
                {tokens.expiresIn != null && (
                  <span>
                    <strong>Expires in:</strong> {tokens.expiresIn}s
                  </span>
                )}
              </div>
            )}
          </div>
        </section>

        {/* B. Microservice Tabs */}
        <ul className="nav nav-tabs mb-3">
          {Object.values(SERVICES).map((svc) => (
            <li className="nav-item" key={svc.key}>
              <button
                type="button"
                className={`nav-link ${activeServiceKey === svc.key ? 'active fw-semibold' : ''}`}
                onClick={() => selectService(svc.key)}
              >
                {svc.name} <span className="text-secondary small">({svc.port})</span>
              </button>
            </li>
          ))}
        </ul>

        <div className="row g-3">
          {/* Endpoint Preset List */}
          <div className="col-lg-4">
            <div className="card shadow-sm h-100">
              <div className="card-header bg-white fw-semibold d-flex justify-content-between align-items-center">
                <span>{activeService.name} Endpoints</span>
                <span className="badge text-bg-light border mono">:{activeService.port}</span>
              </div>
              <div className="card-body d-flex flex-column gap-2">
                {activeService.endpoints.map((ep) => {
                  const isActive =
                    selectedEndpointLabel === ep.label && endpointPath === ep.path;
                  return (
                    <button
                      type="button"
                      key={`${ep.method}-${ep.path}`}
                      className={`endpoint-item rounded p-2 ${isActive ? 'active' : ''}`}
                      onClick={() => applyEndpointPreset(ep)}
                    >
                      <div className="d-flex align-items-center gap-2 mb-1">
                        <span className={`method-badge method-${ep.method}`}>
                          {ep.method}
                        </span>
                        <span className="small fw-semibold text-dark">{ep.label}</span>
                      </div>
                      <div className="mono text-secondary" style={{ fontSize: '0.75rem' }}>
                        {ep.path}
                      </div>
                    </button>
                  );
                })}

                <div className="alert alert-light border small text-secondary mt-2 mb-0">
                  <strong>Note:</strong> {activeService.note}
                </div>
              </div>
            </div>
          </div>

          {/* C. API Request Interface & D. API Response Section */}
          <div className="col-lg-8 d-flex flex-column gap-3">
            {/* Request Builder */}
            <section className="card shadow-sm">
              <div className="card-header bg-white fw-semibold">API Request</div>
              <div className="card-body">
                <form onSubmit={handleSendRequest}>
                  <div className="row g-2 mb-3">
                    <div className="col-sm-3 col-md-2">
                      <select
                        className="form-select form-select-sm mono fw-semibold"
                        value={method}
                        onChange={(e) => setMethod(e.target.value)}
                        aria-label="HTTP method"
                      >
                        {HTTP_METHODS.map((m) => (
                          <option key={m} value={m}>
                            {m}
                          </option>
                        ))}
                      </select>
                    </div>
                    <div className="col-sm-9 col-md-8">
                      <input
                        type="text"
                        className="form-control form-control-sm mono"
                        value={endpointPath}
                        onChange={(e) => setEndpointPath(e.target.value)}
                        placeholder="/api/v1/..."
                        aria-label="API endpoint path"
                        required
                      />
                    </div>
                    <div className="col-md-2 d-grid">
                      <button
                        type="submit"
                        className="btn btn-primary btn-sm"
                        disabled={pending}
                      >
                        {pending ? 'Sending...' : 'Send'}
                      </button>
                    </div>
                  </div>

                  <div className="d-flex flex-wrap justify-content-between align-items-center mb-2 gap-2">
                    <div className="form-check">
                      <input
                        id="attach-token"
                        type="checkbox"
                        className="form-check-input"
                        checked={attachToken}
                        onChange={(e) => setAttachToken(e.target.checked)}
                      />
                      <label htmlFor="attach-token" className="form-check-label small">
                        Attach Bearer access token{' '}
                        {attachToken && !isAuthenticated && (
                          <span className="text-warning">(not logged in)</span>
                        )}
                      </label>
                    </div>
                    <span className="small text-secondary mono">
                      Proxy: {activeService.basePath} → :{activeService.port}
                    </span>
                  </div>

                  {['POST', 'PUT', 'PATCH', 'DELETE'].includes(method) && (
                    <div>
                      <div className="d-flex justify-content-between align-items-center mb-1">
                        <label htmlFor="json-body" className="form-label small mb-0 fw-medium">
                          JSON Request Body
                        </label>
                        <button
                          type="button"
                          className="btn btn-link btn-sm p-0 text-decoration-none"
                          onClick={handleFormatBody}
                        >
                          Format JSON
                        </button>
                      </div>
                      <textarea
                        id="json-body"
                        className="form-control mono body-editor"
                        rows={7}
                        value={requestBody}
                        onChange={(e) => setRequestBody(e.target.value)}
                        placeholder='{ "key": "value" }'
                      />
                      {bodyError && (
                        <div className="text-danger small mt-1">{bodyError}</div>
                      )}
                    </div>
                  )}
                </form>
              </div>
            </section>

            {/* Response Viewer */}
            <section className="card shadow-sm">
              <div className="card-header bg-white d-flex flex-wrap justify-content-between align-items-center gap-2">
                <div className="d-flex align-items-center gap-2">
                  <span className="fw-semibold">API Response</span>
                  {pending && (
                    <span className="d-inline-flex align-items-center gap-1 small text-warning">
                      <span className="status-dot status-dot-pending" />
                      Pending...
                    </span>
                  )}
                  {!pending && response && (
                    <span className="d-inline-flex align-items-center gap-1 small">
                      <span
                        className={`status-dot ${
                          response.ok ? 'status-dot-success' : 'status-dot-error'
                        }`}
                      />
                      {response.ok ? 'Success' : 'Failed'}
                    </span>
                  )}
                </div>

                {!pending && response && (
                  <div className="d-flex align-items-center gap-2">
                    <span className={`badge ${getStatusBadgeClass(response.status)}`}>
                      {response.status || 'ERR'} {response.statusText}
                    </span>
                    <span className="badge text-bg-light border mono">
                      {response.durationMs} ms
                    </span>
                  </div>
                )}
              </div>

              <div className="card-body">
                {pending && (
                  <div className="text-center text-secondary py-4 small">
                    Waiting for server response...
                  </div>
                )}

                {!pending && !response && (
                  <div className="text-center text-secondary py-4 small">
                    Select an endpoint and click <strong>Send</strong> to inspect the real
                    server response.
                  </div>
                )}

                {!pending && response && (
                  <>
                    <div className="small text-secondary mono mb-2">
                      {response.method} {response.url}
                    </div>

                    {response.errorMessage && (
                      <div className="alert alert-danger py-2 px-3 small mb-3">
                        <strong>Error:</strong> {response.errorMessage}
                      </div>
                    )}

                    <div className="mb-3">
                      <button
                        type="button"
                        className="btn btn-outline-secondary btn-sm mb-2"
                        onClick={() => setShowHeaders((v) => !v)}
                      >
                        {showHeaders ? 'Hide' : 'Show'} Response Headers ({headerEntries.length})
                      </button>
                      {showHeaders && (
                        <pre className="response-pre mono">
                          {headerEntries.length > 0
                            ? headerEntries
                                .map(([key, value]) => `${key}: ${value}`)
                                .join('\n')
                            : '(no headers returned)'}
                        </pre>
                      )}
                    </div>

                    <div className="small fw-medium mb-1">Response Body</div>
                    <pre className="response-pre mono">{formatJson(response.data)}</pre>
                  </>
                )}
              </div>
            </section>
          </div>
        </div>
      </main>
    </div>
  );
}

createRoot(document.getElementById('root')).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>
);
