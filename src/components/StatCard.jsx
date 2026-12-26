export default function StatCard({ label, value, hint, icon, tone = 'navy' }) {
  return (
    <div className="fc-stat-card">
      <div>
        <div className="fc-stat-label">{label}</div>
        <div className="fc-stat-value">{value ?? '0'}</div>
        {hint && <div className="fc-stat-hint">{hint}</div>}
      </div>
      {icon && (
        <div className={`fc-stat-icon ${tone}`} aria-hidden="true">
          {icon}
        </div>
      )}
    </div>
  );
}
