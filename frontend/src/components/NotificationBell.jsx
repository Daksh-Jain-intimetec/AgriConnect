import { Link } from 'react-router-dom';
import { useApiData } from '../hooks/useApiData.js';
import { usePolling } from '../hooks/usePolling.js';
import Icon from './Icon.jsx';

/** Unread count in the header, refreshed every minute (FR-10.3). */
export default function NotificationBell() {
  const count = useApiData('/api/notifications/unread-count');
  usePolling(count.reload, 60);
  const unread = count.data?.unread ?? 0;
  return (
    <Link to="/notifications" className="icon-button bell" aria-label={`Notifications, ${unread} unread`}>
      <Icon name="bell" />
      {unread > 0 && <span className="bell__count" aria-hidden="true">{unread > 99 ? '99+' : unread}</span>}
    </Link>
  );
}
