import { useState } from 'react';
import { useAuth } from '../../auth/AuthContext.jsx';
import DataTable from '../../components/DataTable.jsx';
import FormField from '../../components/FormField.jsx';
import ListEditor from '../../components/ListEditor.jsx';
import StatusBadge, { humanise } from '../../components/StatusBadge.jsx';
import { ErrorMessage, Success } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { useForm } from '../../hooks/useForm.js';
import * as rules from '../../hooks/validation.js';
import { dateRange, rupees, todayIso, unitLabel } from '../../utils/format.js';

const DEDUCTION_FIELDS = [
  { name: 'code', label: 'Code', inputProps: { placeholder: 'MANDI_FEE' } },
  { name: 'label', label: 'Label', inputProps: { placeholder: 'Market fee' } },
  { name: 'type', label: 'Type', options: [['PERCENT', '% of gross'], ['FIXED_PER_UNIT', '₹ per unit']] },
  { name: 'value', label: 'Value', inputProps: { type: 'number', min: '0', step: '0.01' } },
];
const emptyDeduction = () => ({ code: '', label: '', type: 'PERCENT', value: '' });

function describeDeductions(deductions) {
  if (!deductions?.length) return '—';
  return deductions.map((d) => `${d.label}: ${d.type === 'PERCENT' ? `${d.value}%` : `${rupees(d.value)}/unit`}`).join('; ');
}

