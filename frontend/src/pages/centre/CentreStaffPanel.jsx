import { useState } from 'react';
import { useAuth } from '../../auth/AuthContext.jsx';
import { RoleLabels, Roles } from '../../auth/roles.js';
import DataTable from '../../components/DataTable.jsx';
import FormField from '../../components/FormField.jsx';
import { ErrorMessage, Success } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';

/**
 * Staff assigned to a centre. Admins add officers and managers and grant rate permission; a centre's manager
 * adds and removes officers. The server enforces the same rules.
 */
export default function CentreStaffPanel({ centre }) {
  const { api, user } = useAuth();
  const isAdmin = user.roles.includes(Roles.ADMIN);
  const staff = useApiData(`/api/centres/${centre.id}/staff`);
  const [message, setMessage] = useState(null);
  const [actionError, setActionError] = useState(null);

  const run = async (action, text) => {
    setMessage(null);
    setActionError(null);
    try {
      await action();
      setMessage(text);
      staff.reload();
    } catch (error) {
      setActionError(error);
    }
  };

  const canRemove = (row) =>
    centre.canManageStaff && row.userId !== user.id && (isAdmin || row.roles.includes(Roles.OFFICER));

  return (
    <section className="panel" aria-labelledby={`staff-${centre.id}`}>
      <h2 id={`staff-${centre.id}`}>Staff at {centre.name}</h2>
      <Success>{message}</Success>
      <ErrorMessage error={actionError} />
      <DataTable
        caption={`Staff assigned to ${centre.name}`}
        rowKey="userId"
        loading={staff.loading}
        error={staff.error}
        onRetry={staff.reload}
        rows={staff.data}
        emptyText="Nobody is assigned to this centre yet."
        columns={[
          { key: 'fullName', header: 'Name' },
          { key: 'email', header: 'Email' },
          { key: 'roles', header: 'Role', render: (r) => r.roles.map((role) => RoleLabels[role]).join(', ') },
          {
            key: 'canManageRates',
            header: 'Rate permission',
            render: (r) => {
              if (!r.roles.includes(Roles.MANAGER)) return '—';
              const label = r.canManageRates ? 'Yes' : 'No';
              if (!isAdmin) return label;
              return (
                <button
                  type="button"
                  className="button button--link"
                  onClick={() =>
                    run(
                      () => api.put(`/api/centres/${centre.id}/staff/${r.userId}/rate-permission`, { canManageRates: !r.canManageRates }),
                      `${r.fullName} ${r.canManageRates ? 'can no longer' : 'can now'} change rates here.`,
                    )
                  }
                >
                  {label} – {r.canManageRates ? 'remove' : 'grant'} <span className="visually-hidden">for {r.fullName}</span>
                </button>
              );
            },
          },
          {
            key: 'canManagePayments',
            header: 'Payment permission',
            render: (r) => {
              if (!r.roles.includes(Roles.MANAGER)) return '—';
              const label = r.canManagePayments ? 'Yes' : 'No';
              if (!isAdmin) return label;
              return (
                <button
                  type="button"
                  className="button button--link"
                  onClick={() =>
                    run(
                      () => api.put(`/api/centres/${centre.id}/staff/${r.userId}/payment-permission`, { canManagePayments: !r.canManagePayments }),
                      `${r.fullName} ${r.canManagePayments ? 'can no longer' : 'can now'} update payments here.`,
                    )
                  }
                >
                  {label} – {r.canManagePayments ? 'remove' : 'grant'} <span className="visually-hidden">payment permission for {r.fullName}</span>
                </button>
              );
            },
          },
          {
            key: 'actions',
            header: 'Actions',
            render: (r) =>
              canRemove(r) ? (
                <button
                  type="button"
                  className="button button--link"
                  onClick={() =>
                    run(
                      () => api.post(`/api/centres/${centre.id}/staff/${r.userId}/remove`, { reason: 'Removed from centre' }),
                      `${r.fullName} was removed from ${centre.name}.`,
                    )
                  }
                >
                  Remove <span className="visually-hidden">{r.fullName}</span>
                </button>
              ) : (
                '—'
              ),
          },
        ]}
      />
      {centre.canManageStaff && centre.status === 'ACTIVE' && (
        <AddStaffForm
          centre={centre}
          isAdmin={isAdmin}
          onAdded={(member) => {
            setActionError(null);
            setMessage(`${member.fullName} is now assigned to ${centre.name}.`);
            staff.reload();
          }}
        />
      )}
    </section>
  );
}

function AddStaffForm({ centre, isAdmin, onAdded }) {
  const { api } = useAuth();
  const [role, setRole] = useState(Roles.OFFICER);
  const [query, setQuery] = useState('');
  const [userId, setUserId] = useState('');
  const [grantRates, setGrantRates] = useState(false);
  const [error, setError] = useState(null);
  const [fieldError, setFieldError] = useState(null);
  const [submitting, setSubmitting] = useState(false);
  const candidates = useApiData(`/api/centres/${centre.id}/staff/candidates`, { role, q: query });

  const onSubmit = async (event) => {
    event.preventDefault();
    setError(null);
    setFieldError(null);
    if (!userId) {
      setFieldError('Choose a staff member.');
      return;
    }
    setSubmitting(true);
    try {
      const member = await api.post(`/api/centres/${centre.id}/staff`, {
        userId: Number(userId),
        canManageRates: role === Roles.MANAGER && grantRates,
      });
      setUserId('');
      setGrantRates(false);
      candidates.reload();
      onAdded(member);
    } catch (e) {
      setError(e);
    } finally {
      setSubmitting(false);
    }
  };

  const options = candidates.data ?? [];
  return (
    <form onSubmit={onSubmit} noValidate aria-label="Assign staff">
      <h3>Assign staff</h3>
      {!isAdmin && <p className="field__hint">You can assign procurement officers. An admin assigns managers.</p>}
      <div className="grid-3">
        {isAdmin && (
          <FormField
            as="select"
            label="Role"
            name="role"
            value={role}
            onChange={(e) => {
              setRole(e.target.value);
              setUserId('');
            }}
          >
            <option value={Roles.OFFICER}>{RoleLabels[Roles.OFFICER]}</option>
            <option value={Roles.MANAGER}>{RoleLabels[Roles.MANAGER]}</option>
          </FormField>
        )}
        <FormField label="Find by name, email or mobile" name="q" value={query} onChange={(e) => setQuery(e.target.value)} />
        <FormField
          as="select"
          label="Staff member"
          name="userId"
          value={userId}
          error={fieldError}
          hint={candidates.loading ? 'Loading…' : options.length ? undefined : 'No unassigned active staff match.'}
          onChange={(e) => setUserId(e.target.value)}
        >
          <option value="">Choose…</option>
          {options.map((c) => (
            <option key={c.userId} value={c.userId}>
              {c.fullName} ({c.email})
            </option>
          ))}
        </FormField>
      </div>
      {isAdmin && role === Roles.MANAGER && (
        <label className="checkbox">
          <input type="checkbox" checked={grantRates} onChange={(e) => setGrantRates(e.target.checked)} /> Allow this manager
          to change rates at this centre
        </label>
      )}
      <ErrorMessage error={error ?? candidates.error} />
      <button type="submit" className="button" disabled={submitting}>
        {submitting ? 'Assigning…' : 'Assign'}
      </button>
    </form>
  );
}
