import { useEffect, useState } from 'react';
import { useAuth } from '../../auth/AuthContext.jsx';
import { RoleLabels } from '../../auth/roles.js';
import FormField from '../../components/FormField.jsx';
import LocationFields, { EMPTY_PLACE, placeBody, placeValues, validatePlace } from '../../components/LocationFields.jsx';
import StatusBadge from '../../components/StatusBadge.jsx';
import { ErrorMessage, Loading } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { useForm } from '../../hooks/useForm.js';
import * as rules from '../../hooks/validation.js';
import { formatDateTime } from '../../utils/format.js';

const EMPTY = { fullName: '', email: '', mobile: '', verificationStatus: '', reason: '', ...EMPTY_PLACE };

/** Admins correct a user's details; for farmers also their address and account verification. */
export default function UserEditPanel({ userId, onSaved, onClose }) {
  const { api } = useAuth();
  const details = useApiData(`/api/admin/users/${userId}/details`);
  const farmer = details.data?.farmer;
  const form = useForm(EMPTY, (v) => ({
    fullName: rules.required(v.fullName, 'Full name'),
    email: rules.email(v.email),
    mobile: rules.mobile(v.mobile),
    ...(farmer ? validatePlace(v) : {}),
  }));
  const [original, setOriginal] = useState(null);
  const { setValues } = form;

  useEffect(() => {
    const d = details.data;
    if (!d) return;
    const start = {
      ...EMPTY,
      fullName: d.fullName ?? '',
      email: d.email ?? '',
      mobile: d.mobile ?? '',
      ...(d.farmer ? { ...placeValues(d.farmer.place), verificationStatus: d.farmer.verificationStatus } : {}),
    };
    setValues(start);
    setOriginal(start);
  }, [details.data, setValues]);

  if (details.loading) return <section className="panel"><Loading /></section>;
  if (details.error) return <section className="panel"><ErrorMessage error={details.error} onRetry={details.reload} /></section>;

  const d = details.data;
  const field = (name) => ({ name, value: form.values[name], onChange: form.onChange, error: form.errors[name] });
  const statusChanged = farmer && original && form.values.verificationStatus !== original.verificationStatus;

  const onSubmit = form.submit(async (v) => {
    const body = { fullName: v.fullName, email: v.email, mobile: v.mobile };
    if (farmer) {
      Object.assign(body, placeBody(v), { verificationStatus: v.verificationStatus, reason: v.reason.trim() || null });
    }
    const saved = await api.put(`/api/admin/users/${userId}/details`, body);
    onSaved(saved);
  });

  return (
    <section className="panel panel--accent" aria-labelledby="edit-user-title">
      <div className="panel__header">
        <div>
          <h2 id="edit-user-title">Edit {d.fullName}</h2>
          <p className="muted">
            {d.roles.map((r) => RoleLabels[r]).join(', ')} · joined {formatDateTime(d.createdAt)}
            {farmer && (
              <>
                {' '}
                · Farmer ID <strong className="reference">{farmer.farmerCode}</strong>
              </>
            )}
          </p>
        </div>
        <button type="button" className="button button--secondary button--small" onClick={onClose}>
          Close
        </button>
      </div>
      <form onSubmit={onSubmit} noValidate>
        <FormField label="Full name" {...field('fullName')} />
        <div className="grid-2">
          <FormField label="Email" type="email" {...field('email')} />
          <FormField
            label="Mobile number"
            inputMode="numeric"
            maxLength={10}
            hint={farmer ? 'A new number has to be verified again by the farmer.' : undefined}
            {...field('mobile')}
          />
        </div>
        {farmer && (
          <>
            <LocationFields
              value={form.values}
              errors={form.errors}
              onChange={(patch) => form.setValues((v) => ({ ...v, ...patch }))}
            />
            <div className="grid-2">
              <FormField as="select" label="Account verification" {...field('verificationStatus')}>
                <option value="PENDING">Pending</option>
                <option value="VERIFIED">Verified</option>
                <option value="REJECTED">On hold (rejected)</option>
              </FormField>
              {statusChanged && (
                <FormField label="Reason (shown to the farmer)" maxLength={300} {...field('reason')} />
              )}
            </div>
            <div className="onboarding-summary">
              <span>
                Mobile <StatusBadge status={farmer.mobileVerifiedAt ? 'VERIFIED' : 'PENDING'} />
              </span>
              <span>
                Land{' '}
                <StatusBadge status={farmer.onboarding.landVerified ? 'VERIFIED' : farmer.onboarding.landPending ? 'PENDING' : 'INACTIVE'} />
              </span>
              <span>{farmer.onboarding.canBook ? 'Can book' : 'Cannot book yet'}</span>
            </div>
            {farmer.lands.length > 0 && (
              <ul className="mini-list" aria-label="Land records">
                {farmer.lands.map((l) => (
                  <li key={l.id}>
                    <span className="reference">{l.surveyNumber}</span> · {l.place?.label} · {l.areaAcres} acres{' '}
                    <StatusBadge status={l.verificationStatus} />
                  </li>
                ))}
              </ul>
            )}
          </>
        )}
        <ErrorMessage error={form.formError} />
        <div className="actions">
          <button type="submit" className="button" disabled={form.submitting}>
            {form.submitting ? 'Saving…' : 'Save changes'}
          </button>
          <button type="button" className="button button--secondary" onClick={onClose}>
            Cancel
          </button>
        </div>
      </form>
    </section>
  );
}
