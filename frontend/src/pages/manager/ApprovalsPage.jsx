import { useState } from 'react';
import { Link } from 'react-router-dom';
import CentrePicker from '../../components/CentrePicker.jsx';
import DataTable from '../../components/DataTable.jsx';
import Pagination from '../../components/Pagination.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { formatDate, rupees, timeRange } from '../../utils/format.js';

/** Procurements waiting for a decision, and inspected bookings not yet sent for approval (FR-8.8). */
export default function ApprovalsPage() {
  return (
    <>
      <h1>Procurement approvals</h1>
      <p>Open a booking to see the inspection, the amount breakdown and the approve or decline buttons.</p>
      <CentrePicker>
        {(centre) => (
          <div key={centre.id}>
            <PendingApprovals centre={centre} />
            <AwaitingPreparation centre={centre} />
          </div>
        )}
      </CentrePicker>
    </>
  );
}

function PendingApprovals({ centre }) {
  const [page, setPage] = useState(0);
  const list = useApiData(`/api/centres/${centre.id}/procurements`, { status: 'PENDING_APPROVAL', page, size: 20 });
  return (
    <section className="panel" aria-labelledby="pending-approval">
      <h2 id="pending-approval">Waiting for approval</h2>
      <DataTable
        caption="Procurements waiting for approval"
        loading={list.loading}
        error={list.error}
        onRetry={list.reload}
        rows={list.data?.items.map((i) => ({ ...i, id: i.procurement.id }))}
        emptyText="Nothing is waiting for approval."
        columns={[
          { key: 'ref', header: 'Booking', render: (i) => <Link to={`/centre/bookings/${i.booking.id}`}>{i.booking.reference}</Link> },
          { key: 'farmer', header: 'Farmer', render: (i) => i.booking.farmer?.name ?? '—' },
          { key: 'crop', header: 'Crop', render: (i) => i.booking.crop.name },
          { key: 'qty', header: 'Quantity', render: (i) => i.procurement.approvedQuantity },
          { key: 'net', header: 'Net payable', render: (i) => rupees(i.procurement.netAmount) },
          { key: 'date', header: 'Prepared', render: (i) => formatDate(i.procurement.procurementDate) },
        ]}
      />
      <Pagination page={page} totalPages={list.data?.totalPages} onChange={setPage} />
    </section>
  );
}

function AwaitingPreparation({ centre }) {
  const [page, setPage] = useState(0);
  const list = useApiData(`/api/centres/${centre.id}/procurements/awaiting`, { page, size: 20 });
  return (
    <section className="panel" aria-labelledby="awaiting">
      <h2 id="awaiting">Inspected, not yet sent for approval</h2>
      <DataTable
        caption="Inspected bookings without a procurement"
        loading={list.loading}
        error={list.error}
        onRetry={list.reload}
        rows={list.data?.items}
        emptyText="Every accepted inspection has been sent for approval."
        columns={[
          { key: 'reference', header: 'Booking', render: (b) => <Link to={`/centre/bookings/${b.id}`}>{b.reference}</Link> },
          { key: 'farmer', header: 'Farmer', render: (b) => b.farmer?.name ?? '—' },
          { key: 'slot', header: 'Slot', render: (b) => `${formatDate(b.slotDate)} ${timeRange(b.startTime, b.endTime)}` },
          { key: 'accepted', header: 'Accepted', render: (b) => b.inspection?.acceptedQuantity ?? '—' },
        ]}
      />
      <Pagination page={page} totalPages={list.data?.totalPages} onChange={setPage} />
    </section>
  );
}
