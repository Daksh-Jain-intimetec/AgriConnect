import { useState } from 'react';
import { useAuth } from '../../auth/AuthContext.jsx';
import { RoleLabels, Roles } from '../../auth/roles.js';
import DataTable from '../../components/DataTable.jsx';
import FormField from '../../components/FormField.jsx';
import Pagination from '../../components/Pagination.jsx';
import StatusBadge from '../../components/StatusBadge.jsx';
import { ErrorMessage, Success } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { useForm } from '../../hooks/useForm.js';
import * as rules from '../../hooks/validation.js';
import UserEditPanel from './UserEditPanel.jsx';

const STAFF_ROLES = [Roles.OFFICER, Roles.MANAGER, Roles.ADMIN];

export default function UserManagementPage() {
  const [filters, setFilters] = useState({ q: '', role: '', status: '', page: 0 });
  const users = useApiData('/api/admin/users', { ...filters, size: 20 });
  const [message, setMessage] = useState(null);
  const [actionError, setActionError] = useState(null);
  const [editingId, setEditingId] = useState(null);
  const { api, user: me } = useAuth();

  const setFilter = (event) => setFilters((f) => ({ ...f, [event.target.name]: event.target.value, page: 0 }));

  const run = async (action, successText) => {
    setMessage(null);
    setActionError(null);
    try {
      const result = await action();
      setMessage(typeof successText === 'function' ? successText(result) : successText);
      users.reload();
    } catch (error) {
      setActionError(error);
    }
  };

  const toggleStatus = (row) =>
    run(
      () => api.put(`/api/admin/users/${row.id}/status`, { active: row.status !== 'ACTIVE', reason: 'Changed by admin' }),
      `${row.fullName} is now ${row.status === 'ACTIVE' ? 'inactive' : 'active'}.`,
    );

  const resetPassword = (row) =>
    run(
      () => api.post(`/api/admin/users/${row.id}/reset-password`),
      (result) => `Temporary password for ${row.fullName}: ${result.temporaryPassword} (shown once; share it securely).`,
    );

  return (
    <>
      <h1>Users and roles</h1>
      {editingId && (
        <UserEditPanel
          key={editingId}
          userId={editingId}
          onClose={() => setEditingId(null)}
          onSaved={(saved) => {
            setEditingId(null);
            setMessage(`Saved ${saved.fullName}.`);
            users.reload();
          }}
        />
      )}
      <section className="panel" aria-labelledby="search-title">
        <h2 id="search-title" className="visually-hidden">
          Search users
        </h2>
        <div className="grid-3">
          <FormField label="Search name, email or mobile" name="q" value={filters.q} onChange={setFilter} />
          <FormField as="select" label="Role" name="role" value={filters.role} onChange={setFilter}>
            <option value="">All roles</option>
            {Object.values(Roles).map((r) => (
              <option key={r} value={r}>
                {RoleLabels[r]}
              </option>
            ))}
          </FormField>
          <FormField as="select" label="Status" name="status" value={filters.status} onChange={setFilter}>
            <option value="">Any status</option>
            <option value="ACTIVE">Active</option>
            <option value="INACTIVE">Inactive</option>
          </FormField>
        </div>
        <Success>{message}</Success>
        <ErrorMessage error={actionError} />
        <DataTable
          caption="User accounts"
          loading={users.loading}
          error={users.error}
          onRetry={users.reload}
          rows={users.data?.items}
          emptyText="No users match these filters."
          columns={[
            { key: 'fullName', header: 'Name' },
            { key: 'email', header: 'Email' },
            { key: 'mobile', header: 'Mobile' },
            { key: 'roles', header: 'Roles', render: (r) => r.roles.map((role) => RoleLabels[role]).join(', ') },
            { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
            {
              key: 'actions',
              header: 'Actions',
              render: (r) =>
                r.id === me.id ? (
                  <span className="actions">
                    <button type="button" className="button button--link" onClick={() => setEditingId(r.id)}>
                      Edit <span className="visually-hidden">{r.fullName}</span>
                    </button>
                    <em>You</em>
                  </span>
                ) : (
                  <span className="actions">
                    <button type="button" className="button button--link" onClick={() => setEditingId(r.id)}>
                      Edit <span className="visually-hidden">{r.fullName}</span>
                    </button>
                    <button type="button" className="button button--link" onClick={() => toggleStatus(r)}>
                      {r.status === 'ACTIVE' ? 'Deactivate' : 'Activate'}
                    </button>
                    <button type="button" className="button button--link" onClick={() => resetPassword(r)}>
                      Reset password
                    </button>
                  </span>
                ),
            },
          ]}
        />
        <Pagination
          page={filters.page}
          totalPages={users.data?.totalPages}
          onChange={(page) => setFilters((f) => ({ ...f, page }))}
        />
      </section>
      <CreateStaffForm onCreated={(created) => run(async () => created, `Created ${created.fullName}.`)} />
    </>
  );
}

function CreateStaffForm({ onCreated }) {
  const { api } = useAuth();
  const empty = { fullName: '', email: '', mobile: '', password: '', role: Roles.OFFICER };
  const form = useForm(empty, (v) => ({
    fullName: rules.required(v.fullName, 'Full name'),
    email: rules.email(v.email),
    mobile: rules.mobile(v.mobile),
    password: rules.password(v.password),
  }));
  const field = (name) => ({ name, value: form.values[name], onChange: form.onChange, error: form.errors[name] });

  const onSubmit = form.submit(async (values) => {
    const created = await api.post('/api/admin/users', values);
    form.setValues(empty);
    onCreated(created);
  });

  return (
    <section className="panel" aria-labelledby="create-title">
      <h2 id="create-title">Add a staff account</h2>
      <p>Farmers register themselves on the website. Use this form for officers, managers and admins.</p>
      <form onSubmit={onSubmit} noValidate>
        <div className="grid-2">
          <FormField label="Full name" {...field('fullName')} />
          <FormField as="select" label="Role" {...field('role')}>
            {STAFF_ROLES.map((r) => (
              <option key={r} value={r}>
                {RoleLabels[r]}
              </option>
            ))}
          </FormField>
        </div>
        <div className="grid-3">
          <FormField label="Email" type="email" {...field('email')} />
          <FormField label="Mobile number" inputMode="numeric" maxLength={10} {...field('mobile')} />
          <FormField label="Initial password" type="password" autoComplete="new-password" {...field('password')} />
        </div>
        <ErrorMessage error={form.formError} />
        <button type="submit" className="button" disabled={form.submitting}>
          {form.submitting ? 'Creating…' : 'Create account'}
        </button>
      </form>
    </section>
  );
}
