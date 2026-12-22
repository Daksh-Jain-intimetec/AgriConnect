import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext.jsx';
import { Empty, ErrorMessage, Loading, Success } from '../../components/PageState.jsx';
import Pagination from '../../components/Pagination.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { formatDateTime } from '../../utils/format.js';
import { humanise } from '../../components/StatusBadge.jsx';

/** In-app notifications for any role (FR-10.1 to FR-10.3). */
export default function NotificationsPage() {
  const { api } = useAuth();
  const [page, setPage] = useState(0);
  const [unreadOnly, setUnreadOnly] = useState(false);
  const [message, setMessage] = useState(null);
  const [error, setError] = useState(null);
  const list = useApiData('/api/notifications/my', { page, size: 20, unreadOnly: unreadOnly || undefined });

  const markAll = async () => {
    setError(null);
    try {
      const result = await api.post('/api/notifications/read-all');
      setMessage(result.marked ? `Marked ${result.marked} as read.` : 'Everything was already read.');
      list.reload();
    } catch (e) {
      setError(e);
    }
  };

  const open = async (n) => {
    if (!n.read) {
      try {
        await api.post(`/api/notifications/${n.id}/read`);
        list.reload();
      } catch (e) {
        setError(e);
      }
    }
  };

  return (
    <>
      <h1>Notifications</h1>
      <div className="actions">
        <label className="checkbox">
          <input
            type="checkbox"
            checked={unreadOnly}
            onChange={(e) => {
              setUnreadOnly(e.target.checked);
              setPage(0);
            }}
          />{' '}
          Show unread only
        </label>
        <button type="button" className="button button--secondary" onClick={markAll}>
          Mark all as read
        </button>
      </div>
      <Success>{message}</Success>
      <ErrorMessage error={error} />
      {list.loading && !list.data ? (
        <Loading />
      ) : list.error ? (
        <ErrorMessage error={list.error} onRetry={list.reload} />
      ) : !list.data.items.length ? (
        <Empty>{unreadOnly ? 'No unread notifications.' : 'No notifications yet.'}</Empty>
      ) : (
        <ul className="notification-list">
          {list.data.items.map((n) => (
            <li key={n.id} className={`notification${n.read ? '' : ' notification--unread'}`}>
              <div>
                <span className="tag">{humanise(n.category)}</span>
                {!n.read && <span className="visually-hidden">Unread. </span>}
                <strong>{n.title}</strong>
                <p>{n.body}</p>
                <small>{formatDateTime(n.createdAt)}</small>
              </div>
              <div className="actions">
                {n.link && (
                  <Link to={n.link} onClick={() => open(n)}>
                    Open
                  </Link>
                )}
                {!n.read && (
                  <button type="button" className="button button--link" onClick={() => open(n)}>
                    Mark as read
                  </button>
                )}
              </div>
            </li>
          ))}
        </ul>
      )}
      <Pagination page={page} totalPages={list.data?.totalPages} onChange={setPage} />
    </>
  );
}
