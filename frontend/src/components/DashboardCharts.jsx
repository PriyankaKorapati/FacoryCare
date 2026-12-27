import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Line,
  LineChart,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';

const MACHINE_STATUS_COLORS = {
  Working: '#23865B',
  'Under Maintenance': '#D99A25',
  Breakdown: '#D94848',
  Inactive: '#718096',
};

const TASK_STATUS_COLORS = {
  Pending: '#718096',
  Assigned: '#3273B9',
  'In Progress': '#D99A25',
  Completed: '#23865B',
  Cancelled: '#D94848',
};

const TOOLTIP_STYLE = {
  backgroundColor: '#FFFFFF',
  border: '1px solid #E3E8EF',
  borderRadius: '6px',
  fontSize: '12.5px',
  color: '#253247',
  boxShadow: '0 4px 12px rgba(23,43,77,0.08)',
};

export function MachineStatusChart({ data = [] }) {
  const nonZero = data.filter((d) => d.value > 0);
  if (nonZero.length === 0) {
    return (
      <div style={{ height: 250, display: 'flex', alignItems: 'center', justifyContent: 'center', color: '#718096', fontSize: 13 }}>
        No machine status data available.
      </div>
    );
  }

  return (
    <div style={{ width: '100%', height: 250 }}>
      <ResponsiveContainer width="100%" height="100%">
        <PieChart>
          <Pie
            data={nonZero}
            dataKey="value"
            nameKey="label"
            cx="50%"
            cy="46%"
            innerRadius={56}
            outerRadius={86}
            paddingAngle={2}
          >
            {nonZero.map((entry) => (
              <Cell key={entry.label} fill={MACHINE_STATUS_COLORS[entry.label] || '#3273B9'} />
            ))}
          </Pie>
          <Tooltip contentStyle={TOOLTIP_STYLE} />
          <Legend iconType="square" wrapperStyle={{ fontSize: 12, color: '#253247' }} />
        </PieChart>
      </ResponsiveContainer>
    </div>
  );
}

export function MonthlyBreakdownChart({ data = [] }) {
  return (
    <div style={{ width: '100%', height: 250 }}>
      <ResponsiveContainer width="100%" height="100%">
        <LineChart data={data} margin={{ top: 10, right: 16, left: -12, bottom: 0 }}>
          <CartesianGrid strokeDasharray="3 3" stroke="#E3E8EF" />
          <XAxis dataKey="label" tick={{ fontSize: 11.5, fill: '#718096' }} axisLine={{ stroke: '#E3E8EF' }} />
          <YAxis allowDecimals={false} tick={{ fontSize: 11.5, fill: '#718096' }} axisLine={{ stroke: '#E3E8EF' }} />
          <Tooltip contentStyle={TOOLTIP_STYLE} />
          <Line
            type="monotone"
            dataKey="value"
            name="Breakdowns"
            stroke="#D94848"
            strokeWidth={2.5}
            dot={{ r: 4, fill: '#D94848', stroke: '#FFFFFF', strokeWidth: 2 }}
            activeDot={{ r: 6 }}
          />
        </LineChart>
      </ResponsiveContainer>
    </div>
  );
}

export function TaskStatusChart({ data = [] }) {
  return (
    <div style={{ width: '100%', height: 250 }}>
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={data} margin={{ top: 10, right: 16, left: -12, bottom: 0 }}>
          <CartesianGrid strokeDasharray="3 3" stroke="#E3E8EF" vertical={false} />
          <XAxis dataKey="label" tick={{ fontSize: 11.5, fill: '#718096' }} axisLine={{ stroke: '#E3E8EF' }} />
          <YAxis allowDecimals={false} tick={{ fontSize: 11.5, fill: '#718096' }} axisLine={{ stroke: '#E3E8EF' }} />
          <Tooltip contentStyle={TOOLTIP_STYLE} />
          <Bar dataKey="value" name="Tasks" radius={[4, 4, 0, 0]} maxBarSize={42}>
            {data.map((entry) => (
              <Cell key={entry.label} fill={TASK_STATUS_COLORS[entry.label] || '#3273B9'} />
            ))}
          </Bar>
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}

export function TechnicianWorkloadChart({ data = [] }) {
  if (data.length === 0) {
    return (
      <div style={{ height: 250, display: 'flex', alignItems: 'center', justifyContent: 'center', color: '#718096', fontSize: 13 }}>
        No active technicians recorded yet.
      </div>
    );
  }

  return (
    <div style={{ width: '100%', height: 250 }}>
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={data} margin={{ top: 10, right: 16, left: -12, bottom: 0 }}>
          <CartesianGrid strokeDasharray="3 3" stroke="#E3E8EF" vertical={false} />
          <XAxis dataKey="technicianName" tick={{ fontSize: 11.5, fill: '#718096' }} axisLine={{ stroke: '#E3E8EF' }} />
          <YAxis allowDecimals={false} tick={{ fontSize: 11.5, fill: '#718096' }} axisLine={{ stroke: '#E3E8EF' }} />
          <Tooltip contentStyle={TOOLTIP_STYLE} />
          <Legend iconType="square" wrapperStyle={{ fontSize: 12 }} />
          <Bar dataKey="activeTasks" name="Active Tasks" fill="#E58A27" radius={[4, 4, 0, 0]} maxBarSize={28} />
          <Bar dataKey="completedTasks" name="Completed" fill="#23865B" radius={[4, 4, 0, 0]} maxBarSize={28} />
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}
