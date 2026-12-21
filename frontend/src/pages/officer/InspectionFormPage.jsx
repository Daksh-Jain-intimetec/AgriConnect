import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext.jsx';
import FormField from '../../components/FormField.jsx';
import { ErrorMessage, Loading } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { quantity, timeRange, unitLabel } from '../../utils/format.js';
import BookingDetailPanel, { InspectionResult } from '../bookings/BookingDetailPanel.jsx';

const DECISIONS = [
  ['ACCEPTED', 'Accepted', 'All produce accepted.'],
  ['PARTIALLY_ACCEPTED', 'Partially accepted', 'Some produce accepted.'],
  ['REJECTED', 'Rejected', 'Nothing accepted.'],
];
const DECIMAL = /^\d+(\.\d{1,2})?$/;

/** Mirrors the server's inspection rules so the officer sees problems before submitting. */
export function validateInspection(values, parameters) {
  const errors = {};
  const actual = Number(values.actualQuantity);
  const accepted = Number(values.acceptedQuantity);
  if (!String(values.actualQuantity).trim()) errors.actualQuantity = 'Actual quantity is required.';
  else if (!DECIMAL.test(String(values.actualQuantity).trim()) || actual <= 0)
    errors.actualQuantity = 'Enter a quantity greater than zero, with at most two decimals.';
  if (!values.decision) errors.decision = 'Choose a decision.';
  if (!String(values.acceptedQuantity).trim()) errors.acceptedQuantity = 'Accepted quantity is required.';
  else if (!DECIMAL.test(String(values.acceptedQuantity).trim()))
    errors.acceptedQuantity = 'Enter a quantity with at most two decimals.';
  else if (!errors.actualQuantity && accepted > actual)
    errors.acceptedQuantity = 'Accepted quantity cannot be more than the actual quantity.';
  else if (!errors.actualQuantity && values.decision === 'ACCEPTED' && accepted !== actual)
    errors.acceptedQuantity = 'For Accepted, the accepted quantity must equal the actual quantity.';
  else if (!errors.actualQuantity && values.decision === 'PARTIALLY_ACCEPTED' && !(accepted > 0 && accepted < actual))
    errors.acceptedQuantity = 'For Partially accepted, accept more than zero but less than the actual quantity.';
  else if (values.decision === 'REJECTED' && accepted !== 0)
    errors.acceptedQuantity = 'For Rejected, the accepted quantity must be zero.';
  if (values.decision && values.decision !== 'ACCEPTED' && !values.remarks.trim())
    errors.remarks = 'Give a reason when the produce is not fully accepted.';
  parameters.forEach((p) => {
    const raw = String(values.observations[p.name] ?? '').trim();
    const key = `observations.${p.name}`;
    if (!raw) errors[key] = `${p.label} is required.`;
    else if (!Number.isFinite(Number(raw))) errors[key] = `${p.label} must be a number.`;
    else if (p.min !== null && p.min !== undefined && Number(raw) < Number(p.min)) errors[key] = `${p.label} must be at least ${p.min}.`;
    else if (p.max !== null && p.max !== undefined && Number(raw) > Number(p.max)) errors[key] = `${p.label} must be at most ${p.max}.`;
  });
  return errors;
}

export default function InspectionFormPage() {
  const { bookingId } = useParams();
  const detail = useApiData(`/api/bookings/${bookingId}`);
  const [saved, setSaved] = useState(null);

  if (detail.loading && !detail.data) return <Loading />;
  if (detail.error) return <ErrorMessage error={detail.error} onRetry={detail.reload} />;
  const { booking, actions } = detail.data;

  return (
    <>
      <p>
        <Link to="/officer/queue">← Queue</Link>
      </p>
      <h1>
        Inspection{booking.queue ? `, token ${booking.queue.number}` : ''}
      </h1>
      <p>
        {booking.farmer?.name} · {booking.reference} · {booking.crop.name}, declared{' '}
        {quantity(booking.declaredQuantity, booking.crop.unit)} · {timeRange(booking.startTime, booking.endTime)}
      </p>
      {saved ? (
        <>
          <p className="state state--success" role="status">
            ✓ Inspection recorded. The farmer can now see the result.
          </p>
          <InspectionResult inspection={saved} crop={booking.crop} />
          <p className="actions">
            <Link className="button" to="/officer/queue">
              Back to queue
            </Link>
          </p>
        </>
      ) : actions.canInspect ? (
        <InspectionForm booking={booking} onSaved={setSaved} />
      ) : (
        <>
          <p className="state state--error" role="alert">
            ⚠ This booking cannot be inspected now. It must be checked in and its token called to the counter.
          </p>
          <BookingDetailPanel detail={detail.data} showFarmer />
        </>
      )}
    </>
  );
}

