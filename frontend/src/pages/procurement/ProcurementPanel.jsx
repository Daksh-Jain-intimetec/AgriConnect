import { useState } from 'react';
import { useAuth } from '../../auth/AuthContext.jsx';
import FormField from '../../components/FormField.jsx';
import { ErrorMessage, Success } from '../../components/PageState.jsx';
import ReasonAction from '../../components/ReasonAction.jsx';
import StatusBadge, { humanise } from '../../components/StatusBadge.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { formatDate, formatDateTime, rupees } from '../../utils/format.js';

/**
 * Procurement and payment for one booking (FR-8, FR-9). Staff see prepare / approve / decline when the server
 * allows them; farmers see the outcome only.
 */
export default function ProcurementPanel({ bookingId, unit, onChanged }) {
  const outcome = useApiData(`/api/bookings/${bookingId}/procurement`);
  const [message, setMessage] = useState(null);
  if (outcome.loading && !outcome.data) return null;
  if (outcome.error) return <ErrorMessage error={outcome.error} onRetry={outcome.reload} />;
  const { procurement, payment, canPrepare, canDecide } = outcome.data;
  if (!procurement && !canPrepare) return null;

  const changed = (text) => {
    setMessage(text);
    outcome.reload();
    onChanged?.();
  };

  return (
    <section className="panel" aria-labelledby="procurement">
      <h2 id="procurement">Procurement and payment</h2>
      <Success>{message}</Success>
      {procurement ? <ProcurementSummary procurement={procurement} unit={unit} /> : null}
      {canPrepare && <PrepareForm bookingId={bookingId} onDone={changed} />}
      {canDecide && procurement && <DecisionForm procurement={procurement} onDone={changed} />}
      {payment && <PaymentSummary payment={payment} />}
    </section>
  );
}

export function ProcurementSummary({ procurement: p, unit }) {
  return (
    <>
      <p>
        <StatusBadge status={p.status === 'PENDING_APPROVAL' ? 'PENDING' : p.status} />{' '}
        {p.status === 'PENDING_APPROVAL' ? 'Waiting for the centre manager’s approval.' : `Decided ${formatDateTime(p.decidedAt)}.`}
      </p>
      <dl className="details">
        <dt>Accepted at inspection</dt>
        <dd>
          {p.acceptedQuantity} {unit ?? ''}
        </dd>
        <dt>Quantity {p.status === 'APPROVED' ? 'approved' : 'proposed'}</dt>
        <dd>
          {p.approvedQuantity} {unit ?? ''}
          {p.adjustmentReason && ` (${p.adjustmentReason})`}
        </dd>
        <dt>Rate</dt>
        <dd>
          {rupees(p.ratePerUnit)} per unit, rate in effect on {formatDate(p.procurementDate)}
        </dd>
        <dt>Gross amount</dt>
        <dd>{rupees(p.grossAmount)}</dd>
        {p.deductions.map((d) => (
          <FragmentRow key={d.code} label={`${d.label} (${d.type === 'PERCENT' ? `${d.value}%` : `${rupees(d.value)} per unit`})`} value={`− ${rupees(d.amount)}`} />
        ))}
        <dt>Net payable</dt>
        <dd>
          <strong>{rupees(p.netAmount)}</strong>
        </dd>
        {p.decisionReason && (
          <>
            <dt>Reason</dt>
            <dd>{p.decisionReason}</dd>
          </>
        )}
      </dl>
    </>
  );
}

function FragmentRow({ label, value }) {
  return (
    <>
      <dt>{label}</dt>
      <dd>{value}</dd>
    </>
  );
}

export function PaymentSummary({ payment: p }) {
  return (
    <div className="state state--info">
      <strong>Payment {p.reference}</strong>: <StatusBadge status={p.status} /> {rupees(p.amount)}.
      {p.transactionRef && ` Transaction ${p.transactionRef}.`} Payments are simulated in this version; no money moves.
    </div>
  );
}

function PrepareForm({ bookingId, onDone }) {
  const { api } = useAuth();
  const [qty, setQty] = useState('');
  const [reason, setReason] = useState('');
  const [errors, setErrors] = useState({});
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const submit = async (event) => {
    event.preventDefault();
    setBusy(true);
    setError(null);
    setErrors({});
    try {
      const result = await api.post('/api/procurements', {
        bookingId: Number(bookingId),
        approvedQuantity: qty.trim() || null,
        adjustmentReason: reason.trim() || null,
      });
      onDone(`Sent for approval: ${rupees(result.procurement.netAmount)} payable.`);
    } catch (e) {
      if (e.fieldErrors?.length) setErrors(e.fieldMessages());
      else setError(e);
    } finally {
      setBusy(false);
    }
  };
  return (
    <form onSubmit={submit} noValidate>
      <p>Prepare the procurement at today’s rate. Leave the quantity empty to use the accepted quantity.</p>
      <div className="grid-2">
        <FormField label="Quantity to procure (optional)" name="approvedQuantity" type="number" step="0.01" min="0.01" value={qty} error={errors.approvedQuantity} onChange={(e) => setQty(e.target.value)} />
        <FormField label="Reason for a lower quantity" name="adjustmentReason" value={reason} maxLength={300} error={errors.adjustmentReason} onChange={(e) => setReason(e.target.value)} />
      </div>
      <ErrorMessage error={error} />
      <button type="submit" className="button" disabled={busy}>
        {busy ? 'Sending…' : 'Send for approval'}
      </button>
    </form>
  );
}

function DecisionForm({ procurement, onDone }) {
  const { api } = useAuth();
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const approve = async () => {
    setBusy(true);
    setError(null);
    try {
      const result = await api.post(`/api/procurements/${procurement.id}/approve`, {});
      onDone(`Approved. Payment ${result.payment.reference} for ${rupees(result.payment.amount)} is pending.`);
    } catch (e) {
      setError(e);
    } finally {
      setBusy(false);
    }
  };
  return (
    <div className="actions">
      <ErrorMessage error={error} />
      <button type="button" className="button" disabled={busy} onClick={approve}>
        {busy ? 'Approving…' : 'Approve at today’s rate'}
      </button>
      <ReasonAction
        label="Decline"
        confirmLabel="Decline procurement"
        hint="The farmer sees this reason."
        onConfirm={(reason) =>
          api.post(`/api/procurements/${procurement.id}/decline`, { reason }).then(() => onDone('Procurement declined.'))
        }
      />
    </div>
  );
}

export { humanise };
