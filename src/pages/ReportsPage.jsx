import { useCallback, useEffect, useState } from 'react';
import { FiDownload, FiRefreshCw } from 'react-icons/fi';
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { machineService, reportService, technicianService } from '../services';
import StatCard from '../components/StatCard';
import StatusBadge from '../components/StatusBadge';
import { EmptyState, ErrorState, LoadingState } from '../components/States';
import {
  cleanParams,
  exportToCsv,
  extractApiError,
  formatDate,
  formatDateTime,
  formatEnumLabel,
} from '../utils/formatters';

const REPORT_TABS = [
  { id: 'machines', label: 'Machines' },
  { id: 'breakdowns', label: 'Breakdowns' },
  { id: 'maintenance', label: 'Maintenance Tasks' },
  { id: 'downtime', label: 'Machine Downtime' },
  { id: 'technicians', label: 'Technician Performance' },
  { id: 'preventive', label: 'Preventive' },
  { id: 'history', label: 'Maintenance History' },
];

const TOOLTIP_STYLE = {
  backgroundColor: '#FFFFFF',
  border: '1px solid #E3E8EF',
  borderRadius: 6,
  fontSize: 12.5,
  color: '#253247',
};

function SimpleBarChart({ data, name = 'Count', color = '#3273B9', labelKey = 'label', valueKey = 'value' }) {
  if (!data?.length) return null;
  return (
    <div style={{ width: '100%', height: 240 }}>
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={data} margin={{ top: 10, right: 16, left: -12, bottom: 0 }}>
          <CartesianGrid strokeDasharray="3 3" stroke="#E3E8EF" vertical={false} />
          <XAxis dataKey={labelKey} tick={{ fontSize: 11.5, fill: '#718096' }} axisLine={{ stroke: '#E3E8EF' }} />
          <YAxis allowDecimals={false} tick={{ fontSize: 11.5, fill: '#718096' }} axisLine={{ stroke: '#E3E8EF' }} />
          <Tooltip contentStyle={TOOLTIP_STYLE} />
          <Bar dataKey={valueKey} name={name} fill={color} radius={[4, 4, 0, 0]} maxBarSize={42} />
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}

export default function ReportsPage() {
  const [tab, setTab] = useState('machines');
  const [filters, setFilters] = useState({
    fromDate: '',
    toDate: '',
    machineId: '',
    technicianId: '',
    status: '',
    severity: '',
    category: '',
  });
  const [machines, setMachines] = useState([]);
  const [technicians, setTechnicians] = useState([]);
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([
      machineService.list({ page: 0, size: 100, sortBy: 'machineCode', sortDir: 'asc' }),
      technicianService.getActive(),
    ])
      .then(([mRes, tRes]) => {
        setMachines(mRes.content || []);
        setTechnicians(tRes || []);
      })
      .catch(() => {});
  }, []);

  const loadReport = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      let res;
      if (tab === 'machines') {
        res = await reportService.machines(cleanParams({ status: filters.status, category: filters.category }));
      } else if (tab === 'breakdowns') {
        res = await reportService.breakdowns(
          cleanParams({
            fromDate: filters.fromDate,
            toDate: filters.toDate,
            machineId: filters.machineId,
            status: filters.status,
            severity: filters.severity,
          })
        );
      } else if (tab === 'maintenance') {
        res = await reportService.maintenance(
          cleanParams({
            fromDate: filters.fromDate,
            toDate: filters.toDate,
            machineId: filters.machineId,
            technicianId: filters.technicianId,
            status: filters.status,
          })
        );
      } else if (tab === 'downtime') {
        res = await reportService.downtime(
          cleanParams({
            fromDate: filters.fromDate,
            toDate: filters.toDate,
            machineId: filters.machineId,
          })
        );
      } else if (tab === 'technicians') {
        res = await reportService.technicians();
      } else if (tab === 'preventive') {
        res = await reportService.preventive();
      } else {
        res = await reportService.history(
          cleanParams({
            fromDate: filters.fromDate,
            toDate: filters.toDate,
            machineId: filters.machineId,
            technicianId: filters.technicianId,
          })
        );
      }
      setData(res);
    } catch (err) {
      setError(extractApiError(err, 'Failed to generate report.'));
    } finally {
      setLoading(false);
    }
  }, [tab, filters]);

  useEffect(() => {
    loadReport();
  }, [loadReport]);

  const handleExport = () => {
    if (!data) return;
    if (tab === 'machines') {
      exportToCsv('factorycare-machines-report.csv', [
        { label: 'Code', key: 'machineCode' },
        { label: 'Name', key: 'machineName' },
        { label: 'Category', key: 'category' },
        { label: 'Location', key: 'location' },
        { label: 'Status', key: 'status' },
        { label: 'Installed', key: 'installationDate' },
      ], data.machines || []);
    } else if (tab === 'breakdowns') {
      exportToCsv('factorycare-breakdowns-report.csv', [
        { label: 'Machine', key: 'machineCode' },
        { label: 'Title', key: 'title' },
        { label: 'Severity', key: 'severity' },
        { label: 'Status', key: 'status' },
        { label: 'Reported By', key: 'reportedByName' },
        { label: 'Technician', key: 'assignedTechnicianName' },
        { label: 'Reported At', key: 'reportedAt' },
        { label: 'Resolved At', key: 'resolvedAt' },
      ], data.breakdowns || []);
    } else if (tab === 'maintenance') {
      exportToCsv('factorycare-maintenance-tasks-report.csv', [
        { label: 'Task', key: 'taskTitle' },
        { label: 'Machine', key: 'machineCode' },
        { label: 'Technician', key: 'assignedTechnicianName' },
        { label: 'Priority', key: 'priority' },
        { label: 'Status', key: 'status' },
        { label: 'Due Date', key: 'dueDate' },
        { label: 'Completed At', key: 'completionDate' },
      ], data.tasks || []);
    } else if (tab === 'downtime') {
      exportToCsv('factorycare-downtime-report.csv', [
        { label: 'Code', key: 'machineCode' },
        { label: 'Machine', key: 'machineName' },
        { label: 'Location', key: 'location' },
        { label: 'Breakdowns', key: 'breakdownCount' },
        { label: 'Resolved', key: 'resolvedCount' },
        { label: 'Ongoing', key: 'ongoingCount' },
        { label: 'Total Downtime (hrs)', key: 'totalDowntimeHours' },
        { label: 'Avg Downtime (hrs)', key: 'averageDowntimeHours' },
      ], data || []);
    } else if (tab === 'technicians') {
      exportToCsv('factorycare-technicians-report.csv', [
        { label: 'Technician', key: 'name' },
        { label: 'Specialization', key: 'specialization' },
        { label: 'Availability', key: 'availability' },
        { label: 'Assigned', key: 'assignedTasks' },
        { label: 'In Progress', key: 'inProgressTasks' },
        { label: 'Completed', key: 'completedTasks' },
        { label: 'Completion Rate (%)', key: 'completionRatePercent' },
      ], data || []);
    } else if (tab === 'preventive') {
      exportToCsv('factorycare-preventive-report.csv', [
        { label: 'Machine', key: 'machineCode' },
        { label: 'Title', key: 'title' },
        { label: 'Frequency', key: 'frequency' },
        { label: 'Technician', key: 'assignedTechnicianName' },
        { label: 'Next Due', key: 'nextMaintenanceDate' },
        { label: 'Last Completed', key: 'lastCompletedDate' },
        { label: 'Status', value: (r) => (r.overdue ? 'OVERDUE' : r.status) },
      ], data || []);
    } else if (tab === 'history') {
      exportToCsv('factorycare-history-report.csv', [
        { label: 'Machine', key: 'machineCode' },
        { label: 'Event', key: 'eventType' },
        { label: 'Summary', key: 'summary' },
        { label: 'Performed By', key: 'performedByName' },
        { label: 'Date', key: 'performedAt' },
      ], data || []);
    }
  };

  const switchTab = (next) => {
    setTab(next);
    setData(null);
    setFilters((f) => ({ ...f, status: '', severity: '', category: '' }));
  };

  return (
    <div>
      <div className="fc-page-header">
        <div>
          <h2 className="fc-page-title">Reports &amp; Analytics</h2>
          <p className="fc-page-desc">
            Real-time operational reports calculated from MySQL breakdown, task, and equipment records.
          </p>
        </div>
        <div className="fc-page-actions">
          <button type="button" className="fc-btn fc-btn-secondary fc-btn-sm" onClick={loadReport}>
            <FiRefreshCw size={14} /> Refresh
          </button>
          <button type="button" className="fc-btn fc-btn-primary fc-btn-sm" onClick={handleExport} disabled={loading || !data}>
            <FiDownload size={14} /> Export CSV
          </button>
        </div>
      </div>

      <div className="fc-card">
        <div className="fc-tabs">
          {REPORT_TABS.map((t) => (
            <button key={t.id} type="button" className={`fc-tab ${tab === t.id ? 'active' : ''}`} onClick={() => switchTab(t.id)}>
              {t.label}
            </button>
          ))}
        </div>

        {(tab === 'breakdowns' || tab === 'maintenance' || tab === 'downtime' || tab === 'history') && (
          <div className="fc-filter-bar">
            <input type="date" className="fc-input fc-filter-select" aria-label="From date" value={filters.fromDate} onChange={(e) => setFilters((f) => ({ ...f, fromDate: e.target.value }))} />
            <input type="date" className="fc-input fc-filter-select" aria-label="To date" value={filters.toDate} onChange={(e) => setFilters((f) => ({ ...f, toDate: e.target.value }))} />
            <select className="fc-select fc-filter-select" aria-label="Machine" value={filters.machineId} onChange={(e) => setFilters((f) => ({ ...f, machineId: e.target.value }))}>
              <option value="">All Machines</option>
              {machines.map((m) => <option key={m.id} value={m.id}>{m.machineCode} – {m.machineName}</option>)}
            </select>
            {(tab === 'maintenance' || tab === 'history') && (
              <select className="fc-select fc-filter-select" aria-label="Technician" value={filters.technicianId} onChange={(e) => setFilters((f) => ({ ...f, technicianId: e.target.value }))}>
                <option value="">All Technicians</option>
                {technicians.map((t) => <option key={t.id} value={t.id}>{t.name}</option>)}
              </select>
            )}
            {tab === 'breakdowns' && (
              <select className="fc-select fc-filter-select" aria-label="Severity" value={filters.severity} onChange={(e) => setFilters((f) => ({ ...f, severity: e.target.value }))}>
                <option value="">All Severities</option>
                {['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'].map((s) => <option key={s} value={s}>{formatEnumLabel(s)}</option>)}
              </select>
            )}
            {(filters.fromDate || filters.toDate || filters.machineId || filters.technicianId || filters.severity) && (
              <button type="button" className="fc-btn fc-btn-ghost fc-btn-sm" onClick={() => setFilters({ fromDate: '', toDate: '', machineId: '', technicianId: '', status: '', severity: '', category: '' })}>
                Clear
              </button>
            )}
          </div>
        )}

        <div className="fc-card-body">
          {loading ? (
            <LoadingState message="Generating report..." />
          ) : error ? (
            <ErrorState message={error} onRetry={loadReport} />
          ) : tab === 'machines' && data ? (
            <>
              <div className="fc-stat-grid">
                <StatCard label="Total Machines" value={data.totalMachines} tone="navy" />
                <StatCard label="Working" value={data.workingCount} tone="success" />
                <StatCard label="Under Maintenance" value={data.underMaintenanceCount} tone="warning" />
                <StatCard label="Breakdown" value={data.breakdownCount} tone="danger" />
              </div>
              <div className="row g-3" style={{ marginBottom: 18 }}>
                <div className="col-lg-6">
                  <div className="fc-card p-3">
                    <h4 className="fc-card-title" style={{ marginBottom: 8 }}>Status Breakdown</h4>
                    <SimpleBarChart data={data.statusSummary} name="Machines" color="#243B5A" />
                  </div>
                </div>
                <div className="col-lg-6">
                  <div className="fc-card p-3">
                    <h4 className="fc-card-title" style={{ marginBottom: 8 }}>Machines by Category</h4>
                    <SimpleBarChart data={data.categorySummary} name="Machines" color="#E58A27" />
                  </div>
                </div>
              </div>
              <div className="fc-table-wrap">
                <table className="fc-table">
                  <thead><tr><th>Code</th><th>Name</th><th>Category</th><th>Location</th><th>Status</th><th>Installed</th></tr></thead>
                  <tbody>
                    {(data.machines || []).map((m) => (
                      <tr key={m.id}>
                        <td><span className="fc-table-code">{m.machineCode}</span></td>
                        <td style={{ fontWeight: 500 }}>{m.machineName}</td>
                        <td>{m.category}</td>
                        <td>{m.location}</td>
                        <td><StatusBadge value={m.status} /></td>
                        <td>{formatDate(m.installationDate)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </>
          ) : tab === 'breakdowns' && data ? (
            <>
              <div className="fc-stat-grid">
                <StatCard label="Total Breakdowns" value={data.totalBreakdowns} tone="navy" />
                <StatCard label="Open" value={data.openCount} tone="danger" />
                <StatCard label="Resolved" value={data.resolvedCount} tone="success" />
                <StatCard label="Avg Resolution" value={`${data.averageResolutionHours}h`} tone="info" />
              </div>
              <div className="row g-3" style={{ marginBottom: 18 }}>
                <div className="col-lg-6">
                  <div className="fc-card p-3">
                    <h4 className="fc-card-title" style={{ marginBottom: 8 }}>By Severity</h4>
                    <SimpleBarChart data={data.severitySummary} name="Breakdowns" color="#D94848" />
                  </div>
                </div>
                <div className="col-lg-6">
                  <div className="fc-card p-3">
                    <h4 className="fc-card-title" style={{ marginBottom: 8 }}>By Status</h4>
                    <SimpleBarChart data={data.statusSummary} name="Breakdowns" color="#3273B9" />
                  </div>
                </div>
              </div>
              {data.breakdowns?.length ? (
                <div className="fc-table-wrap">
                  <table className="fc-table">
                    <thead><tr><th>Machine</th><th>Title</th><th>Severity</th><th>Status</th><th>Technician</th><th>Reported</th><th>Resolved</th></tr></thead>
                    <tbody>
                      {data.breakdowns.map((b) => (
                        <tr key={b.id}>
                          <td><span className="fc-table-code">{b.machineCode}</span></td>
                          <td style={{ fontWeight: 500 }}>{b.title}</td>
                          <td><StatusBadge value={b.severity} /></td>
                          <td><StatusBadge value={b.status} /></td>
                          <td>{b.assignedTechnicianName || 'Unassigned'}</td>
                          <td style={{ whiteSpace: 'nowrap' }}>{formatDateTime(b.reportedAt)}</td>
                          <td style={{ whiteSpace: 'nowrap' }}>{formatDateTime(b.resolvedAt)}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              ) : <EmptyState title="No breakdown records for selected filters" />}
            </>
          ) : tab === 'maintenance' && data ? (
            <>
              <div className="fc-stat-grid">
                <StatCard label="Total Tasks" value={data.totalTasks} tone="navy" />
                <StatCard label="Pending / Assigned" value={(data.pendingCount ?? 0) + (data.assignedCount ?? 0)} tone="info" />
                <StatCard label="In Progress" value={data.inProgressCount} tone="warning" />
                <StatCard label="Completed" value={data.completedCount} tone="success" />
              </div>
              <div className="row g-3" style={{ marginBottom: 18 }}>
                <div className="col-lg-6">
                  <div className="fc-card p-3">
                    <h4 className="fc-card-title" style={{ marginBottom: 8 }}>By Priority</h4>
                    <SimpleBarChart data={data.prioritySummary} name="Tasks" color="#E58A27" />
                  </div>
                </div>
                <div className="col-lg-6">
                  <div className="fc-card p-3">
                    <h4 className="fc-card-title" style={{ marginBottom: 8 }}>By Status</h4>
                    <SimpleBarChart data={data.statusSummary} name="Tasks" color="#23865B" />
                  </div>
                </div>
              </div>
              {data.tasks?.length ? (
                <div className="fc-table-wrap">
                  <table className="fc-table">
                    <thead><tr><th>Task</th><th>Machine</th><th>Technician</th><th>Priority</th><th>Status</th><th>Due</th></tr></thead>
                    <tbody>
                      {data.tasks.map((t) => (
                        <tr key={t.id}>
                          <td style={{ fontWeight: 500 }}>{t.taskTitle}</td>
                          <td><span className="fc-table-code">{t.machineCode}</span></td>
                          <td>{t.assignedTechnicianName || 'Unassigned'}</td>
                          <td><StatusBadge value={t.priority} /></td>
                          <td><StatusBadge value={t.status} /></td>
                          <td style={{ whiteSpace: 'nowrap' }}>{formatDate(t.dueDate)}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              ) : <EmptyState title="No task records for selected filters" />}
            </>
          ) : tab === 'downtime' && Array.isArray(data) ? (
            <>
              <div style={{ marginBottom: 18 }} className="fc-card p-3">
                <h4 className="fc-card-title" style={{ marginBottom: 8 }}>Total Downtime Hours by Machine</h4>
                <SimpleBarChart data={data} name="Hours" color="#D94848" labelKey="machineCode" valueKey="totalDowntimeHours" />
              </div>
              <div className="fc-table-wrap">
                <table className="fc-table">
                  <thead><tr><th>Machine</th><th>Location</th><th>Breakdowns</th><th>Resolved</th><th>Ongoing</th><th>Total Downtime</th><th>Avg Downtime</th></tr></thead>
                  <tbody>
                    {data.map((r) => (
                      <tr key={r.machineId}>
                        <td><span className="fc-table-code">{r.machineCode}</span> {r.machineName}</td>
                        <td>{r.location}</td>
                        <td>{r.breakdownCount}</td>
                        <td>{r.resolvedCount}</td>
                        <td>{r.ongoingCount > 0 ? <span style={{ color: '#D94848', fontWeight: 600 }}>{r.ongoingCount}</span> : 0}</td>
                        <td style={{ fontWeight: 600 }}>{r.totalDowntimeHours} hrs</td>
                        <td>{r.averageDowntimeHours} hrs</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </>
          ) : tab === 'technicians' && Array.isArray(data) ? (
            <div className="fc-table-wrap">
              <table className="fc-table">
                <thead><tr><th>Technician</th><th>Specialization</th><th>Availability</th><th>Assigned</th><th>In Progress</th><th>Completed</th><th>Completion Rate</th></tr></thead>
                <tbody>
                  {data.map((r) => (
                    <tr key={r.technicianId}>
                      <td style={{ fontWeight: 600, color: '#172B4D' }}>{r.name}</td>
                      <td>{r.specialization}</td>
                      <td><StatusBadge value={r.availability} /></td>
                      <td>{r.assignedTasks}</td>
                      <td>{r.inProgressTasks}</td>
                      <td>{r.completedTasks}</td>
                      <td style={{ fontWeight: 600, color: '#23865B' }}>{r.completionRatePercent}%</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          ) : tab === 'preventive' && Array.isArray(data) ? (
            <div className="fc-table-wrap">
              <table className="fc-table">
                <thead><tr><th>Machine</th><th>Schedule</th><th>Frequency</th><th>Technician</th><th>Next Due</th><th>Last Completed</th><th>Status</th></tr></thead>
                <tbody>
                  {data.map((pm) => (
                    <tr key={pm.id}>
                      <td><span className="fc-table-code">{pm.machineCode}</span></td>
                      <td style={{ fontWeight: 500 }}>{pm.title}</td>
                      <td>{formatEnumLabel(pm.frequency)}</td>
                      <td>{pm.assignedTechnicianName || 'Unassigned'}</td>
                      <td>{formatDate(pm.nextMaintenanceDate)}</td>
                      <td>{formatDate(pm.lastCompletedDate)}</td>
                      <td><StatusBadge value={pm.overdue ? 'OVERDUE' : pm.status} /></td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          ) : tab === 'history' && Array.isArray(data) ? (
            data.length ? (
              <div className="fc-table-wrap">
                <table className="fc-table">
                  <thead><tr><th>Machine</th><th>Event</th><th>Summary</th><th>Performed By</th><th>Timestamp</th></tr></thead>
                  <tbody>
                    {data.map((h) => (
                      <tr key={h.id}>
                        <td><span className="fc-table-code">{h.machineCode}</span></td>
                        <td><StatusBadge value="ASSIGNED" label={formatEnumLabel(h.eventType)} dot={false} /></td>
                        <td>{h.summary}</td>
                        <td>{h.performedByName || h.technicianName || 'System'}</td>
                        <td style={{ whiteSpace: 'nowrap' }}>{formatDateTime(h.performedAt)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : <EmptyState title="No maintenance history for selected filters" />
          ) : null}
        </div>
      </div>
    </div>
  );
}
