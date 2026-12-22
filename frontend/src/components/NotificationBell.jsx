import { Link } from 'react-router-dom';
import { useApiData } from '../hooks/useApiData.js';
import { usePolling } from '../hooks/usePolling.js';

/** Unread count in the header, refreshed every minute (FR-10.3). */
export default function NotificationBell() {
  const count = useApiData('/api/notifications/unread-count');
  usePolling(count.reload, 60);
  const unread = count.data?.unread ?? 0;
  return (
    <Link to="/notifications" className="bell" aria-label={`Notifications, ${unread} unread`}>
      <span aria-hidden="true">🔔</span>
      {unread > 0 && <span className="bell__count" aria-hidden="true">{unread > 99 ? '99+' : unread}</span>}
    </Link>
  );
}
