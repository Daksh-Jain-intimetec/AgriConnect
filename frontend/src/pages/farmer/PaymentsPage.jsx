import { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import DataTable from '../../components/DataTable.jsx';
import FormField from '../../components/FormField.jsx';
import { ErrorMessage, Loading } from '../../components/PageState.jsx';
import Pagination from '../../components/Pagination.jsx';
import StatusBadge, { humanise } from '../../components/StatusBadge.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { formatDateTime, rupees } from '../../utils/format.js';

const STATUSES = ['PENDING', 'PROCESSING', 'COMPLETED', 'FAILED', 'ON_HOLD'];

/** The farmer's payments and their history (FR-9.6). Payments are simulated in this version. */
export default function PaymentsPage() {
  const [params, setParams] = useSearchParams();
  const [page, setPage] = useState(0);
  const [status, setStatus] = useState('');
  const list = useApiData('/api/payments/my', { page, size: 20, status: status || undefined });
  const openId = params.get('open');

  return (
    <>
      <h1>Payments</h1>
      <p className="state state--info">Payments are simulated in this version. No money moves; the statuses show how a real payment would progress.</p>
      <div className="grid-2">
        <FormField as="select" label="Status" name="status" value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }}>
          <option value="">All</option>
          {STATUSES.map((s) => (
            <option key={s} value={s}>
              {humanise(s)}
            </option>
          ))}
        </FormField>
      </div>
      <DataTable
        caption="Your payments"
        loading={list.loading}
        error={list.error}
        onRetry={list.reload}
        rows={list.data?.items}
        emptyText="No payments yet."
        columns={[
          { key: 'reference', header: 'Reference' },
          { key: 'amount', header: 'Amount', render: (p) => rupees(p.amount) },
          { key: 'status', header: 'Status', render: (p) => <StatusBadge status={p.status} /> },
          { key: 'updatedAt', header: 'Last update', render: (p) => formatDateTime(p.updatedAt) },
          {
            key: 'open',
            header: 'History',
            render: (p) => (
              <button type="button" className="button button--link" onClick={() => setParams({ open: p.id })}>
                Show history <span className="visually-hidden">for {p.reference}</span>
              </button>
            ),
          },
        ]}
      />
      <Pagination page={page} totalPages={list.data?.totalPages} onChange={setPage} />
      {openId && <PaymentHistory key={openId} paymentId={openId} />}
    </>
  );
}

export function PaymentHistory({ paymentId }) {
  const detail = useApiData(`/api/payments/${paymentId}`);
  if (detail.loading) return <Loading />;
  if (detail.error) return <ErrorMessage error={detail.error} onRetry={detail.reload} />;
  const { payment, history } = detail.data;
  return (
    <section className="panel" aria-labelledby="payment-history">
      <h2 id="payment-history">Payment {payment.reference}</h2>
      <p>
        <StatusBadge status={payment.status} /> {rupees(payment.amount)}, {payment.attempts} attempt(s)
        {payment.transactionRef && `, simulated transaction ${payment.transactionRef}`}.
      </p>
      <ol className="timeline">
        {history.map((h, i) => (
          <li key={i}>
            {formatDateTime(h.changedAt)}: {h.fromStatus ? `${humanise(h.fromStatus)} → ` : ''}
            {humanise(h.toStatus)}
            {h.note && ` – ${h.note}`}
          </li>
        ))}
      </ol>
    </section>
  );
}
