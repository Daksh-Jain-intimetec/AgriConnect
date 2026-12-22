import { useState } from 'react';
import { useAuth } from '../../auth/AuthContext.jsx';
import DataTable from '../../components/DataTable.jsx';
import FormField from '../../components/FormField.jsx';
import { Empty, ErrorMessage, Loading, Success } from '../../components/PageState.jsx';
import ReasonAction from '../../components/ReasonAction.jsx';
import StatusBadge from '../../components/StatusBadge.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { formatDateTime } from '../../utils/format.js';

const NUMBER_FIELDS = [
  ['moistureMin', 'Target moisture from (%)'],
  ['moistureMax', 'Target moisture to (%)'],
  ['moistureZeroLimit', 'Moisture scoring zero at (%)'],
  ['freshDays', 'Fresh for (days)'],
  ['staleDays', 'Stale after (days)'],
  ['maxDaysSinceHarvest', 'Largest days since harvest accepted'],
  ['weightMoisture', 'Weight: moisture'],
  ['weightFreshness', 'Weight: freshness'],
  ['weightStorage', 'Weight: storage'],
  ['weightEvidence', 'Weight: past acceptance'],
  ['minEvidenceSamples', 'Past inspections needed for full confidence'],
  ['likelyThreshold', 'Likely from score'],
  ['unlikelyThreshold', 'Unlikely below score'],
  ['waitMediumMinutes', 'Medium wait from (minutes)'],
  ['waitHighMinutes', 'High wait from (minutes)'],
  ['penaltyMedium', 'Penalty for medium wait (0–1)'],
  ['penaltyHigh', 'Penalty for high wait (0–1)'],
];

export function weightTotal(form) {
  return ['weightMoisture', 'weightFreshness', 'weightStorage', 'weightEvidence'].reduce((sum, k) => sum + (Number(form[k]) || 0), 0);
}

