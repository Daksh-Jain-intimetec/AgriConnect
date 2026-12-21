import { useState } from 'react';
import { Link } from 'react-router-dom';
import DataTable from '../../components/DataTable.jsx';
import FormField from '../../components/FormField.jsx';
import Pagination from '../../components/Pagination.jsx';
import StatusBadge, { humanise } from '../../components/StatusBadge.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { formatDate, quantity, timeRange } from '../../utils/format.js';

export const BOOKING_STATUSES = ['CONFIRMED', 'CHECKED_IN', 'INSPECTED', 'COMPLETED', 'CANCELLED', 'NO_SHOW'];

/** The farmer's current and past bookings (FR-5.4). */
export default function MyBookingsPage() {
  const [status, setStatus] = useState('');
  const [page, setPage] = useState(0);
  const bookings = useApiData('/api/bookings/my', { status, page, size: 10 });

  return (
    <>
      <h1>My bookings</h1>
      <p className="actions">
        <Link className="button" to="/farmer/book">
          Book a slot
        </Link>
      </p>
      <div className="grid-3">
        <FormField
          as="select"
          label="Status"
          name="status"
          value={status}
          onChange={(e) => {
            setStatus(e.target.value);
            setPage(0);
          }}
        >
          <option value="">All</option>
          {BOOKING_STATUSES.map((s) => (
            <option key={s} value={s}>
              {humanise(s)}
            </option>
          ))}
        </FormField>
      </div>
      <DataTable
        caption="Your bookings"
        loading={bookings.loading}
        error={bookings.error}
        onRetry={bookings.reload}
        rows={bookings.data?.items}
        emptyText="No bookings yet."
        columns={[
          { key: 'reference', header: 'Reference', render: (b) => <Link className="reference" to={`/farmer/bookings/${b.id}`}>{b.reference}</Link> },
          { key: 'slot', header: 'Slot', render: (b) => `${formatDate(b.slotDate)}, ${timeRange(b.startTime, b.endTime)}` },
          { key: 'centre', header: 'Centre', render: (b) => b.centre.name },
          { key: 'crop', header: 'Crop', render: (b) => `${b.crop.name}, ${quantity(b.declaredQuantity, b.crop.unit)}` },
          {
            key: 'status',
            header: 'Status',
            render: (b) => (
              <>
                <StatusBadge status={b.status} />
                {b.queue && b.status === 'CHECKED_IN' && <span className="tag">Token {b.queue.number}</span>}
              </>
            ),
          },
        ]}
      />
      <Pagination page={page} totalPages={bookings.data?.totalPages} onChange={setPage} />
    </>
  );
}