function InspectionForm({ booking, onSaved }) {
  const { api } = useAuth();
  const parameters = booking.crop.qualityParameters ?? [];
  const unit = unitLabel(booking.crop.unit);
  const [values, setValues] = useState({
    actualQuantity: '',
    acceptedQuantity: '',
    decision: '',
    grade: '',
    remarks: '',
    observations: {},
  });
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  const change = (name, value) => {
    setValues((v) => {
      const next = { ...v, [name]: value };
      // Keep accepted quantity in step with decisions that fix it.
      if (name === 'decision' || name === 'actualQuantity') {
        if (next.decision === 'ACCEPTED') next.acceptedQuantity = next.actualQuantity;
        if (next.decision === 'REJECTED') next.acceptedQuantity = '0';
      }
      return next;
    });
    setErrors((e) => ({ ...e, [name]: undefined }));
  };

  const submit = async (event) => {
    event.preventDefault();
    const found = validateInspection(values, parameters);
    setErrors(found);
    if (Object.values(found).some(Boolean)) return;
    setSubmitting(true);
    setFormError(null);
    try {
      const observations = Object.fromEntries(parameters.map((p) => [p.name, values.observations[p.name].trim()]));
      onSaved(
        await api.post('/api/inspections', {
          bookingId: booking.id,
          actualQuantity: values.actualQuantity.trim(),
          acceptedQuantity: values.acceptedQuantity.trim(),
          observations,
          grade: values.grade,
          decision: values.decision,
          remarks: values.remarks,
        }),
      );
    } catch (error) {
      if (error.fieldErrors?.length) setErrors(error.fieldMessages());
      else setFormError(error);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <form className="panel" onSubmit={submit} noValidate>
      <div className="grid-2">
        <FormField
          label={`Actual quantity weighed (${unit}s)`}
          name="actualQuantity"
          type="number"
          min="0.01"
          step="0.01"
          inputMode="decimal"
          value={values.actualQuantity}
          error={errors.actualQuantity}
          hint={`Declared: ${booking.declaredQuantity}`}
          onChange={(e) => change('actualQuantity', e.target.value)}
        />
      </div>
      <fieldset className="choice-group">
        <legend>Decision</legend>
        {DECISIONS.map(([value, label, help]) => (
          <label key={value} className="checkbox">
            <input
              type="radio"
              name="decision"
              value={value}
              checked={values.decision === value}
              onChange={(e) => change('decision', e.target.value)}
            />
            <span>
              <strong>{label}</strong> <span className="field__hint">{help}</span>
            </span>
          </label>
        ))}
        {errors.decision && (
          <p className="field__error" role="alert">
            <span aria-hidden="true">⚠ </span>
            {errors.decision}
          </p>
        )}
      </fieldset>
      <div className="grid-2">
        <FormField
          label={`Accepted quantity (${unit}s)`}
          name="acceptedQuantity"
          type="number"
          min="0"
          step="0.01"
          inputMode="decimal"
          value={values.acceptedQuantity}
          readOnly={values.decision === 'ACCEPTED' || values.decision === 'REJECTED'}
          error={errors.acceptedQuantity}
          onChange={(e) => change('acceptedQuantity', e.target.value)}
        />
        <FormField label="Grade (optional)" name="grade" maxLength={20} value={values.grade} error={errors.grade} onChange={(e) => change('grade', e.target.value)} />
      </div>
      {parameters.length > 0 && (
        <fieldset className="choice-group">
          <legend>Quality observations</legend>
          <div className="grid-3">
            {parameters.map((p) => (
              <FormField
                key={p.name}
                label={`${p.label}${p.unit ? ` (${p.unit})` : ''}`}
                name={`observations.${p.name}`}
                type="number"
                step="any"
                inputMode="decimal"
                min={p.min ?? undefined}
                max={p.max ?? undefined}
                hint={p.min !== null && p.max !== null ? `Between ${p.min} and ${p.max}` : undefined}
                value={values.observations[p.name] ?? ''}
                error={errors[`observations.${p.name}`]}
                onChange={(e) => {
                  const value = e.target.value;
                  setValues((v) => ({ ...v, observations: { ...v.observations, [p.name]: value } }));
                  setErrors((x) => ({ ...x, [`observations.${p.name}`]: undefined }));
                }}
              />
            ))}
          </div>
        </fieldset>
      )}
      <FormField
        as="textarea"
        label={values.decision && values.decision !== 'ACCEPTED' ? 'Remarks' : 'Remarks (optional)'}
        name="remarks"
        rows={3}
        maxLength={500}
        value={values.remarks}
        error={errors.remarks}
        hint="The farmer sees these remarks."
        onChange={(e) => change('remarks', e.target.value)}
      />
      <ErrorMessage error={formError} />
      <p className="field__hint">An inspection cannot be changed after it is recorded.</p>
      <button type="submit" className="button" disabled={submitting}>
        {submitting ? 'Saving…' : 'Record inspection'}
      </button>
    </form>
  );
}
