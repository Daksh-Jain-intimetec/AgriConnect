import { useEffect, useState } from 'react';
import { useAuth } from '../../auth/AuthContext.jsx';
import DataTable from '../../components/DataTable.jsx';
import FormField from '../../components/FormField.jsx';
import StatusBadge from '../../components/StatusBadge.jsx';
import { ErrorMessage, Success } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { useForm } from '../../hooks/useForm.js';
import * as rules from '../../hooks/validation.js';
import { dateRange, quantity, todayIso } from '../../utils/format.js';

/**
 * Managers (and admins) announce what a centre wants to buy. Publishing sends a notification to every farmer in the
 * centre's district who has declared that crop.
 */
export default function CropRequirementsPage() {
  const { user } = useAuth();
  const isAdmin = user.roles.includes('ADMIN');
  const mine = useApiData(isAdmin ? '/api/admin/centres' : '/api/centres/mine', isAdmin ? { size: 100, status: 'ACTIVE' } : undefined);
  const centres = Array.isArray(mine.data) ? mine.data : mine.data?.items ?? [];
  const [centreId, setCentreId] = useState('');
  const [message, setMessage] = useState(null);
  const list = useApiData('/api/crop-requirements', { centreId: centreId || undefined });

  useEffect(() => {
    if (!centreId && centres.length) setCentreId(String(centres[0].id));
  }, [centres, centreId]);

  return (
    <>
      <h1>Crop requirements</h1>
      <p className="muted">
        Tell farmers what your centre wants to buy. Farmers in the centre's district who grow the crop get a notification
        straight away, and the requirement shows on their dashboard until it ends or you close it.
      </p>
      <Success>{message}</Success>
      <ErrorMessage error={mine.error} onRetry={mine.reload} />
      {centres.length > 0 && (
        <PublishForm
          centres={centres}
          centreId={centreId}
          onCentre={setCentreId}
          onPublished={(r) => {
            setMessage(
              `Published ${r.cropName} at ${r.centreName}. ${r.farmersNotified} farmer${r.farmersNotified === 1 ? '' : 's'} notified.`,
            );
            list.reload();
          }}
        />
      )}
      {!mine.loading && centres.length === 0 && (
        <p className="state state--empty">You are not assigned to any centre yet. Ask an admin to assign you.</p>
      )}
      <RequirementList list={list} onClosed={(r) => setMessage(`Closed ${r.cropName} at ${r.centreName}.`)} />
    </>
  );
}

function PublishForm({ centres, centreId, onCentre, onPublished }) {
  const { api } = useAuth();
  const crops = useApiData(centreId ? `/api/centres/${centreId}/crops` : '/api/crops');
  const accepted = (crops.data ?? []).filter((c) => c.accepting && c.cropStatus === 'ACTIVE');
  const empty = { cropId: '', quantity: '', neededFrom: todayIso(), neededTo: '', note: '' };
  const form = useForm(empty, (v) => ({
    cropId: rules.required(v.cropId, 'Crop'),
    quantity: v.quantity === '' ? undefined : rules.positiveNumber(v.quantity, 'Quantity'),
    neededFrom: rules.required(v.neededFrom, 'Start date'),
    neededTo: v.neededTo && v.neededTo < v.neededFrom ? 'End date must be on or after the start date.' : undefined,
  }));
  const field = (name) => ({ name, value: form.values[name], onChange: form.onChange, error: form.errors[name] });
  const unit = accepted.find((c) => String(c.cropId) === form.values.cropId)?.unit;

  const onSubmit = form.submit(async (v) => {
    const created = await api.post('/api/crop-requirements', {
      centreId: Number(centreId),
      cropId: Number(v.cropId),
      quantity: v.quantity === '' ? null : v.quantity,
      neededFrom: v.neededFrom,
      neededTo: v.neededTo || null,
      note: v.note.trim() || null,
    });
    form.setValues(empty);
    onPublished(created);
  });

  return (
    <section className="panel" aria-labelledby="publish-title">
      <h2 id="publish-title">Publish a requirement</h2>
      <form onSubmit={onSubmit} noValidate>
        <div className="grid-3">
          <FormField
            as="select"
            label="Centre"
            name="centre"
            value={centreId}
            onChange={(e) => {
              onCentre(e.target.value);
              form.setValues((v) => ({ ...v, cropId: '' }));
            }}
          >
            {centres.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name} ({c.code})
              </option>
            ))}
          </FormField>
          <FormField
            as="select"
            label="Crop"
            hint={!crops.loading && accepted.length === 0 ? 'This centre is not accepting any crop yet.' : undefined}
            {...field('cropId')}
          >
            <option value="">Choose…</option>
            {accepted.map((c) => (
              <option key={c.cropId} value={c.cropId}>
                {c.name}
              </option>
            ))}
          </FormField>
          <FormField
            label={`Quantity wanted${unit ? ` (${unit.toLowerCase()})` : ''} (optional)`}
            type="number"
            min="0.01"
            step="0.01"
            {...field('quantity')}
          />
          <FormField label="Needed from" type="date" {...field('neededFrom')} />
          <FormField label="Needed until (optional)" type="date" {...field('neededTo')} />
        </div>
        <FormField label="Note for farmers (optional)" maxLength={500} hint="For example the quality you want or the best days to come." {...field('note')} />
        <ErrorMessage error={form.formError} />
        <button type="submit" className="button" disabled={form.submitting}>
          {form.submitting ? 'Publishing…' : 'Publish and notify farmers'}
        </button>
      </form>
    </section>
  );
}

function RequirementList({ list, onClosed }) {
  const { api } = useAuth();
  const [error, setError] = useState(null);

  const close = async (r) => {
    setError(null);
    try {
      await api.post(`/api/crop-requirements/${r.id}/close`);
      onClosed(r);
      list.reload();
    } catch (e) {
      setError(e);
    }
  };

  return (
    <section className="panel" aria-labelledby="list-title">
      <h2 id="list-title">Published requirements</h2>
      <ErrorMessage error={error} />
      <DataTable
        caption="Crop requirements"
        loading={list.loading}
        error={list.error}
        onRetry={list.reload}
        rows={list.data}
        emptyText="No requirements published yet."
        columns={[
          { key: 'cropName', header: 'Crop' },
          { key: 'centreName', header: 'Centre', render: (r) => `${r.centreName} (${r.centreCode})` },
          { key: 'quantity', header: 'Quantity', render: (r) => (r.quantity ? quantity(r.quantity, r.unit) : 'Any') },
          { key: 'dates', header: 'Needed', render: (r) => dateRange(r.neededFrom, r.neededTo) },
          { key: 'farmersNotified', header: 'Notified' },
          { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
          {
            key: 'actions',
            header: 'Actions',
            render: (r) =>
              r.status === 'OPEN' ? (
                <button type="button" className="button button--link" onClick={() => close(r)}>
                  Close<span className="visually-hidden"> {r.cropName}</span>
                </button>
              ) : (
                '—'
              ),
          },
        ]}
      />
    </section>
  );
}
