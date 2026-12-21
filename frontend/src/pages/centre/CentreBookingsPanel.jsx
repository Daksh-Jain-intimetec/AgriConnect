import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext.jsx';
import DataTable from '../../components/DataTable.jsx';
import FormField from '../../components/FormField.jsx';
import Pagination from '../../components/Pagination.jsx';
import { ErrorMessage, Success } from '../../components/PageState.jsx';
import StatusBadge, { humanise } from '../../components/StatusBadge.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { formatDate, quantity, timeRange, todayIso } from '../../utils/format.js';
import { BOOKING_STATUSES } from '../farmer/MyBookingsPage.jsx';

/**
 * A centre's bookings with date, status and text filters (FR-5.8). In arrivals mode the date starts at today
 * and confirmed bookings get a Check in button (FR-6.1).
 */
export default function CentreBookingsPanel({ centre, arrivals = false }) {
  const { api } = useAuth();
  const [date, setDate] = useState(arrivals ? todayIso() : '');
  const [status, setStatus] = useState('');
  const [text, setText] = useState('');
  const [q, setQ] = useState('');
  const [page, setPage] = useState(0);
  const [message, setMessage] = useState(null);
  const [actionError, setActionError] = useState(null);
  const bookings = useApiData(`/api/centres/${centre.id}/bookings`, { date, status, q, page, size: 20 });

  const checkIn = async (booking) => {
    setMessage(null);
    setActionError(null);
    try {
      const row = await api.post(`/api/queue/check-in/${booking.id}`);
      setMessage(`${booking.farmer?.name ?? booking.reference} checked in. Token ${row.entry.number}.`);
      bookings.reload();
    } catch (error) {
      setActionError(error);
    }
  };

  return (
    <>
      <form
        className="grid-3"
        onSubmit={(e) => {
          e.preventDefault();
          setQ(text.trim());
          setPage(0);
        }}
      >
        <FormField label="Slot date" name="date" type="date" value={date} onChange={(e) => { setDate(e.target.value); setPage(0); }} />
        <FormField as="select" label="Status" name="status" value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }}>
          <option value="">All</option>
          {BOOKING_STATUSES.map((s) => (
            <option key={s} value={s}>
              {humanise(s)}
            </option>
          ))}
        </FormField>
        <FormField
          label="Reference, farmer name or mobile"
          name="q"
          value={text}
          onChange={(e) => setText(e.target.value)}
        />
        <div className="actions">
          <button type="submit" className="button button--secondary">
            Search
          </button>
        </div>
      </form>
      <Success>{message}</Success>
      <ErrorMessage error={actionError} />
      <DataTable
        caption={arrivals ? 'Expected arrivals' : `Bookings at ${centre.name}`}
        loading={bookings.loading}
        error={bookings.error}
        onRetry={bookings.reload}
        rows={bookings.data?.items}
        emptyText={arrivals ? 'No bookings for this date.' : 'No bookings match these filters.'}
        columns={[
          { key: 'reference', header: 'Reference', render: (b) => <Link className="reference" to={`/centre/bookings/${b.id}`}>{b.reference}</Link> },
          { key: 'slot', header: 'Slot', render: (b) => `${formatDate(b.slotDate)}, ${timeRange(b.startTime, b.endTime)}` },
          { key: 'farmer', header: 'Farmer', render: (b) => (b.farmer ? `${b.farmer.name} (${b.farmer.mobile})` : '—') },
          { key: 'crop', header: 'Crop', render: (b) => `${b.crop.name}, ${quantity(b.declaredQuantity, b.crop.unit)}` },
          {
            key: 'status',
            header: 'Status',
            render: (b) => (
              <>
                <StatusBadge status={b.status} />
                {b.queue && <span className="tag">Token {b.queue.number}</span>}
              </>
            ),
          },
          ...(arrivals
            ? [
                {
                  key: 'actions',
                  header: 'Action',
                  render: (b) =>
                    b.status === 'CONFIRMED' && b.slotDate === todayIso() ? (
                      <button type="button" className="button button--secondary" onClick={() => checkIn(b)}>
                        Check in
                      </button>
                    ) : (
                      '—'
                    ),
                },
              ]
            : []),
        ]}
      />
      <Pagination page={page} totalPages={bookings.data?.totalPages} onChange={setPage} />
    </>
  );
}
