import { useCallback, useEffect, useState } from 'react';
import { FiBell, FiCheck, FiCheckCircle } from 'react-icons/fi';
import { useNavigate } from 'react-router-dom';
import { notificationService } from '../services';
import { useToast } from '../context/ToastContext';
import StatusBadge from '../components/StatusBadge';
import { EmptyState, ErrorState, LoadingState } from '../components/States';
import { extractApiError, formatDateTime, formatEnumLabel } from '../utils/formatters';

export default function NotificationsPage() {
  const toast = useToast();
  const navigate = useNavigate();

  const [unreadOnly, setUnreadOnly] = useState(false);
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const list = await notificationService.list(unreadOnly);
      setItems(list || []);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load notifications.'));
    } finally {
      setLoading(false);
    }
  }, [unreadOnly]);

  useEffect(() => {
    load();
  }, [load]);

  const markRead = async (n) => {
    try {
      await notificationService.markRead(n.id);
      setItems((prev) =>
        unreadOnly ? prev.filter((item) => item.id !== n.id) : prev.map((item) => (item.id === n.id ? { ...item, read: true } : item))
      );
    } catch (err) {
      toast.error(extractApiError(err, 'Could not mark notification as read.'));
    }
  };

  const markAllRead = async () => {
    try {
      await notificationService.markAllRead();
      toast.success('All notifications marked as read.');
      load();
    } catch (err) {
      toast.error(extractApiError(err, 'Failed to update notifications.'));
    }
  };

  const openRef = (n) => {
    if (n.referenceType === 'BREAKDOWN') navigate('/breakdowns');
    else if (n.referenceType === 'TASK') navigate('/maintenance-tasks');
    else if (n.referenceType === 'PREVENTIVE') navigate('/preventive-maintenance');
  };

  return (
    <div>
      <div className="fc-page-header">
        <div>
          <h2 className="fc-page-title">Notifications</h2>
          <p className="fc-page-desc">
            Stay informed about breakdowns, task assignments, updates, and preventive schedules.
          </p>
        </div>
        <div className="fc-page-actions">
          <button type="button" className="fc-btn fc-btn-secondary fc-btn-sm" onClick={markAllRead}>
            <FiCheckCircle size={14} /> Mark All Read
          </button>
        </div>
      </div>

      <div className="fc-card">
        <div className="fc-tabs">
          <button type="button" className={`fc-tab ${!unreadOnly ? 'active' : ''}`} onClick={() => setUnreadOnly(false)}>
            All Notifications
          </button>
          <button type="button" className={`fc-tab ${unreadOnly ? 'active' : ''}`} onClick={() => setUnreadOnly(true)}>
            Unread Only
          </button>
        </div>

        {loading ? (
          <LoadingState message="Loading notifications..." />
        ) : error ? (
          <ErrorState message={error} onRetry={load} />
        ) : items.length === 0 ? (
          <EmptyState
            icon={<FiBell />}
            title={unreadOnly ? 'All caught up' : 'No notifications'}
            description={unreadOnly ? 'You have no unread alerts right now.' : 'Operational notifications will appear here.'}
          />
        ) : (
          <div>
            {items.map((n) => (
              <div
                key={n.id}
                style={{
                  padding: '14px 18px',
                  borderBottom: '1px solid #E3E8EF',
                  backgroundColor: n.read ? '#FFFFFF' : '#F4F8FD',
                  borderLeft: n.read ? '3px solid transparent' : '3px solid #3273B9',
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'flex-start',
                  gap: 14,
                  flexWrap: 'wrap',
                }}
              >
                <div style={{ flex: 1, minWidth: 220 }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 4, flexWrap: 'wrap' }}>
                    <StatusBadge
                      value={n.type === 'CRITICAL_BREAKDOWN' || n.type === 'PREVENTIVE_OVERDUE' ? 'CRITICAL' : 'ASSIGNED'}
                      label={formatEnumLabel(n.type)}
                      dot={false}
                    />
                    <span style={{ fontWeight: 600, color: '#172B4D', fontSize: 13.5 }}>{n.title}</span>
                  </div>
                  <p style={{ margin: '0 0 4px', fontSize: 13, color: '#253247' }}>{n.message}</p>
                  <span style={{ fontSize: 11.5, color: '#718096' }}>{formatDateTime(n.createdAt)}</span>
                </div>
                <div style={{ display: 'flex', gap: 6 }}>
                  {n.referenceType && (
                    <button type="button" className="fc-btn fc-btn-secondary fc-btn-sm" onClick={() => openRef(n)}>
                      Open
                    </button>
                  )}
                  {!n.read && (
                    <button type="button" className="fc-btn fc-btn-ghost fc-btn-sm" onClick={() => markRead(n)}>
                      <FiCheck size={14} /> Mark Read
                    </button>
                  )}
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
