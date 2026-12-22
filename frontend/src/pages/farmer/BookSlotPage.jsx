import { useMemo, useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext.jsx';
import FormField from '../../components/FormField.jsx';
import { Empty, ErrorMessage, Loading } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { formatDate, quantity, rupees, timeRange, unitLabel, weekdayDate } from '../../utils/format.js';

export function validateBooking(slot, value) {
  if (!slot) return { slotId: 'Choose a slot.' };
  const n = Number(value);
  if (String(value ?? '').trim() === '') return { quantity: 'Quantity is required.' };
  if (!Number.isFinite(n) || n <= 0) return { quantity: 'Quantity must be greater than zero.' };
  if (!/^\d+(\.\d{1,2})?$/.test(String(value).trim())) return { quantity: 'Use at most two decimal places.' };
  if (n > Number(slot.remaining)) return { quantity: `Only ${slot.remaining} is left in this slot.` };
  return {};
}

/** Pick a centre, crop and slot, enter the quantity, and confirm (FR-5.1). */
export default function BookSlotPage() {
  const [params, setParams] = useSearchParams();
  const cropId = params.get('cropId') ?? '';
  const centreId = params.get('centreId') ?? '';
  const crops = useApiData('/api/crops');

  const set = (changes) => {
    const next = new URLSearchParams(params);
    Object.entries(changes).forEach(([k, v]) => (v ? next.set(k, v) : next.delete(k)));
    setParams(next, { replace: true });
  };

  return (
    <>
      <h1>Book a slot</h1>
      {crops.loading ? (
        <Loading />
      ) : crops.error ? (
        <ErrorMessage error={crops.error} onRetry={crops.reload} />
      ) : (
        <div className="grid-2">
          <FormField as="select" label="Crop" name="cropId" value={cropId} onChange={(e) => set({ cropId: e.target.value, centreId: '' })}>
            <option value="">Choose a crop</option>
            {crops.data.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </FormField>
          {cropId && <CentreSelect cropId={cropId} centreId={centreId} onChange={(id) => set({ centreId: id })} />}
        </div>
      )}
      {cropId && centreId ? (
        <SlotChooser
          key={`${centreId}-${cropId}`}
          centreId={centreId}
          cropId={cropId}
          initialSlotId={params.get('slotId') ?? ''}
          initialQuantity={params.get('quantity') ?? ''}
          assessmentId={params.get('assessmentId')}
          unit={crops.data?.find((c) => String(c.id) === cropId)?.unit}
        />
      ) : (
        <Empty>
          Choose a crop and a centre. The <Link to="/farmer/centres">centre directory</Link> shows rates and open slots
          for every centre.
        </Empty>
      )}
    </>
  );
}

function CentreSelect({ cropId, centreId, onChange }) {
  const centres = useApiData('/api/directory/centres', { cropId });
  if (centres.loading) return <Loading />;
  if (centres.error) return <ErrorMessage error={centres.error} onRetry={centres.reload} />;
  return (
    <FormField as="select" label="Centre" name="centreId" value={centreId} onChange={(e) => onChange(e.target.value)}>
      <option value="">{centres.data.length ? 'Choose a centre' : 'No centre accepts this crop now'}</option>
      {centres.data.map((c) => (
        <option key={c.centreId} value={c.centreId}>
          {c.name} ({c.district}){c.openSlots ? '' : ' – no open slots'}
        </option>
      ))}
    </FormField>
  );
}

function SlotChooser({ centreId, cropId, unit, initialSlotId = '', initialQuantity = '', assessmentId }) {
  const { api } = useAuth();
  const navigate = useNavigate();
  const slots = useApiData(`/api/directory/centres/${centreId}/slots`, { cropId });
  const [slotId, setSlotId] = useState(initialSlotId);
  const [qty, setQty] = useState(initialQuantity);
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  const byDate = useMemo(() => {
    const groups = new Map();
    (slots.data ?? []).forEach((s) => groups.set(s.date, [...(groups.get(s.date) ?? []), s]));
    return [...groups.entries()];
  }, [slots.data]);
  const slot = slots.data?.find((s) => String(s.slotId) === slotId);

  if (slots.loading) return <Loading />;
  if (slots.error) return <ErrorMessage error={slots.error} onRetry={slots.reload} />;
  if (!slots.data.length) return <Empty>This centre has no open slots in the next 30 days.</Empty>;

  const submit = async (event) => {
    event.preventDefault();
    const found = validateBooking(slot, qty);
    setErrors(found);
    if (Object.keys(found).length) return;
    setSubmitting(true);
    setFormError(null);
    try {
      const result = await api.post('/api/bookings', {
        slotId: slot.slotId,
        quantity: qty.trim(),
        assessmentId: assessmentId ? Number(assessmentId) : undefined,
      });
      navigate(`/farmer/bookings/${result.booking.id}`, { state: { justBooked: true } });
    } catch (error) {
      if (error.fieldErrors?.length) setErrors(error.fieldMessages());
      else setFormError(error);
      if (error.code === 'INSUFFICIENT_CAPACITY' || error.code === 'SLOT_CLOSED' || error.code === 'SLOT_FULL') slots.reload();
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <form className="panel" onSubmit={submit} noValidate>
      {assessmentId && (
        <p className="state state--info">
          Booking from your readiness check. The suggested slot is selected; you can still pick another.
        </p>
      )}
      <fieldset className="slot-picker" aria-describedby={errors.slotId ? 'slot-error' : undefined}>
        <legend>Choose a slot</legend>
        {byDate.map(([date, list]) => (
          <div key={date} className="slot-picker__day">
            <h3>{weekdayDate(date)}</h3>
            <div className="slot-picker__options">
              {list.map((s) => (
                <label key={s.slotId} className={`slot-option${String(s.slotId) === slotId ? ' slot-option--chosen' : ''}`}>
                  <input
                    type="radio"
                    name="slotId"
                    value={s.slotId}
                    checked={String(s.slotId) === slotId}
                    onChange={(e) => {
                      setSlotId(e.target.value);
                      setErrors({});
                    }}
                  />
                  <span className="slot-option__time">{timeRange(s.startTime, s.endTime)}</span>
                  <span>{quantity(s.remaining, unit)} free</span>
                  <span>{rupees(s.ratePerUnit)} per {unitLabel(unit)}</span>
                </label>
              ))}
            </div>
          </div>
        ))}
        {errors.slotId && (
          <p id="slot-error" className="field__error" role="alert">
            <span aria-hidden="true">⚠ </span>
            {errors.slotId}
          </p>
        )}
      </fieldset>
      <div className="grid-2">
        <FormField
          label={`Quantity you will bring${unit ? ` (${unitLabel(unit)}s)` : ''}`}
          name="quantity"
          type="number"
          min="0.01"
          step="0.01"
          inputMode="decimal"
          value={qty}
          error={errors.quantity}
          hint={slot ? `Up to ${slot.remaining} for this slot.` : undefined}
          onChange={(e) => {
            setQty(e.target.value);
            setErrors((x) => ({ ...x, quantity: undefined }));
          }}
        />
      </div>
      {slot && qty && !errors.quantity && Number(qty) > 0 && (
        <p className="state state--info">
          {formatDate(slot.date)}, {timeRange(slot.startTime, slot.endTime)}. Expected value at today’s listed rate:{' '}
          <strong>{rupees(Number(qty) * Number(slot.ratePerUnit))}</strong> before deductions and quality checks. The final
          amount depends on the accepted quantity after inspection.
        </p>
      )}
      <ErrorMessage error={formError} />
      <button type="submit" className="button" disabled={submitting}>
        {submitting ? 'Booking…' : 'Confirm booking'}
      </button>
    </form>
  );
}
