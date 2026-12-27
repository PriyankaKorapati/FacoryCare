import { useCallback, useEffect, useState } from 'react';
import { FiCheckSquare, FiEdit2, FiPlus, FiSearch, FiTrash2 } from 'react-icons/fi';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { breakdownService, machineService, taskService, technicianService } from '../services';
import StatusBadge from '../components/StatusBadge';
import Modal from '../components/Modal';
import ConfirmDialog from '../components/ConfirmDialog';
import Pagination from '../components/Pagination';
import { EmptyState, ErrorState, LoadingState } from '../components/States';
import { cleanParams, extractApiError, formatDate, formatEnumLabel } from '../utils/formatters';

const PRIORITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];
const STATUSES = ['PENDING', 'ASSIGNED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'];

const EMPTY_CREATE = {
  taskTitle: '',
  description: '',
  machineId: '',
  breakdownId: '',
  assignedTechnicianId: '',
  priority: 'MEDIUM',
  startDate: '',
  dueDate: '',
};

export default function MaintenanceTasksPage() {
  const { hasRole } = useAuth();
  const toast = useToast();
  const isManagerOrAdmin = hasRole('ADMIN', 'MANAGER');

  const [items, setItems] = useState([]);
  const [pageMeta, setPageMeta] = useState({ page: 0, size: 10, totalElements: 0, totalPages: 0 });
  const [filters, setFilters] = useState({ search: '', status: '', priority: '' });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [machines, setMachines] = useState([]);
  const [technicians, setTechnicians] = useState([]);
  const [breakdowns, setBreakdowns] = useState([]);

  // Create modal
  const [createOpen, setCreateOpen] = useState(false);
  const [createForm, setCreateForm] = useState(EMPTY_CREATE);
  const [createError, setCreateError] = useState('');
  const [creating, setCreating] = useState(false);

  // Update modal
  const [selected, setSelected] = useState(null);
  const [updateForm, setUpdateForm] = useState({});
  const [updateError, setUpdateError] = useState('');
  const [updating, setUpdating] = useState(false);

  // Delete confirm
  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleting, setDeleting] = useState(false);

  const loadLookups = useCallback(async () => {
    if (!isManagerOrAdmin) return;
    try {
      const [mRes, tRes, bRes] = await Promise.all([
        machineService.list({ page: 0, size: 100, sortBy: 'machineCode', sortDir: 'asc' }),
        technicianService.getActive(),
        breakdownService.list({ page: 0, size: 100 }),
      ]);
      setMachines(mRes.content || []);
      setTechnicians(tRes || []);
      setBreakdowns(bRes.content || []);
    } catch {
      // non-fatal
    }
  }, [isManagerOrAdmin]);

  const loadTasks = useCallback(async (pageIndex = 0) => {
    setLoading(true);
    setError('');
    try {
      const data = await taskService.list(cleanParams({ ...filters, page: pageIndex, size: 10 }));
      setItems(data.content || []);
      setPageMeta({
        page: data.page ?? pageIndex,
        size: data.size ?? 10,
        totalElements: data.totalElements ?? 0,
        totalPages: data.totalPages ?? 0,
      });
    } catch (err) {
      setError(extractApiError(err, 'Failed to load maintenance tasks.'));
    } finally {
      setLoading(false);
    }
  }, [filters]);

  useEffect(() => {
    loadLookups();
  }, [loadLookups]);

  useEffect(() => {
    const t = window.setTimeout(() => loadTasks(0), 200);
    return () => window.clearTimeout(t);
  }, [loadTasks]);

  const handleCreate = async (e) => {
    e.preventDefault();
    setCreateError('');
    if (!createForm.taskTitle.trim() || !createForm.machineId) {
      setCreateError('Task title and machine are required.');
      return;
    }
    setCreating(true);
    try {
      await taskService.create({
        taskTitle: createForm.taskTitle.trim(),
        description: createForm.description.trim() || null,
        machineId: Number(createForm.machineId),
        breakdownId: createForm.breakdownId ? Number(createForm.breakdownId) : null,
        assignedTechnicianId: createForm.assignedTechnicianId ? Number(createForm.assignedTechnicianId) : null,
        priority: createForm.priority,
        startDate: createForm.startDate || null,
        dueDate: createForm.dueDate || null,
      });
      toast.success('Maintenance task created successfully.');
      setCreateOpen(false);
      setCreateForm(EMPTY_CREATE);
      loadTasks(0);
    } catch (err) {
      setCreateError(extractApiError(err, 'Failed to create task.'));
    } finally {
      setCreating(false);
    }
  };

  const openEdit = (t) => {
    setSelected(t);
    setUpdateError('');
    setUpdateForm({
      taskTitle: t.taskTitle || '',
      description: t.description || '',
      assignedTechnicianId: t.assignedTechnicianId ? String(t.assignedTechnicianId) : '',
      priority: t.priority,
      status: t.status,
      maintenanceNotes: t.maintenanceNotes || '',
      dueDate: t.dueDate || '',
    });
  };

  const handleUpdate = async (e) => {
    e.preventDefault();
    if (!selected) return;
    setUpdateError('');
    setUpdating(true);
    try {
      const payload = isManagerOrAdmin
        ? {
            taskTitle: updateForm.taskTitle.trim(),
            description: updateForm.description,
            assignedTechnicianId: updateForm.assignedTechnicianId ? Number(updateForm.assignedTechnicianId) : null,
            priority: updateForm.priority,
            status: updateForm.status,
            maintenanceNotes: updateForm.maintenanceNotes,
            dueDate: updateForm.dueDate || null,
          }
        : {
            status: updateForm.status,
            maintenanceNotes: updateForm.maintenanceNotes,
          };
      await taskService.update(selected.id, payload);
      toast.success('Maintenance task updated.');
      setSelected(null);
      loadTasks(pageMeta.page);
    } catch (err) {
      setUpdateError(extractApiError(err, 'Failed to update task.'));
    } finally {
      setUpdating(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await taskService.remove(deleteTarget.id);
      toast.success('Task deleted.');
      setDeleteTarget(null);
      loadTasks(pageMeta.page);
    } catch (err) {
      toast.error(extractApiError(err, 'Unable to delete task.'));
    } finally {
      setDeleting(false);
    }
  };

  const matchingBreakdowns = createForm.machineId
    ? breakdowns.filter((b) => String(b.machineId) === String(createForm.machineId) && b.status !== 'CLOSED' && b.status !== 'RESOLVED')
    : [];

  return (
    <div>
      <div className="fc-page-header">
        <div>
          <h2 className="fc-page-title">Maintenance Tasks</h2>
          <p className="fc-page-desc">
            {isManagerOrAdmin
              ? 'Assign corrective work orders, set priorities, and monitor completion progress.'
              : 'View your assigned maintenance work orders and log repair progress.'}
          </p>
        </div>
        <div className="fc-page-actions">
          {isManagerOrAdmin && (
            <button type="button" className="fc-btn fc-btn-primary" onClick={() => { setCreateError(''); setCreateOpen(true); }}>
              <FiPlus size={15} /> Create Task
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
                placeholder="Search task title, machine..."
                aria-label="Search maintenance tasks"
                value={filters.search}
                onChange={(e) => setFilters((f) => ({ ...f, search: e.target.value }))}
              />
            </div>
            <select
              className="fc-select fc-filter-select"
              aria-label="Filter by status"
              value={filters.status}
              onChange={(e) => setFilters((f) => ({ ...f, status: e.target.value }))}
            >
              <option value="">All Statuses</option>
              {STATUSES.map((s) => <option key={s} value={s}>{formatEnumLabel(s)}</option>)}
            </select>
            <select
              className="fc-select fc-filter-select"
              aria-label="Filter by priority"
              value={filters.priority}
              onChange={(e) => setFilters((f) => ({ ...f, priority: e.target.value }))}
            >
              <option value="">All Priorities</option>
              {PRIORITIES.map((p) => <option key={p} value={p}>{formatEnumLabel(p)}</option>)}
            </select>
          </div>
        </search>

        {loading ? (
          <LoadingState message="Loading maintenance tasks..." />
        ) : error ? (
          <ErrorState message={error} onRetry={() => loadTasks(pageMeta.page)} />
        ) : items.length === 0 ? (
          <EmptyState icon={<FiCheckSquare />} title="No maintenance tasks found" description={isManagerOrAdmin ? 'Create a task to assign maintenance work.' : 'You currently have no assigned tasks.'} />
        ) : (
          <>
            <div className="fc-table-wrap">
              <table className="fc-table">
                <thead>
                  <tr>
                    <th>Task</th>
                    <th>Machine</th>
                    <th>Assigned Technician</th>
                    <th>Priority</th>
                    <th>Status</th>
                    <th>Due Date</th>
                    <th style={{ textAlign: 'right' }}>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {items.map((t) => (
                    <tr key={t.id}>
                      <td>
                        <div style={{ fontWeight: 600, color: '#172B4D' }}>{t.taskTitle}</div>
                        {t.breakdownTitle && <div style={{ fontSize: 11.5, color: '#718096' }}>Linked: {t.breakdownTitle}</div>}
                      </td>
                      <td>
                        <span className="fc-table-code">{t.machineCode}</span>
                        <div style={{ fontSize: 11.5, color: '#718096' }}>{t.machineName}</div>
                      </td>
                      <td>{t.assignedTechnicianName || <span style={{ color: '#D99A25', fontWeight: 500 }}>Unassigned</span>}</td>
                      <td><StatusBadge value={t.priority} /></td>
                      <td><StatusBadge value={t.status} /></td>
                      <td style={{ whiteSpace: 'nowrap' }}>{formatDate(t.dueDate)}</td>
                      <td>
                        <div className="fc-actions-cell" style={{ justifyContent: 'flex-end' }}>
                          <button type="button" className="fc-btn-icon" title="Update task" onClick={() => openEdit(t)}>
                            <FiEdit2 size={14} />
                          </button>
                          {isManagerOrAdmin && (
                            <button type="button" className="fc-btn-icon danger" title="Delete task" onClick={() => setDeleteTarget(t)}>
                              <FiTrash2 size={14} />
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <Pagination {...pageMeta} onPageChange={loadTasks} />
          </>
        )}
      </div>

      {/* Create Task Modal */}
      <Modal
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        title="Create Maintenance Task"
        size="lg"
        footer={
          <>
            <button type="button" className="fc-btn fc-btn-secondary" onClick={() => setCreateOpen(false)}>Cancel</button>
            <button type="submit" form="create-task-form" className="fc-btn fc-btn-primary" disabled={creating}>
              {creating ? 'Creating...' : 'Create Task'}
            </button>
          </>
        }
      >
        <form id="create-task-form" onSubmit={handleCreate} noValidate>
          {createError && <div className="fc-alert fc-alert-danger" style={{ marginBottom: 14 }}>{createError}</div>}
          <div className="row g-3">
            <div className="col-12">
              <div className="fc-field">
                <label htmlFor="tk-title" className="fc-label">Task Title <span className="fc-req">*</span></label>
                <input id="tk-title" className="fc-input" value={createForm.taskTitle} onChange={(e) => setCreateForm((p) => ({ ...p, taskTitle: e.target.value }))} required />
              </div>
            </div>
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="tk-machine" className="fc-label">Machine <span className="fc-req">*</span></label>
                <select id="tk-machine" className="fc-select" value={createForm.machineId} onChange={(e) => setCreateForm((p) => ({ ...p, machineId: e.target.value, breakdownId: '' }))} required>
                  <option value="">Select machine...</option>
                  {machines.map((m) => <option key={m.id} value={m.id}>{m.machineCode} – {m.machineName}</option>)}
                </select>
              </div>
            </div>
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="tk-bd" className="fc-label">Link Open Breakdown (optional)</label>
                <select id="tk-bd" className="fc-select" value={createForm.breakdownId} onChange={(e) => setCreateForm((p) => ({ ...p, breakdownId: e.target.value }))} disabled={!createForm.machineId}>
                  <option value="">None</option>
                  {matchingBreakdowns.map((b) => <option key={b.id} value={b.id}>{b.title} ({b.severity})</option>)}
                </select>
              </div>
            </div>
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="tk-tech" className="fc-label">Assign Technician</label>
                <select id="tk-tech" className="fc-select" value={createForm.assignedTechnicianId} onChange={(e) => setCreateForm((p) => ({ ...p, assignedTechnicianId: e.target.value }))}>
                  <option value="">Unassigned (Pending)</option>
                  {technicians.map((t) => <option key={t.id} value={t.id}>{t.name} ({formatEnumLabel(t.availability)})</option>)}
                </select>
              </div>
            </div>
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="tk-prio" className="fc-label">Priority <span className="fc-req">*</span></label>
                <select id="tk-prio" className="fc-select" value={createForm.priority} onChange={(e) => setCreateForm((p) => ({ ...p, priority: e.target.value }))}>
                  {PRIORITIES.map((p) => <option key={p} value={p}>{formatEnumLabel(p)}</option>)}
                </select>
              </div>
            </div>
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="tk-start" className="fc-label">Start Date</label>
                <input id="tk-start" type="date" className="fc-input" value={createForm.startDate} onChange={(e) => setCreateForm((p) => ({ ...p, startDate: e.target.value }))} />
              </div>
            </div>
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="tk-due" className="fc-label">Due Date</label>
                <input id="tk-due" type="date" className="fc-input" value={createForm.dueDate} onChange={(e) => setCreateForm((p) => ({ ...p, dueDate: e.target.value }))} />
              </div>
            </div>
            <div className="col-12">
              <div className="fc-field" style={{ marginBottom: 0 }}>
                <label htmlFor="tk-desc" className="fc-label">Description</label>
                <textarea id="tk-desc" className="fc-textarea" value={createForm.description} onChange={(e) => setCreateForm((p) => ({ ...p, description: e.target.value }))} />
              </div>
            </div>
          </div>
        </form>
      </Modal>

      {/* Update Task Modal */}
      <Modal
        open={Boolean(selected)}
        onClose={() => setSelected(null)}
        title={selected ? `Update Task – ${selected.machineCode}` : 'Update Task'}
        size="lg"
        footer={
          <>
            <button type="button" className="fc-btn fc-btn-secondary" onClick={() => setSelected(null)}>Cancel</button>
            <button type="submit" form="update-task-form" className="fc-btn fc-btn-primary" disabled={updating}>
              {updating ? 'Saving...' : 'Save Changes'}
            </button>
          </>
        }
      >
        {selected && (
          <form id="update-task-form" onSubmit={handleUpdate}>
            {updateError && <div className="fc-alert fc-alert-danger" style={{ marginBottom: 14 }}>{updateError}</div>}
            <div className="fc-detail-grid" style={{ marginBottom: 14 }}>
              <div><div className="fc-detail-label">Machine</div><div className="fc-detail-value">{selected.machineCode} – {selected.machineName}</div></div>
              <div><div className="fc-detail-label">Created By</div><div className="fc-detail-value">{selected.createdByName}</div></div>
              <div><div className="fc-detail-label">Linked Breakdown</div><div className="fc-detail-value">{selected.breakdownTitle || 'None'}</div></div>
            </div>
            <div className="row g-3">
              {isManagerOrAdmin && (
                <>
                  <div className="col-12">
                    <div className="fc-field">
                      <label htmlFor="ut-title" className="fc-label">Task Title</label>
                      <input id="ut-title" className="fc-input" value={updateForm.taskTitle} onChange={(e) => setUpdateForm((p) => ({ ...p, taskTitle: e.target.value }))} required />
                    </div>
                  </div>
                  <div className="col-md-4">
                    <div className="fc-field">
                      <label htmlFor="ut-tech" className="fc-label">Assigned Technician</label>
                      <select id="ut-tech" className="fc-select" value={updateForm.assignedTechnicianId} onChange={(e) => setUpdateForm((p) => ({ ...p, assignedTechnicianId: e.target.value }))}>
                        <option value="">Unassigned</option>
                        {technicians.map((t) => <option key={t.id} value={t.id}>{t.name}</option>)}
                      </select>
                    </div>
                  </div>
                  <div className="col-md-4">
                    <div className="fc-field">
                      <label htmlFor="ut-prio" className="fc-label">Priority</label>
                      <select id="ut-prio" className="fc-select" value={updateForm.priority} onChange={(e) => setUpdateForm((p) => ({ ...p, priority: e.target.value }))}>
                        {PRIORITIES.map((p) => <option key={p} value={p}>{formatEnumLabel(p)}</option>)}
                      </select>
                    </div>
                  </div>
                </>
              )}
              <div className={isManagerOrAdmin ? 'col-md-4' : 'col-12'}>
                <div className="fc-field">
                  <label htmlFor="ut-status" className="fc-label">Status</label>
                  <select id="ut-status" className="fc-select" value={updateForm.status} onChange={(e) => setUpdateForm((p) => ({ ...p, status: e.target.value }))}>
                    {(isManagerOrAdmin ? STATUSES : ['IN_PROGRESS', 'COMPLETED']).map((s) => (
                      <option key={s} value={s}>{formatEnumLabel(s)}</option>
                    ))}
                  </select>
                </div>
              </div>
              {isManagerOrAdmin && (
                <div className="col-md-6">
                  <div className="fc-field">
                    <label htmlFor="ut-due" className="fc-label">Due Date</label>
                    <input id="ut-due" type="date" className="fc-input" value={updateForm.dueDate} onChange={(e) => setUpdateForm((p) => ({ ...p, dueDate: e.target.value }))} />
                  </div>
                </div>
              )}
              <div className="col-12">
                <div className="fc-field" style={{ marginBottom: 0 }}>
                  <label htmlFor="ut-notes" className="fc-label">Maintenance Notes</label>
                  <textarea id="ut-notes" className="fc-textarea" placeholder="Add diagnostic findings, parts replaced, or test verification notes..." value={updateForm.maintenanceNotes} onChange={(e) => setUpdateForm((p) => ({ ...p, maintenanceNotes: e.target.value }))} />
                </div>
              </div>
            </div>
          </form>
        )}
      </Modal>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete Maintenance Task"
        message={`Delete task "${deleteTarget?.taskTitle}"?`}
        confirmLabel="Delete Task"
        loading={deleting}
        onConfirm={handleDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
}
