import { Link } from 'react-router-dom';

/**
 * This release has no SMS or email delivery (requirements 13.2), so resets are done by an administrator,
 * who issues a one-time temporary password from the Users and roles page.
 */
export default function ForgotPasswordPage() {
  return (
    <>
      <h1>Forgot password</h1>
      <p>
        For your security, passwords are reset by your procurement centre or an AgriConnect administrator. Visit or call
        your centre with your registered mobile number. They will give you a temporary password, which you can use to
        log in.
      </p>
      <p className="auth__links">
        <Link to="/login">Back to log in</Link>
      </p>
    </>
  );
}