/** Versioned advisor rule sets per crop (FR-13.9). A new version never changes past results. */
export default function RuleSetsPage() {
  const crops = useApiData('/api/admin/crops', { size: 100 });
  const [cropId, setCropId] = useState('');
  const list = Array.isArray(crops.data) ? crops.data : crops.data?.items ?? [];
  return (
    <>
      <h1>Advisor rule sets</h1>
      <p>
        The readiness advisor scores produce with the active rule set for its crop. Saving creates a new version; older results
        keep the version they were made with. The starting values are placeholders until agronomy staff confirm them.
      </p>
      {crops.loading ? (
        <Loading />
      ) : crops.error ? (
        <ErrorMessage error={crops.error} onRetry={crops.reload} />
      ) : (
        <div className="grid-2">
          <FormField as="select" label="Crop" name="cropId" value={cropId} onChange={(e) => setCropId(e.target.value)}>
            <option value="">Choose a crop</option>
            {list.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </FormField>
        </div>
      )}
      {cropId ? <CropRuleSets key={cropId} cropId={cropId} /> : <Empty>Choose a crop.</Empty>}
    </>
  );
}

function CropRuleSets({ cropId }) {
  const { api } = useAuth();
  const versions = useApiData('/api/admin/readiness/rule-sets', { cropId });
  const [message, setMessage] = useState(null);
  const [editing, setEditing] = useState(false);
  const rows = versions.data ?? [];
  const active = rows.find((r) => r.active) ?? rows[0];

  const done = (text) => {
    setMessage(text);
    setEditing(false);
    versions.reload();
  };

  return (
    <>
      <Success>{message}</Success>
      <DataTable
        caption="Versions, newest first"
        loading={versions.loading}
        error={versions.error}
        onRetry={versions.reload}
        rows={rows}
        emptyText="No rule set yet. The advisor is unavailable for this crop until one is active."
        columns={[
          { key: 'version', header: 'Version', render: (r) => `v${r.version}` },
          { key: 'active', header: 'Status', render: (r) => <StatusBadge status={r.active ? 'ACTIVE' : 'INACTIVE'} /> },
          { key: 'moisture', header: 'Moisture target', render: (r) => `${r.moistureMin}–${r.moistureMax}%` },
          { key: 'bands', header: 'Likely / unlikely', render: (r) => `≥ ${r.likelyThreshold} / < ${r.unlikelyThreshold}` },
          { key: 'createdAt', header: 'Created', render: (r) => formatDateTime(r.createdAt) },
          { key: 'notes', header: 'Notes', render: (r) => r.notes ?? '—' },
          {
            key: 'actions',
            header: 'Actions',
            render: (r) =>
              r.active ? (
                <ReasonAction
                  label="Deactivate"
                  hint="The advisor stops for this crop until a version is active again."
                  onConfirm={(reason) => api.post(`/api/admin/readiness/rule-sets/${r.id}/deactivate`, { reason }).then(() => done(`v${r.version} deactivated.`))}
                />
              ) : (
                <ReasonAction
                  label={`Make v${r.version} active`}
                  confirmLabel="Activate"
                  onConfirm={(reason) => api.post(`/api/admin/readiness/rule-sets/${r.id}/activate`, { reason }).then(() => done(`v${r.version} is now active.`))}
                />
              ),
          },
        ]}
      />
      {!versions.loading &&
        (editing ? (
          <RuleSetForm cropId={cropId} start={active} onSaved={done} onCancel={() => setEditing(false)} />
        ) : (
          <button type="button" className="button" onClick={() => setEditing(true)}>
            {active ? `New version based on v${active.version}` : 'Create the first version'}
          </button>
        ))}
    </>
  );
}

function RuleSetForm({ cropId, start, onSaved, onCancel }) {
  const { api } = useAuth();
  const initial = Object.fromEntries(NUMBER_FIELDS.map(([k]) => [k, start?.[k] ?? '']));
  const [form, setForm] = useState({ ...initial, notes: '', activate: true });
  const [storage, setStorage] = useState(
    Object.entries(start?.storageMapping ?? { 'Warehouse or covered godown': 1, 'Covered shed': 0.8 }).map(([name, factor]) => ({ name, factor: String(factor) })),
  );
  const [errors, setErrors] = useState({});
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const total = weightTotal(form);

  const submit = async (event) => {
    event.preventDefault();
    if (total !== 100) {
      setErrors({ weights: `The four weights must add up to 100 (now ${total}).` });
      return;
    }
    setBusy(true);
    setError(null);
    setErrors({});
    const body = { ...form, notes: form.notes.trim() || null, storageMapping: Object.fromEntries(storage.filter((s) => s.name.trim()).map((s) => [s.name.trim(), s.factor])) };
    try {
      const saved = await api.post(`/api/admin/readiness/rule-sets?cropId=${cropId}`, body);
      onSaved(`Saved v${saved.version}${saved.active ? ' and made it active' : ''}.`);
    } catch (e) {
      if (e.fieldErrors?.length) setErrors(e.fieldMessages());
      else setError(e);
    } finally {
      setBusy(false);
    }
  };

  return (
    <form className="panel" onSubmit={submit} noValidate aria-labelledby="new-version">
      <h2 id="new-version">New version</h2>
      <div className="grid-3">
        {NUMBER_FIELDS.map(([k, label]) => (
          <FormField key={k} label={label} name={k} type="number" step="any" value={form[k]} error={errors[k]} onChange={(e) => setForm((f) => ({ ...f, [k]: e.target.value }))} />
        ))}
      </div>
      <p className={total === 100 ? 'field__hint' : 'field__error'} role={errors.weights ? 'alert' : undefined}>
        Weights add up to {total} of 100. {errors.weights}
      </p>
      <fieldset>
        <legend>Storage conditions and their factor (0–1, best first)</legend>
        {storage.map((s, i) => (
          <div className="grid-3" key={i}>
            <FormField label="Condition" name={`storage-${i}`} value={s.name} maxLength={30} onChange={(e) => setStorage((list) => list.map((x, j) => (j === i ? { ...x, name: e.target.value } : x)))} />
            <FormField label="Factor" name={`factor-${i}`} type="number" step="0.01" min="0" max="1" value={s.factor} onChange={(e) => setStorage((list) => list.map((x, j) => (j === i ? { ...x, factor: e.target.value } : x)))} />
            <button type="button" className="button button--link" onClick={() => setStorage((list) => list.filter((_, j) => j !== i))}>
              Remove <span className="visually-hidden">{s.name}</span>
            </button>
          </div>
        ))}
        {errors.storageMapping && <p className="field__error">{errors.storageMapping}</p>}
        <button type="button" className="button button--secondary" onClick={() => setStorage((list) => [...list, { name: '', factor: '' }])}>
          Add a condition
        </button>
      </fieldset>
      <FormField label="Notes (why this change)" name="notes" value={form.notes} maxLength={300} error={errors.notes} onChange={(e) => setForm((f) => ({ ...f, notes: e.target.value }))} />
      <label className="checkbox">
        <input type="checkbox" checked={form.activate} onChange={(e) => setForm((f) => ({ ...f, activate: e.target.checked }))} /> Make this version active now
      </label>
      <ErrorMessage error={error} />
      <div className="actions">
        <button type="submit" className="button" disabled={busy}>
          {busy ? 'Saving…' : 'Save version'}
        </button>
        <button type="button" className="button button--link" onClick={onCancel}>
          Cancel
        </button>
      </div>
    </form>
  );
}
