import { useCallback, useEffect, useState } from 'react';
import {
  FiCpu,
  FiEdit2,
  FiEye,
  FiPlus,
  FiSearch,
  FiTrash2,
} from 'react-icons/fi';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { breakdownService, historyService, machineService } from '../services';
import StatusBadge from '../components/StatusBadge';
import Modal from '../components/Modal';
import ConfirmDialog from '../components/ConfirmDialog';
import Pagination from '../components/Pagination';
import { EmptyState, ErrorState, LoadingState } from '../components/States';
import { cleanParams, extractApiError, formatDate, formatDateTime, formatEnumLabel } from '../utils/formatters';

const MACHINE_STATUSES = ['WORKING', 'BREAKDOWN', 'UNDER_MAINTENANCE', 'INACTIVE'];

const EMPTY_FORM = {
  machineCode: '',
  machineName: '',
  category: '',
  manufacturer: '',
  modelNumber: '',
  location: '',
  installationDate: '',
  status: 'WORKING',
  description: '',
};

export default function MachinesPage() {
  const { hasRole } = useAuth();
  const toast = useToast();
  const canManage = hasRole('ADMIN', 'MANAGER');
  const canDelete = hasRole('ADMIN');

  const [machines, setMachines] = useState([]);
  const [pageMeta, setPageMeta] = useState({ page: 0, size: 10, totalElements: 0, totalPages: 0 });
  const [filters, setFilters] = useState({ search: '', status: '', category: '', location: '' });
  const [filterOptions, setFilterOptions] = useState({ categories: [], locations: [] });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Form modal
  const [formOpen, setFormOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState('');

  // Detail modal
  const [detailMachine, setDetailMachine] = useState(null);
  const [detailTab, setDetailTab] = useState('info');
  const [detailHistory, setDetailHistory] = useState([]);
  const [detailBreakdowns, setDetailBreakdowns] = useState([]);
  const [detailLoading, setDetailLoading] = useState(false);

  // Delete confirm
  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleting, setDeleting] = useState(false);

  const loadFilters = useCallback(async () => {
    try {
      const opts = await machineService.getFilters();
      setFilterOptions({ categories: opts.categories || [], locations: opts.locations || [] });
    } catch {
      // non-fatal
    }
  }, []);

  const loadMachines = useCallback(async (pageIndex = 0) => {
    setLoading(true);
    setError('');
    try {
      const data = await machineService.list(
        cleanParams({
          ...filters,
          page: pageIndex,
          size: 10,
          sortBy: 'createdAt',
          sortDir: 'desc',
        })
      );
      setMachines(data.content || []);
      setPageMeta({
        page: data.page ?? pageIndex,
        size: data.size ?? 10,
        totalElements: data.totalElements ?? 0,
        totalPages: data.totalPages ?? 0,
      });
    } catch (err) {
      setError(extractApiError(err, 'Failed to load machines.'));
    } finally {
      setLoading(false);
    }
  }, [filters]);

  useEffect(() => {
    loadFilters();
  }, [loadFilters]);

  useEffect(() => {
    const t = window.setTimeout(() => loadMachines(0), 200);
    return () => window.clearTimeout(t);
  }, [loadMachines]);

  const openCreate = () => {
    setEditing(null);
    setForm(EMPTY_FORM);
    setFormError('');
    setFormOpen(true);
  };

  const openEdit = (m) => {
    setEditing(m);
    setForm({
      machineCode: m.machineCode || '',
      machineName: m.machineName || '',
      category: m.category || '',
      manufacturer: m.manufacturer || '',
      modelNumber: m.modelNumber || '',
      location: m.location || '',
      installationDate: m.installationDate || '',
      status: m.status || 'WORKING',
      description: m.description || '',
    });
    setFormError('');
    setFormOpen(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setFormError('');
    if (!form.machineCode.trim() || !form.machineName.trim() || !form.category.trim() || !form.location.trim()) {
      setFormError('Machine code, name, category, and location are required.');
      return;
    }
    setSaving(true);
    try {
      const payload = {
        ...form,
        machineCode: form.machineCode.trim().toUpperCase(),
        machineName: form.machineName.trim(),
        category: form.category.trim(),
        location: form.location.trim(),
        installationDate: form.installationDate || null,
      };
      if (editing) {
        await machineService.update(editing.id, payload);
        toast.success('Machine updated successfully.');
      } else {
        await machineService.create(payload);
        toast.success('Machine added successfully.');
      }
      setFormOpen(false);
      loadMachines(editing ? pageMeta.page : 0);
      loadFilters();
    } catch (err) {
      setFormError(extractApiError(err, 'Failed to save machine.'));
    } finally {
      setSaving(false);
    }
  };

  const openDetails = async (m) => {
    setDetailMachine(m);
    setDetailTab('info');
    setDetailLoading(true);
    try {
      const [hist, bds] = await Promise.all([
        historyService.getByMachine(m.id),
        breakdownService.getByMachine(m.id),
      ]);
      setDetailHistory(hist || []);
      setDetailBreakdowns(bds || []);
    } catch {
      setDetailHistory([]);
      setDetailBreakdowns([]);
    } finally {
      setDetailLoading(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await machineService.remove(deleteTarget.id);
      toast.success(`Machine ${deleteTarget.machineCode} deleted.`);
      setDeleteTarget(null);
      loadMachines(pageMeta.page);
      loadFilters();
    } catch (err) {
      toast.error(extractApiError(err, 'Unable to delete machine.'));
    } finally {
      setDeleting(false);
    }
  };

  return (
    <div>
      <div className="fc-page-header">
        <div>
          <h2 className="fc-page-title">Machine Management</h2>
          <p className="fc-page-desc">
            Centralized industrial equipment registry with operational status and maintenance history.
          </p>
        </div>
        <div className="fc-page-actions">
          {canManage && (
            <button type="button" className="fc-btn fc-btn-primary" onClick={openCreate}>
              <FiPlus size={15} /> Add Machine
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
                placeholder="Search code, name, manufacturer..."
                aria-label="Search machines"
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
              {MACHINE_STATUSES.map((s) => (
                <option key={s} value={s}>{formatEnumLabel(s)}</option>
              ))}
            </select>
            <select
              className="fc-select fc-filter-select"
              aria-label="Filter by category"
              value={filters.category}
              onChange={(e) => setFilters((f) => ({ ...f, category: e.target.value }))}
            >
              <option value="">All Categories</option>
              {filterOptions.categories.map((c) => (
                <option key={c} value={c}>{c}</option>
              ))}
            </select>
            <select
              className="fc-select fc-filter-select"
              aria-label="Filter by location"
              value={filters.location}
              onChange={(e) => setFilters((f) => ({ ...f, location: e.target.value }))}
            >
              <option value="">All Locations</option>
              {filterOptions.locations.map((l) => (
                <option key={l} value={l}>{l}</option>
              ))}
            </select>
            {(filters.search || filters.status || filters.category || filters.location) && (
              <button
                type="button"
                className="fc-btn fc-btn-ghost fc-btn-sm"
                onClick={() => setFilters({ search: '', status: '', category: '', location: '' })}
              >
                Clear
              </button>
            )}
          </div>
        </search>

        {loading ? (
          <LoadingState message="Loading machines..." />
        ) : error ? (
          <ErrorState message={error} onRetry={() => loadMachines(pageMeta.page)} />
        ) : machines.length === 0 ? (
          <EmptyState
            icon={<FiCpu />}
            title="No machines found"
            description="Adjust your filters or add a new industrial machine to get started."
            action={
              canManage && (
                <button type="button" className="fc-btn fc-btn-primary fc-btn-sm" onClick={openCreate}>
                  <FiPlus size={14} /> Add Machine
                </button>
              )
            }
          />
        ) : (
          <>
            <div className="fc-table-wrap">
              <table className="fc-table">
                <thead>
                  <tr>
                    <th>Code</th>
                    <th>Machine Name</th>
                    <th>Category</th>
                    <th>Location</th>
                    <th>Manufacturer / Model</th>
                    <th>Status</th>
                    <th>Installed</th>
                    <th style={{ textAlign: 'right' }}>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {machines.map((m) => (
                    <tr key={m.id}>
                      <td><span className="fc-table-code">{m.machineCode}</span></td>
                      <td style={{ fontWeight: 600, color: '#172B4D' }}>{m.machineName}</td>
                      <td>{m.category}</td>
                      <td>{m.location}</td>
                      <td>
                        <div>{m.manufacturer || '—'}</div>
                        {m.modelNumber && <div style={{ fontSize: 11.5, color: '#718096' }}>{m.modelNumber}</div>}
                      </td>
                      <td><StatusBadge value={m.status} /></td>
                      <td style={{ whiteSpace: 'nowrap' }}>{formatDate(m.installationDate)}</td>
                      <td>
                        <div className="fc-actions-cell" style={{ justifyContent: 'flex-end' }}>
                          <button type="button" className="fc-btn-icon" title="View details" aria-label={`View ${m.machineName}`} onClick={() => openDetails(m)}>
                            <FiEye size={14} />
                          </button>
                          {canManage && (
                            <button type="button" className="fc-btn-icon" title="Edit machine" aria-label={`Edit ${m.machineName}`} onClick={() => openEdit(m)}>
                              <FiEdit2 size={14} />
                            </button>
                          )}
                          {canDelete && (
                            <button type="button" className="fc-btn-icon danger" title="Delete machine" aria-label={`Delete ${m.machineName}`} onClick={() => setDeleteTarget(m)}>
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
            <Pagination {...pageMeta} onPageChange={loadMachines} />
          </>
        )}
      </div>

      {/* Add / Edit Machine Modal */}
      <Modal
        open={formOpen}
        onClose={() => setFormOpen(false)}
        title={editing ? `Edit Machine (${editing.machineCode})` : 'Add New Machine'}
        size="lg"
        footer={
          <>
            <button type="button" className="fc-btn fc-btn-secondary" onClick={() => setFormOpen(false)}>
              Cancel
            </button>
            <button type="submit" form="machine-form" className="fc-btn fc-btn-primary" disabled={saving}>
              {saving ? 'Saving...' : editing ? 'Save Changes' : 'Add Machine'}
            </button>
          </>
        }
      >
        <form id="machine-form" onSubmit={handleSave} noValidate>
          {formError && <div className="fc-alert fc-alert-danger" style={{ marginBottom: 14 }}>{formError}</div>}
          <div className="row g-3">
            <div className="col-md-4">
              <div className="fc-field">
                <label htmlFor="m-code" className="fc-label">Machine Code <span className="fc-req">*</span></label>
                <input id="m-code" name="machineCode" className="fc-input" placeholder="MC-109" value={form.machineCode} onChange={(e) => setForm((p) => ({ ...p, machineCode: e.target.value }))} required />
              </div>
            </div>
            <div className="col-md-8">
              <div className="fc-field">
                <label htmlFor="m-name" className="fc-label">Machine Name <span className="fc-req">*</span></label>
                <input id="m-name" name="machineName" className="fc-input" placeholder="CNC Turning Center" value={form.machineName} onChange={(e) => setForm((p) => ({ ...p, machineName: e.target.value }))} required />
              </div>
            </div>
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="m-cat" className="fc-label">Category <span className="fc-req">*</span></label>
                <input id="m-cat" name="category" className="fc-input" placeholder="e.g. Machining, Forming, Utilities" value={form.category} onChange={(e) => setForm((p) => ({ ...p, category: e.target.value }))} required />
              </div>
            </div>
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="m-loc" className="fc-label">Location <span className="fc-req">*</span></label>
                <input id="m-loc" name="location" className="fc-input" placeholder="Bay A - Line 1" value={form.location} onChange={(e) => setForm((p) => ({ ...p, location: e.target.value }))} required />
              </div>
            </div>
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="m-mfg" className="fc-label">Manufacturer</label>
                <input id="m-mfg" name="manufacturer" className="fc-input" value={form.manufacturer} onChange={(e) => setForm((p) => ({ ...p, manufacturer: e.target.value }))} />
              </div>
            </div>
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="m-model" className="fc-label">Model Number</label>
                <input id="m-model" name="modelNumber" className="fc-input" value={form.modelNumber} onChange={(e) => setForm((p) => ({ ...p, modelNumber: e.target.value }))} />
              </div>
            </div>
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="m-date" className="fc-label">Installation Date</label>
                <input id="m-date" name="installationDate" type="date" className="fc-input" value={form.installationDate} onChange={(e) => setForm((p) => ({ ...p, installationDate: e.target.value }))} />
              </div>
            </div>
            <div className="col-md-6">
              <div className="fc-field">
                <label htmlFor="m-status" className="fc-label">Operational Status</label>
                <select id="m-status" name="status" className="fc-select" value={form.status} onChange={(e) => setForm((p) => ({ ...p, status: e.target.value }))}>
                  {MACHINE_STATUSES.map((s) => (
                    <option key={s} value={s}>{formatEnumLabel(s)}</option>
                  ))}
                </select>
              </div>
            </div>
            <div className="col-12">
              <div className="fc-field" style={{ marginBottom: 0 }}>
                <label htmlFor="m-desc" className="fc-label">Description</label>
                <textarea id="m-desc" name="description" className="fc-textarea" value={form.description} onChange={(e) => setForm((p) => ({ ...p, description: e.target.value }))} />
              </div>
            </div>
          </div>
        </form>
      </Modal>

      {/* Machine Detail Modal */}
      <Modal
        open={Boolean(detailMachine)}
        onClose={() => setDetailMachine(null)}
        title={detailMachine ? `${detailMachine.machineCode} – ${detailMachine.machineName}` : 'Machine Details'}
        size="lg"
        footer={
          <button type="button" className="fc-btn fc-btn-secondary" onClick={() => setDetailMachine(null)}>
            Close
          </button>
        }
      >
        {detailMachine && (
          <div>
            <div className="fc-tabs" style={{ padding: 0, marginBottom: 16 }}>
              <button type="button" className={`fc-tab ${detailTab === 'info' ? 'active' : ''}`} onClick={() => setDetailTab('info')}>Overview</button>
              <button type="button" className={`fc-tab ${detailTab === 'breakdowns' ? 'active' : ''}`} onClick={() => setDetailTab('breakdowns')}>
                Breakdowns ({detailBreakdowns.length})
              </button>
              <button type="button" className={`fc-tab ${detailTab === 'history' ? 'active' : ''}`} onClick={() => setDetailTab('history')}>
                Maintenance History ({detailHistory.length})
              </button>
            </div>

            {detailTab === 'info' && (
              <div>
                <div className="fc-detail-grid" style={{ marginBottom: 14 }}>
                  <div><div className="fc-detail-label">Status</div><StatusBadge value={detailMachine.status} /></div>
                  <div><div className="fc-detail-label">Category</div><div className="fc-detail-value">{detailMachine.category}</div></div>
                  <div><div className="fc-detail-label">Location</div><div className="fc-detail-value">{detailMachine.location}</div></div>
                  <div><div className="fc-detail-label">Manufacturer</div><div className="fc-detail-value">{detailMachine.manufacturer || '—'}</div></div>
                  <div><div className="fc-detail-label">Model Number</div><div className="fc-detail-value">{detailMachine.modelNumber || '—'}</div></div>
                  <div><div className="fc-detail-label">Installed</div><div className="fc-detail-value">{formatDate(detailMachine.installationDate)}</div></div>
                </div>
                <div className="fc-detail-label">Description</div>
                <p style={{ margin: '4px 0 0', fontSize: 13.5, color: '#253247' }}>
                  {detailMachine.description || 'No description provided.'}
                </p>
              </div>
            )}

            {detailTab === 'breakdowns' && (
              detailLoading ? <LoadingState message="Loading breakdowns..." /> :
              detailBreakdowns.length === 0 ? <EmptyState title="No breakdown records" description="This machine has no logged breakdowns." /> : (
                <div className="fc-table-wrap">
                  <table className="fc-table">
                    <thead><tr><th>Title</th><th>Severity</th><th>Status</th><th>Reported</th></tr></thead>
                    <tbody>
                      {detailBreakdowns.map((b) => (
                        <tr key={b.id}>
                          <td style={{ fontWeight: 500 }}>{b.title}</td>
                          <td><StatusBadge value={b.severity} /></td>
                          <td><StatusBadge value={b.status} /></td>
                          <td>{formatDateTime(b.reportedAt)}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )
            )}

            {detailTab === 'history' && (
              detailLoading ? <LoadingState message="Loading history..." /> :
              detailHistory.length === 0 ? <EmptyState title="No history entries" description="No maintenance activity recorded yet." /> : (
                <div className="fc-table-wrap">
                  <table className="fc-table">
                    <thead><tr><th>Event</th><th>Summary</th><th>By</th><th>Date</th></tr></thead>
                    <tbody>
                      {detailHistory.map((h) => (
                        <tr key={h.id}>
                          <td><StatusBadge value="ASSIGNED" label={formatEnumLabel(h.eventType)} dot={false} /></td>
                          <td>
                            <div>{h.summary}</div>
                            {h.notes && <div style={{ fontSize: 11.5, color: '#718096' }}>{h.notes}</div>}
                          </td>
                          <td>{h.performedByName || h.technicianName || 'System'}</td>
                          <td style={{ whiteSpace: 'nowrap' }}>{formatDateTime(h.performedAt)}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )
            )}
          </div>
        )}
      </Modal>

      <ConfirmDialog
        open={Boolean(deleteTarget)}
        title="Delete Machine"
        message={`Are you sure you want to delete "${deleteTarget?.machineName}" (${deleteTarget?.machineCode})? Machines with linked records cannot be deleted and should be marked Inactive instead.`}
        confirmLabel="Delete Machine"
        loading={deleting}
        onConfirm={handleDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
}
