import { useState } from 'react';
import { FiCheckCircle, FiLock, FiUser } from 'react-icons/fi';
import { useAuth } from '../context/AuthContext';
import { authService } from '../services';
import StatusBadge from '../components/StatusBadge';
import { extractApiError, formatDate } from '../utils/formatters';

export default function SettingsPage() {
  const { user } = useAuth();
  const [form, setForm] = useState({ currentPassword: '', newPassword: '', confirmPassword: '' });
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [saving, setSaving] = useState(false);

  const handlePasswordChange = async (e) => {
    e.preventDefault();
    setError('');
    setSuccess('');

    if (!form.currentPassword || form.newPassword.length < 6) {
      setError('Current password and a new password of at least 6 characters are required.');
      return;
    }
    if (form.newPassword !== form.confirmPassword) {
      setError('New password and confirmation do not match.');
      return;
    }

    setSaving(true);
    try {
      await authService.changePassword({
        currentPassword: form.currentPassword,
        newPassword: form.newPassword,
      });
      setSuccess('Your password has been updated successfully.');
      setForm({ currentPassword: '', newPassword: '', confirmPassword: '' });
    } catch (err) {
      setError(extractApiError(err, 'Failed to change password.'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div>
      <div className="fc-page-header">
        <div>
          <h2 className="fc-page-title">Account Settings</h2>
          <p className="fc-page-desc">
            Review your FactoryCare account details and manage login security.
          </p>
        </div>
      </div>

      <div className="row g-3">
        <div className="col-lg-5">
          <div className="fc-card h-100">
            <div className="fc-card-header">
              <h3 className="fc-card-title" style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                <FiUser size={15} /> Profile Information
              </h3>
            </div>
            <div className="fc-card-body">
              <div className="fc-detail-grid" style={{ gridTemplateColumns: '1fr' }}>
                <div><div className="fc-detail-label">Full Name</div><div className="fc-detail-value">{user?.fullName}</div></div>
                <div><div className="fc-detail-label">Work Email</div><div className="fc-detail-value">{user?.email}</div></div>
                <div><div className="fc-detail-label">Role</div><StatusBadge value={user?.role} /></div>
                <div><div className="fc-detail-label">Department</div><div className="fc-detail-value">{user?.department || '—'}</div></div>
                <div><div className="fc-detail-label">Account Status</div><StatusBadge value={user?.active ? 'ACTIVE' : 'INACTIVE'} /></div>
                <div><div className="fc-detail-label">Member Since</div><div className="fc-detail-value">{formatDate(user?.createdAt)}</div></div>
              </div>
            </div>
          </div>
        </div>

        <div className="col-lg-7">
          <div className="fc-card h-100">
            <div className="fc-card-header">
              <h3 className="fc-card-title" style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                <FiLock size={15} /> Change Password
              </h3>
            </div>
            <div className="fc-card-body">
              {error && <div className="fc-alert fc-alert-danger" style={{ marginBottom: 14 }}>{error}</div>}
              {success && (
                <div className="fc-alert fc-alert-success" style={{ marginBottom: 14 }}>
                  <FiCheckCircle size={15} style={{ marginTop: 2 }} /> {success}
                </div>
              )}
              <form onSubmit={handlePasswordChange} noValidate>
                <div className="fc-field">
                  <label htmlFor="sp-curr" className="fc-label">Current Password <span className="fc-req">*</span></label>
                  <input
                    id="sp-curr"
                    type="password"
                    autoComplete="current-password"
                    className="fc-input"
                    value={form.currentPassword}
                    onChange={(e) => setForm((p) => ({ ...p, currentPassword: e.target.value }))}
                    required
                  />
                </div>
                <div className="fc-field">
                  <label htmlFor="sp-new" className="fc-label">New Password <span className="fc-req">*</span></label>
                  <input
                    id="sp-new"
                    type="password"
                    autoComplete="new-password"
                    className="fc-input"
                    minLength={6}
                    value={form.newPassword}
                    onChange={(e) => setForm((p) => ({ ...p, newPassword: e.target.value }))}
                    required
                  />
                  <span className="fc-field-hint">Must be at least 6 characters and different from current password.</span>
                </div>
                <div className="fc-field">
                  <label htmlFor="sp-confirm" className="fc-label">Confirm New Password <span className="fc-req">*</span></label>
                  <input
                    id="sp-confirm"
                    type="password"
                    autoComplete="new-password"
                    className="fc-input"
                    value={form.confirmPassword}
                    onChange={(e) => setForm((p) => ({ ...p, confirmPassword: e.target.value }))}
                    required
                  />
                </div>
                <button type="submit" className="fc-btn fc-btn-primary" disabled={saving}>
                  {saving ? 'Updating...' : 'Update Password'}
                </button>
              </form>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
