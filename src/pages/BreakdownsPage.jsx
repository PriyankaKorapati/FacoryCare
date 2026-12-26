import { useCallback, useEffect, useState } from 'react';
import { FiAlertTriangle, FiEdit2, FiEye, FiPlus, FiSearch } from 'react-icons/fi';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { breakdownService, machineService, technicianService } from '../services';
import StatusBadge from '../components/StatusBadge';
import Modal from '../components/Modal';
import Pagination from '../components/Pagination';
import { EmptyState, ErrorState, LoadingState } from '../components/States';
import { cleanParams, extractApiError, formatDateTime, formatEnumLabel } from '../utils/formatters';

const SEVERITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];
const STATUSES = ['REPORTED', 'ACKNOWLEDGED', 'ASSIGNED', 'IN_PROGRESS', 'RESOLVED', 'CLOSED'];

export default function BreakdownsPage() {
  const { user, hasRole } = useAuth();
  const toast = useToast();
  const isManagerOrAdmin = hasRole('ADMIN', 'MANAGER');

  const [items, setItems] = useState([]);
  const [pageMeta, setPageMeta] = useState({ page: 0, size: 10, totalElements: 0, totalPages: 0 });
  const [filters, setFilters] = useState({ search: '', status: '', severity: '', fromDate: '', toDate: '' });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [machines, setMachines] = useState([]);
  const [technicians, setTechnicians] = useState([]);

  // Report breakdown modal
  const [reportOpen, setReportOpen] = useState(false);
  const [reportForm, setReportForm] = useState({ machineId: '', title: '', description: '', severity: 'MEDIUM' });
  const [reportError, setReportError] = useState('');
  const [reporting, setReporting] = useState(false);

  // Detail / Update modal
  const [selected, setSelected] = useState(null);
  const [updateForm, setUpdateForm] = useState({ status: '', severity: '', assignedTechnicianId: '', resolutionNotes: '' });
  const [updating, setUpdating] = useState(false);
  const [updateError, setUpdateError] = useState('');
  const [viewOnly, setViewOnly] = useState(false);

  const loadLookups = useCallback(async () => {
    try {
      const mRes = await machineService.list({ page: 0, size: 100, sortBy: 'machineCode', sortDir: 'asc' });
      setMachines(mRes.content || []);
      if (isManagerOrAdmin) {
        const tRes = await technicianService.getActive();
        setTechnicians(tRes || []);
      }
    } catch {
      // non-fatal
    }
  }, [isManagerOrAdmin]);

  const loadBreakdowns = useCallback(async (pageIndex = 0) => {
    setLoading(true);
    setError('');
    try {
      const data = await breakdownService.list(cleanParams({ ...filters, page: pageIndex, size: 10 }));
      setItems(data.content || []);
      setPageMeta({
        page: data.page ?? pageIndex,
        size: data.size ?? 10,
        totalElements: data.totalElements ?? 0,
        totalPages: data.totalPages ?? 0,
      });
    } catch (err) {
      setError(extractApiError(err, 'Failed to load breakdowns.'));
    } finally {
      setLoading(false);
    }
  }, [filters]);

  useEffect(() => {
    loadLookups();
  }, [loadLookups]);

  useEffect(() => {
    const t = window.setTimeout(() => loadBreakdowns(0), 200);
    return () => window.clearTimeout(t);
  }, [loadBreakdowns]);

  const handleReport = async (e) => {
    e.preventDefault();
    setReportError('');
    if (!reportForm.machineId || !reportForm.title.trim() || !reportForm.description.trim()) {
      setReportError('Machine, breakdown title, and description are required.');
      return;
    }
    setReporting(true);
    try {
      await breakdownService.create({
        machineId: Number(reportForm.machineId),
        title: reportForm.title.trim(),
        description: reportForm.description.trim(),
        severity: reportForm.severity,
      });
      toast.success('Breakdown reported and machine status updated.');
      setReportOpen(false);
      setReportForm({ machineId: '', title: '', description: '', severity: 'MEDIUM' });
      loadBreakdowns(0);
    } catch (err) {
      setReportError(extractApiError(err, 'Failed to report breakdown.'));
    } finally {
      setReporting(false);
    }
  };

  const openModal = (b, readonly) => {
    setSelected(b);
    setViewOnly(readonly);
    setUpdateError('');
    setUpdateForm({
      status: b.status,
      severity: b.severity,
      assignedTechnicianId: b.assignedTechnicianId ? String(b.assignedTechnicianId) : '',
      resolutionNotes: b.resolutionNotes || '',
    });
  };

  const canTechEdit = (b) =>
    user?.role === 'TECHNICIAN' && b.assignedTechnicianId && b.assignedTechnicianId === user?.technicianId;

  const handleUpdate = async (e) => {
    e.preventDefault();
    if (!selected) return;
    setUpdateError('');
    setUpdating(true);
    try {
      const payload = isManagerOrAdmin
        ? {
            severity: updateForm.severity,
            status: updateForm.status,
            assignedTechnicianId: updateForm.assignedTechnicianId ? Number(updateForm.assignedTechnicianId) : null,
            resolutionNotes: updateForm.resolutionNotes,
          }
        : {
            status: updateForm.status,
            resolutionNotes: updateForm.resolutionNotes,
          };
      await breakdownService.update(selected.id, payload);
      toast.success('Breakdown updated successfully.');
      setSelected(null);
      loadBreakdowns(pageMeta.page);
    } catch (err) {
      setUpdateError(extractApiError(err, 'Failed to update breakdown.'));
    } finally {
      setUpdating(false);
    }
  };

  return (
    <div>
      <div className="fc-page-header">
        <div>
          <h2 className="fc-page-title">Breakdown Management</h2>
          <p className="fc-page-desc">
            Report equipment failures, dispatch technicians, and track incident resolution.
          </p>
        </div>
        <div className="fc-page-actions">
          <button type="button" className="fc-btn fc-btn-primary" onClick={() => { setReportError(''); setReportOpen(true); }}>
            <FiPlus size={15} /> Report Breakdown
          </button>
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
                placeholder="Search title, machine, description..."
                aria-label="Search breakdowns"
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
              aria-label="Filter by severity"
              value={filters.severity}
              onChange={(e) => setFilters((f) => ({ ...f, severity: e.target.value }))}
            >
              <option value="">All Severities</option>
              {SEVERITIES.map((s) => <option key={s} value={s}>{formatEnumLabel(s)}</option>)}
            </select>
            <input
              type="date"
              className="fc-input fc-filter-select"
              aria-label="From date"
              value={filters.fromDate}
              onChange={(e) => setFilters((f) => ({ ...f, fromDate: e.target.value }))}
            />
            <input
              type="date"
              className="fc-input fc-filter-select"
              aria-label="To date"
              value={filters.toDate}
              onChange={(e) => setFilters((f) => ({ ...f, toDate: e.target.value }))}
            />
          </div>
        </search>

        {loading ? (
          <LoadingState message="Loading breakdowns..." />
        ) : error ? (
          <ErrorState message={error} onRetry={() => loadBreakdowns(pageMeta.page)} />
        ) : items.length === 0 ? (
          <EmptyState
            icon={<FiAlertTriangle />}
            title="No breakdowns found"
            description="All matching machines are running without reported incidents."
          />
        ) : (
          <>
            <div className="fc-table-wrap">
              <table className="fc-table">
                <thead>
                  <tr>
                    <th>Machine</th>
                    <th>Breakdown Summary</th>
                    <th>Severity</th>
                    <th>Status</th>
                    <th>Assigned Technician</th>
                    <th>Reported At</th>
                    <th style={{ textAlign: 'right' }}>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {items.map((b) => (
                    <tr key={b.id}>
                      <td>
                        <span className="fc-table-code">{b.machineCode}</span>
                        <div style={{ fontSize: 11.5, color: '#718096' }}>{b.machineName}</div>
                      </td>
                      <td>
                        <div style={{ fontWeight: 600, color: '#172B4D' }}>{b.title}</div>
                        <div style={{ fontSize: 11.5, color: '#718096' }}>Reported by {b.reportedByName}</div>
                      </td>
                      <td><StatusBadge value={b.severity} /></td>
                      <td><StatusBadge value={b.status} /></td>
                      <td>{b.assignedTechnicianName || <span style={{ color: '#D94848', fontWeight: 500 }}>Unassigned</span>}</td>
                      <td style={{ whiteSpace: 'nowrap' }}>{formatDateTime(b.reportedAt)}</td>
                      <td>
                        <div className="fc-actions-cell" style={{ justifyContent: 'flex-end' }}>
                          <button type="button" className="fc-btn-icon" title="View details" onClick={() => openModal(b, true)}>
                            <FiEye size={14} />
                          </button>
                          {(isManagerOrAdmin || canTechEdit(b)) && (
                            <button type="button" className="fc-btn-icon" title="Update breakdown" onClick={() => openModal(b, false)}>
                              <FiEdit2 size={14} />
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <Pagination {...pageMeta} onPageChange={loadBreakdowns} />
          </>
        )}
      </div>

      {/* Report Breakdown Modal */}
      <Modal
        open={reportOpen}
        onClose={() => setReportOpen(false)}
        title="Report Machine Breakdown"
        footer={
          <>
            <button type="button" className="fc-btn fc-btn-secondary" onClick={() => setReportOpen(false)}>Cancel</button>
            <button type="submit" form="report-breakdown-form" className="fc-btn fc-btn-primary" disabled={reporting}>
              {reporting ? 'Submitting...' : 'Submit Report'}
            </button>
          </>
        }
      >
        <form id="report-breakdown-form" onSubmit={handleReport} noValidate>
          {reportError && <div className="fc-alert fc-alert-danger" style={{ marginBottom: 14 }}>{reportError}</div>}
          <div className="fc-field">
            <label htmlFor="bd-machine" className="fc-label">Affected Machine <span className="fc-req">*</span></label>
            <select id="bd-machine" className="fc-select" value={reportForm.machineId} onChange={(e) => setReportForm((p) => ({ ...p, machineId: e.target.value }))} required>
              <option value="">Select machine...</option>
              {machines.map((m) => (
                <option key={m.id} value={m.id}>{m.machineCode} – {m.machineName} ({m.location})</option>
              ))}
            </select>
          </div>
          <div className="fc-field">
            <label htmlFor="bd-title" className="fc-label">Incident Title <span className="fc-req">*</span></label>
            <input id="bd-title" className="fc-input" placeholder="e.g. Hydraulic pressure loss on main ram" value={reportForm.title} onChange={(e) => setReportForm((p) => ({ ...p, title: e.target.value }))} required />
          </div>
          <div className="fc-field">
            <label htmlFor="bd-sev" className="fc-label">Severity <span className="fc-req">*</span></label>
            <select id="bd-sev" className="fc-select" value={reportForm.severity} onChange={(e) => setReportForm((p) => ({ ...p, severity: e.target.value }))}>
              {SEVERITIES.map((s) => <option key={s} value={s}>{formatEnumLabel(s)}</option>)}
            </select>
          </div>
          <div className="fc-field" style={{ marginBottom: 0 }}>
            <label htmlFor="bd-desc" className="fc-label">Description <span className="fc-req">*</span></label>
            <textarea id="bd-desc" className="fc-textarea" placeholder="Describe observed symptoms, error codes, or safety concerns..." value={reportForm.description} onChange={(e) => setReportForm((p) => ({ ...p, description: e.target.value }))} required />
          </div>
        </form>
      </Modal>

      {/* View / Update Breakdown Modal */}
      <Modal
        open={Boolean(selected)}
        onClose={() => setSelected(null)}
        title={selected ? `${viewOnly ? 'Breakdown Details' : 'Update Breakdown'} – ${selected.machineCode}` : 'Breakdown'}
        size="lg"
        footer={
          viewOnly ? (
            <button type="button" className="fc-btn fc-btn-secondary" onClick={() => setSelected(null)}>Close</button>
          ) : (
            <>
              <button type="button" className="fc-btn fc-btn-secondary" onClick={() => setSelected(null)}>Cancel</button>
              <button type="submit" form="update-breakdown-form" className="fc-btn fc-btn-primary" disabled={updating}>
                {updating ? 'Saving...' : 'Save Update'}
              </button>
            </>
          )
        }
      >
        {selected && (
          <div>
            <div className="fc-detail-grid" style={{ marginBottom: 14 }}>
              <div><div className="fc-detail-label">Machine</div><div className="fc-detail-value">{selected.machineCode} – {selected.machineName}</div></div>
              <div><div className="fc-detail-label">Reported By</div><div className="fc-detail-value">{selected.reportedByName}</div></div>
              <div><div className="fc-detail-label">Reported At</div><div className="fc-detail-value">{formatDateTime(selected.reportedAt)}</div></div>
              <div><div className="fc-detail-label">Resolved At</div><div className="fc-detail-value">{formatDateTime(selected.resolvedAt)}</div></div>
            </div>
            <div style={{ marginBottom: 14 }}>
              <div className="fc-detail-label">Description</div>
              <p style={{ margin: '4px 0 0', fontSize: 13.5 }}>{selected.description}</p>
            </div>

            {viewOnly ? (
              <div className="fc-detail-grid">
                <div><div className="fc-detail-label">Severity</div><StatusBadge value={selected.severity} /></div>
                <div><div className="fc-detail-label">Status</div><StatusBadge value={selected.status} /></div>
                <div><div className="fc-detail-label">Assigned Technician</div><div className="fc-detail-value">{selected.assignedTechnicianName || 'Unassigned'}</div></div>
                <div><div className="fc-detail-label">Resolution Notes</div><div className="fc-detail-value">{selected.resolutionNotes || '—'}</div></div>
              </div>
            ) : (
              <form id="update-breakdown-form" onSubmit={handleUpdate}>
                {updateError && <div className="fc-alert fc-alert-danger" style={{ marginBottom: 12 }}>{updateError}</div>}
                <div className="row g-3">
                  {isManagerOrAdmin && (
                    <div className="col-md-4">
                      <div className="fc-field">
                        <label htmlFor="u-sev" className="fc-label">Severity</label>
                        <select id="u-sev" className="fc-select" value={updateForm.severity} onChange={(e) => setUpdateForm((p) => ({ ...p, severity: e.target.value }))}>
                          {SEVERITIES.map((s) => <option key={s} value={s}>{formatEnumLabel(s)}</option>)}
                        </select>
                      </div>
                    </div>
                  )}
                  <div className={isManagerOrAdmin ? 'col-md-4' : 'col-md-6'}>
                    <div className="fc-field">
                      <label htmlFor="u-status" className="fc-label">Status</label>
                      <select id="u-status" className="fc-select" value={updateForm.status} onChange={(e) => setUpdateForm((p) => ({ ...p, status: e.target.value }))}>
                        {(isManagerOrAdmin ? STATUSES : ['IN_PROGRESS', 'RESOLVED']).map((s) => (
                          <option key={s} value={s}>{formatEnumLabel(s)}</option>
                        ))}
                      </select>
                    </div>
                  </div>
                  {isManagerOrAdmin && (
                    <div className="col-md-4">
                      <div className="fc-field">
                        <label htmlFor="u-tech" className="fc-label">Assign Technician</label>
                        <select id="u-tech" className="fc-select" value={updateForm.assignedTechnicianId} onChange={(e) => setUpdateForm((p) => ({ ...p, assignedTechnicianId: e.target.value }))}>
                          <option value="">Unassigned</option>
                          {technicians.map((t) => (
                            <option key={t.id} value={t.id}>{t.name} ({formatEnumLabel(t.availability)})</option>
                          ))}
                        </select>
                      </div>
                    </div>
                  )}
                  <div className="col-12">
                    <div className="fc-field" style={{ marginBottom: 0 }}>
                      <label htmlFor="u-notes" className="fc-label">Resolution / Diagnostic Notes</label>
                      <textarea id="u-notes" className="fc-textarea" value={updateForm.resolutionNotes} onChange={(e) => setUpdateForm((p) => ({ ...p, resolutionNotes: e.target.value }))} />
                    </div>
                  </div>
                </div>
              </form>
            )}
          </div>
        )}
      </Modal>
    </div>
  );
}
