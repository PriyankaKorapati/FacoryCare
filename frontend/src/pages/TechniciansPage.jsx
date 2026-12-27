import { useCallback, useEffect, useState } from 'react';
import { FiEdit2, FiEye, FiPlus, FiSearch, FiTrash2, FiUsers } from 'react-icons/fi';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { technicianService } from '../services';
import StatusBadge from '../components/StatusBadge';
import Modal from '../components/Modal';
import ConfirmDialog from '../components/ConfirmDialog';
import Pagination from '../components/Pagination';
import { EmptyState, ErrorState, LoadingState } from '../components/States';
import { cleanParams, extractApiError, formatDate, formatDateTime, formatEnumLabel } from '../utils/formatters';

const AVAILABILITIES = ['AVAILABLE', 'BUSY', 'UNAVAILABLE'];
const EMP_STATUSES = ['ACTIVE', 'INACTIVE'];

const EMPTY_FORM = {
  name: '',
  email: '',
  phone: '',
  specialization: '',
  experienceYears: 0,
  availability: 'AVAILABLE',
  employmentStatus: 'ACTIVE',
};

export default function TechniciansPage() {
  const { hasRole } = useAuth();
  const toast = useToast();
  const isAdmin = hasRole('ADMIN');

  const [items, setItems] = useState([]);
  const [pageMeta, setPageMeta] = useState({ page: 0, size: 10, totalElements: 0, totalPages: 0 });
  const [filters, setFilters] = useState({ search: '', availability: '', employmentStatus: '', specialization: '' });
  const [specializations, setSpecializations] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Form modal
  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [formError, setFormError] = useState('');
  const [saving, setSaving] = useState(false);

  // Profile modal
  const [profile, setProfile] = useState(null);
  const [profileTab, setProfileTab] = useState('tasks');
  const [tasks, setTasks] = useState([]);
  const [history, setHistory] = useState([]);
  const [profileLoading, setProfileLoading] = useState(false);

  // Delete confirm
  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleting, setDeleting] = useState(false);

  const loadSpecializations = useCallback(async () => {
    try {
      const list = await technicianService.getSpecializations();
      setSpecializations(list || []);
    } catch {
      // non-fatal
    }
  }, []);

  const loadTechnicians = useCallback(async (pageIndex = 0) => {
    setLoading(true);
    setError('');
    try {
      const data = await technicianService.list(cleanParams({ ...filters, page: pageIndex, size: 10 }));
      setItems(data.content || []);
      setPageMeta({
        page: data.page ?? pageIndex,
        size: data.size ?? 10,
        totalElements: data.totalElements ?? 0,
        totalPages: data.totalPages ?? 0,
      });
    } catch (err) {
      setError(extractApiError(err, 'Failed to load technicians.'));
    } finally {
      setLoading(false);
    }
  }, [filters]);

  useEffect(() => {
    loadSpecializations();
  }, [loadSpecializations]);

  useEffect(() => {
    const t = window.setTimeout(() => loadTechnicians(0), 200);
    return () => window.clearTimeout(t);
  }, [loadTechnicians]);

  const openCreate = () => {
    setEditing(null);
    setForm(EMPTY_FORM);
    setFormError('');
    setFormOpen(true);
  };

  const openEdit = (tech) => {
    setEditing(tech);
    setForm({
      name: tech.name || '',
      email: tech.email || '',
      phone: tech.phone || '',
      specialization: tech.specialization || '',
      experienceYears: tech.experienceYears ?? 0,
      availability: tech.availability || 'AVAILABLE',
      employmentStatus: tech.employmentStatus || 'ACTIVE',
    });
    setFormError('');
    setFormOpen(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setFormError('');
    if (!form.name.trim() || !form.email.trim() || !form.specialization.trim()) {
      setFormError('Name, email, and specialization are required.');
      return;
    }
    setSaving(true);
    try {
      const payload = {
        ...form,
        name: form.name.trim(),
        email: form.email.trim().toLowerCase(),
        specialization: form.specialization.trim(),
        experienceYears: Number(form.experienceYears) || 0,
      };
      if (editing) {
        await technicianService.update(editing.id, payload);
        toast.success('Technician updated successfully.');
      } else {
        await technicianService.create(payload);
        toast.success('Technician added successfully.');
      }
      setFormOpen(false);
      loadTechnicians(editing ? pageMeta.page : 0);
      loadSpecializations();
    } catch (err) {
      setFormError(extractApiError(err, 'Failed to save technician.'));
    } finally {
      setSaving(false);
    }
  };

  const openProfile = async (tech) => {
    setProfile(tech);
    setProfileTab('tasks');
    setProfileLoading(true);
    try {
      const [tList, hList] = await Promise.all([
        technicianService.getTasks(tech.id),
        technicianService.getHistory(tech.id),
      ]);
      setTasks(tList || []);
      setHistory(hList || []);
    } catch {
      setTasks([]);
      setHistory([]);
    } finally {
      setProfileLoading(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await technicianService.remove(deleteTarget.id);
      toast.success(`Technician ${deleteTarget.name} deleted.`);
      setDeleteTarget(null);
      loadTechnicians(pageMeta.page);
    } catch (err) {
      toast.error(extractApiError(err, 'Unable to delete technician.'));
    } finally {
      setDeleting(false);
    }
  };

  return (
    <div>
      <div className="fc-page-header">
        <div>
          <h2 className="fc-page-title">Technician Management</h2>
          <p className="fc-page-desc">
            Monitor maintenance technicians, specializations, availability, and task workload.
          </p>
        </div>
        <div className="fc-page-actions">
          {isAdmin && (
            <button type="button" className="fc-btn fc-btn-primary" onClick={openCreate}>
              <FiPlus size={15} /> Add Technician
            </button>
          )}
        </div>
      </div>

      <div className="fc-card">
        <search>
          <div className="fc-filter-bar">
            <div className="fc-search-input-wrap">
              <FiSearch className="fc-search-icon" size={14} aria-hidden="true" />
              <input
                type="search"
                className="fc-input"
                placeholder="Search name, email, specialization..."
                aria-label="Search technicians"
                value={filters.search}
                onChange={(e) => setFilters((f) => ({ ...f, search: e.target.value }))}
              />
            </div>
            <select
              className="fc-select fc-filter-select"
              aria-label="Filter by availability"
              value={filters.availability}
              onChange={(e) => setFilters((f) => ({ ...f, availability: e.target.value }))}
            >
              <option value="">All Availability</option>
              {AVAILABILITIES.map((a) => <option key={a} value={a}>{formatEnumLabel(a)}</option>)}
            </select>
            <select
              className="fc-select fc-filter-select"
              aria-label="Filter by employment status"
              value={filters.employmentStatus}
              onChange={(e) => setFilters((f) => ({ ...f, employmentStatus: e.target.value }))}
            >
              <option value="">All Employment</option>
              {EMP_STATUSES.map((s) => <option key={s} value={s}>{formatEnumLabel(s)}</option>)}
            </select>
            <select
              className="fc-select fc-filter-select"
              aria-label="Filter by specialization"
              value={filters.specialization}
              onChange={(e) => setFilters((f) => ({ ...f, specialization: e.target.value }))}
            >
              <option value="">All Specializations</option>
              {specializations.map((sp) => <option key={sp} value={sp}>{sp}</option>)}
            </select>
          </div>
        </search>

        {loading ? (
          <LoadingState message="Loading technicians..." />
        ) : error ? (
          <ErrorState message={error} onRetry={() => loadTechnicians(pageMeta.page)} />
        ) : items.length === 0 ? (
          <EmptyState icon={<FiUsers />} title="No technicians found" description="Try clearing filters or adding a new technician profile." />
        ) : (
          <>
            <div className="fc-table-wrap">
              <table className="fc-table">
                <thead>
                  <tr>
                    <th>Technician</th>
                    <th>Specialization</th>
                    <th>Experience</th>
                    <th>Availability</th>
                    <th>Active / Done</th>
                    <th>Status</th>
                    <th style={{ textAlign: 'right' }}>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {items.map((t) => (
                    <tr key={t.id}>
                      <td>
                        <div style={{ fontWeight: 600, color: '#172B4D' }}>{t.name}</div>
                        <div style={{ fontSize: 11.5, color: '#718096' }}>{t.email}</div>
                      </td>
                      <td>{t.specialization}</td>
                      <td>{t.experienceYears ?? 0} yrs</td>
                      <td><StatusBadge value={t.availability} /></td>
                      <td>
                        <span style={{ fontWeight: 600, color: '#E58A27' }}>{t.activeTaskCount}</span>
                        {' / '}
                        <span style={{ fontWeight: 600, color: '#23865B' }}>{t.completedTaskCount}</span>
                      </td>
                      <td><StatusBadge value={t.employmentStatus} /></td>
                      <td>
                        <div className="fc-actions-cell" style={{ justifyContent: 'flex-end' }}>
                          <button type="button" className="fc-btn-icon" title="View profile" onClick={() => openProfile(t)}>
                            <FiEye size={14} />
                          </button>
                          {isAdmin && (
                            <>
                              <button type="button" className="fc-btn-icon" title="Edit technician" onClick={() => openEdit(t)}>
                                <FiEdit2 size={14} />
                              </button>
                              <button type="button" className="fc-btn-icon danger" title="Delete technician" onClick={() => setDeleteTarget(t)}>
                                <FiTrash2 size={14} />
                              </button>
                            </>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <Pagination {...pageMeta} onPageChange={loadTechnicians} />
          </>
        )}
      </div>

      {/* Add / Edit Technician Modal */}
      <Modal
        open={formOpen}
        onClose={() => setFormOpen(false)}
        title={editing ? `Edit Technician – ${editing.name}` : 'Add Technician'}
        footer={
          <>
            <button type="button" className="fc-btn fc-btn-secondary" onClick={() => setFormOpen(false)}>Cancel</button>
            <button type="submit" form="tech-form" className="fc-btn fc-btn-primary" disabled={saving}>
              {saving ? 'Saving...' : editing ? 'Save Changes' : 'Add Technician'}
            </button>
          </>
        }
      >
        <form id="tech-form" onSubmit={handleSave} noValidate>
          {formError && <div className="fc-alert fc-alert-danger" style={{ marginBottom: 14 }}>{formError}</div>}
          <div className="row g-3">
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="t-name" className="fc-label">Full Name <span className="fc-req">*</span></label>
                <input id="t-name" className="fc-input" value={form.name} onChange={(e) => setForm((p) => ({ ...p, name: e.target.value }))} required />
              </div>
            </div>
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="t-email" className="fc-label">Email <span className="fc-req">*</span></label>
                <input id="t-email" type="email" className="fc-input" value={form.email} onChange={(e) => setForm((p) => ({ ...p, email: e.target.value }))} required />
              </div>
            </div>
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="t-phone" className="fc-label">Phone</label>
                <input id="t-phone" type="tel" className="fc-input" value={form.phone} onChange={(e) => setForm((p) => ({ ...p, phone: e.target.value }))} />
              </div>
            </div>
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="t-exp" className="fc-label">Experience (years)</label>
                <input id="t-exp" type="number" min="0" className="fc-input" value={form.experienceYears} onChange={(e) => setForm((p) => ({ ...p, experienceYears: e.target.value }))} />
              </div>
            </div>
            <div className="col-12">
              <div className="fc-field">
                <label htmlFor="t-spec" className="fc-label">Specialization <span className="fc-req">*</span></label>
                <input id="t-spec" className="fc-input" placeholder="e.g. Hydraulics & CNC Systems" value={form.specialization} onChange={(e) => setForm((p) => ({ ...p, specialization: e.target.value }))} required />
              </div>
            </div>
            <div className="col-md-6">
              <div className="fc-field" style={{ marginBottom: 0 }}>
                <label htmlFor="t-avail" className="fc-label">Availability</label>
                <select id="t-avail" className="fc-select" value={form.availability} onChange={(e) => setForm((p) => ({ ...p, availability: e.target.value }))}>
                  {AVAILABILITIES.map((a) => <option key={a} value={a}>{formatEnumLabel(a)}</option>)}
                </select>
              </div>
            </div>
            <div className="col-md-6">
              <div className="fc-field" style={{ marginBottom: 0 }}>
                <label htmlFor="t-emp" className="fc-label">Employment Status</label>
                <select id="t-emp" className="fc-select" value={form.employmentStatus} onChange={(e) => setForm((p) => ({ ...p, employmentStatus: e.target.value }))}>
                  {EMP_STATUSES.map((s) => <option key={s} value={s}>{formatEnumLabel(s)}</option>)}
                </select>
              </div>
            </div>
          </div>
        </form>
      </Modal>

      {/* Technician Profile Modal */}
      <Modal
        open={Boolean(profile)}
        onClose={() => setProfile(null)}
        title={profile ? `${profile.name} – Technician Profile` : 'Technician Profile'}
        size="lg"
        footer={<button type="button" className="fc-btn fc-btn-secondary" onClick={() => setProfile(null)}>Close</button>}
      >
        {profile && (
          <div>
            <div className="fc-detail-grid" style={{ marginBottom: 16 }}>
              <div><div className="fc-detail-label">Specialization</div><div className="fc-detail-value">{profile.specialization}</div></div>
              <div><div className="fc-detail-label">Availability</div><StatusBadge value={profile.availability} /></div>
              <div><div className="fc-detail-label">Experience</div><div className="fc-detail-value">{profile.experienceYears ?? 0} years</div></div>
              <div><div className="fc-detail-label">Phone</div><div className="fc-detail-value">{profile.phone || '—'}</div></div>
            </div>
            <div className="fc-tabs" style={{ padding: 0, marginBottom: 14 }}>
              <button type="button" className={`fc-tab ${profileTab === 'tasks' ? 'active' : ''}`} onClick={() => setProfileTab('tasks')}>Assigned Tasks ({tasks.length})</button>
              <button type="button" className={`fc-tab ${profileTab === 'history' ? 'active' : ''}`} onClick={() => setProfileTab('history')}>Work History ({history.length})</button>
            </div>
            {profileLoading ? <LoadingState /> : profileTab === 'tasks' ? (
              tasks.length === 0 ? <EmptyState title="No assigned tasks" /> : (
                <div className="fc-table-wrap">
                  <table className="fc-table">
                    <thead><tr><th>Task</th><th>Machine</th><th>Priority</th><th>Status</th><th>Due</th></tr></thead>
                    <tbody>
                      {tasks.map((t) => (
                        <tr key={t.id}>
                          <td style={{ fontWeight: 500 }}>{t.taskTitle}</td>
                          <td><span className="fc-table-code">{t.machineCode}</span></td>
                          <td><StatusBadge value={t.priority} /></td>
                          <td><StatusBadge value={t.status} /></td>
                          <td>{formatDate(t.dueDate)}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )
            ) : history.length === 0 ? <EmptyState title="No history recorded" /> : (
              <div className="fc-table-wrap">
                <table className="fc-table">
                  <thead><tr><th>Machine</th><th>Event</th><th>Summary</th><th>Date</th></tr></thead>
                  <tbody>
                    {history.map((h) => (
                      <tr key={h.id}>
                        <td><span className="fc-table-code">{h.machineCode}</span></td>
                        <td><StatusBadge value="COMPLETED" label={formatEnumLabel(h.eventType)} dot={false} /></td>
                        <td>{h.summary}</td>
                        <td style={{ whiteSpace: 'nowrap' }}>{formatDateTime(h.performedAt)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        )}
      </Modal>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete Technician"
        message={`Delete technician "${deleteTarget?.name}"? Technicians with assigned tasks cannot be deleted; mark them Inactive instead.`}
        confirmLabel="Delete"
        loading={deleting}
        onConfirm={handleDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
}
