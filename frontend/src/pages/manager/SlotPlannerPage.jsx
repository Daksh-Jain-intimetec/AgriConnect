import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext.jsx';
import CentrePicker from '../../components/CentrePicker.jsx';
import DataTable from '../../components/DataTable.jsx';
import FormField from '../../components/FormField.jsx';
import ListEditor from '../../components/ListEditor.jsx';
import { Empty, ErrorMessage, Loading, Success } from '../../components/PageState.jsx';
import ReasonAction from '../../components/ReasonAction.jsx';
import StatusBadge from '../../components/StatusBadge.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import * as rules from '../../hooks/validation.js';
import { addDaysIso, quantity, timeRange, todayIso, unitLabel, weekdayDate } from '../../utils/format.js';

export const WEEKDAYS = [
  ['MONDAY', 'Mon'],
  ['TUESDAY', 'Tue'],
  ['WEDNESDAY', 'Wed'],
  ['THURSDAY', 'Thu'],
  ['FRIDAY', 'Fri'],
  ['SATURDAY', 'Sat'],
  ['SUNDAY', 'Sun'],
];
const WINDOW_FIELDS = [
  { name: 'start', label: 'Start', inputProps: { type: 'time' } },
  { name: 'end', label: 'End', inputProps: { type: 'time' } },
];

/** Mirrors the server's plan checks (FR-4.2) for quick feedback. */
export function validatePlan(values, today = todayIso()) {
  const errors = {
    from: rules.required(values.from, 'From date') ?? (values.from < today ? 'Slots cannot start in the past.' : undefined),
    to:
      rules.required(values.to, 'To date') ??
      (values.from && values.to < values.from ? 'To date cannot be before from date.' : undefined),
    weekdays: values.weekdays.length ? undefined : 'Choose at least one weekday.',
    windows: values.windows.length ? undefined : 'Add at least one time window.',
    capacity: rules.positiveNumber(values.capacity, 'Capacity'),
  };
  values.windows.forEach((w, i) => {
    errors[`windows[${i}].start`] = rules.required(w.start, 'Start time');
    errors[`windows[${i}].end`] =
      rules.required(w.end, 'End time') ?? (w.start && w.end <= w.start ? 'End time must be later than start time.' : undefined);
  });
  return errors;
}

export default function SlotPlannerPage() {
  return (
    <>
      <h1>Slot and capacity planner</h1>
      <CentrePicker>{(centre) => <CentreSlots key={centre.id} centre={centre} />}</CentrePicker>
    </>
  );
}

function CentreSlots({ centre }) {
  const crops = useApiData(`/api/centres/${centre.id}/crops`);
  const [cropId, setCropId] = useState('');
  if (crops.loading) return <Loading />;
  if (crops.error) return <ErrorMessage error={crops.error} onRetry={crops.reload} />;
  const accepted = crops.data.filter((c) => c.accepting);
  if (!accepted.length) {
    return (
      <Empty>
        {centre.name} is not accepting any crop yet. Turn on a crop in <Link to="/manager/crops">Crop acceptance</Link> first.
      </Empty>
    );
  }
  const crop = accepted.find((c) => String(c.cropId) === cropId) ?? accepted[0];
  return (
    <>
      <div className="grid-2">
        <FormField as="select" label="Crop" name="cropId" value={String(crop.cropId)} onChange={(e) => setCropId(e.target.value)}>
          {accepted.map((c) => (
            <option key={c.cropId} value={c.cropId}>
              {c.name}
            </option>
          ))}
        </FormField>
      </div>
      {!crop.currentRate && !crop.nextRate && (
        <p className="state state--info">
          {crop.name} has no rate at this centre yet. Farmers can only book slots on dates that have a rate.
        </p>
      )}
      <SlotList key={crop.cropId} centre={centre} crop={crop} />
    </>
  );
}

function SlotList({ centre, crop }) {
  const today = todayIso();
  const [from, setFrom] = useState(today);
  const [to, setTo] = useState(addDaysIso(today, 13));
  const slots = useApiData(`/api/centres/${centre.id}/slots`, { cropId: crop.cropId, from, to });
  const [message, setMessage] = useState(null);
  const [error, setError] = useState(null);
  const { api } = useAuth();
  const unit = crop.unit;

  const act = async (action, text) => {
    setMessage(null);
    setError(null);
    try {
      await action();
      setMessage(text);
      slots.reload();
    } catch (e) {
      setError(e);
    }
  };

  return (
    <>
      {centre.canManage && (
        <PlanForm
          centre={centre}
          crop={crop}
          onPlanned={(result) => {
            setMessage(
              `Created ${result.created} slot${result.created === 1 ? '' : 's'}` +
                (result.skipped ? `; skipped ${result.skipped} that already existed or had started.` : '.'),
            );
            slots.reload();
          }}
        />
      )}
      <section className="panel" aria-labelledby="slot-list">
        <h2 id="slot-list">{crop.name} slots</h2>
        <div className="grid-3">
          <FormField label="From" name="from" type="date" value={from} onChange={(e) => setFrom(e.target.value)} />
          <FormField label="To" name="to" type="date" value={to} onChange={(e) => setTo(e.target.value)} />
        </div>
        <Success>{message}</Success>
        <ErrorMessage error={error} />
        <DataTable
          caption={`${crop.name} slots at ${centre.name}`}
          loading={slots.loading}
          error={slots.error}
          onRetry={slots.reload}
          rows={slots.data}
          emptyText="No slots in these dates. Use the planner above to create them."
          columns={[
            { key: 'date', header: 'Date', render: (s) => weekdayDate(s.date) },
            { key: 'time', header: 'Time', render: (s) => timeRange(s.startTime, s.endTime) },
            { key: 'capacity', header: `Capacity (${unitLabel(unit)}s)`, render: (s) => quantity(s.capacity) },
            { key: 'reserved', header: 'Booked', render: (s) => quantity(s.reserved) },
            { key: 'remaining', header: 'Free', render: (s) => quantity(s.remaining) },
            { key: 'status', header: 'Status', render: (s) => <StatusBadge status={s.status} /> },
            ...(centre.canManage
              ? [{ key: 'actions', header: 'Actions', render: (s) => <SlotActions slot={s} centre={centre} act={act} api={api} /> }]
              : []),
          ]}
        />
      </section>
    </>
  );
}

