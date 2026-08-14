import { useNotifications } from '../context/NotificationContext';
import LoadingSpinner from '../components/common/LoadingSpinner';
import EmptyState from '../components/common/EmptyState';

const Notifications = () => {
  const { notifications, loading, markAsRead } = useNotifications();

  const formatDate = (date) =>
    new Date(date).toLocaleString('en-US', {
      month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit',
    });

  return (
    <div className="mx-auto w-full max-w-3xl px-4 py-10 sm:px-6 lg:px-10">
      <div className="mb-8">
        <h1 className="text-2xl font-bold sm:text-3xl">Notifications</h1>
        <p className="mt-1" style={{ color: 'var(--color-ink-muted)' }}>
          Booking, ticket, and comment updates
        </p>
      </div>

      {loading ? (
        <LoadingSpinner />
      ) : notifications.length === 0 ? (
        <EmptyState message="You're all caught up. No notifications yet." />
      ) : (
        <div className="space-y-3">
          {notifications.map((n) => (
            <div
              key={n.id}
              className="card status-rail flex items-start justify-between gap-4"
              style={{ '--rail-color': n.read ? 'var(--color-border-strong)' : 'var(--color-primary)' }}
            >
              <div className="min-w-0">
                <p className="text-sm">{n.message}</p>
                <p className="mt-1 text-xs" style={{ color: 'var(--color-ink-faint)' }}>
                  {n.type} • {formatDate(n.createdAt)}
                </p>
              </div>
              {!n.read && (
                <button onClick={() => markAsRead(n.id)} className="btn btn-secondary shrink-0 text-xs">
                  Mark as read
                </button>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
};

export default Notifications;