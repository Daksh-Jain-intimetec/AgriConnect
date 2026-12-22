import { useState } from 'react';
import { Link } from 'react-router-dom';
import DataTable from '../../components/DataTable.jsx';
import Pagination from '../../components/Pagination.jsx';
import StatusBadge from '../../components/StatusBadge.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { formatDate, rupees } from '../../utils/format.js';

/** Inspection and procurement outcomes for the farmer (FR-8.10). */
export default function ResultsPage() {
  const [page, setPage] = useState(0);
  const list = useApiData('/api/procurements/my', { page, size: 20 });
  return (
    <>
      <h1>Inspection and procurement</h1>
      <p>Each line shows what was procured from a booking and the amount payable. Open a booking for the full breakdown.</p>
      <DataTable
        caption="Your procurements"
        loading={list.loading}
        error={list.error}
        onRetry={list.reload}
        rows={list.data?.items.map((i) => ({ ...i, id: i.procurement.id }))}
        emptyText="Nothing procured yet. Outcomes appear here after your produce is inspected."
        columns={[
          {
            key: 'booking',
            header: 'Booking',
            render: (i) => (i.booking ? <Link to={`/farmer/bookings/${i.booking.id}`}>{i.booking.reference}</Link> : '—'),
          },
          { key: 'date', header: 'Date', render: (i) => formatDate(i.procurement.procurementDate) },
          { key: 'centre', header: 'Centre', render: (i) => i.booking?.centre.name ?? '—' },
          { key: 'qty', header: 'Quantity', render: (i) => `${i.procurement.approvedQuantity} ${i.booking?.crop.unit?.toLowerCase() ?? ''}` },
          { key: 'net', header: 'Net payable', render: (i) => rupees(i.procurement.netAmount) },
          { key: 'status', header: 'Status', render: (i) => <StatusBadge status={i.procurement.status === 'PENDING_APPROVAL' ? 'PENDING' : i.procurement.status} /> },
          { key: 'payment', header: 'Payment', render: (i) => (i.payment ? <StatusBadge status={i.payment.status} /> : '—') },
        ]}
      />
      <Pagination page={page} totalPages={list.data?.totalPages} onChange={setPage} />
    </>
  );
}
