import { FiAlertCircle, FiInbox } from 'react-icons/fi';

export function LoadingState({ message = 'Loading data...' }) {
  return (
    <div className="fc-state-box" role="status" aria-live="polite">
      <div className="fc-spinner" aria-hidden="true" />
      <p style={{ margin: 0, fontSize: 13 }}>{message}</p>
    </div>
  );
}

export function ErrorState({ message = 'Failed to load data.', onRetry }) {
  return (
    <div className="fc-state-box" role="alert">
      <div className="fc-state-icon" style={{ color: '#D94848' }}>
        <FiAlertCircle />
      </div>
      <p className="fc-state-title">Unable to load content</p>
      <p style={{ margin: '0 0 12px', fontSize: 13 }}>{message}</p>
      {onRetry && (
        <button type="button" className="fc-btn fc-btn-secondary fc-btn-sm" onClick={onRetry}>
          Try again
        </button>
      )}
    </div>
  );
}

export function EmptyState({ icon, title = 'No records found', description, action }) {
  return (
    <div className="fc-state-box">
      <div className="fc-state-icon">{icon || <FiInbox />}</div>
      <p className="fc-state-title">{title}</p>
      {description && <p style={{ margin: '0 0 12px', fontSize: 13 }}>{description}</p>}
      {action}
    </div>
  );
}
