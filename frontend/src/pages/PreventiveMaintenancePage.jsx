import { useCallback, useEffect, useState } from 'react';
import { FiCalendar, FiCheckCircle, FiEdit2, FiPlus, FiSearch, FiTrash2 } from 'react-icons/fi';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { machineService, preventiveService, technicianService } from '../services';
import StatusBadge from '../components/StatusBadge';
import Modal from '../components/Modal';
import ConfirmDialog from '../components/ConfirmDialog';
import Pagination from '../components/Pagination';
import { EmptyState, ErrorState, LoadingState } from '../components/States';
import { cleanParams, extractApiError, formatDate, formatEnumLabel } from '../utils/formatters';

const FREQUENCIES = ['WEEKLY', 'MONTHLY', 'QUARTERLY', 'HALF_YEARLY', 'YEARLY'];

const EMPTY_FORM = {
  machineId: '',
  assignedTechnicianId: '',
  title: '',
  description: '',
  frequency: 'MONTHLY',
  nextMaintenanceDate: '',
};

export default function PreventiveMaintenancePage() {
  const { hasRole } = useAuth();
  const toast = useToast();
  const isManagerOrAdmin = hasRole('ADMIN', 'MANAGER');

  const [tab, setTab] = useState('all'); // all | upcoming | overdue
  const [items, setItems] = useState([]);
  const [pageMeta, setPageMeta] = useState({ page: 0, size: 10, totalElements: 0, totalPages: 0 });
  const [filters, setFilters] = useState({ search: '', frequency: '' });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [machines, setMachines] = useState([]);
  const [technicians, setTechnicians] = useState([]);

  // Create / Edit modal
  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [formError, setFormError] = useState('');
  const [saving, setSaving] = useState(false);

  // Record Completion modal
  const [completeTarget, setCompleteTarget] = useState(null);
  const [completeForm, setCompleteForm] = useState({ completedDate: new Date().toISOString().slice(0, 10), inspectionNotes: '' });
  const [completing, setCompleting] = useState(false);

  // Delete confirm
  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleting, setDeleting] = useState(false);

  const loadLookups = useCallback(async () => {
    if (!isManagerOrAdmin) return;
    try {
      const [mRes, tRes] = await Promise.all([
        machineService.list({ page: 0, size: 100, sortBy: 'machineCode', sortDir: 'asc' }),
        technicianService.getActive(),
      ]);
      setMachines(mRes.content || []);
      setTechnicians(tRes || []);
    } catch {
      // non-fatal
    }
  }, [isManagerOrAdmin]);

  const loadSchedules = useCallback(async (pageIndex = 0) => {
    setLoading(true);
    setError('');
    try {
      if (tab === 'upcoming') {
        const list = await preventiveService.getUpcoming();
        setItems(list || []);
        setPageMeta({ page: 0, size: 50, totalElements: (list || []).length, totalPages: 1 });
      } else if (tab === 'overdue') {
        const list = await preventiveService.getOverdue();
        setItems(list || []);
        setPageMeta({ page: 0, size: 50, totalElements: (list || []).length, totalPages: 1 });
      } else {
        const data = await preventiveService.list(cleanParams({ ...filters, page: pageIndex, size: 10 }));
        setItems(data.content || []);
        setPageMeta({
          page: data.page ?? pageIndex,
          size: data.size ?? 10,
          totalElements: data.totalElements ?? 0,
          totalPages: data.totalPages ?? 0,
        });
      }
    } catch (err) {
      setError(extractApiError(err, 'Failed to load preventive maintenance schedules.'));
    } finally {
      setLoading(false);
    }
  }, [tab, filters]);

  useEffect(() => {
    loadLookups();
  }, [loadLookups]);

  useEffect(() => {
    const t = window.setTimeout(() => loadSchedules(0), 180);
    return () => window.clearTimeout(t);
  }, [loadSchedules]);

  const openCreate = () => {
    setEditing(null);
    setForm(EMPTY_FORM);
    setFormError('');
    setFormOpen(true);
  };

  const openEdit = (pm) => {
    setEditing(pm);
    setForm({
      machineId: String(pm.machineId),
      assignedTechnicianId: pm.assignedTechnicianId ? String(pm.assignedTechnicianId) : '',
      title: pm.title || '',
      description: pm.description || '',
      frequency: pm.frequency || 'MONTHLY',
      nextMaintenanceDate: pm.nextMaintenanceDate || '',
    });
    setFormError('');
    setFormOpen(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setFormError('');
    if (!form.machineId || !form.title.trim() || !form.description.trim() || !form.nextMaintenanceDate) {
      setFormError('Machine, title, description, and next maintenance date are required.');
      return;
    }
    setSaving(true);
    try {
      const payload = {
        machineId: Number(form.machineId),
        assignedTechnicianId: form.assignedTechnicianId ? Number(form.assignedTechnicianId) : null,
        title: form.title.trim(),
        description: form.description.trim(),
        frequency: form.frequency,
        nextMaintenanceDate: form.nextMaintenanceDate,
      };
      if (editing) {
        await preventiveService.update(editing.id, payload);
        toast.success('Schedule updated.');
      } else {
        await preventiveService.create(payload);
        toast.success('Preventive maintenance scheduled.');
      }
      setFormOpen(false);
      loadSchedules(editing ? pageMeta.page : 0);
    } catch (err) {
      setFormError(extractApiError(err, 'Failed to save schedule.'));
    } finally {
      setSaving(false);
    }
  };

  const handleComplete = async (e) => {
    e.preventDefault();
    if (!completeTarget) return;
    setCompleting(true);
    try {
      await preventiveService.complete(completeTarget.id, {
        completedDate: completeForm.completedDate || null,
        inspectionNotes: completeForm.inspectionNotes.trim() || null,
      });
      toast.success('Inspection recorded and next due date scheduled.');
      setCompleteTarget(null);
      loadSchedules(pageMeta.page);
    } catch (err) {
      toast.error(extractApiError(err, 'Failed to record completion.'));
    } finally {
      setCompleting(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await preventiveService.remove(deleteTarget.id);
      toast.success('Schedule deleted.');
      setDeleteTarget(null);
      loadSchedules(pageMeta.page);
    } catch (err) {
      toast.error(extractApiError(err, 'Unable to delete schedule.'));
    } finally {
      setDeleting(false);
    }
  };

  return (
    <div>
      <div className="fc-page-header">
        <div>
          <h2 className="fc-page-title">Preventive Maintenance</h2>
          <p className="fc-page-desc">
            Schedule recurring equipment inspections, catch overdue tasks, and record completed checks.
          </p>
        </div>
        <div className="fc-page-actions">
          {isManagerOrAdmin && (
            <button type="button" className="fc-btn fc-btn-primary" onClick={openCreate}>
              <FiPlus size={15} /> Schedule Maintenance
            </button>
          )}
        </div>
      </div>

      <div className="fc-card">
        <div className="fc-tabs">
          <button type="button" className={`fc-tab ${tab === 'all' ? 'active' : ''}`} onClick={() => setTab('all')}>All Schedules</button>
          <button type="button" className={`fc-tab ${tab === 'upcoming' ? 'active' : ''}`} onClick={() => setTab('upcoming')}>Upcoming</button>
          <button type="button" className={`fc-tab ${tab === 'overdue' ? 'active' : ''}`} onClick={() => setTab('overdue')}>Overdue</button>
        </div>

        {tab === 'all' && (
          <search>
            <div className="fc-filter-bar">
              <div className="fc-search-input-wrap">
                <FiSearch className="fc-search-icon" size={14} aria-hidden="true" />
                <input
                  type="search"
                  className="fc-input"
                  placeholder="Search schedule title, machine..."
                  aria-label="Search schedules"
                  value={filters.search}
                  onChange={(e) => setFilters((f) => ({ ...f, search: e.target.value }))}
                />
              </div>
              <select
                className="fc-select fc-filter-select"
                aria-label="Filter by frequency"
                value={filters.frequency}
                onChange={(e) => setFilters((f) => ({ ...f, frequency: e.target.value }))}
              >
                <option value="">All Frequencies</option>
                {FREQUENCIES.map((freq) => <option key={freq} value={freq}>{formatEnumLabel(freq)}</option>)}
              </select>
            </div>
          </search>
        )}

        {loading ? (
          <LoadingState message="Loading schedules..." />
        ) : error ? (
          <ErrorState message={error} onRetry={() => loadSchedules(pageMeta.page)} />
        ) : items.length === 0 ? (
          <EmptyState
            icon={<FiCalendar />}
            title={tab === 'overdue' ? 'No overdue maintenance' : 'No schedules found'}
            description={tab === 'overdue' ? 'All preventive inspections are up to date.' : 'Schedule preventive maintenance to prevent unexpected breakdowns.'}
          />
        ) : (
          <>
            <div className="fc-table-wrap">
              <table className="fc-table">
                <thead>
                  <tr>
                    <th>Machine</th>
                    <th>Maintenance Task</th>
                    <th>Frequency</th>
                    <th>Technician</th>
                    <th>Next Due</th>
                    <th>Last Completed</th>
                    <th>Status</th>
                    <th style={{ textAlign: 'right' }}>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {items.map((pm) => (
                    <tr key={pm.id}>
                      <td>
                        <span className="fc-table-code">{pm.machineCode}</span>
                        <div style={{ fontSize: 11.5, color: '#718096' }}>{pm.machineName}</div>
                      </td>
                      <td>
                        <div style={{ fontWeight: 600, color: '#172B4D' }}>{pm.title}</div>
                        <div style={{ fontSize: 11.5, color: '#718096' }}>{pm.description}</div>
                      </td>
                      <td>{formatEnumLabel(pm.frequency)}</td>
                      <td>{pm.assignedTechnicianName || 'Unassigned'}</td>
                      <td style={{ whiteSpace: 'nowrap', fontWeight: pm.overdue ? 600 : 400, color: pm.overdue ? '#D94848' : undefined }}>
                        {formatDate(pm.nextMaintenanceDate)}
                      </td>
                      <td style={{ whiteSpace: 'nowrap' }}>{formatDate(pm.lastCompletedDate)}</td>
                      <td><StatusBadge value={pm.overdue ? 'OVERDUE' : pm.status} /></td>
                      <td>
                        <div className="fc-actions-cell" style={{ justifyContent: 'flex-end' }}>
                          <button
                            type="button"
                            className="fc-btn fc-btn-secondary fc-btn-sm"
                            title="Record completed inspection"
                            onClick={() => {
                              setCompleteTarget(pm);
                              setCompleteForm({ completedDate: new Date().toISOString().slice(0, 10), inspectionNotes: '' });
                            }}
                          >
                            <FiCheckCircle size={13} color="#23865B" /> Complete
                          </button>
                          {isManagerOrAdmin && (
                            <>
                              <button type="button" className="fc-btn-icon" title="Edit schedule" onClick={() => openEdit(pm)}>
                                <FiEdit2 size={14} />
                              </button>
                              <button type="button" className="fc-btn-icon danger" title="Delete schedule" onClick={() => setDeleteTarget(pm)}>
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
            {tab === 'all' && <Pagination {...pageMeta} onPageChange={loadSchedules} />}
          </>
        )}
      </div>

      {/* Create / Edit Modal */}
      <Modal
        open={formOpen}
        onClose={() => setFormOpen(false)}
        title={editing ? 'Edit Preventive Schedule' : 'Schedule Preventive Maintenance'}
        footer={
          <>
            <button type="button" className="fc-btn fc-btn-secondary" onClick={() => setFormOpen(false)}>Cancel</button>
            <button type="submit" form="pm-form" className="fc-btn fc-btn-primary" disabled={saving}>
              {saving ? 'Saving...' : editing ? 'Save Changes' : 'Create Schedule'}
            </button>
          </>
        }
      >
        <form id="pm-form" onSubmit={handleSave} noValidate>
          {formError && <div className="fc-alert fc-alert-danger" style={{ marginBottom: 14 }}>{formError}</div>}
          <div className="fc-field">
            <label htmlFor="pm-machine" className="fc-label">Machine <span className="fc-req">*</span></label>
            <select id="pm-machine" className="fc-select" value={form.machineId} onChange={(e) => setForm((p) => ({ ...p, machineId: e.target.value }))} required>
              <option value="">Select machine...</option>
              {machines.map((m) => <option key={m.id} value={m.id}>{m.machineCode} – {m.machineName}</option>)}
            </select>
          </div>
          <div className="fc-field">
            <label htmlFor="pm-title" className="fc-label">Maintenance Title <span className="fc-req">*</span></label>
            <input id="pm-title" className="fc-input" placeholder="e.g. Bearing lubrication & alignment" value={form.title} onChange={(e) => setForm((p) => ({ ...p, title: e.target.value }))} required />
          </div>
          <div className="row g-3">
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="pm-freq" className="fc-label">Frequency <span className="fc-req">*</span></label>
                <select id="pm-freq" className="fc-select" value={form.frequency} onChange={(e) => setForm((p) => ({ ...p, frequency: e.target.value }))}>
                  {FREQUENCIES.map((freq) => <option key={freq} value={freq}>{formatEnumLabel(freq)}</option>)}
                </select>
              </div>
            </div>
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="pm-date" className="fc-label">Next Maintenance Date <span className="fc-req">*</span></label>
                <input id="pm-date" type="date" className="fc-input" value={form.nextMaintenanceDate} onChange={(e) => setForm((p) => ({ ...p, nextMaintenanceDate: e.target.value }))} required />
              </div>
            </div>
          </div>
          <div className="fc-field">
            <label htmlFor="pm-tech" className="fc-label">Responsible Technician</label>
            <select id="pm-tech" className="fc-select" value={form.assignedTechnicianId} onChange={(e) => setForm((p) => ({ ...p, assignedTechnicianId: e.target.value }))}>
              <option value="">Unassigned</option>
              {technicians.map((t) => <option key={t.id} value={t.id}>{t.name}</option>)}
            </select>
          </div>
          <div className="fc-field" style={{ marginBottom: 0 }}>
            <label htmlFor="pm-desc" className="fc-label">Inspection Checklist / Description <span className="fc-req">*</span></label>
            <textarea id="pm-desc" className="fc-textarea" value={form.description} onChange={(e) => setForm((p) => ({ ...p, description: e.target.value }))} required />
          </div>
        </form>
      </Modal>

      {/* Record Completion Modal */}
      <Modal
        open={Boolean(completeTarget)}
        onClose={() => setCompleteTarget(null)}
        title="Record Completed Inspection"
        size="sm"
        footer={
          <>
            <button type="button" className="fc-btn fc-btn-secondary" onClick={() => setCompleteTarget(null)}>Cancel</button>
            <button type="submit" form="pm-complete-form" className="fc-btn fc-btn-primary" disabled={completing}>
              {completing ? 'Recording...' : 'Confirm Completion'}
            </button>
          </>
        }
      >
        {completeTarget && (
          <form id="pm-complete-form" onSubmit={handleComplete}>
            <p style={{ fontSize: 13, color: '#253247', marginTop: 0 }}>
              Recording completion for <strong>{completeTarget.title}</strong> ({completeTarget.machineCode}) will automatically compute the next <strong>{formatEnumLabel(completeTarget.frequency)}</strong> due date and log history.
            </p>
            <div className="fc-field">
              <label htmlFor="pmc-date" className="fc-label">Completion Date</label>
              <input id="pmc-date" type="date" className="fc-input" value={completeForm.completedDate} onChange={(e) => setCompleteForm((p) => ({ ...p, completedDate: e.target.value }))} />
            </div>
            <div className="fc-field" style={{ marginBottom: 0 }}>
              <label htmlFor="pmc-notes" className="fc-label">Inspection Notes</label>
              <textarea id="pmc-notes" className="fc-textarea" placeholder="Summarize findings, readings, or consumables replaced..." value={completeForm.inspectionNotes} onChange={(e) => setCompleteForm((p) => ({ ...p, inspectionNotes: e.target.value }))} />
            </div>
          </form>
        )}
      </Modal>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete Preventive Schedule"
        message={`Delete schedule "${deleteTarget?.title}" for ${deleteTarget?.machineCode}?`}
        confirmLabel="Delete"
        loading={deleting}
        onConfirm={handleDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
}