/** Rate history for one crop at one centre, with add, edit (end date only once started) and cancel. */
export default function RatesPanel({ centre, crop, onChanged, onClose }) {
  const { api } = useAuth();
  const rates = useApiData(`/api/centres/${centre.id}/crops/${crop.cropId}/rates`);
  const [editing, setEditing] = useState(null);
  const [message, setMessage] = useState(null);
  const [actionError, setActionError] = useState(null);
  const canEdit = centre.canManageRates;

  const refresh = (text) => {
    setMessage(text);
    setEditing(null);
    rates.reload();
    onChanged();
  };

  const cancelRate = async (rate) => {
    setMessage(null);
    setActionError(null);
    try {
      await api.post(`/api/centres/${centre.id}/rates/${rate.id}/cancel`, { reason: 'Cancelled before start' });
      refresh('Scheduled rate cancelled.');
    } catch (error) {
      setActionError(error);
    }
  };

  return (
    <section className="subpanel" aria-labelledby={`rates-${crop.cropId}`}>
      <div className="subpanel__header">
        <h3 id={`rates-${crop.cropId}`}>
          {crop.name} rates at {centre.name}
        </h3>
        <button type="button" className="button button--link" onClick={onClose}>
          Close
        </button>
      </div>
      <p className="field__hint">
        Rates are per {unitLabel(crop.unit)}. A rate that has started can only be given an end date; add a new rate for a
        new price. Overlapping rates need different priorities, and the higher priority applies.
      </p>
      <Success>{message}</Success>
      <ErrorMessage error={actionError} />
      <DataTable
        caption={`${crop.name} rate history`}
        loading={rates.loading}
        error={rates.error}
        onRetry={rates.reload}
        rows={rates.data}
        emptyText="No rates yet."
        columns={[
          { key: 'ratePerUnit', header: 'Rate', render: (r) => rupees(r.ratePerUnit) },
          { key: 'dates', header: 'Effective', render: (r) => dateRange(r.effectiveFrom, r.effectiveTo) },
          { key: 'priority', header: 'Priority' },
          { key: 'deductions', header: 'Deductions', render: (r) => describeDeductions(r.deductions) },
          { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
          ...(canEdit
            ? [
                {
                  key: 'actions',
                  header: 'Actions',
                  render: (r) =>
                    r.status === 'SCHEDULED' || r.status === 'CURRENT' ? (
                      <span className="actions">
                        <button type="button" className="button button--link" onClick={() => setEditing(r)}>
                          {r.status === 'CURRENT' ? 'Set end date' : 'Edit'}
                        </button>
                        {r.status === 'SCHEDULED' && (
                          <button type="button" className="button button--link" onClick={() => cancelRate(r)}>
                            Cancel rate
                          </button>
                        )}
                      </span>
                    ) : (
                      humanise(r.status)
                    ),
                },
              ]
            : []),
        ]}
      />
      {canEdit && centre.status === 'ACTIVE' && crop.cropStatus === 'ACTIVE' && (
        <RateForm
          key={editing?.id ?? 'new'}
          centre={centre}
          crop={crop}
          rate={editing}
          onSaved={(saved, created) => refresh(created ? `Added ${rupees(saved.ratePerUnit)} rate.` : 'Rate saved.')}
          onCancel={() => setEditing(null)}
        />
      )}
    </section>
  );
}

function toFormValues(rate) {
  if (!rate) return { ratePerUnit: '', effectiveFrom: todayIso(), effectiveTo: '', priority: '0', deductions: [] };
  return {
    ratePerUnit: String(rate.ratePerUnit),
    effectiveFrom: rate.effectiveFrom,
    effectiveTo: rate.effectiveTo ?? '',
    priority: String(rate.priority),
    deductions: rate.deductions.map((d) => ({ ...d, value: String(d.value) })),
  };
}

export function validateRate(values) {
  const errors = {
    ratePerUnit: rules.positiveNumber(values.ratePerUnit, 'Rate per unit'),
    effectiveFrom: rules.required(values.effectiveFrom, 'Effective from'),
    effectiveTo:
      values.effectiveTo && values.effectiveFrom && values.effectiveTo < values.effectiveFrom
        ? 'End date cannot be before the start date.'
        : undefined,
  };
  values.deductions.forEach((d, i) => {
    errors[`deductions[${i}].code`] = rules.required(d.code, 'Deduction code');
    errors[`deductions[${i}].label`] = rules.required(d.label, 'Deduction label');
    errors[`deductions[${i}].value`] = rules.positiveNumber(d.value, 'Deduction value');
  });
  return errors;
}

function RateForm({ centre, crop, rate, onSaved, onCancel }) {
  const { api } = useAuth();
  const isNew = !rate;
  const started = rate?.status === 'CURRENT';
  const form = useForm(toFormValues(rate), validateRate);
  const field = (name) => ({ name, value: form.values[name], onChange: form.onChange, error: form.errors[name] });

  const onSubmit = form.submit(async (values) => {
    const body = {
      ratePerUnit: Number(values.ratePerUnit),
      effectiveFrom: values.effectiveFrom,
      effectiveTo: values.effectiveTo || null,
      priority: Number(values.priority || 0),
      deductions: values.deductions.map((d) => ({
        code: d.code.trim().toUpperCase(),
        label: d.label.trim(),
        type: d.type,
        value: Number(d.value),
      })),
    };
    const saved = isNew
      ? await api.post(`/api/centres/${centre.id}/crops/${crop.cropId}/rates`, body)
      : await api.put(`/api/centres/${centre.id}/rates/${rate.id}`, body);
    form.setValues(toFormValues(null));
    onSaved(saved, isNew);
  });

  return (
    <form onSubmit={onSubmit} noValidate aria-label={isNew ? 'Add a rate' : 'Edit rate'}>
      <h4>{isNew ? 'Add a rate' : started ? 'Set an end date' : 'Edit scheduled rate'}</h4>
      <div className="grid-3">
        <FormField label={`Rate per ${unitLabel(crop.unit)} (₹)`} type="number" min="0.01" step="0.01" disabled={started} {...field('ratePerUnit')} />
        <FormField label="Effective from" type="date" min={isNew ? todayIso() : undefined} disabled={started} {...field('effectiveFrom')} />
        <FormField label="Effective to (optional)" type="date" hint="Last day the rate applies. Leave empty for open-ended." {...field('effectiveTo')} />
        <FormField label="Priority" type="number" min="0" max="100" step="1" hint="0 is normal. Higher wins where rates overlap." disabled={started} {...field('priority')} />
      </div>
      {!started && (
        <ListEditor
          legend="Deductions"
          hint="Applied when the payable amount is worked out at procurement."
          rows={form.values.deductions}
          onChange={(rows) => form.setValues((v) => ({ ...v, deductions: rows }))}
          fields={DEDUCTION_FIELDS}
          errors={form.errors}
          errorPrefix="deductions"
          newRow={emptyDeduction}
          addLabel="Add deduction"
          max={10}
        />
      )}
      <ErrorMessage error={form.formError} />
      <span className="actions">
        <button type="submit" className="button" disabled={form.submitting}>
          {form.submitting ? 'Saving…' : isNew ? 'Add rate' : 'Save'}
        </button>
        {!isNew && (
          <button type="button" className="button button--secondary" onClick={onCancel}>
            Cancel
          </button>
        )}
      </span>
    </form>
  );
}
