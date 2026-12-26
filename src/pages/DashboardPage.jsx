import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  FiAlertTriangle,
  FiCalendar,
  FiCheckCircle,
  FiClock,
  FiCpu,
  FiRefreshCw,
  FiTool,
  FiUsers,
  FiXCircle,
} from 'react-icons/fi';
import { useAuth } from '../context/AuthContext';
import { dashboardService } from '../services';
import StatCard from '../components/StatCard';
import StatusBadge from '../components/StatusBadge';
import { EmptyState, ErrorState, LoadingState } from '../components/States';
import {
  MachineStatusChart,
  MonthlyBreakdownChart,
  TaskStatusChart,
  TechnicianWorkloadChart,
} from '../components/DashboardCharts';
import { extractApiError, formatDate, formatDateTime, formatEnumLabel } from '../utils/formatters';

function AdminManagerView({ role, data, onRefresh }) {
  const isAdmin = role === 'ADMIN';

  return (
    <div>
      <div className="fc-page-header">
        <div>
          <h2 className="fc-page-title">
            {isAdmin ? 'Plant Administration Dashboard' : 'Maintenance Operations Dashboard'}
          </h2>
          <p className="fc-page-desc">
            Live equipment health, breakdown incidents, technician workload, and preventive maintenance overview.
          </p>
        </div>
        <div className="fc-page-actions">
          <button type="button" className="fc-btn fc-btn-secondary fc-btn-sm" onClick={onRefresh}>
            <FiRefreshCw size={14} /> Refresh
          </button>
          <Link to="/breakdowns" className="fc-btn fc-btn-primary fc-btn-sm">
            <FiAlertTriangle size={14} /> Report Breakdown
          </Link>
        </div>
      </div>

      {/* KPI Row */}
      {isAdmin ? (
        <div className="fc-stat-grid">
          <StatCard label="Total Machines" value={data.totalMachines} icon={<FiCpu />} tone="navy" hint={`${data.inactiveMachines} inactive`} />
          <StatCard label="Operational" value={data.operationalMachines} icon={<FiCheckCircle />} tone="success" hint="Currently working" />
          <StatCard label="Breakdown Machines" value={data.breakdownMachines} icon={<FiXCircle />} tone="danger" hint={`${data.criticalBreakdowns} critical open`} />
          <StatCard label="Under Maintenance" value={data.underMaintenanceMachines} icon={<FiTool />} tone="warning" hint={`${data.openBreakdowns} open breakdowns`} />
          <StatCard label="Total Technicians" value={data.totalTechnicians} icon={<FiUsers />} tone="info" hint={`${data.availableTechnicians} available now`} />
          <StatCard label="Pending Tasks" value={data.pendingTasks} icon={<FiClock />} tone="warning" hint={`${data.inProgressTasks} in progress`} />
          <StatCard label="Completed Tasks" value={data.completedTasks} icon={<FiCheckCircle />} tone="success" hint="All-time resolved" />
          <StatCard label="Upcoming PM (30d)" value={data.upcomingPreventiveMaintenance} icon={<FiCalendar />} tone="info" hint={`${data.overduePreventiveMaintenance} overdue`} />
        </div>
      ) : (
        <div className="fc-stat-grid">
          <StatCard label="Total Machines" value={data.totalMachines} icon={<FiCpu />} tone="navy" />
          <StatCard label="Requiring Attention" value={data.machinesRequiringAttention} icon={<FiAlertTriangle />} tone="danger" hint="Breakdown + under maint." />
          <StatCard label="Pending Breakdowns" value={data.pendingBreakdowns} icon={<FiXCircle />} tone="warning" />
          <StatCard label="Assigned Tasks" value={data.assignedTasks} icon={<FiClock />} tone="info" hint={`${data.inProgressTasks} in progress`} />
          <StatCard label="Available Technicians" value={data.availableTechnicians} icon={<FiUsers />} tone="success" />
          <StatCard label="Upcoming Maintenance" value={data.upcomingMaintenance} icon={<FiCalendar />} tone="info" hint={`${data.overdueMaintenance} overdue`} />
        </div>
      )}

      {/* Critical Machine Alerts Banner */}
      {data.criticalAlerts?.length > 0 && (
        <div className="fc-card" style={{ marginBottom: 18, borderColor: '#F4C4C4' }}>
          <div className="fc-card-header" style={{ background: '#FDECEC', borderBottomColor: '#F4C4C4' }}>
            <div>
              <h3 className="fc-card-title" style={{ color: '#9F2B2B', display: 'flex', alignItems: 'center', gap: 6 }}>
                <FiAlertTriangle size={15} /> Critical &amp; High Priority Machine Alerts ({data.criticalAlerts.length})
              </h3>
            </div>
            <Link to="/breakdowns" className="fc-btn fc-btn-secondary fc-btn-sm">
              View All
            </Link>
          </div>
          <div className="fc-table-wrap">
            <table className="fc-table">
              <thead>
                <tr>
                  <th>Machine</th>
                  <th>Issue</th>
                  <th>Severity</th>
                  <th>Status</th>
                  <th>Assigned</th>
                  <th>Reported</th>
                </tr>
              </thead>
              <tbody>
                {data.criticalAlerts.map((b) => (
                  <tr key={b.id}>
                    <td>
                      <span className="fc-table-code">{b.machineCode}</span>{' '}
                      <span style={{ fontWeight: 500 }}>{b.machineName}</span>
                    </td>
                    <td>{b.title}</td>
                    <td><StatusBadge value={b.severity} /></td>
                    <td><StatusBadge value={b.status} /></td>
                    <td>{b.assignedTechnicianName || <span style={{ color: '#D94848', fontWeight: 500 }}>Unassigned</span>}</td>
                    <td>{formatDateTime(b.reportedAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Charts Grid */}
      <div className="row g-3" style={{ marginBottom: 18 }}>
        <div className="col-lg-6">
          <div className="fc-card h-100">
            <div className="fc-card-header">
              <div>
                <h3 className="fc-card-title">Machine Status Distribution</h3>
                <p className="fc-card-subtitle">Live operational state across registered assets</p>
              </div>
            </div>
            <div className="fc-card-body">
              <MachineStatusChart data={data.machineStatusDistribution} />
            </div>
          </div>
        </div>
        <div className="col-lg-6">
          <div className="fc-card h-100">
            <div className="fc-card-header">
              <div>
                <h3 className="fc-card-title">Monthly Breakdown Trends</h3>
                <p className="fc-card-subtitle">Reported breakdowns over the last 6 months</p>
              </div>
            </div>
            <div className="fc-card-body">
              <MonthlyBreakdownChart data={data.monthlyBreakdownTrends} />
            </div>
          </div>
        </div>
        <div className="col-lg-6">
          <div className="fc-card h-100">
            <div className="fc-card-header">
              <div>
                <h3 className="fc-card-title">Maintenance Task Status</h3>
                <p className="fc-card-subtitle">Completion pipeline across all work orders</p>
              </div>
            </div>
            <div className="fc-card-body">
              <TaskStatusChart data={data.taskStatusDistribution} />
            </div>
          </div>
        </div>
        <div className="col-lg-6">
          <div className="fc-card h-100">
            <div className="fc-card-header">
              <div>
                <h3 className="fc-card-title">Technician Workload</h3>
                <p className="fc-card-subtitle">Active vs completed maintenance tasks</p>
              </div>
            </div>
            <div className="fc-card-body">
              <TechnicianWorkloadChart data={data.technicianWorkload} />
            </div>
          </div>
        </div>
      </div>

      {/* Bottom Operational Tables */}
      <div className="row g-3">
        <div className="col-xl-7">
          <div className="fc-card h-100">
            <div className="fc-card-header">
              <h3 className="fc-card-title">Recent Breakdown Reports</h3>
              <Link to="/breakdowns" className="fc-btn fc-btn-ghost fc-btn-sm">View all</Link>
            </div>
            {data.recentBreakdowns?.length ? (
              <div className="fc-table-wrap">
                <table className="fc-table">
                  <thead>
                    <tr>
                      <th>Machine</th>
                      <th>Summary</th>
                      <th>Severity</th>
                      <th>Status</th>
                      <th>Reported</th>
                    </tr>
                  </thead>
                  <tbody>
                    {data.recentBreakdowns.map((b) => (
                      <tr key={b.id}>
                        <td><span className="fc-table-code">{b.machineCode}</span></td>
                        <td>
                          <div style={{ fontWeight: 500 }}>{b.title}</div>
                          <div style={{ fontSize: 11.5, color: '#718096' }}>by {b.reportedByName}</div>
                        </td>
                        <td><StatusBadge value={b.severity} /></td>
                        <td><StatusBadge value={b.status} /></td>
                        <td style={{ whiteSpace: 'nowrap' }}>{formatDate(b.reportedAt)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : (
              <EmptyState title="No breakdown reports" description="Breakdowns reported by teams will appear here." />
            )}
          </div>
        </div>

        <div className="col-xl-5">
          <div className="fc-card h-100">
            <div className="fc-card-header">
              <h3 className="fc-card-title">Upcoming Preventive Schedule</h3>
              <Link to="/preventive-maintenance" className="fc-btn fc-btn-ghost fc-btn-sm">View all</Link>
            </div>
            {data.upcomingSchedules?.length ? (
              <div className="fc-table-wrap">
                <table className="fc-table">
                  <thead>
                    <tr>
                      <th>Machine / Task</th>
                      <th>Frequency</th>
                      <th>Next Due</th>
                    </tr>
                  </thead>
                  <tbody>
                    {data.upcomingSchedules.map((pm) => (
                      <tr key={pm.id}>
                        <td>
                          <div style={{ fontWeight: 500 }}>{pm.title}</div>
                          <div style={{ fontSize: 11.5, color: '#718096' }}>
                            {pm.machineCode} &middot; {pm.assignedTechnicianName || 'Unassigned'}
                          </div>
                        </td>
                        <td>{formatEnumLabel(pm.frequency)}</td>
                        <td style={{ whiteSpace: 'nowrap' }}>{formatDate(pm.nextMaintenanceDate)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : (
              <EmptyState title="No upcoming schedules" description="Schedule preventive maintenance to track inspections here." />
            )}
          </div>
        </div>

        <div className="col-12">
          <div className="fc-card">
            <div className="fc-card-header">
              <h3 className="fc-card-title">Recent Maintenance Activities</h3>
            </div>
            {data.recentActivities?.length ? (
              <div className="fc-table-wrap">
                <table className="fc-table">
                  <thead>
                    <tr>
                      <th>Machine</th>
                      <th>Event</th>
                      <th>Activity Summary</th>
                      <th>Performed By</th>
                      <th>Timestamp</th>
                    </tr>
                  </thead>
                  <tbody>
                    {data.recentActivities.map((act) => (
                      <tr key={act.id}>
                        <td><span className="fc-table-code">{act.machineCode}</span></td>
                        <td><StatusBadge value="ASSIGNED" label={formatEnumLabel(act.eventType)} dot={false} /></td>
                        <td>{act.summary}</td>
                        <td>{act.performedByName || act.technicianName || 'System'}</td>
                        <td style={{ whiteSpace: 'nowrap' }}>{formatDateTime(act.performedAt)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : (
              <EmptyState title="No recent activity" description="Maintenance actions and history events will appear here." />
            )}
          </div>
        </div>
      </div>
    </div>
  );
}

function TechnicianView({ data, onRefresh }) {
  return (
    <div>
      <div className="fc-page-header">
        <div>
          <h2 className="fc-page-title">Technician Dashboard</h2>
          <p className="fc-page-desc">
            Welcome, {data.technicianName}. Review your assigned maintenance tasks, deadlines, and recent work history.
          </p>
        </div>
        <div className="fc-page-actions">
          <button type="button" className="fc-btn fc-btn-secondary fc-btn-sm" onClick={onRefresh}>
            <FiRefreshCw size={14} /> Refresh
          </button>
          <Link to="/breakdowns" className="fc-btn fc-btn-primary fc-btn-sm">
            <FiAlertTriangle size={14} /> Report Breakdown
          </Link>
        </div>
      </div>

      <div className="fc-stat-grid">
        <StatCard label="My Assigned Tasks" value={data.totalAssignedTasks} icon={<FiTool />} tone="navy" />
        <StatCard label="Pending / Assigned" value={data.pendingTasks} icon={<FiClock />} tone="info" />
        <StatCard label="In Progress" value={data.inProgressTasks} icon={<FiAlertTriangle />} tone="warning" />
        <StatCard label="Completed Tasks" value={data.completedTasks} icon={<FiCheckCircle />} tone="success" />
      </div>

      <div className="row g-3">
        <div className="col-lg-5">
          <div className="fc-card h-100">
            <div className="fc-card-header">
              <h3 className="fc-card-title">My Task Breakdown</h3>
            </div>
            <div className="fc-card-body">
              <TaskStatusChart data={data.taskStatusDistribution} />
            </div>
          </div>
        </div>

        <div className="col-lg-7">
          <div className="fc-card h-100">
            <div className="fc-card-header">
              <h3 className="fc-card-title">Upcoming Deadlines</h3>
              <Link to="/maintenance-tasks" className="fc-btn fc-btn-ghost fc-btn-sm">Open tasks</Link>
            </div>
            {data.upcomingTasks?.length ? (
              <div className="fc-table-wrap">
                <table className="fc-table">
                  <thead>
                    <tr>
                      <th>Task</th>
                      <th>Machine</th>
                      <th>Priority</th>
                      <th>Status</th>
                      <th>Due Date</th>
                    </tr>
                  </thead>
                  <tbody>
                    {data.upcomingTasks.map((t) => (
                      <tr key={t.id}>
                        <td style={{ fontWeight: 500 }}>{t.taskTitle}</td>
                        <td><span className="fc-table-code">{t.machineCode}</span></td>
                        <td><StatusBadge value={t.priority} /></td>
                        <td><StatusBadge value={t.status} /></td>
                        <td style={{ whiteSpace: 'nowrap' }}>{formatDate(t.dueDate)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : (
              <EmptyState title="No active deadlines" description="You have no pending or in-progress maintenance tasks." />
            )}
          </div>
        </div>

        <div className="col-12">
          <div className="fc-card">
            <div className="fc-card-header">
              <h3 className="fc-card-title">Recent Work History</h3>
            </div>
            {data.recentWorkHistory?.length ? (
              <div className="fc-table-wrap">
                <table className="fc-table">
                  <thead>
                    <tr>
                      <th>Machine</th>
                      <th>Event</th>
                      <th>Summary</th>
                      <th>Date</th>
                    </tr>
                  </thead>
                  <tbody>
                    {data.recentWorkHistory.map((h) => (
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
            ) : (
              <EmptyState title="No history yet" description="Completed tasks and inspections will appear here." />
            )}
          </div>
        </div>
      </div>
    </div>
  );
}

export default function DashboardPage() {
  const { user } = useAuth();
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadDashboard = useCallback(async () => {
    if (!user?.role) return;
    setLoading(true);
    setError('');
    try {
      let res;
      if (user.role === 'ADMIN') res = await dashboardService.getAdmin();
      else if (user.role === 'MANAGER') res = await dashboardService.getManager();
      else res = await dashboardService.getTechnician();
      setData(res);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load dashboard data.'));
    } finally {
      setLoading(false);
    }
  }, [user?.role]);

  useEffect(() => {
    loadDashboard();
  }, [loadDashboard]);

  if (loading) return <LoadingState message="Loading operational dashboard..." />;
  if (error) return <ErrorState message={error} onRetry={loadDashboard} />;
  if (!data) return null;

  if (user?.role === 'TECHNICIAN') {
    return <TechnicianView data={data} onRefresh={loadDashboard} />;
  }
  return <AdminManagerView role={user?.role} data={data} onRefresh={loadDashboard} />;
}
