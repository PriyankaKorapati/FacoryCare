import { formatEnumLabel } from '../utils/formatters';

const STATUS_VARIANTS = {
  // Machine status
  WORKING: 'success',
  BREAKDOWN: 'danger',
  UNDER_MAINTENANCE: 'warning',
  INACTIVE: 'neutral',

  // Breakdown status
  REPORTED: 'danger',
  ACKNOWLEDGED: 'warning',
  ASSIGNED: 'info',
  IN_PROGRESS: 'warning',
  RESOLVED: 'success',
  CLOSED: 'neutral',

  // Severity & Priority
  LOW: 'neutral',
  MEDIUM: 'info',
  HIGH: 'warning',
  CRITICAL: 'danger',

  // Task status
  PENDING: 'neutral',
  COMPLETED: 'success',
  CANCELLED: 'danger',

  // Technician availability & employment
  AVAILABLE: 'success',
  BUSY: 'warning',
  UNAVAILABLE: 'danger',
  ACTIVE: 'success',

  // Preventive maintenance
  SCHEDULED: 'info',
  OVERDUE: 'danger',

  // Roles
  ADMIN: 'navy',
  MANAGER: 'info',
  TECHNICIAN: 'neutral',
};

export default function StatusBadge({ value, label, dot = true }) {
  if (!value) return <span className="fc-badge fc-badge-neutral">—</span>;
  const variant = STATUS_VARIANTS[value] || 'neutral';
  const className =
    variant === 'navy'
      ? 'fc-badge'
      : `fc-badge fc-badge-${variant}`;

  const inlineStyle =
    variant === 'navy'
      ? { background: '#EBF0F6', color: '#172B4D', borderColor: '#C9D5E4' }
      : undefined;

  return (
    <span className={className} style={inlineStyle}>
      {dot && <span className="fc-badge-dot" aria-hidden="true" />}
      {label || formatEnumLabel(value)}
    </span>
  );
}
