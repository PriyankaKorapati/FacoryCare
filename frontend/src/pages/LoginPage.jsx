import { useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { FiAlertCircle, FiEye, FiEyeOff } from 'react-icons/fi';
import FactoryCareLogo from '../components/FactoryCareLogo';
import { useAuth } from '../context/AuthContext';
import { extractApiError } from '../utils/formatters';

export default function LoginPage() {
  const { isAuthenticated, login } = useAuth();
  const navigate = useNavigate();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [fieldErrors, setFieldErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  if (isAuthenticated) {
    return <Navigate to="/dashboard" replace />;
  }

  const validate = () => {
    const errors = {};
    if (!email.trim()) errors.email = 'Email address is required.';
    else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
      errors.email = 'Enter a valid email address.';
    }
    if (!password) errors.password = 'Password is required.';
    setFieldErrors(errors);
    return Object.keys(errors).length === 0;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setFormError('');
    if (!validate()) return;

    setSubmitting(true);
    try {
      await login(email.trim(), password);
      navigate('/dashboard', { replace: true });
    } catch (err) {
      setFormError(extractApiError(err, 'Invalid email or password.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="fc-auth-page">
      <section className="fc-auth-brand-panel" aria-label="About FactoryCare">
        <div>
          <FactoryCareLogo />
          <h1 className="fc-auth-headline">
            Smart Industrial Maintenance Management
          </h1>
          <p className="fc-auth-lead">
            Centralize equipment registries, breakdown tracking, technician work
            orders, and preventive maintenance schedules in one reliable enterprise
            platform.
          </p>
          <ul className="fc-auth-features">
            <li>
              <span className="dot" aria-hidden="true" />
              Real-time machine health and status monitoring
            </li>
            <li>
              <span className="dot" aria-hidden="true" />
              Structured breakdown reporting and technician dispatch
            </li>
            <li>
              <span className="dot" aria-hidden="true" />
              Preventive inspection scheduling and audit history
            </li>
            <li>
              <span className="dot" aria-hidden="true" />
              Role-based access for Admin, Manager, and Technician teams
            </li>
          </ul>
        </div>
        <div style={{ fontSize: 12, color: '#9FB3CC', marginTop: 28 }}>
          FactoryCare Enterprise CMMS &middot; Secure JWT Access
        </div>
      </section>

      <section className="fc-auth-form-panel">
        <div className="fc-auth-card">
          <div style={{ marginBottom: 20 }}>
            <h2 style={{ fontSize: 20, fontWeight: 700, color: '#172B4D', margin: '0 0 4px' }}>
              Sign in to FactoryCare
            </h2>
            <p style={{ fontSize: 13, color: '#718096', margin: 0 }}>
              Enter your registered work email and password to continue.
            </p>
          </div>

          {formError && (
            <div className="fc-alert fc-alert-danger" role="alert" style={{ marginBottom: 14 }}>
              <FiAlertCircle size={16} style={{ flexShrink: 0, marginTop: 2 }} />
              <span>{formError}</span>
            </div>
          )}

          <form onSubmit={handleSubmit} noValidate>
            <div className="fc-field">
              <label htmlFor="login-email" className="fc-label">
                Work Email <span className="fc-req" aria-hidden="true">*</span>
              </label>
              <input
                id="login-email"
                name="email"
                type="email"
                className="fc-input"
                autoComplete="username"
                autoCapitalize="none"
                spellCheck="false"
                placeholder="name@factorycare.com"
                value={email}
                onChange={(e) => {
                  setEmail(e.target.value);
                  if (fieldErrors.email) setFieldErrors((p) => ({ ...p, email: undefined }));
                }}
                aria-invalid={Boolean(fieldErrors.email)}
                aria-describedby={fieldErrors.email ? 'login-email-err' : undefined}
                required
              />
              {fieldErrors.email && (
                <span id="login-email-err" className="fc-field-error">
                  {fieldErrors.email}
                </span>
              )}
            </div>

            <div className="fc-field">
              <label htmlFor="login-password" className="fc-label">
                Password <span className="fc-req" aria-hidden="true">*</span>
              </label>
              <div className="fc-password-wrap">
                <input
                  id="login-password"
                  name="password"
                  type={showPassword ? 'text' : 'password'}
                  className="fc-input"
                  autoComplete="current-password"
                  placeholder="Enter your password"
                  value={password}
                  onChange={(e) => {
                    setPassword(e.target.value);
                    if (fieldErrors.password) setFieldErrors((p) => ({ ...p, password: undefined }));
                  }}
                  aria-invalid={Boolean(fieldErrors.password)}
                  aria-describedby={fieldErrors.password ? 'login-pass-err' : undefined}
                  required
                />
                <button
                  type="button"
                  className="fc-password-toggle"
                  onClick={() => setShowPassword((s) => !s)}
                  aria-pressed={showPassword}
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                >
                  {showPassword ? <FiEyeOff size={16} /> : <FiEye size={16} />}
                </button>
              </div>
              {fieldErrors.password && (
                <span id="login-pass-err" className="fc-field-error">
                  {fieldErrors.password}
                </span>
              )}
            </div>

            <button
              type="submit"
              className="fc-btn fc-btn-primary"
              style={{ width: '100%', padding: '9px 14px', marginTop: 4 }}
              disabled={submitting}
            >
              {submitting ? 'Signing in...' : 'Sign In'}
            </button>
          </form>

          <p style={{ marginTop: 16, marginBottom: 0, fontSize: 13, color: '#718096', textAlign: 'center' }}>
            New technician account?{' '}
            <Link to="/register" style={{ fontWeight: 600 }}>
              Register here
            </Link>
          </p>

          <div className="fc-auth-demo-box">
            <div style={{ fontWeight: 600, color: '#172B4D', marginBottom: 4 }}>
              Demonstration Accounts (Local Dev)
            </div>
            <div>Admin: <code>admin@factorycare.com</code> / <code>Admin@123</code></div>
            <div>Manager: <code>manager@factorycare.com</code> / <code>Manager@123</code></div>
            <div>Technician: <code>ravi.tech@factorycare.com</code> / <code>Tech@123</code></div>
          </div>
        </div>
      </section>
    </div>
  );
}
