import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext.jsx';
import FormField from '../../components/FormField.jsx';
import { ErrorMessage } from '../../components/PageState.jsx';
import { useForm } from '../../hooks/useForm.js';
import * as rules from '../../hooks/validation.js';

const EMPTY = { fullName: '', mobile: '', email: '', village: '', district: '', state: '', password: '', confirm: '' };

function validate(v) {
  return {
    fullName: rules.required(v.fullName, 'Full name'),
    mobile: rules.mobile(v.mobile),
    email: rules.email(v.email),
    district: rules.required(v.district, 'District'),
    password: rules.password(v.password),
    confirm: v.confirm === v.password ? undefined : 'Passwords do not match.',
  };
}

export default function RegisterPage() {
  const { api } = useAuth();
  const navigate = useNavigate();
  const form = useForm(EMPTY, validate);
  const field = (name) => ({ name, value: form.values[name], onChange: form.onChange, error: form.errors[name] });

  const onSubmit = form.submit(async ({ confirm, ...registration }) => {
    await api.post('/api/auth/register', registration);
    navigate('/login', { replace: true, state: { registered: true } });
  });

  return (
    <>
      <h1>Farmer registration</h1>
      <form onSubmit={onSubmit} noValidate>
        <FormField label="Full name" autoComplete="name" {...field('fullName')} />
        <div className="grid-2">
          <FormField label="Mobile number" inputMode="numeric" autoComplete="tel" maxLength={10} {...field('mobile')} />
          <FormField label="Email" type="email" autoComplete="email" {...field('email')} />
        </div>
        <div className="grid-2">
          <FormField label="Village (optional)" {...field('village')} />
          <FormField label="District" {...field('district')} />
        </div>
        <FormField label="State (optional)" {...field('state')} />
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
