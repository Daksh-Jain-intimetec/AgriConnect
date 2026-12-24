import { useEffect, useState } from 'react';
import { useAuth } from '../../auth/AuthContext.jsx';
import FormField from '../../components/FormField.jsx';
import LocationFields, { EMPTY_PLACE, placeBody, placeValues, validatePlace } from '../../components/LocationFields.jsx';
import StatusBadge from '../../components/StatusBadge.jsx';
import { ErrorMessage, Loading, Success } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { useForm } from '../../hooks/useForm.js';
import * as rules from '../../hooks/validation.js';

const validate = (v) => ({
  fullName: rules.required(v.fullName, 'Full name'),
  email: rules.email(v.email),
  mobile: rules.mobile(v.mobile),
  ...validatePlace(v),
});

export default function ProfilePage() {
  const { api, updateUser } = useAuth();
  const profile = useApiData('/api/farmer/profile');
  const form = useForm({ fullName: '', email: '', mobile: '', ...EMPTY_PLACE }, validate);
  const [saved, setSaved] = useState(null);
  const { setValues } = form;

  useEffect(() => {
    if (profile.data) {
      const p = profile.data;
      setValues({ fullName: p.fullName ?? '', email: p.email ?? '', mobile: p.mobile ?? '', ...placeValues(p.place) });
    }
  }, [profile.data, setValues]);

  if (profile.loading) return <Loading />;
  if (profile.error) return <ErrorMessage error={profile.error} onRetry={profile.reload} />;

  const p = profile.data;
  const field = (name) => ({ name, value: form.values[name], onChange: form.onChange, error: form.errors[name] });
  const onSubmit = form.submit(async (values) => {
    setSaved(null);
    const { fullName, email, mobile } = values;
    const updated = await api.put('/api/farmer/profile', { fullName, email, mobile, ...placeBody(values) });
    updateUser({ fullName: updated.fullName, email: updated.email, mobile: updated.mobile });
    setSaved(
      updated.mobile !== p.mobile
        ? 'Profile saved. Your mobile number changed, so please verify the new number.'
        : 'Profile saved.',
    );
    profile.reload();
  });

  return (
    <>
      <h1>My profile</h1>
      <div className="cards">
        <div className="card">
          <h2>Farmer ID</h2>
          <p className="metric">
            <strong className="reference">{p.farmerCode}</strong>
          </p>
        </div>
        <div className="card">
          <h2>Account verification</h2>
          <StatusBadge status={p.verificationStatus} />
        </div>
        <div className="card">
          <h2>Mobile number</h2>
          <StatusBadge status={p.mobileVerifiedAt ? 'VERIFIED' : 'PENDING'} />
        </div>
      </div>
      <section className="panel">
        <h2>Contact and address</h2>
        <form onSubmit={onSubmit} noValidate className="form">
          <FormField label="Full name" autoComplete="name" {...field('fullName')} />
          <div className="grid-2">
            <FormField
              label="Mobile number"
              inputMode="numeric"
              maxLength={10}
              hint="Changing it means verifying the new number with a code."
              {...field('mobile')}
            />
            <FormField label="Email" type="email" {...field('email')} />
          </div>
          <LocationFields
            value={form.values}
            errors={form.errors}
            onChange={(patch) => form.setValues((v) => ({ ...v, ...patch }))}
          />
          <ErrorMessage error={form.formError} />
          <Success>{saved}</Success>
          <button type="submit" className="button" disabled={form.submitting}>
            {form.submitting ? 'Saving…' : 'Save changes'}
          </button>
        </form>
      </section>
    </>
  );
}
