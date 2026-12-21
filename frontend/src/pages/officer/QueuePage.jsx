import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext.jsx';
import CentrePicker from '../../components/CentrePicker.jsx';
import DataTable from '../../components/DataTable.jsx';
import { ErrorMessage, Success } from '../../components/PageState.jsx';
import ReasonAction from '../../components/ReasonAction.jsx';
import StatusBadge from '../../components/StatusBadge.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { usePolling } from '../../hooks/usePolling.js';
import { formatDateTime, quantity, timeRange } from '../../utils/format.js';

export default function QueuePage() {
  return (
    <>
      <h1>Queue</h1>
      <CentrePicker>{(centre) => <CentreQueue key={centre.id} centre={centre} />}</CentrePicker>
    </>
  );
}

/** Today's tokens in order, with call next, start inspection and no-show (FR-6.5 to FR-6.7). */
export function CentreQueue({ centre, atCounterOnly = false }) {
  const { api } = useAuth();
  const queue = useApiData(`/api/centres/${centre.id}/queue`);
  const [message, setMessage] = useState(null);
  const [error, setError] = useState(null);
  usePolling(queue.reload, 15);

  const act = async (action) => {
    setMessage(null);
    setError(null);
    try {
      setMessage(await action());
      queue.reload();
    } catch (e) {
      setError(e);
      queue.reload();
    }
  };

  const rows = (queue.data ?? [])
    .filter((r) => !atCounterOnly || ['CALLED', 'IN_SERVICE'].includes(r.entry.status))
    .map((r) => ({ ...r, id: r.entry.id }));
  const waiting = (queue.data ?? []).filter((r) => r.entry.status === 'WAITING').length;

  return (
    <>
      {!atCounterOnly && (
        <div className="queue-bar">
          <p>
            <strong>{waiting}</strong> waiting
          </p>
          <button
            type="button"
            className="button"
            disabled={!waiting}
            onClick={() =>
              act(async () => {
                const row = await api.post(`/api/centres/${centre.id}/queue/call-next`);
                return `Token ${row.entry.number} called: ${row.booking.farmer?.name ?? row.booking.reference}.`;
              })
            }
          >
            Call next
          </button>
        </div>
      )}
      <Success>{message}</Success>
      <ErrorMessage error={error} />
      <p className="field__hint">Refreshes every 15 seconds.</p>
      <DataTable
        caption={atCounterOnly ? 'Farmers at the counter' : "Today's queue"}
        loading={queue.loading && !queue.data}
        error={queue.error}
        onRetry={queue.reload}
        rows={rows}
        emptyText={atCounterOnly ? 'No one is at the counter. Call the next token from the queue.' : 'No one has checked in yet today.'}
        columns={[
          { key: 'number', header: 'Token', render: (r) => <strong className="token token--small">{r.entry.number}</strong> },
          {
            key: 'farmer',
            header: 'Farmer',
            render: (r) => (
              <>
                {r.booking.farmer?.name ?? '—'}
                <br />
                <Link className="reference" to={`/centre/bookings/${r.booking.id}`}>{r.booking.reference}</Link>
              </>
            ),
          },
          {
            key: 'crop',
            header: 'Booked',
            render: (r) =>
              `${r.booking.crop.name}, ${quantity(r.booking.declaredQuantity, r.booking.crop.unit)} (${timeRange(r.booking.startTime, r.booking.endTime)})`,
          },
          { key: 'checkedIn', header: 'Checked in', render: (r) => formatDateTime(r.entry.checkedInAt) },
          { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.entry.status} /> },
          {
            key: 'actions',
            header: 'Actions',
            render: (r) => <QueueActions row={r} act={act} />,
          },
        ]}
      />
    </>
  );
}

function QueueActions({ row, act }) {
  const { api } = useAuth();
  const { entry, booking } = row;
  return (
    <div className="queue-actions">
      {entry.status === 'WAITING' && (
        <button
          type="button"
          className="button button--secondary"
          onClick={() => act(() => api.post(`/api/queue/${entry.id}/call`).then(() => `Token ${entry.number} called.`))}
        >
          Call
        </button>
      )}
      {entry.status === 'CALLED' && (
        <button
          type="button"
          className="button button--secondary"
          onClick={() => act(() => api.post(`/api/queue/${entry.id}/start`).then(() => `Token ${entry.number} is at the counter.`))}
        >
          Start
        </button>
      )}
      {['CALLED', 'IN_SERVICE'].includes(entry.status) && (
        <Link className="button" to={`/officer/inspections/${booking.id}`}>
          Inspect
        </Link>
      )}
      {['WAITING', 'CALLED'].includes(entry.status) && (
        <ReasonAction
          label="No-show"
          confirmLabel="Mark no-show"
          onConfirm={(reason) =>
            act(() => api.post(`/api/queue/${entry.id}/no-show`, { reason }).then(() => `Token ${entry.number} marked no-show.`))
          }
        />
      )}
    </div>
  );
}
