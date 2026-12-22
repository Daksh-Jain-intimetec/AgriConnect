import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext.jsx';
import FormField from '../../components/FormField.jsx';
import { Empty, ErrorMessage, Loading } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { formatDateTime } from '../../utils/format.js';
import { AiTag, BandBadge } from '../advisor/advisorFormat.jsx';

export function validateReadiness(form, options) {
  const errors = {};
  const decimal = /^\d+(\.\d{1,2})?$/;
  if (!form.centreId) errors.centreId = 'Choose a centre.';
  const m = String(form.moisturePercent ?? '').trim();
  if (!m) errors.moisturePercent = 'Moisture is required.';
  else if (!decimal.test(m)) errors.moisturePercent = 'Enter a number with at most two decimals.';
  else if (options && (Number(m) < Number(options.moistureMin) || Number(m) > Number(options.moistureMax)))
    errors.moisturePercent = `Enter a value between ${options.moistureMin} and ${options.moistureMax}.`;
  const d = String(form.daysSinceHarvest ?? '').trim();
  if (!d) errors.daysSinceHarvest = 'Days since harvest is required.';
  else if (!/^\d+$/.test(d)) errors.daysSinceHarvest = 'Enter whole days.';
  else if (options?.maxDaysSinceHarvest && Number(d) > options.maxDaysSinceHarvest)
    errors.daysSinceHarvest = `Enter at most ${options.maxDaysSinceHarvest} days.`;
  if (!form.storageCondition) errors.storageCondition = 'Choose how the produce is stored.';
  const q = String(form.quantity ?? '').trim();
  if (!q) errors.quantity = 'Quantity is required.';
  else if (!decimal.test(q) || Number(q) <= 0) errors.quantity = 'Enter a quantity greater than zero.';
  return errors;
}

/**
 * Readiness check (FR-13.1 to FR-13.3). The advisor gives an estimate and suggests slots; it never books, and the
 * farmer can always book a slot themselves.
 */
export default function ReadinessPage() {
  const crops = useApiData('/api/crops');
  const history = useApiData('/api/readiness/assessments/my', { size: 5 });
  const [cropId, setCropId] = useState('');

  return (
    <>
      <h1>Readiness check</h1>
      <p>
        Enter a few details about your produce. You get an estimate of how likely it is to be accepted, what would help,
        and the slots that suit it best. This is advice only: the officer’s inspection decides.
      </p>
      {crops.loading ? (
        <Loading />
      ) : crops.error ? (
        <ErrorMessage error={crops.error} onRetry={crops.reload} />
      ) : (
        <div className="grid-2">
          <FormField as="select" label="Crop" name="cropId" value={cropId} onChange={(e) => setCropId(e.target.value)}>
            <option value="">Choose a crop</option>
            {crops.data.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </FormField>
        </div>
      )}
      {cropId ? <ReadinessForm key={cropId} cropId={cropId} /> : <Empty>Choose a crop to start.</Empty>}
      <section className="panel" aria-labelledby="past-checks">
        <h2 id="past-checks">Your recent checks</h2>
        {history.data?.items?.length ? (
          <ul className="link-list">
            {history.data.items.map((a) => (
              <li key={a.id}>
                <Link to={`/farmer/readiness/${a.id}`}>{formatDateTime(a.createdAt)}</Link> <BandBadge band={a.band} /> score{' '}
                {a.score}
                {a.bookingId && ' (booked)'}
              </li>
            ))}
          </ul>
        ) : (
          <p>No checks yet.</p>
        )}
      </section>
    </>
  );
}

function ReadinessForm({ cropId }) {
  const { api } = useAuth();
  const navigate = useNavigate();
  const centres = useApiData('/api/directory/centres', { cropId });
  const [form, setForm] = useState({ centreId: '', moisturePercent: '', daysSinceHarvest: '', storageCondition: '', quantity: '' });
  const options = useApiData('/api/readiness/options', { cropId, centreId: form.centreId || undefined });
  const [errors, setErrors] = useState({});
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  const set = (name) => (e) => {
    setForm((f) => ({ ...f, [name]: e.target.value }));
    setErrors((x) => ({ ...x, [name]: undefined }));
  };

  if (centres.loading) return <Loading />;
  if (centres.error) return <ErrorMessage error={centres.error} onRetry={centres.reload} />;
  if (!centres.data.length) return <Empty>No centre accepts this crop right now.</Empty>;
  const o = options.data;

  const submit = async (event) => {
    event.preventDefault();
    const found = validateReadiness(form, o);
    setErrors(found);
    if (Object.keys(found).length) return;
    setBusy(true);
    setError(null);
    try {
      const result = await api.post('/api/readiness/assessments', {
        centreId: Number(form.centreId),
        cropId: Number(cropId),
        moisturePercent: form.moisturePercent.trim(),
        daysSinceHarvest: Number(form.daysSinceHarvest),
        storageCondition: form.storageCondition,
        quantity: form.quantity.trim(),
      });
      navigate(`/farmer/readiness/${result.id}`);
    } catch (e) {
      if (e.fieldErrors?.length) setErrors(e.fieldMessages());
      else setError(e);
    } finally {
      setBusy(false);
    }
  };

  return (
    <form className="panel" onSubmit={submit} noValidate>
      <div className="grid-2">
        <FormField as="select" label="Centre" name="centreId" value={form.centreId} error={errors.centreId} onChange={set('centreId')}>
          <option value="">Choose a centre</option>
          {centres.data.map((c) => (
            <option key={c.centreId} value={c.centreId}>
              {c.name} ({c.district}){c.ai && !c.ai.aiEnabled ? ' – advisor coming soon' : ''}
            </option>
          ))}
        </FormField>
      </div>
      {form.centreId && <AiTag ai={centres.data.find((c) => String(c.centreId) === form.centreId)?.ai} />}
      {o && !o.available ? (
        <p className="state state--info">
          {o.reason} <Link to={`/farmer/book?cropId=${cropId}${form.centreId ? `&centreId=${form.centreId}` : ''}`}>Book a slot</Link>
        </p>
      ) : (
        <>
          <div className="grid-2">
            <FormField
              label="Moisture (%)"
              name="moisturePercent"
              type="number"
              step="0.01"
              inputMode="decimal"
              value={form.moisturePercent}
              error={errors.moisturePercent}
              hint={o?.targetMoistureMax ? `The target for this crop is ${o.targetMoistureMin}–${o.targetMoistureMax}%.` : undefined}
              onChange={set('moisturePercent')}
            />
            <FormField label="Days since harvest" name="daysSinceHarvest" type="number" min="0" step="1" value={form.daysSinceHarvest} error={errors.daysSinceHarvest} onChange={set('daysSinceHarvest')} />
            <FormField as="select" label="How is it stored?" name="storageCondition" value={form.storageCondition} error={errors.storageCondition} onChange={set('storageCondition')}>
              <option value="">Choose one</option>
              {(o?.storageConditions ?? []).map((s) => (
                <option key={s} value={s}>
                  {s}
                </option>
              ))}
            </FormField>
            <FormField label="Quantity you plan to bring" name="quantity" type="number" step="0.01" min="0.01" value={form.quantity} error={errors.quantity} onChange={set('quantity')} />
          </div>
          <ErrorMessage error={error} />
          <button type="submit" className="button" disabled={busy || options.loading}>
            {busy ? 'Checking…' : 'Check readiness'}
          </button>
        </>
      )}
    </form>
  );
}
