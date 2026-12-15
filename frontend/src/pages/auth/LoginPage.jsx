import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext.jsx';
import { homePathFor } from '../../auth/roles.js';
import FormField from '../../components/FormField.jsx';
import { ErrorMessage, Success } from '../../components/PageState.jsx';
import { useForm } from '../../hooks/useForm.js';
import { required } from '../../hooks/validation.js';

const validate = (v) => ({ login: required(v.login, 'Email or mobile'), password: required(v.password, 'Password') });

export default function LoginPage() {
  const { user, login, notice } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const form = useForm({ login: '', password: '' }, validate);

  if (user) return <Navigate to={homePathFor(user)} replace />;

  const onSubmit = form.submit(async ({ login: loginId, password }) => {
    const signedIn = await login(loginId.trim(), password);
    navigate(location.state?.from ?? homePathFor(signedIn), { replace: true });
  });

  return (
    <>
      <h1>Log in</h1>
      {notice && <p className="state state--info" role="status">{notice}</p>}
      <Success>{location.state?.registered && 'Registration successful. Please log in.'}</Success>
      <form onSubmit={onSubmit} noValidate>
        <FormField
          label="Email or mobile number"
          name="login"
          autoComplete="username"
          value={form.values.login}
          onChange={form.onChange}
          error={form.errors.login}
        />
        <FormField
          label="Password"
          name="password"
          type="password"
          autoComplete="current-password"
          value={form.values.password}
          onChange={form.onChange}
          error={form.errors.password}
        />
        <ErrorMessage error={form.formError} />
        <button type="submit" className="button" disabled={form.submitting}>
          {form.submitting ? 'Logging in…' : 'Log in'}
        </button>
      </form>
      <p className="auth__links">
        <Link to="/forgot-password">Forgot password?</Link>
        <span>
          New farmer? <Link to="/register">Create an account</Link>
        </span>
      </p>
    </>
  );
}
