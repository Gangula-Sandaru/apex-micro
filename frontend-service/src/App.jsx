import React, { useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import 'bootstrap/dist/css/bootstrap.min.css';
import './style.css';
import {
  getAuthTokens,
  loginUser,
  logoutUser,
  refreshAccessToken,
  sendApiRequest,
  subscribeTokenChanges,
} from './api.js';

function formatDate(value) {
  if (!value) return '-';
  const d = new Date(value);
  return Number.isNaN(d.getTime()) ? String(value) : d.toLocaleString();
}

function StatusAlert({ result, successText }) {
  const [showRaw, setShowRaw] = useState(false);

  if (!result) return null;

  const isSuccess = result.ok;
  const badgeClass = isSuccess ? 'text-bg-success' : 'text-bg-danger';
  const alertClass = isSuccess ? 'alert-success' : 'alert-danger';

  return (
    <div className={`alert ${alertClass} py-2 px-3 small mt-3 mb-0`}>
      <div className="d-flex flex-wrap align-items-center justify-content-between gap-2">
        <div className="d-flex flex-wrap align-items-center gap-2">
          <span className={`badge ${badgeClass}`}>
            {result.status || 'ERR'} {result.statusText}
          </span>
          <span className="badge text-bg-light border mono">{result.durationMs} ms</span>
          <span>
            {isSuccess
              ? successText || 'Request succeeded.'
              : result.errorMessage || 'Request failed.'}
          </span>
        </div>
        {result.data !== null && result.data !== undefined && result.data !== '' && (
          <button
            type="button"
            className="btn btn-link btn-sm p-0 text-decoration-none"
            onClick={() => setShowRaw((v) => !v)}
          >
            {showRaw ? 'Hide details' : 'Show raw JSON'}
          </button>
        )}
      </div>
      {showRaw && (
        <pre className="response-pre mono mt-2">
          {typeof result.data === 'string'
            ? result.data
            : JSON.stringify(result.data, null, 2)}
        </pre>
      )}
    </div>
  );
}

function App() {
  const [activeTab, setActiveTab] = useState('auth');

  // Shared auth state (tokens stay in memory inside api.js)
  const [tokens, setTokens] = useState(getAuthTokens());
  const [user, setUser] = useState(null);

  // --- Health Status State ---
  const [health, setHealth] = useState({
    auth: { state: 'checking', detail: '' },
    notification: { state: 'checking', detail: '' },
    ledger: { state: 'checking', detail: '' },
    loan: { state: 'checking', detail: '' },
  });

  // --- Auth Tab Forms ---
  const [loginEmail, setLoginEmail] = useState('');
  const [loginPassword, setLoginPassword] = useState('');
  const [loginLoading, setLoginLoading] = useState(false);
  const [loginResult, setLoginResult] = useState(null);

  const [regName, setRegName] = useState('');
  const [regEmail, setRegEmail] = useState('');
  const [regPassword, setRegPassword] = useState('');
  const [regLoading, setRegLoading] = useState(false);
  const [regResult, setRegResult] = useState(null);

  const [sessionLoading, setSessionLoading] = useState(false);
  const [sessionResult, setSessionResult] = useState(null);

  // --- Notifications Tab Forms ---
  const [notifForm, setNotifForm] = useState({
    referenceId: '',
    recipientId: '',
    channel: 'EMAIL',
    eventType: 'PAYMENT_RECEIPT',
    destination: '',
    subject: '',
    message: '',
  });
  const [sendNotifLoading, setSendNotifLoading] = useState(false);
  const [sendNotifResult, setSendNotifResult] = useState(null);

  const [relayLoading, setRelayLoading] = useState(false);
  const [relayResult, setRelayResult] = useState(null);

  const [recipientLookup, setRecipientLookup] = useState('');
  const [notifIdLookup, setNotifIdLookup] = useState('');
  const [notifLookupLoading, setNotifLookupLoading] = useState(false);
  const [notifLookupResult, setNotifLookupResult] = useState(null);

  // --- Accounts & Ledger Tab Forms ---
  const [accountForm, setAccountForm] = useState({
    customerId: '',
    accountType: 'CHECKING',
    currency: 'USD',
    initialDeposit: '100.00',
  });
  const [createAcctLoading, setCreateAcctLoading] = useState(false);
  const [createAcctResult, setCreateAcctResult] = useState(null);

  const [balanceAccountId, setBalanceAccountId] = useState('');
  const [balanceLoading, setBalanceLoading] = useState(false);
  const [balanceResult, setBalanceResult] = useState(null);

  const [postingForm, setPostingForm] = useState({
    referenceId: '',
    debitAccountId: '',
    creditAccountId: '',
    amount: '10.00',
    currency: 'USD',
    description: '',
  });
  const [createPostingLoading, setCreatePostingLoading] = useState(false);
  const [createPostingResult, setCreatePostingResult] = useState(null);

  const [postingIdLookup, setPostingIdLookup] = useState('');
  const [postingLookupLoading, setPostingLookupLoading] = useState(false);
  const [postingLookupResult, setPostingLookupResult] = useState(null);

  // --- Micro Loans Tab Forms ---
  const [loanForm, setLoanForm] = useState({
    applicantId: '',
    requestedAmount: '5000.00',
    monthlyIncome: '4000.00',
    existingMonthlyDebt: '500.00',
    creditScore: '720',
    termMonths: '12',
  });
  const [applyLoanLoading, setApplyLoanLoading] = useState(false);
  const [applyLoanResult, setApplyLoanResult] = useState(null);

  const [loanIdLookup, setLoanIdLookup] = useState('');
  const [loanLookupLoading, setLoanLookupLoading] = useState(false);
  const [loanLookupResult, setLoanLookupResult] = useState(null);

  async function checkAllHealth() {
    const services = ['auth', 'notification', 'ledger', 'loan'];
    setHealth({
      auth: { state: 'checking', detail: '' },
      notification: { state: 'checking', detail: '' },
      ledger: { state: 'checking', detail: '' },
      loan: { state: 'checking', detail: '' },
    });

    await Promise.all(
      services.map(async (serviceKey) => {
        const result = await sendApiRequest({
          serviceKey,
          method: 'GET',
          path: '/actuator/health',
          attachToken: false,
          allowAutoRefresh: false,
        });
        const serverStatus = result.data?.status;
        const isLive = result.ok && (!serverStatus || serverStatus === 'UP');
        setHealth((prev) => ({
          ...prev,
          [serviceKey]: {
            state: isLive ? 'live' : 'down',
            detail: isLive
              ? `${result.durationMs} ms`
              : serverStatus || `HTTP ${result.status || 'ERR'}`,
          },
        }));
      })
    );
  }

  useEffect(() => {
    checkAllHealth();
  }, []);

  useEffect(() => {
    return subscribeTokenChanges((nextTokens) => {
      setTokens(nextTokens);
      if (!nextTokens.accessToken) {
        setUser(null);
        setActiveTab('auth');
      }
    });
  }, []);

  const isAuthenticated = Boolean(tokens.accessToken);

  function selectTab(tabKey) {
    if (tabKey !== 'auth' && !isAuthenticated) {
      setActiveTab('auth');
      return;
    }
    setActiveTab(tabKey);
  }

  // --- Auth Handlers ---
  async function handleLogin(e) {
    e.preventDefault();
    setLoginLoading(true);
    setLoginResult(null);
    const result = await loginUser(loginEmail.trim(), loginPassword);
    setLoginLoading(false);
    setLoginResult(result);

    if (result.ok && result.data?.accessToken) {
      setUser({
        userId: result.data.userId,
        email: result.data.email || loginEmail.trim(),
        fullName: result.data.fullName || '',
        role: result.data.role || '',
      });
      setLoginPassword('');
    }
  }

  async function handleRegister(e) {
    e.preventDefault();
    setRegLoading(true);
    setRegResult(null);
    const result = await sendApiRequest({
      serviceKey: 'auth',
      method: 'POST',
      path: '/api/v1/auth/register',
      body: {
        fullName: regName.trim(),
        email: regEmail.trim(),
        password: regPassword,
      },
      attachToken: false,
      allowAutoRefresh: false,
    });
    setRegLoading(false);
    setRegResult(result);
    if (result.ok) {
      setLoginEmail(regEmail.trim());
      setRegPassword('');
    }
  }

  async function handleRefresh() {
    setSessionLoading(true);
    setSessionResult(null);
    const result = await refreshAccessToken();
    setSessionLoading(false);
    setSessionResult(result);
    if (result.ok && result.data?.accessToken) {
      setUser({
        userId: result.data.userId || user?.userId,
        email: result.data.email || user?.email,
        fullName: result.data.fullName || user?.fullName || '',
        role: result.data.role || user?.role || '',
      });
    }
  }

  async function handleLogout() {
    setSessionLoading(true);
    setSessionResult(null);
    const result = await logoutUser();
    setSessionLoading(false);
    setUser(null);
    if (result) {
      setSessionResult(result);
    }
  }

  // --- Notification Handlers ---
  async function handleSendNotification(e) {
    e.preventDefault();
    if (!isAuthenticated) return;
    setSendNotifLoading(true);
    setSendNotifResult(null);

    const payload = {
      referenceId: notifForm.referenceId.trim(),
      recipientId: notifForm.recipientId.trim(),
      channel: notifForm.channel,
      eventType: notifForm.eventType,
      destination: notifForm.destination.trim(),
      subject: notifForm.subject.trim() || null,
      message: notifForm.message.trim(),
    };

    const result = await sendApiRequest({
      serviceKey: 'notification',
      method: 'POST',
      path: '/api/v1/notifications/send',
      body: payload,
      attachToken: true,
    });
    setSendNotifLoading(false);
    setSendNotifResult(result);
    if (result.ok && result.data?.recipientId) {
      setRecipientLookup(result.data.recipientId);
      setNotifIdLookup(result.data.notificationId || '');
    }
  }

  async function handleRelayOutbox() {
    if (!isAuthenticated) return;
    setRelayLoading(true);
    setRelayResult(null);
    const result = await sendApiRequest({
      serviceKey: 'notification',
      method: 'POST',
      path: '/api/v1/outbox/relay',
      attachToken: true,
    });
    setRelayLoading(false);
    setRelayResult(result);
  }

  async function handleLookupByRecipient(e) {
    e.preventDefault();
    if (!isAuthenticated) return;
    const id = recipientLookup.trim();
    if (!id) return;
    setNotifLookupLoading(true);
    const result = await sendApiRequest({
      serviceKey: 'notification',
      method: 'GET',
      path: `/api/v1/notifications/recipient/${encodeURIComponent(id)}`,
      attachToken: true,
    });
    setNotifLookupLoading(false);
    setNotifLookupResult(result);
  }

  async function handleLookupByNotifId(e) {
    e.preventDefault();
    if (!isAuthenticated) return;
    const id = notifIdLookup.trim();
    if (!id) return;
    setNotifLookupLoading(true);
    const result = await sendApiRequest({
      serviceKey: 'notification',
      method: 'GET',
      path: `/api/v1/notifications/${encodeURIComponent(id)}`,
      attachToken: true,
    });
    setNotifLookupLoading(false);
    setNotifLookupResult(result);
  }

  // --- Accounts & Ledger Handlers ---
  async function handleCreateAccount(e) {
    e.preventDefault();
    if (!isAuthenticated) return;
    setCreateAcctLoading(true);
    setCreateAcctResult(null);

    const result = await sendApiRequest({
      serviceKey: 'ledger',
      method: 'POST',
      path: '/api/v1/accounts',
      body: {
        customerId: accountForm.customerId.trim(),
        accountType: accountForm.accountType,
        currency: accountForm.currency.trim().toUpperCase(),
        initialDeposit: Number(accountForm.initialDeposit),
      },
      attachToken: true,
    });
    setCreateAcctLoading(false);
    setCreateAcctResult(result);
    if (result.ok && result.data?.accountId) {
      setBalanceAccountId(result.data.accountId);
    }
  }

  async function handleCheckBalance(e) {
    e.preventDefault();
    if (!isAuthenticated) return;
    const id = balanceAccountId.trim();
    if (!id) return;
    setBalanceLoading(true);
    const result = await sendApiRequest({
      serviceKey: 'ledger',
      method: 'GET',
      path: `/api/v1/accounts/${encodeURIComponent(id)}/balance`,
      attachToken: true,
    });
    setBalanceLoading(false);
    setBalanceResult(result);
  }

  async function handleCreatePosting(e) {
    e.preventDefault();
    if (!isAuthenticated) return;
    setCreatePostingLoading(true);
    setCreatePostingResult(null);

    const result = await sendApiRequest({
      serviceKey: 'ledger',
      method: 'POST',
      path: '/api/v1/ledger/postings',
      body: {
        referenceId: postingForm.referenceId.trim(),
        debitAccountId: postingForm.debitAccountId.trim(),
        creditAccountId: postingForm.creditAccountId.trim(),
        amount: Number(postingForm.amount),
        currency: postingForm.currency.trim().toUpperCase(),
        description: postingForm.description.trim() || null,
      },
      attachToken: true,
    });
    setCreatePostingLoading(false);
    setCreatePostingResult(result);
    if (result.ok && result.data?.postingId) {
      setPostingIdLookup(result.data.postingId);
    }
  }

  async function handleLookupPosting(e) {
    e.preventDefault();
    if (!isAuthenticated) return;
    const id = postingIdLookup.trim();
    if (!id) return;
    setPostingLookupLoading(true);
    const result = await sendApiRequest({
      serviceKey: 'ledger',
      method: 'GET',
      path: `/api/v1/ledger/postings/${encodeURIComponent(id)}`,
      attachToken: true,
    });
    setPostingLookupLoading(false);
    setPostingLookupResult(result);
  }

  // --- Micro Loans Handlers ---
  async function handleApplyLoan(e) {
    e.preventDefault();
    if (!isAuthenticated) return;
    setApplyLoanLoading(true);
    setApplyLoanResult(null);

    const result = await sendApiRequest({
      serviceKey: 'loan',
      method: 'POST',
      path: '/api/v1/loans/apply',
      body: {
        applicantId: loanForm.applicantId.trim(),
        requestedAmount: Number(loanForm.requestedAmount),
        monthlyIncome: Number(loanForm.monthlyIncome),
        existingMonthlyDebt: Number(loanForm.existingMonthlyDebt),
        creditScore: Number(loanForm.creditScore),
        termMonths: Number(loanForm.termMonths),
      },
      attachToken: true,
    });
    setApplyLoanLoading(false);
    setApplyLoanResult(result);
    if (result.ok && result.data?.loanId) {
      setLoanIdLookup(result.data.loanId);
    }
  }

  async function handleLookupLoan(e) {
    e.preventDefault();
    if (!isAuthenticated) return;
    const id = loanIdLookup.trim();
    if (!id) return;
    setLoanLookupLoading(true);
    const result = await sendApiRequest({
      serviceKey: 'loan',
      method: 'GET',
      path: `/api/v1/loans/${encodeURIComponent(id)}`,
      attachToken: true,
    });
    setLoanLookupLoading(false);
    setLoanLookupResult(result);
  }

  function renderLoanDetailsTable(loan) {
    const statusBadge =
      loan.status === 'APPROVED' ? 'text-bg-success' : 'text-bg-danger';
    const disbursementBadge =
      loan.disbursementStatus === 'DISBURSED'
        ? 'text-bg-success'
        : loan.disbursementStatus === 'PENDING'
          ? 'text-bg-warning'
          : 'text-bg-secondary';
    const dtiPercent =
      loan.debtToIncomeRatio !== null && loan.debtToIncomeRatio !== undefined
        ? `${(Number(loan.debtToIncomeRatio) * 100).toFixed(2)}% (${loan.debtToIncomeRatio})`
        : '-';

    return (
      <div className="table-responsive mt-3">
        <table className="table table-sm table-bordered mb-0 small">
          <tbody>
            <tr>
              <th className="table-light w-25">Loan ID</th>
              <td className="mono">{loan.loanId}</td>
            </tr>
            <tr>
              <th className="table-light">Applicant ID</th>
              <td className="mono">{loan.applicantId}</td>
            </tr>
            <tr>
              <th className="table-light">Requested Amount</th>
              <td className="fw-semibold">{loan.requestedAmount}</td>
            </tr>
            <tr>
              <th className="table-light">Credit Score</th>
              <td>{loan.creditScore}</td>
            </tr>
            <tr>
              <th className="table-light">DTI Ratio</th>
              <td className="mono">{dtiPercent}</td>
            </tr>
            <tr>
              <th className="table-light">Decision Status</th>
              <td>
                <span className={`badge ${statusBadge}`}>{loan.status}</span>
              </td>
            </tr>
            <tr>
              <th className="table-light">Disbursement</th>
              <td>
                <span className={`badge ${disbursementBadge}`}>
                  {loan.disbursementStatus}
                </span>
              </td>
            </tr>
            <tr>
              <th className="table-light">Decision Reason</th>
              <td>{loan.decisionReason || '-'}</td>
            </tr>
            <tr>
              <th className="table-light">Evaluated At</th>
              <td>{formatDate(loan.evaluatedAt)}</td>
            </tr>
          </tbody>
        </table>
      </div>
    );
  }

  // Normalize notification lookup response into a table array
  const notificationRows =
    notifLookupResult?.ok && notifLookupResult.data
      ? Array.isArray(notifLookupResult.data)
        ? notifLookupResult.data
        : [notifLookupResult.data]
      : [];

  return (
    <div className="min-vh-100 pb-5">
      {/* Header */}
      <header className="app-header py-3 mb-4">
        <div className="container d-flex flex-wrap align-items-center justify-content-between gap-2">
          <div>
            <h1 className="h4 mb-0 fw-semibold">ApexMicro</h1>
            <div className="small text-secondary">
              Simple portal to enter and view data across your services
            </div>
          </div>

          <div className="d-flex flex-wrap align-items-center gap-2">
            <span
              className={`badge ${
                isAuthenticated ? 'text-bg-success' : 'text-bg-secondary'
              }`}
            >
              {isAuthenticated ? 'Signed in' : 'Not signed in'}
            </span>
            {user?.email && (
              <span className="small text-dark">
                {user.fullName ? `${user.fullName} (${user.email})` : user.email}
              </span>
            )}
            {isAuthenticated && (
              <button
                type="button"
                className="btn btn-outline-danger btn-sm"
                onClick={handleLogout}
                disabled={sessionLoading}
              >
                Logout
              </button>
            )}
          </div>
        </div>
      </header>

      <main className="container">
        {/* Service Health Bar */}
        <div className="card shadow-sm mb-3">
          <div className="card-body py-2 px-3 d-flex flex-wrap align-items-center justify-content-between gap-2">
            <div className="d-flex flex-wrap align-items-center gap-3 small">
              {[
                { key: 'auth', label: 'Auth (8081)' },
                { key: 'notification', label: 'Notifications (8082)' },
                { key: 'ledger', label: 'Ledger (8083)' },
                { key: 'loan', label: 'Micro Loans (8084)' },
              ].map((svc) => {
                const info = health[svc.key];
                const dotClass =
                  info.state === 'live'
                    ? 'health-dot-live'
                    : info.state === 'down'
                      ? 'health-dot-down'
                      : 'health-dot-checking';
                const label =
                  info.state === 'live'
                    ? 'LIVE'
                    : info.state === 'down'
                      ? 'DOWN'
                      : 'Checking...';
                const textClass =
                  info.state === 'live'
                    ? 'text-success'
                    : info.state === 'down'
                      ? 'text-danger'
                      : 'text-secondary';

                return (
                  <span key={svc.key} className="d-inline-flex align-items-center gap-2">
                    <span className={`health-dot ${dotClass}`} />
                    <span className="fw-medium">{svc.label}</span>
                    <span className={`fw-semibold ${textClass}`}>{label}</span>
                    {info.detail && (
                      <span className="text-secondary mono" style={{ fontSize: '0.75rem' }}>
                        ({info.detail})
                      </span>
                    )}
                  </span>
                );
              })}
            </div>
            <button
              type="button"
              className="btn btn-outline-secondary btn-sm py-0 px-2"
              onClick={checkAllHealth}
            >
              Check Health
            </button>
          </div>
        </div>

        {/* Simple Navigation Tabs */}
        <ul className="nav nav-pills mb-4 gap-2 align-items-center">
          <li className="nav-item">
            <button
              type="button"
              className={`nav-link ${activeTab === 'auth' ? 'active' : 'bg-white border'}`}
              onClick={() => selectTab('auth')}
            >
              1. Auth
            </button>
          </li>
          <li className="nav-item">
            <button
              type="button"
              className={`nav-link d-inline-flex align-items-center gap-2 ${
                !isAuthenticated
                  ? 'locked-tab'
                  : activeTab === 'notifications'
                    ? 'active'
                    : 'bg-white border'
              }`}
              onClick={() => selectTab('notifications')}
              disabled={!isAuthenticated}
              title={
                isAuthenticated
                  ? 'Open Notifications service'
                  : 'Sign in first to unlock Notifications'
              }
            >
              <span>2. Notifications</span>
              {!isAuthenticated && (
                <span className="badge text-bg-secondary" aria-hidden="true">
                  Locked
                </span>
              )}
            </button>
          </li>
          <li className="nav-item">
            <button
              type="button"
              className={`nav-link d-inline-flex align-items-center gap-2 ${
                !isAuthenticated
                  ? 'locked-tab'
                  : activeTab === 'ledger'
                    ? 'active'
                    : 'bg-white border'
              }`}
              onClick={() => selectTab('ledger')}
              disabled={!isAuthenticated}
              title={
                isAuthenticated
                  ? 'Open Accounts & Ledger service'
                  : 'Sign in first to unlock Accounts & Ledger'
              }
            >
              <span>3. Accounts &amp; Ledger</span>
              {!isAuthenticated && (
                <span className="badge text-bg-secondary" aria-hidden="true">
                  Locked
                </span>
              )}
            </button>
          </li>
          <li className="nav-item">
            <button
              type="button"
              className={`nav-link d-inline-flex align-items-center gap-2 ${
                !isAuthenticated
                  ? 'locked-tab'
                  : activeTab === 'loans'
                    ? 'active'
                    : 'bg-white border'
              }`}
              onClick={() => selectTab('loans')}
              disabled={!isAuthenticated}
              title={
                isAuthenticated
                  ? 'Open Micro Loans service'
                  : 'Sign in first to unlock Micro Loans'
              }
            >
              <span>4. Micro Loans</span>
              {!isAuthenticated && (
                <span className="badge text-bg-secondary" aria-hidden="true">
                  Locked
                </span>
              )}
            </button>
          </li>
        </ul>

        {!isAuthenticated && (
          <div className="alert alert-warning py-2 px-3 small mb-4">
            <strong>Services locked:</strong> Please sign in on the Auth tab to unlock{' '}
            <strong>Notifications</strong>, <strong>Accounts &amp; Ledger</strong>, and{' '}
            <strong>Micro Loans</strong>.
          </div>
        )}

        {/* ================= AUTH TAB ================= */}
        {activeTab === 'auth' && (
          <div className="row g-4">
            {/* Login */}
            <div className="col-md-6">
              <div className="card shadow-sm h-100">
                <div className="card-header bg-white fw-semibold">Sign In</div>
                <div className="card-body">
                  <form onSubmit={handleLogin} className="d-flex flex-column gap-3">
                    <div>
                      <label htmlFor="login-email" className="form-label small mb-1">
                        Email
                      </label>
                      <input
                        id="login-email"
                        type="email"
                        className="form-control"
                        placeholder="user@example.com"
                        value={loginEmail}
                        onChange={(e) => setLoginEmail(e.target.value)}
                        required
                      />
                    </div>
                    <div>
                      <label htmlFor="login-password" className="form-label small mb-1">
                        Password
                      </label>
                      <input
                        id="login-password"
                        type="password"
                        className="form-control"
                        placeholder="Enter password"
                        value={loginPassword}
                        onChange={(e) => setLoginPassword(e.target.value)}
                        required
                      />
                    </div>
                    <div>
                      <button
                        type="submit"
                        className="btn btn-primary"
                        disabled={loginLoading}
                      >
                        {loginLoading ? 'Signing in...' : 'Sign In'}
                      </button>
                    </div>
                  </form>
                  <StatusAlert
                    result={loginResult}
                    successText="Signed in successfully. Notifications, Accounts & Ledger, and Micro Loans are now unlocked."
                  />
                </div>
              </div>
            </div>

            {/* Register */}
            <div className="col-md-6">
              <div className="card shadow-sm h-100">
                <div className="card-header bg-white fw-semibold">Create User Account</div>
                <div className="card-body">
                  <form onSubmit={handleRegister} className="d-flex flex-column gap-3">
                    <div>
                      <label htmlFor="reg-name" className="form-label small mb-1">
                        Full Name
                      </label>
                      <input
                        id="reg-name"
                        type="text"
                        className="form-control"
                        placeholder="Jane Doe"
                        maxLength={150}
                        value={regName}
                        onChange={(e) => setRegName(e.target.value)}
                        required
                      />
                    </div>
                    <div>
                      <label htmlFor="reg-email" className="form-label small mb-1">
                        Email
                      </label>
                      <input
                        id="reg-email"
                        type="email"
                        className="form-control"
                        placeholder="jane@example.com"
                        value={regEmail}
                        onChange={(e) => setRegEmail(e.target.value)}
                        required
                      />
                    </div>
                    <div>
                      <label htmlFor="reg-password" className="form-label small mb-1">
                        Password (8–100 characters)
                      </label>
                      <input
                        id="reg-password"
                        type="password"
                        className="form-control"
                        placeholder="Minimum 8 characters"
                        minLength={8}
                        maxLength={100}
                        value={regPassword}
                        onChange={(e) => setRegPassword(e.target.value)}
                        required
                      />
                    </div>
                    <div>
                      <button
                        type="submit"
                        className="btn btn-outline-primary"
                        disabled={regLoading}
                      >
                        {regLoading ? 'Creating...' : 'Register'}
                      </button>
                    </div>
                  </form>
                  <StatusAlert
                    result={regResult}
                    successText="User created in the database."
                  />
                  {regResult?.ok && regResult.data && (
                    <div className="table-responsive mt-3">
                      <table className="table table-sm table-bordered mb-0 small">
                        <tbody>
                          <tr>
                            <th className="table-light w-25">User ID</th>
                            <td className="mono">{regResult.data.userId}</td>
                          </tr>
                          <tr>
                            <th className="table-light">Name</th>
                            <td>{regResult.data.fullName}</td>
                          </tr>
                          <tr>
                            <th className="table-light">Email</th>
                            <td>{regResult.data.email}</td>
                          </tr>
                          <tr>
                            <th className="table-light">Role</th>
                            <td>{regResult.data.role}</td>
                          </tr>
                          <tr>
                            <th className="table-light">Created</th>
                            <td>{formatDate(regResult.data.createdAt)}</td>
                          </tr>
                        </tbody>
                      </table>
                    </div>
                  )}
                </div>
              </div>
            </div>

            {/* Active Session */}
            <div className="col-12">
              <div className="card shadow-sm">
                <div className="card-header bg-white fw-semibold">Current Session</div>
                <div className="card-body">
                  {isAuthenticated ? (
                    <div className="d-flex flex-wrap align-items-center justify-content-between gap-3">
                      <div className="small">
                        <div>
                          <strong>Name:</strong> {user?.fullName || '-'}
                        </div>
                        <div>
                          <strong>Email:</strong> {user?.email || '-'}
                        </div>
                        <div>
                          <strong>Role:</strong> {user?.role || '-'}
                        </div>
                        <div>
                          <strong>User ID:</strong>{' '}
                          <span className="mono">{user?.userId || '-'}</span>
                        </div>
                      </div>
                      <div className="d-flex gap-2">
                        <button
                          type="button"
                          className="btn btn-outline-secondary btn-sm"
                          onClick={handleRefresh}
                          disabled={sessionLoading || !tokens.refreshToken}
                        >
                          Refresh Token
                        </button>
                        <button
                          type="button"
                          className="btn btn-outline-danger btn-sm"
                          onClick={handleLogout}
                          disabled={sessionLoading}
                        >
                          Logout
                        </button>
                      </div>
                    </div>
                  ) : (
                    <div className="small text-secondary">
                      Not signed in. Sign in above to attach a JWT Bearer token to requests.
                      <br />
                      Note: The Auth Service does not currently have a GET endpoint to list
                      stored users.
                    </div>
                  )}
                  <StatusAlert result={sessionResult} successText="Session updated." />
                </div>
              </div>
            </div>
          </div>
        )}

        {/* ================= NOTIFICATIONS TAB ================= */}
        {activeTab === 'notifications' && isAuthenticated && (
          <div className="row g-4">
            {/* Send Notification */}
            <div className="col-lg-6">
              <div className="card shadow-sm h-100">
                <div className="card-header bg-white fw-semibold">Send Notification</div>
                <div className="card-body">
                  <form
                    onSubmit={handleSendNotification}
                    className="row g-3"
                  >
                    <div className="col-sm-6">
                      <label htmlFor="notif-ref" className="form-label small mb-1">
                        Reference ID *
                      </label>
                      <input
                        id="notif-ref"
                        type="text"
                        className="form-control form-control-sm"
                        placeholder="e.g. ref-1001"
                        maxLength={64}
                        value={notifForm.referenceId}
                        onChange={(e) =>
                          setNotifForm({ ...notifForm, referenceId: e.target.value })
                        }
                        required
                      />
                    </div>
                    <div className="col-sm-6">
                      <label htmlFor="notif-recipient" className="form-label small mb-1">
                        Recipient ID *
                      </label>
                      <input
                        id="notif-recipient"
                        type="text"
                        className="form-control form-control-sm"
                        placeholder="e.g. cust-1001"
                        maxLength={64}
                        value={notifForm.recipientId}
                        onChange={(e) =>
                          setNotifForm({ ...notifForm, recipientId: e.target.value })
                        }
                        required
                      />
                    </div>
                    <div className="col-sm-6">
                      <label htmlFor="notif-channel" className="form-label small mb-1">
                        Channel *
                      </label>
                      <select
                        id="notif-channel"
                        className="form-select form-select-sm"
                        value={notifForm.channel}
                        onChange={(e) =>
                          setNotifForm({ ...notifForm, channel: e.target.value })
                        }
                      >
                        <option value="EMAIL">EMAIL</option>
                        <option value="SMS">SMS</option>
                        <option value="WEBHOOK">WEBHOOK</option>
                      </select>
                    </div>
                    <div className="col-sm-6">
                      <label htmlFor="notif-event" className="form-label small mb-1">
                        Event Type *
                      </label>
                      <select
                        id="notif-event"
                        className="form-select form-select-sm"
                        value={notifForm.eventType}
                        onChange={(e) =>
                          setNotifForm({ ...notifForm, eventType: e.target.value })
                        }
                      >
                        <option value="PAYMENT_RECEIPT">PAYMENT_RECEIPT</option>
                        <option value="LOAN_DECISION">LOAN_DECISION</option>
                      </select>
                    </div>
                    <div className="col-12">
                      <label htmlFor="notif-dest" className="form-label small mb-1">
                        Destination * (email, phone, or URL)
                      </label>
                      <input
                        id="notif-dest"
                        type="text"
                        className="form-control form-control-sm"
                        placeholder="e.g. user@example.com"
                        maxLength={255}
                        value={notifForm.destination}
                        onChange={(e) =>
                          setNotifForm({ ...notifForm, destination: e.target.value })
                        }
                        required
                      />
                    </div>
                    <div className="col-12">
                      <label htmlFor="notif-subject" className="form-label small mb-1">
                        Subject (optional)
                      </label>
                      <input
                        id="notif-subject"
                        type="text"
                        className="form-control form-control-sm"
                        placeholder="e.g. Payment Received"
                        maxLength={255}
                        value={notifForm.subject}
                        onChange={(e) =>
                          setNotifForm({ ...notifForm, subject: e.target.value })
                        }
                      />
                    </div>
                    <div className="col-12">
                      <label htmlFor="notif-msg" className="form-label small mb-1">
                        Message *
                      </label>
                      <textarea
                        id="notif-msg"
                        className="form-control form-control-sm"
                        rows={3}
                        placeholder="Enter notification message..."
                        value={notifForm.message}
                        onChange={(e) =>
                          setNotifForm({ ...notifForm, message: e.target.value })
                        }
                        required
                      />
                    </div>
                    <div className="col-12">
                      <button
                        type="submit"
                        className="btn btn-primary btn-sm"
                        disabled={sendNotifLoading}
                      >
                        {sendNotifLoading ? 'Sending...' : 'Send Notification'}
                      </button>
                    </div>
                  </form>

                  <StatusAlert
                    result={sendNotifResult}
                    successText="Notification saved and dispatched."
                  />

                  {sendNotifResult?.ok && sendNotifResult.data && (
                    <div className="small mt-3 p-2 bg-light border rounded">
                      <div>
                        <strong>Notification ID:</strong>{' '}
                        <span className="mono">{sendNotifResult.data.notificationId}</span>
                      </div>
                      <div>
                        <strong>Status:</strong> {sendNotifResult.data.status}
                      </div>
                    </div>
                  )}
                </div>
              </div>
            </div>

            {/* Outbox Relay */}
            <div className="col-lg-6 d-flex flex-column gap-4">
              <div className="card shadow-sm">
                <div className="card-header bg-white fw-semibold">Relay Outbox Events</div>
                <div className="card-body">
                  <p className="small text-secondary mb-3">
                    Trigger processing of any unpublished outbox events in the Notification
                    Service.
                  </p>
                  <button
                    type="button"
                    className="btn btn-outline-primary btn-sm"
                    onClick={handleRelayOutbox}
                    disabled={relayLoading}
                  >
                    {relayLoading ? 'Relaying...' : 'Run Outbox Relay'}
                  </button>
                  <StatusAlert result={relayResult} successText="Outbox relay finished." />
                  {relayResult?.ok && relayResult.data && (
                    <div className="table-responsive mt-3">
                      <table className="table table-sm table-bordered mb-0 small text-center">
                        <thead className="table-light">
                          <tr>
                            <th>Found</th>
                            <th>Processed</th>
                            <th>Failed</th>
                            <th>Relayed At</th>
                          </tr>
                        </thead>
                        <tbody>
                          <tr>
                            <td>{relayResult.data.totalFound}</td>
                            <td>{relayResult.data.processedCount}</td>
                            <td>{relayResult.data.failedCount}</td>
                            <td>{formatDate(relayResult.data.relayedAt)}</td>
                          </tr>
                        </tbody>
                      </table>
                    </div>
                  )}
                </div>
              </div>

              {/* Lookup Notifications */}
              <div className="card shadow-sm flex-grow-1">
                <div className="card-header bg-white fw-semibold">View Notifications</div>
                <div className="card-body d-flex flex-column gap-3">
                  <form onSubmit={handleLookupByRecipient} className="row g-2 align-items-end">
                    <div className="col">
                      <label htmlFor="lookup-recipient" className="form-label small mb-1">
                        Find by Recipient ID
                      </label>
                      <input
                        id="lookup-recipient"
                        type="text"
                        className="form-control form-control-sm"
                        placeholder="e.g. cust-1001"
                        value={recipientLookup}
                        onChange={(e) => setRecipientLookup(e.target.value)}
                        required
                      />
                    </div>
                    <div className="col-auto">
                      <button
                        type="submit"
                        className="btn btn-outline-secondary btn-sm"
                        disabled={notifLookupLoading}
                      >
                        Search
                      </button>
                    </div>
                  </form>

                  <form onSubmit={handleLookupByNotifId} className="row g-2 align-items-end">
                    <div className="col">
                      <label htmlFor="lookup-nid" className="form-label small mb-1">
                        Find by Notification ID (UUID)
                      </label>
                      <input
                        id="lookup-nid"
                        type="text"
                        className="form-control form-control-sm mono"
                        placeholder="UUID"
                        value={notifIdLookup}
                        onChange={(e) => setNotifIdLookup(e.target.value)}
                        required
                      />
                    </div>
                    <div className="col-auto">
                      <button
                        type="submit"
                        className="btn btn-outline-secondary btn-sm"
                        disabled={notifLookupLoading}
                      >
                        Search
                      </button>
                    </div>
                  </form>

                  <div className="small text-secondary">
                    Note: No &ldquo;list all notifications&rdquo; endpoint exists in the backend.
                  </div>
                </div>
              </div>
            </div>

            {/* Notification Results Table */}
            {notifLookupResult && (
              <div className="col-12">
                <div className="card shadow-sm">
                  <div className="card-header bg-white fw-semibold">
                    Notification Results
                  </div>
                  <div className="card-body">
                    <StatusAlert
                      result={notifLookupResult}
                      successText={`Found ${notificationRows.length} record(s).`}
                    />
                    {notifLookupResult.ok && notificationRows.length > 0 && (
                      <div className="table-responsive mt-3">
                        <table className="table table-sm table-bordered table-hover align-middle mb-0 small">
                          <thead className="table-light">
                            <tr>
                              <th>Notification ID</th>
                              <th>Recipient</th>
                              <th>Channel</th>
                              <th>Event</th>
                              <th>Destination</th>
                              <th>Message</th>
                              <th>Status</th>
                              <th>Dispatched</th>
                            </tr>
                          </thead>
                          <tbody>
                            {notificationRows.map((n) => (
                              <tr key={n.notificationId}>
                                <td className="mono">{n.notificationId}</td>
                                <td>{n.recipientId}</td>
                                <td>{n.channel}</td>
                                <td>{n.eventType}</td>
                                <td>{n.destination}</td>
                                <td>{n.message}</td>
                                <td>
                                  <span className="badge text-bg-light border">
                                    {n.status}
                                  </span>
                                </td>
                                <td>{formatDate(n.dispatchedAt)}</td>
                              </tr>
                            ))}
                          </tbody>
                        </table>
                      </div>
                    )}
                    {notifLookupResult.ok && notificationRows.length === 0 && (
                      <div className="small text-secondary mt-2">
                        No notifications found in the database for that ID.
                      </div>
                    )}
                  </div>
                </div>
              </div>
            )}
          </div>
        )}

        {/* ================= ACCOUNTS & LEDGER TAB ================= */}
        {activeTab === 'ledger' && isAuthenticated && (
          <div className="row g-4">
            {/* Create Account */}
            <div className="col-lg-6">
              <div className="card shadow-sm h-100">
                <div className="card-header bg-white fw-semibold">Create Account</div>
                <div className="card-body">
                  <form onSubmit={handleCreateAccount} className="row g-3">
                    <div className="col-12">
                      <label htmlFor="acct-cust" className="form-label small mb-1">
                        Customer ID *
                      </label>
                      <input
                        id="acct-cust"
                        type="text"
                        className="form-control form-control-sm"
                        placeholder="e.g. cust-1001"
                        value={accountForm.customerId}
                        onChange={(e) =>
                          setAccountForm({ ...accountForm, customerId: e.target.value })
                        }
                        required
                      />
                    </div>
                    <div className="col-sm-4">
                      <label htmlFor="acct-type" className="form-label small mb-1">
                        Account Type *
                      </label>
                      <select
                        id="acct-type"
                        className="form-select form-select-sm"
                        value={accountForm.accountType}
                        onChange={(e) =>
                          setAccountForm({ ...accountForm, accountType: e.target.value })
                        }
                      >
                        <option value="CHECKING">CHECKING</option>
                        <option value="SAVINGS">SAVINGS</option>
                        <option value="WALLET">WALLET</option>
                      </select>
                    </div>
                    <div className="col-sm-4">
                      <label htmlFor="acct-curr" className="form-label small mb-1">
                        Currency * (3 letters)
                      </label>
                      <input
                        id="acct-curr"
                        type="text"
                        className="form-control form-control-sm mono"
                        minLength={3}
                        maxLength={3}
                        value={accountForm.currency}
                        onChange={(e) =>
                          setAccountForm({ ...accountForm, currency: e.target.value })
                        }
                        required
                      />
                    </div>
                    <div className="col-sm-4">
                      <label htmlFor="acct-dep" className="form-label small mb-1">
                        Initial Deposit *
                      </label>
                      <input
                        id="acct-dep"
                        type="number"
                        step="0.01"
                        min="0"
                        className="form-control form-control-sm"
                        value={accountForm.initialDeposit}
                        onChange={(e) =>
                          setAccountForm({
                            ...accountForm,
                            initialDeposit: e.target.value,
                          })
                        }
                        required
                      />
                    </div>
                    <div className="col-12">
                      <button
                        type="submit"
                        className="btn btn-primary btn-sm"
                        disabled={createAcctLoading}
                      >
                        {createAcctLoading ? 'Creating...' : 'Create Account'}
                      </button>
                    </div>
                  </form>

                  <StatusAlert
                    result={createAcctResult}
                    successText="Account created in the database."
                  />

                  {createAcctResult?.ok && createAcctResult.data && (
                    <div className="table-responsive mt-3">
                      <table className="table table-sm table-bordered mb-0 small">
                        <tbody>
                          <tr>
                            <th className="table-light w-25">Account ID</th>
                            <td className="mono">{createAcctResult.data.accountId}</td>
                          </tr>
                          <tr>
                            <th className="table-light">Account #</th>
                            <td className="mono">{createAcctResult.data.accountNumber}</td>
                          </tr>
                          <tr>
                            <th className="table-light">Type</th>
                            <td>{createAcctResult.data.accountType}</td>
                          </tr>
                          <tr>
                            <th className="table-light">Balance</th>
                            <td className="fw-semibold">
                              {createAcctResult.data.balance}{' '}
                              {createAcctResult.data.currency}
                            </td>
                          </tr>
                          <tr>
                            <th className="table-light">Status</th>
                            <td>{createAcctResult.data.status}</td>
                          </tr>
                          <tr>
                            <th className="table-light">Created</th>
                            <td>{formatDate(createAcctResult.data.createdAt)}</td>
                          </tr>
                        </tbody>
                      </table>
                    </div>
                  )}
                </div>
              </div>
            </div>

            {/* Check Balance */}
            <div className="col-lg-6">
              <div className="card shadow-sm h-100">
                <div className="card-header bg-white fw-semibold">Check Account Balance</div>
                <div className="card-body">
                  <form onSubmit={handleCheckBalance} className="row g-2 align-items-end">
                    <div className="col">
                      <label htmlFor="bal-id" className="form-label small mb-1">
                        Account ID (UUID) *
                      </label>
                      <input
                        id="bal-id"
                        type="text"
                        className="form-control form-control-sm mono"
                        placeholder="e.g. 550e8400-e29b-41d4-a716-446655440000"
                        value={balanceAccountId}
                        onChange={(e) => setBalanceAccountId(e.target.value)}
                        required
                      />
                    </div>
                    <div className="col-auto">
                      <button
                        type="submit"
                        className="btn btn-outline-primary btn-sm"
                        disabled={balanceLoading}
                      >
                        {balanceLoading ? 'Checking...' : 'Get Balance'}
                      </button>
                    </div>
                  </form>

                  <StatusAlert result={balanceResult} successText="Balance loaded." />

                  {balanceResult?.ok && balanceResult.data && (
                    <div className="table-responsive mt-3">
                      <table className="table table-sm table-bordered mb-0 small">
                        <tbody>
                          <tr>
                            <th className="table-light w-25">Account ID</th>
                            <td className="mono">{balanceResult.data.accountId}</td>
                          </tr>
                          <tr>
                            <th className="table-light">Account #</th>
                            <td className="mono">{balanceResult.data.accountNumber}</td>
                          </tr>
                          <tr>
                            <th className="table-light">Balance</th>
                            <td className="fw-semibold fs-6">
                              {balanceResult.data.balance} {balanceResult.data.currency}
                            </td>
                          </tr>
                          <tr>
                            <th className="table-light">Status</th>
                            <td>{balanceResult.data.status}</td>
                          </tr>
                          <tr>
                            <th className="table-light">Updated</th>
                            <td>{formatDate(balanceResult.data.updatedAt)}</td>
                          </tr>
                        </tbody>
                      </table>
                    </div>
                  )}

                  <div className="small text-secondary mt-3">
                    Note: No &ldquo;list all accounts&rdquo; endpoint exists in the backend.
                  </div>
                </div>
              </div>
            </div>

            {/* Create Ledger Posting (Transfer) */}
            <div className="col-lg-6">
              <div className="card shadow-sm h-100">
                <div className="card-header bg-white fw-semibold">
                  Create Transfer (Ledger Posting)
                </div>
                <div className="card-body">
                  <form onSubmit={handleCreatePosting} className="row g-3">
                    <div className="col-sm-6">
                      <label htmlFor="post-ref" className="form-label small mb-1">
                        Reference ID *
                      </label>
                      <input
                        id="post-ref"
                        type="text"
                        className="form-control form-control-sm"
                        placeholder="e.g. tx-1001"
                        maxLength={128}
                        value={postingForm.referenceId}
                        onChange={(e) =>
                          setPostingForm({ ...postingForm, referenceId: e.target.value })
                        }
                        required
                      />
                    </div>
                    <div className="col-sm-3">
                      <label htmlFor="post-amt" className="form-label small mb-1">
                        Amount *
                      </label>
                      <input
                        id="post-amt"
                        type="number"
                        step="0.01"
                        min="0.01"
                        className="form-control form-control-sm"
                        value={postingForm.amount}
                        onChange={(e) =>
                          setPostingForm({ ...postingForm, amount: e.target.value })
                        }
                        required
                      />
                    </div>
                    <div className="col-sm-3">
                      <label htmlFor="post-curr" className="form-label small mb-1">
                        Currency *
                      </label>
                      <input
                        id="post-curr"
                        type="text"
                        className="form-control form-control-sm mono"
                        minLength={3}
                        maxLength={3}
                        value={postingForm.currency}
                        onChange={(e) =>
                          setPostingForm({ ...postingForm, currency: e.target.value })
                        }
                        required
                      />
                    </div>
                    <div className="col-12">
                      <label htmlFor="post-debit" className="form-label small mb-1">
                        From / Debit Account ID (UUID) *
                      </label>
                      <input
                        id="post-debit"
                        type="text"
                        className="form-control form-control-sm mono"
                        placeholder="UUID of account to debit"
                        value={postingForm.debitAccountId}
                        onChange={(e) =>
                          setPostingForm({ ...postingForm, debitAccountId: e.target.value })
                        }
                        required
                      />
                    </div>
                    <div className="col-12">
                      <label htmlFor="post-credit" className="form-label small mb-1">
                        To / Credit Account ID (UUID) *
                      </label>
                      <input
                        id="post-credit"
                        type="text"
                        className="form-control form-control-sm mono"
                        placeholder="UUID of account to credit"
                        value={postingForm.creditAccountId}
                        onChange={(e) =>
                          setPostingForm({ ...postingForm, creditAccountId: e.target.value })
                        }
                        required
                      />
                    </div>
                    <div className="col-12">
                      <label htmlFor="post-desc" className="form-label small mb-1">
                        Description (optional)
                      </label>
                      <input
                        id="post-desc"
                        type="text"
                        className="form-control form-control-sm"
                        placeholder="e.g. Monthly transfer"
                        maxLength={255}
                        value={postingForm.description}
                        onChange={(e) =>
                          setPostingForm({ ...postingForm, description: e.target.value })
                        }
                      />
                    </div>
                    <div className="col-12">
                      <button
                        type="submit"
                        className="btn btn-primary btn-sm"
                        disabled={createPostingLoading}
                      >
                        {createPostingLoading ? 'Submitting...' : 'Submit Transfer'}
                      </button>
                    </div>
                  </form>

                  <StatusAlert
                    result={createPostingResult}
                    successText="Transfer recorded."
                  />

                  {createPostingResult?.ok && createPostingResult.data && (
                    <div className="small mt-3 p-2 bg-light border rounded">
                      <div>
                        <strong>Posting ID:</strong>{' '}
                        <span className="mono">{createPostingResult.data.postingId}</span>
                      </div>
                      <div>
                        <strong>Status:</strong> {createPostingResult.data.status}
                        {createPostingResult.data.idempotentReplay && (
                          <span className="badge text-bg-warning ms-2">
                            Idempotent Replay
                          </span>
                        )}
                      </div>
                    </div>
                  )}
                </div>
              </div>
            </div>

            {/* Lookup Posting */}
            <div className="col-lg-6">
              <div className="card shadow-sm h-100">
                <div className="card-header bg-white fw-semibold">View Posting</div>
                <div className="card-body">
                  <form onSubmit={handleLookupPosting} className="row g-2 align-items-end">
                    <div className="col">
                      <label htmlFor="lookup-pid" className="form-label small mb-1">
                        Posting ID (UUID) *
                      </label>
                      <input
                        id="lookup-pid"
                        type="text"
                        className="form-control form-control-sm mono"
                        placeholder="UUID"
                        value={postingIdLookup}
                        onChange={(e) => setPostingIdLookup(e.target.value)}
                        required
                      />
                    </div>
                    <div className="col-auto">
                      <button
                        type="submit"
                        className="btn btn-outline-primary btn-sm"
                        disabled={postingLookupLoading}
                      >
                        {postingLookupLoading ? 'Loading...' : 'Get Posting'}
                      </button>
                    </div>
                  </form>

                  <StatusAlert result={postingLookupResult} successText="Posting loaded." />

                  {postingLookupResult?.ok && postingLookupResult.data && (
                    <div className="table-responsive mt-3">
                      <table className="table table-sm table-bordered mb-0 small">
                        <tbody>
                          <tr>
                            <th className="table-light w-25">Posting ID</th>
                            <td className="mono">{postingLookupResult.data.postingId}</td>
                          </tr>
                          <tr>
                            <th className="table-light">Reference</th>
                            <td className="mono">{postingLookupResult.data.referenceId}</td>
                          </tr>
                          <tr>
                            <th className="table-light">Debit Account</th>
                            <td className="mono">
                              {postingLookupResult.data.debitAccountId}
                            </td>
                          </tr>
                          <tr>
                            <th className="table-light">Credit Account</th>
                            <td className="mono">
                              {postingLookupResult.data.creditAccountId}
                            </td>
                          </tr>
                          <tr>
                            <th className="table-light">Amount</th>
                            <td className="fw-semibold">
                              {postingLookupResult.data.amount}{' '}
                              {postingLookupResult.data.currency}
                            </td>
                          </tr>
                          <tr>
                            <th className="table-light">Description</th>
                            <td>{postingLookupResult.data.description || '-'}</td>
                          </tr>
                          <tr>
                            <th className="table-light">Status</th>
                            <td>{postingLookupResult.data.status}</td>
                          </tr>
                          <tr>
                            <th className="table-light">Posted At</th>
                            <td>{formatDate(postingLookupResult.data.postedAt)}</td>
                          </tr>
                        </tbody>
                      </table>
                    </div>
                  )}

                  <div className="small text-secondary mt-3">
                    Note: No &ldquo;list all postings/transactions&rdquo; endpoint exists in
                    the backend.
                  </div>
                </div>
              </div>
            </div>
          </div>
        )}

        {/* ================= MICRO LOANS TAB ================= */}
        {activeTab === 'loans' && isAuthenticated && (
          <div className="row g-4">
            {/* Apply for Micro Loan */}
            <div className="col-lg-6">
              <div className="card shadow-sm h-100">
                <div className="card-header bg-white fw-semibold">
                  Apply for Micro Loan
                </div>
                <div className="card-body">
                  <p className="small text-secondary mb-3">
                    Instant evaluation policy: credit score &ge; <strong>650</strong> and
                    debt-to-income (DTI) ratio &le; <strong>40%</strong>. Approved loans are
                    marked as instantly disbursed.
                  </p>
                  <form onSubmit={handleApplyLoan} className="row g-3">
                    <div className="col-12">
                      <label htmlFor="loan-applicant" className="form-label small mb-1">
                        Applicant ID *
                      </label>
                      <input
                        id="loan-applicant"
                        type="text"
                        className="form-control form-control-sm"
                        placeholder="e.g. cust-1001"
                        value={loanForm.applicantId}
                        onChange={(e) =>
                          setLoanForm({ ...loanForm, applicantId: e.target.value })
                        }
                        required
                      />
                    </div>
                    <div className="col-sm-6">
                      <label htmlFor="loan-amount" className="form-label small mb-1">
                        Requested Amount * (100 – 500,000)
                      </label>
                      <input
                        id="loan-amount"
                        type="number"
                        step="0.01"
                        min="100"
                        max="500000"
                        className="form-control form-control-sm"
                        value={loanForm.requestedAmount}
                        onChange={(e) =>
                          setLoanForm({ ...loanForm, requestedAmount: e.target.value })
                        }
                        required
                      />
                    </div>
                    <div className="col-sm-6">
                      <label htmlFor="loan-term" className="form-label small mb-1">
                        Term (Months) * (3 – 60)
                      </label>
                      <input
                        id="loan-term"
                        type="number"
                        step="1"
                        min="3"
                        max="60"
                        className="form-control form-control-sm"
                        value={loanForm.termMonths}
                        onChange={(e) =>
                          setLoanForm({ ...loanForm, termMonths: e.target.value })
                        }
                        required
                      />
                    </div>
                    <div className="col-sm-6">
                      <label htmlFor="loan-income" className="form-label small mb-1">
                        Monthly Income *
                      </label>
                      <input
                        id="loan-income"
                        type="number"
                        step="0.01"
                        min="1"
                        className="form-control form-control-sm"
                        value={loanForm.monthlyIncome}
                        onChange={(e) =>
                          setLoanForm({ ...loanForm, monthlyIncome: e.target.value })
                        }
                        required
                      />
                    </div>
                    <div className="col-sm-6">
                      <label htmlFor="loan-debt" className="form-label small mb-1">
                        Existing Monthly Debt *
                      </label>
                      <input
                        id="loan-debt"
                        type="number"
                        step="0.01"
                        min="0"
                        className="form-control form-control-sm"
                        value={loanForm.existingMonthlyDebt}
                        onChange={(e) =>
                          setLoanForm({
                            ...loanForm,
                            existingMonthlyDebt: e.target.value,
                          })
                        }
                        required
                      />
                    </div>
                    <div className="col-sm-6">
                      <label htmlFor="loan-score" className="form-label small mb-1">
                        Credit Score * (300 – 850)
                      </label>
                      <input
                        id="loan-score"
                        type="number"
                        step="1"
                        min="300"
                        max="850"
                        className="form-control form-control-sm"
                        value={loanForm.creditScore}
                        onChange={(e) =>
                          setLoanForm({ ...loanForm, creditScore: e.target.value })
                        }
                        required
                      />
                    </div>
                    <div className="col-12">
                      <button
                        type="submit"
                        className="btn btn-primary btn-sm"
                        disabled={applyLoanLoading}
                      >
                        {applyLoanLoading ? 'Evaluating...' : 'Submit Loan Application'}
                      </button>
                    </div>
                  </form>

                  <StatusAlert
                    result={applyLoanResult}
                    successText="Loan application evaluated and saved."
                  />

                  {applyLoanResult?.ok &&
                    applyLoanResult.data &&
                    renderLoanDetailsTable(applyLoanResult.data)}
                </div>
              </div>
            </div>

            {/* Check Loan Status */}
            <div className="col-lg-6">
              <div className="card shadow-sm h-100">
                <div className="card-header bg-white fw-semibold">Check Loan Status</div>
                <div className="card-body">
                  <form onSubmit={handleLookupLoan} className="row g-2 align-items-end">
                    <div className="col">
                      <label htmlFor="lookup-loan-id" className="form-label small mb-1">
                        Loan ID (UUID) *
                      </label>
                      <input
                        id="lookup-loan-id"
                        type="text"
                        className="form-control form-control-sm mono"
                        placeholder="e.g. 550e8400-e29b-41d4-a716-446655440000"
                        value={loanIdLookup}
                        onChange={(e) => setLoanIdLookup(e.target.value)}
                        required
                      />
                    </div>
                    <div className="col-auto">
                      <button
                        type="submit"
                        className="btn btn-outline-primary btn-sm"
                        disabled={loanLookupLoading}
                      >
                        {loanLookupLoading ? 'Loading...' : 'Get Status'}
                      </button>
                    </div>
                  </form>

                  <StatusAlert
                    result={loanLookupResult}
                    successText="Loan application loaded."
                  />

                  {loanLookupResult?.ok &&
                    loanLookupResult.data &&
                    renderLoanDetailsTable(loanLookupResult.data)}

                  <div className="small text-secondary mt-3">
                    Note: No &ldquo;list all loan applications&rdquo; endpoint exists in the
                    backend.
                  </div>
                </div>
              </div>
            </div>
          </div>
        )}
      </main>
    </div>
  );
}

createRoot(document.getElementById('root')).render(
  <React.StrictMode>
    <App />
  </React.StrictMode>
);
