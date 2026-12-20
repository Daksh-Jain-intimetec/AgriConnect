import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext.jsx';
import DataTable from '../../components/DataTable.jsx';
import FormField from '../../components/FormField.jsx';
import Pagination from '../../components/Pagination.jsx';
import StatusBadge from '../../components/StatusBadge.jsx';
import { ErrorMessage, Success } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { useForm } from '../../hooks/useForm.js';
import * as rules from '../../hooks/validation.js';

export default function CentreMasterPage() {
  const [filters, setFilters] = useState({ q: '', district: '', status: '', page: 0 });
  const centres = useApiData('/api/admin/centres', { ...filters, size: 20 });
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
      await api.put(`/api/admin/centres/${row.id}/status`, { active: activate, reason: 'Changed by admin' });
      setMessage(`${row.name} is now ${activate ? 'active' : 'inactive'}.`);
      centres.reload();
    } catch (error) {
      setActionError(error);
    }
  };

  const onSaved = (saved, created) => {
    setEditing(null);
    setMessage(`${created ? 'Added' : 'Saved'} ${saved.name}.`);
    centres.reload();
  };

  return (
    <>
      <h1>Centre master</h1>
      <section className="panel" aria-labelledby="centre-list-title">
        <h2 id="centre-list-title">Procurement centres</h2>
        <p>Open a centre to set the crops it accepts, its rates and its staff.</p>
        <div className="grid-3">
          <FormField label="Search name, code or location" name="q" value={filters.q} onChange={setFilter} />
          <FormField label="District" name="district" value={filters.district} onChange={setFilter} />
          <FormField as="select" label="Status" name="status" value={filters.status} onChange={setFilter}>
            <option value="">Any status</option>
            <option value="ACTIVE">Active</option>
            <option value="INACTIVE">Inactive</option>
          </FormField>
        </div>
        <Success>{message}</Success>
        <ErrorMessage error={actionError} />
        <DataTable
          caption="Procurement centres"
          loading={centres.loading}
          error={centres.error}
          onRetry={centres.reload}
          rows={centres.data?.items}
          emptyText="No centres match these filters."
          columns={[
            { key: 'code', header: 'Code' },
            { key: 'name', header: 'Name', render: (r) => <Link to={`/admin/centres/${r.id}`}>{r.name}</Link> },
            { key: 'district', header: 'District' },
            { key: 'location', header: 'Location' },
            { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
            {
              key: 'actions',
              header: 'Actions',
              render: (r) => (
                <span className="actions">
                  <Link to={`/admin/centres/${r.id}`}>
                    Crops, rates and staff <span className="visually-hidden">for {r.name}</span>
                  </Link>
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
        <Pagination page={filters.page} totalPages={centres.data?.totalPages} onChange={(page) => setFilters((f) => ({ ...f, page }))} />
      </section>
      <CentreForm key={editing?.id ?? 'new'} centre={editing} onSaved={onSaved} onCancel={() => setEditing(null)} />
    </>
  );
}

const EMPTY = { code: '', name: '', district: '', location: '' };

function CentreForm({ centre, onSaved, onCancel }) {
  const { api } = useAuth();
  const isNew = !centre;
  const form = useForm(centre ? { ...EMPTY, ...centre } : EMPTY, (v) => ({
    code: isNew ? rules.required(v.code, 'Centre code') : undefined,
    name: rules.required(v.name, 'Centre name'),
    district: rules.required(v.district, 'District'),
    location: rules.required(v.location, 'Location'),
  }));
  const field = (name) => ({ name, value: form.values[name], onChange: form.onChange, error: form.errors[name] });

  const onSubmit = form.submit(async (values) => {
    const body = { code: values.code, name: values.name, district: values.district, location: values.location };
    const saved = isNew ? await api.post('/api/admin/centres', body) : await api.put(`/api/admin/centres/${centre.id}`, body);
    form.setValues(EMPTY);
    onSaved(saved, isNew);
  });

  return (
    <section className="panel" aria-labelledby="centre-form-title">
      <h2 id="centre-form-title">{isNew ? 'Add a centre' : `Edit ${centre.name}`}</h2>
      <form onSubmit={onSubmit} noValidate>
        <div className="grid-2">
          <FormField label="Centre code" hint="Unique, for example KNL-01. Cannot change later." disabled={!isNew} {...field('code')} />
          <FormField label="Name" {...field('name')} />
          <FormField label="District" {...field('district')} />
          <FormField label="Location" {...field('location')} />
        </div>
        <ErrorMessage error={form.formError} />
        <span className="actions">
          <button type="submit" className="button" disabled={form.submitting}>
            {form.submitting ? 'Saving…' : isNew ? 'Add centre' : 'Save changes'}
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
