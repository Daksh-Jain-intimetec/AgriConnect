import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext.jsx';
import FormField from '../../components/FormField.jsx';
import LocationFields, { EMPTY_PLACE, placeBody, validatePlace } from '../../components/LocationFields.jsx';
import { ErrorMessage } from '../../components/PageState.jsx';
import { useForm } from '../../hooks/useForm.js';
import * as rules from '../../hooks/validation.js';

const EMPTY = { fullName: '', mobile: '', email: '', ...EMPTY_PLACE, password: '', confirm: '' };

function validate(v) {
  return {
    fullName: rules.required(v.fullName, 'Full name'),
    mobile: rules.mobile(v.mobile),
    email: rules.email(v.email),
    ...validatePlace(v),
    password: rules.password(v.password),
    confirm: v.confirm === v.password ? undefined : 'Passwords do not match.',
  };
}

export default function RegisterPage() {
  const { api, login } = useAuth();
  const navigate = useNavigate();
  const form = useForm(EMPTY, validate);
  const field = (name) => ({ name, value: form.values[name], onChange: form.onChange, error: form.errors[name] });

  const onSubmit = form.submit(async (values) => {
    const { fullName, mobile, email, password } = values;
    await api.post('/api/auth/register', { fullName, mobile, email, password, ...placeBody(values) });
    // Sign straight in so the farmer can verify their mobile number right away.
    try {
      await login(mobile, password);
      navigate('/farmer/verify-mobile', { replace: true, state: { registered: true } });
    } catch {
      navigate('/login', { replace: true, state: { registered: true } });
    }
  });

  return (
    <>
      <h1>Farmer registration</h1>
      <form onSubmit={onSubmit} noValidate>
        <FormField label="Full name" autoComplete="name" {...field('fullName')} />
        <div className="grid-2">
          <FormField
            label="Mobile number"
            inputMode="numeric"
            autoComplete="tel"
            maxLength={10}
            hint="We'll send a one-time code to verify it."
            {...field('mobile')}
          />
          <FormField label="Email" type="email" autoComplete="email" {...field('email')} />
        </div>
        <LocationFields
          value={form.values}
          errors={form.errors}
          onChange={(patch) => form.setValues((v) => ({ ...v, ...patch }))}
        />
        <div className="grid-2">
          <FormField
            label="Password"
            type="password"
            autoComplete="new-password"
            hint="At least 8 characters with a letter and a number."
            {...field('password')}
          />
          <FormField label="Confirm password" type="password" autoComplete="new-password" {...field('confirm')} />
        </div>
        <ErrorMessage error={form.formError} />
        <button type="submit" className="button" disabled={form.submitting}>
          {form.submitting ? 'Creating account…' : 'Create account'}
        </button>
      </form>
      <p className="auth__links">
        <span>
          Already registered? <Link to="/login">Log in</Link>
        </span>
      </p>
    </>
  );
}
