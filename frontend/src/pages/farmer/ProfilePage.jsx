import { useEffect, useState } from 'react';
import { useAuth } from '../../auth/AuthContext.jsx';
import FormField from '../../components/FormField.jsx';
import StatusBadge from '../../components/StatusBadge.jsx';
import { ErrorMessage, Loading, Success } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { useForm } from '../../hooks/useForm.js';
import * as rules from '../../hooks/validation.js';

const validate = (v) => ({
  fullName: rules.required(v.fullName, 'Full name'),
  email: rules.email(v.email),
  mobile: rules.mobile(v.mobile),
  district: rules.required(v.district, 'District'),
});

export default function ProfilePage() {
  const { api, updateUser } = useAuth();
  const profile = useApiData('/api/farmer/profile');
  const form = useForm({ fullName: '', email: '', mobile: '', village: '', district: '', state: '' }, validate);
  const [saved, setSaved] = useState(false);
  const { setValues } = form;

  useEffect(() => {
    if (profile.data) {
      const { verificationStatus, ...editable } = profile.data;
      setValues(Object.fromEntries(Object.entries(editable).map(([k, v]) => [k, v ?? ''])));
    }
  }, [profile.data, setValues]);

  if (profile.loading) return <Loading />;
  if (profile.error) return <ErrorMessage error={profile.error} onRetry={profile.reload} />;

  const field = (name) => ({ name, value: form.values[name], onChange: form.onChange, error: form.errors[name] });
  const onSubmit = form.submit(async (values) => {
    setSaved(false);
    const updated = await api.put('/api/farmer/profile', values);
    updateUser({ fullName: updated.fullName, email: updated.email, mobile: updated.mobile });
    setSaved(true);
  });

  return (
    <section className="panel">
      <h1>My profile</h1>
      <p>
        Verification status: <StatusBadge status={profile.data.verificationStatus} />
      </p>
      <form onSubmit={onSubmit} noValidate className="form">
        <FormField label="Full name" autoComplete="name" {...field('fullName')} />
        <div className="grid-2">
          <FormField label="Mobile number" inputMode="numeric" maxLength={10} {...field('mobile')} />
          <FormField label="Email" type="email" {...field('email')} />
        </div>
        <div className="grid-3">
          <FormField label="Village" {...field('village')} />
          <FormField label="District" {...field('district')} />
          <FormField label="State" {...field('state')} />
        </div>
        <ErrorMessage error={form.formError} />
        <Success>{saved && 'Profile saved.'}</Success>
        <button type="submit" className="button" disabled={form.submitting}>
          {form.submitting ? 'Saving…' : 'Save changes'}
        </button>
      </form>
    </section>
  );
}
