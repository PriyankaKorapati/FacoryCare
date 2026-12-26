import { useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { FiAlertCircle, FiEye, FiEyeOff } from 'react-icons/fi';
import FactoryCareLogo from '../components/FactoryCareLogo';
import { useAuth } from '../context/AuthContext';
import { extractApiError } from '../utils/formatters';

export default function RegisterPage() {
  const { isAuthenticated, register } = useAuth();
  const navigate = useNavigate();

  const [form, setForm] = useState({
    fullName: '',
    email: '',
    password: '',
    department: '',
    phone: '',
    specialization: '',
  });
  const [showPassword, setShowPassword] = useState(false);
  const [formError, setFormError] = useState('');
  const [submitting, setSubmitting] = useState(false);

  if (isAuthenticated) {
    return <Navigate to="/dashboard" replace />;
  }

  const update = (field) => (e) => setForm((prev) => ({ ...prev, [field]: e.target.value }));

  const handleSubmit = async (e) => {
    e.preventDefault();
    setFormError('');

    if (!form.fullName.trim() || !form.email.trim() || form.password.length < 6) {
      setFormError('Full name, valid email, and password (min 6 characters) are required.');
      return;
    }

    setSubmitting(true);
    try {
      await register({
        fullName: form.fullName.trim(),
        email: form.email.trim(),
        password: form.password,
        department: form.department.trim() || undefined,
        phone: form.phone.trim() || undefined,
        specialization: form.specialization.trim() || undefined,
      });
      navigate('/dashboard', { replace: true });
    } catch (err) {
      setFormError(extractApiError(err, 'Registration failed.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="fc-auth-page">
      <section className="fc-auth-brand-panel" aria-label="About FactoryCare">
        <div>
          <FactoryCareLogo />
          <h1 className="fc-auth-headline">Technician Onboarding</h1>
          <p className="fc-auth-lead">
            Create your FactoryCare technician account to receive assigned
            maintenance tasks, log repair progress, and report equipment
            breakdowns directly from the shop floor.
          </p>
        </div>
        <div style={{ fontSize: 12, color: '#9FB3CC', marginTop: 28 }}>
          New public registrations are provisioned with least-privilege Technician access.
        </div>
      </section>

      <section className="fc-auth-form-panel">
        <div className="fc-auth-card" style={{ maxWidth: 460 }}>
          <div style={{ marginBottom: 18 }}>
            <h2 style={{ fontSize: 20, fontWeight: 700, color: '#172B4D', margin: '0 0 4px' }}>
              Create Technician Account
            </h2>
            <p style={{ fontSize: 13, color: '#718096', margin: 0 }}>
              Admins and managers are created by plant administrators.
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
              <label htmlFor="reg-name" className="fc-label">
                Full Name <span className="fc-req" aria-hidden="true">*</span>
              </label>
              <input
                id="reg-name"
                name="fullName"
                type="text"
                className="fc-input"
                autoComplete="name"
                value={form.fullName}
                onChange={update('fullName')}
                required
              />
            </div>

            <div className="fc-field">
              <label htmlFor="reg-email" className="fc-label">
                Work Email <span className="fc-req" aria-hidden="true">*</span>
              </label>
              <input
                id="reg-email"
                name="email"
                type="email"
                className="fc-input"
                autoComplete="email"
                autoCapitalize="none"
                spellCheck="false"
                value={form.email}
                onChange={update('email')}
                required
              />
            </div>

            <div className="fc-field">
              <label htmlFor="reg-password" className="fc-label">
                Password <span className="fc-req" aria-hidden="true">*</span>
              </label>
              <div className="fc-password-wrap">
                <input
                  id="reg-password"
                  name="password"
                  type={showPassword ? 'text' : 'password'}
                  className="fc-input"
                  autoComplete="new-password"
                  minLength={6}
                  aria-describedby="reg-pass-hint"
                  value={form.password}
                  onChange={update('password')}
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
              <span id="reg-pass-hint" className="fc-field-hint">
                Minimum 6 characters.
              </span>
            </div>

            <div className="row g-2">
              <div className="col-sm-6">
                <div className="fc-field">
                  <label htmlFor="reg-spec" className="fc-label">
                    Specialization
                  </label>
                  <input
                    id="reg-spec"
                    name="specialization"
                    type="text"
                    className="fc-input"
                    placeholder="e.g. Hydraulics"
                    value={form.specialization}
                    onChange={update('specialization')}
                  />
                </div>
              </div>
              <div className="col-sm-6">
                <div className="fc-field">
                  <label htmlFor="reg-phone" className="fc-label">
                    Phone
                  </label>
                  <input
                    id="reg-phone"
                    name="phone"
                    type="tel"
                    className="fc-input"
                    autoComplete="tel"
                    value={form.phone}
                    onChange={update('phone')}
                  />
                </div>
              </div>
            </div>

            <div className="fc-field">
              <label htmlFor="reg-dept" className="fc-label">
                Department
              </label>
              <input
                id="reg-dept"
                name="department"
                type="text"
                className="fc-input"
                placeholder="e.g. Bay A Maintenance"
                value={form.department}
                onChange={update('department')}
              />
            </div>

            <button
              type="submit"
              className="fc-btn fc-btn-primary"
              style={{ width: '100%', padding: '9px 14px', marginTop: 4 }}
              disabled={submitting}
            >
              {submitting ? 'Creating account...' : 'Create Account'}
            </button>
          </form>

          <p style={{ marginTop: 16, marginBottom: 0, fontSize: 13, color: '#718096', textAlign: 'center' }}>
            Already registered?{' '}
            <Link to="/login" style={{ fontWeight: 600 }}>
              Back to Sign In
            </Link>
          </p>
        </div>
      </section>
    </div>
  );
}