function SlotActions({ slot, centre, act, api }) {
  const [editing, setEditing] = useState(false);
  const [capacity, setCapacity] = useState(String(slot.capacity));
  const base = `/api/centres/${centre.id}/slots/${slot.id}`;
  if (slot.status === 'INACTIVE') return '—';
  if (editing) {
    return (
      <form
        className="inline-form"
        onSubmit={(e) => {
          e.preventDefault();
          act(() => api.put(`${base}/capacity`, { capacity }), 'Capacity changed.').then(() => setEditing(false));
        }}
      >
        <FormField label="New capacity" name="capacity" type="number" min={slot.reserved || 0.01} step="0.01" value={capacity} onChange={(e) => setCapacity(e.target.value)} />
        <button type="submit" className="button button--secondary">
          Save
        </button>
        <button type="button" className="button button--link" onClick={() => setEditing(false)}>
          Cancel
        </button>
      </form>
    );
  }
  return (
    <div className="queue-actions">
      <button type="button" className="button button--link" onClick={() => setEditing(true)}>
        Capacity
      </button>
      {slot.status === 'OPEN' && (
        <ReasonAction
          label="Close"
          buttonClass="button button--link"
          confirmLabel="Close to new bookings"
          required={false}
          hint="Existing bookings stay valid."
          onConfirm={(reason) => act(() => api.post(`${base}/close`, { reason }), 'Slot closed to new bookings.')}
        />
      )}
      {slot.status === 'CLOSED' && (
        <button type="button" className="button button--link" onClick={() => act(() => api.post(`${base}/reopen`), 'Slot reopened.')}>
          Reopen
        </button>
      )}
      {Number(slot.reserved) === 0 && (
        <button type="button" className="button button--link" onClick={() => act(() => api.post(`${base}/remove`, {}), 'Slot removed.')}>
          Remove
        </button>
      )}
    </div>
  );
}

function PlanForm({ centre, crop, onPlanned }) {
  const { api } = useAuth();
  const today = todayIso();
  const [values, setValues] = useState({
    from: addDaysIso(today, 1),
    to: addDaysIso(today, 7),
    weekdays: WEEKDAYS.slice(0, 6).map(([d]) => d),
    windows: [
      { start: '09:00', end: '11:00' },
      { start: '11:00', end: '13:00' },
    ],
    capacity: '',
  });
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  const toggleDay = (day) =>
    setValues((v) => ({ ...v, weekdays: v.weekdays.includes(day) ? v.weekdays.filter((d) => d !== day) : [...v.weekdays, day] }));

  const submit = async (event) => {
    event.preventDefault();
    const found = validatePlan(values, today);
    setErrors(found);
    if (Object.values(found).some(Boolean)) return;
    setSubmitting(true);
    setFormError(null);
    try {
      onPlanned(await api.post(`/api/centres/${centre.id}/slots/plan`, { ...values, cropId: crop.cropId }));
    } catch (error) {
      if (error.fieldErrors?.length) setErrors(error.fieldMessages());
      else setFormError(error);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <form className="panel" onSubmit={submit} noValidate aria-labelledby="plan-heading">
      <h2 id="plan-heading">Create slots</h2>
      <p className="field__hint">
        Creates one slot per chosen day and time window. Slots that already exist are left as they are, so you can run
        the same plan again to fill gaps.
      </p>
      <div className="grid-3">
        <FormField label="From" name="from" type="date" min={today} value={values.from} error={errors.from} onChange={(e) => setValues((v) => ({ ...v, from: e.target.value }))} />
        <FormField label="To" name="to" type="date" min={values.from} value={values.to} error={errors.to} onChange={(e) => setValues((v) => ({ ...v, to: e.target.value }))} />
        <FormField
          label={`Capacity per slot (${unitLabel(crop.unit)}s)`}
          name="capacity"
          type="number"
          min="0.01"
          step="0.01"
          value={values.capacity}
          error={errors.capacity}
          onChange={(e) => setValues((v) => ({ ...v, capacity: e.target.value }))}
        />
      </div>
      <fieldset className="choice-group">
        <legend>Days</legend>
        <div className="weekday-picker">
          {WEEKDAYS.map(([day, label]) => (
            <label key={day} className="checkbox">
              <input type="checkbox" checked={values.weekdays.includes(day)} onChange={() => toggleDay(day)} />
              <span>{label}</span>
            </label>
          ))}
        </div>
        {errors.weekdays && (
          <p className="field__error" role="alert">
            <span aria-hidden="true">⚠ </span>
            {errors.weekdays}
          </p>
        )}
      </fieldset>
      <ListEditor
        legend="Time windows"
        rows={values.windows}
        onChange={(rows) => setValues((v) => ({ ...v, windows: rows }))}
        fields={WINDOW_FIELDS}
        errors={errors}
        errorPrefix="windows"
        newRow={() => ({ start: '', end: '' })}
        addLabel="Add time window"
        max={12}
      />
      <ErrorMessage error={formError} />
      <button type="submit" className="button" disabled={submitting}>
        {submitting ? 'Creating…' : 'Create slots'}
      </button>
    </form>
  );
}
