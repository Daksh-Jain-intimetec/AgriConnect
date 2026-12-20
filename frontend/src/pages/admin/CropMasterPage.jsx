import { useState } from 'react';
import { useAuth } from '../../auth/AuthContext.jsx';
import DataTable from '../../components/DataTable.jsx';
import FormField from '../../components/FormField.jsx';
import ListEditor from '../../components/ListEditor.jsx';
import Pagination from '../../components/Pagination.jsx';
import StatusBadge from '../../components/StatusBadge.jsx';
import { ErrorMessage, Success } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { useForm } from '../../hooks/useForm.js';
import * as rules from '../../hooks/validation.js';
import { unitLabel } from '../../utils/format.js';

const UNITS = ['QUINTAL', 'KG', 'TONNE'];
const PARAMETER_FIELDS = [
  { name: 'name', label: 'Key', inputProps: { placeholder: 'moisture' } },
  { name: 'label', label: 'Label', inputProps: { placeholder: 'Moisture' } },
  { name: 'unit', label: 'Unit', inputProps: { placeholder: '%' } },
  { name: 'min', label: 'Min', inputProps: { type: 'number', step: 'any' } },
  { name: 'max', label: 'Max', inputProps: { type: 'number', step: 'any' } },
];
const emptyParameter = () => ({ name: '', label: '', unit: '', min: '', max: '' });

