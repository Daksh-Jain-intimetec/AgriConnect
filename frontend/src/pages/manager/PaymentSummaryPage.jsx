import { useState } from 'react';
import { useAuth } from '../../auth/AuthContext.jsx';
import CentrePicker from '../../components/CentrePicker.jsx';
import DataTable from '../../components/DataTable.jsx';
import FormField from '../../components/FormField.jsx';
import { ErrorMessage, Success } from '../../components/PageState.jsx';
import Pagination from '../../components/Pagination.jsx';
import StatusBadge, { humanise } from '../../components/StatusBadge.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { formatDateTime, rupees } from '../../utils/format.js';
import { PaymentHistory } from '../farmer/PaymentsPage.jsx';

const STATUSES = ['PENDING', 'PROCESSING', 'COMPLETED', 'FAILED', 'ON_HOLD'];

/** A fresh key for each status change, so a double click or a retried request is applied once (FR-9.5). */
export function newRequestKey() {
  const bytes = new Uint8Array(12);
  globalThis.crypto.getRandomValues(bytes);
  return 'ui-' + Array.from(bytes, (b) => b.toString(16).padStart(2, '0')).join('');
}

/** Payment totals and status updates at a centre (FR-9.3, FR-11.3). */
export default function PaymentSummaryPage() {
  return (
    <>
      <h1>Payment summary</h1>
      <p className="state state--info">Payments are simulated. Updating a status records it for the farmer and the audit log; no money moves.</p>
      <CentrePicker>{(centre) => <CentrePayments key={centre.id} centre={centre} />}</CentrePicker>
    </>
  );
}

function CentrePayments({ centre }) {
  const [page, setPage] = useState(0);
  const [status, setStatus] = useState('');
  const [openId, setOpenId] = useState(null);
  const list = useApiData(`/api/centres/${centre.id}/payments`, { page, size: 20, status: status || undefined });
  const totals = list.data?.totals ?? {};
  return (
    <>
      <div className="cards">
        {STATUSES.map((s) => (
          <section key={s} className="card">
            <h2>{humanise(s)}</h2>
            <p className="metric">
              <strong>{totals[s]?.count ?? 0}</strong>
            </p>
            <p className="field__hint">{rupees(totals[s]?.amount ?? 0)}</p>
          </section>
        ))}
      </div>
      {list.data && !list.data.canUpdate && (
        <p className="field__hint">You can view payments here. An admin can give you permission to update them.</p>
      )}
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
        caption="Payments"
        loading={list.loading}
        error={list.error}
        onRetry={list.reload}
        rows={list.data?.items}
        emptyText="No payments match."
        columns={[
          { key: 'reference', header: 'Reference' },
          { key: 'amount', header: 'Amount', render: (p) => rupees(p.amount) },
          { key: 'status', header: 'Status', render: (p) => <StatusBadge status={p.status} /> },
          { key: 'attempts', header: 'Attempts' },
          { key: 'updatedAt', header: 'Last update', render: (p) => formatDateTime(p.updatedAt) },
          {
            key: 'open',
            header: 'Details',
            render: (p) => (
              <button type="button" className="button button--link" onClick={() => setOpenId(p.id)}>
                Open <span className="visually-hidden">{p.reference}</span>
              </button>
            ),
          },
        ]}
      />
      <Pagination page={page} totalPages={list.data?.totalPages} onChange={setPage} />
      {openId && (
        <>
          <PaymentHistory key={`h-${openId}-${list.data?.items.find((p) => p.id === openId)?.status}`} paymentId={openId} />
          {list.data?.canUpdate && (
            <StatusUpdate key={openId} payment={list.data.items.find((p) => p.id === openId)} onDone={list.reload} />
          )}
        </>
      )}
    </>
  );
}

function StatusUpdate({ payment, onDone }) {
  const { api } = useAuth();
  const [target, setTarget] = useState('');
  const [note, setNote] = useState('');
  const [requestKey, setRequestKey] = useState(newRequestKey);
  const [errors, setErrors] = useState({});
  const [error, setError] = useState(null);
  const [message, setMessage] = useState(null);
  const [busy, setBusy] = useState(false);
  if (!payment || !payment.nextStatuses.length) return null;

  const submit = async (event) => {
    event.preventDefault();
    if (!target) {
      setErrors({ status: 'Choose the new status.' });
      return;
    }
    setBusy(true);
    setError(null);
    try {
      const result = await api.post(`/api/payments/${payment.id}/status`, { status: target, idempotencyKey: requestKey, note: note.trim() || null });
      setMessage(`Payment ${result.payment.reference} is now ${humanise(result.payment.status).toLowerCase()}.`);
      setRequestKey(newRequestKey());
      setTarget('');
      setNote('');
      onDone();
    } catch (e) {
      if (e.fieldErrors?.length) setErrors(e.fieldMessages());
      else setError(e);
    } finally {
      setBusy(false);
    }
  };

  return (
    <form className="panel" onSubmit={submit} noValidate aria-labelledby="update-payment">
      <h2 id="update-payment">Update {payment.reference}</h2>
      <Success>{message}</Success>
      <div className="grid-2">
        <FormField as="select" label="New status" name="status" value={target} error={errors.status} onChange={(e) => { setTarget(e.target.value); setErrors({}); }}>
          <option value="">Choose</option>
          {payment.nextStatuses.map((s) => (
            <option key={s} value={s}>
              {humanise(s)}
            </option>
          ))}
        </FormField>
        <FormField
          label={['FAILED', 'ON_HOLD'].includes(target) ? 'Note (required, the farmer sees it)' : 'Note (optional)'}
          name="note"
          value={note}
          maxLength={300}
          error={errors.note}
          onChange={(e) => setNote(e.target.value)}
        />
      </div>
      <ErrorMessage error={error} />
      <button type="submit" className="button" disabled={busy}>
        {busy ? 'Saving…' : 'Save status'}
      </button>
    </form>
  );
}