export default function CropMasterPage() {
  const [filters, setFilters] = useState({ q: '', status: '', page: 0 });
  const crops = useApiData('/api/admin/crops', { ...filters, size: 20 });
  const [editing, setEditing] = useState(null);
  const [message, setMessage] = useState(null);
  const [actionError, setActionError] = useState(null);
  const { api } = useAuth();

  const setFilter = (event) => setFilters((f) => ({ ...f, [event.target.name]: event.target.value, page: 0 }));

  const toggleStatus = async (row) => {
    setMessage(null);
    setActionError(null);
    const activate = row.status !== 'ACTIVE';
    try {
      await api.put(`/api/admin/crops/${row.id}/status`, { active: activate, reason: 'Changed by admin' });
      setMessage(`${row.name} is now ${activate ? 'active' : 'inactive'}.`);
      crops.reload();
    } catch (error) {
      setActionError(error);
    }
  };

  const onSaved = (saved, created) => {
    setEditing(null);
    setMessage(`${created ? 'Added' : 'Saved'} ${saved.name}.`);
    crops.reload();
  };

  return (
    <>
      <h1>Crop master</h1>
      <section className="panel" aria-labelledby="crop-list-title">
        <h2 id="crop-list-title">Crops</h2>
        <p>
          Inactive crops stay in the catalogue so past bookings and payments still show them, but farmers can no longer
          choose them.
        </p>
        <div className="grid-3">
          <FormField label="Search name or code" name="q" value={filters.q} onChange={setFilter} />
          <FormField as="select" label="Status" name="status" value={filters.status} onChange={setFilter}>
            <option value="">Any status</option>
            <option value="ACTIVE">Active</option>
            <option value="INACTIVE">Inactive</option>
          </FormField>
        </div>
        <Success>{message}</Success>
        <ErrorMessage error={actionError} />
        <DataTable
          caption="Crop catalogue"
          loading={crops.loading}
          error={crops.error}
          onRetry={crops.reload}
          rows={crops.data?.items}
          emptyText="No crops match these filters."
          columns={[
            { key: 'code', header: 'Code' },
            { key: 'name', header: 'Name' },
            { key: 'unit', header: 'Unit', render: (r) => unitLabel(r.unit) },
            {
              key: 'qualityParameters',
              header: 'Quality parameters',
              render: (r) => r.qualityParameters.map((p) => p.label).join(', ') || '—',
            },
            { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
            {
              key: 'actions',
              header: 'Actions',
              render: (r) => (
                <span className="actions">
                  <button type="button" className="button button--link" onClick={() => setEditing(r)}>
                    Edit <span className="visually-hidden">{r.name}</span>
                  </button>
                  <button type="button" className="button button--link" onClick={() => toggleStatus(r)}>
                    {r.status === 'ACTIVE' ? 'Deactivate' : 'Activate'} <span className="visually-hidden">{r.name}</span>
                  </button>
                </span>
              ),
            },
          ]}
        />
        <Pagination page={filters.page} totalPages={crops.data?.totalPages} onChange={(page) => setFilters((f) => ({ ...f, page }))} />
      </section>
      <CropForm key={editing?.id ?? 'new'} crop={editing} onSaved={onSaved} onCancel={() => setEditing(null)} />
    </>
  );
}

function toFormValues(crop) {
  if (!crop) return { code: '', name: '', unit: 'QUINTAL', qualityParameters: [] };
  return {
    code: crop.code,
    name: crop.name,
    unit: crop.unit,
    qualityParameters: crop.qualityParameters.map((p) => ({
      name: p.name,
      label: p.label,
      unit: p.unit ?? '',
      min: p.min ?? '',
      max: p.max ?? '',
    })),
  };
}

function toPayloadParameters(rows) {
  const number = (v) => (v === '' || v === null || v === undefined ? null : Number(v));
  return rows.map((p) => ({ name: p.name.trim(), label: p.label.trim(), unit: p.unit.trim() || null, min: number(p.min), max: number(p.max) }));
}

export function validateCrop(values, isNew) {
  const errors = {
    code: isNew ? rules.required(values.code, 'Crop code') : undefined,
    name: rules.required(values.name, 'Crop name'),
  };
  values.qualityParameters.forEach((p, i) => {
    errors[`qualityParameters[${i}].name`] = rules.required(p.name, 'Parameter key');
    errors[`qualityParameters[${i}].label`] = rules.required(p.label, 'Parameter label');
    if (p.min !== '' && p.max !== '' && Number(p.max) <= Number(p.min)) {
      errors[`qualityParameters[${i}].max`] = 'Maximum must be greater than minimum.';
    }
  });
  return errors;
}

function CropForm({ crop, onSaved, onCancel }) {
  const { api } = useAuth();
  const isNew = !crop;
  const form = useForm(toFormValues(crop), (v) => validateCrop(v, isNew));
  const field = (name) => ({ name, value: form.values[name], onChange: form.onChange, error: form.errors[name] });

  const onSubmit = form.submit(async (values) => {
    const qualityParameters = toPayloadParameters(values.qualityParameters);
    const saved = isNew
      ? await api.post('/api/admin/crops', { code: values.code, name: values.name, unit: values.unit, qualityParameters })
      : await api.put(`/api/admin/crops/${crop.id}`, { name: values.name, qualityParameters });
    form.setValues(toFormValues(null));
    onSaved(saved, isNew);
  });

  return (
    <section className="panel" aria-labelledby="crop-form-title">
      <h2 id="crop-form-title">{isNew ? 'Add a crop' : `Edit ${crop.name}`}</h2>
      {!isNew && <p>The code and unit cannot change once a crop exists, because bookings and rates refer to them.</p>}
      <form onSubmit={onSubmit} noValidate>
        <div className="grid-3">
          <FormField label="Code" hint="For example WHEAT" disabled={!isNew} {...field('code')} />
          <FormField label="Name" {...field('name')} />
          <FormField as="select" label="Unit" disabled={!isNew} {...field('unit')}>
            {UNITS.map((u) => (
              <option key={u} value={u}>
                {unitLabel(u)}
              </option>
            ))}
          </FormField>
        </div>
        <ListEditor
          legend="Quality parameters"
          hint="What officers record at inspection. Min and max limit the values they can enter."
          rows={form.values.qualityParameters}
          onChange={(rows) => form.setValues((v) => ({ ...v, qualityParameters: rows }))}
          fields={PARAMETER_FIELDS}
          errors={form.errors}
          errorPrefix="qualityParameters"
          newRow={emptyParameter}
          addLabel="Add parameter"
          max={15}
        />
        <ErrorMessage error={form.formError} />
        <span className="actions">
          <button type="submit" className="button" disabled={form.submitting}>
            {form.submitting ? 'Saving…' : isNew ? 'Add crop' : 'Save changes'}
          </button>
          {!isNew && (
            <button type="button" className="button button--secondary" onClick={onCancel}>
              Cancel
            </button>
          )}
        </span>
      </form>
    </section>
  );
}
