import { Link } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext.jsx';
import { homePathFor } from '../../auth/roles.js';

export default function AccessDenied() {
  const { user } = useAuth();
  return (
    <section className="panel" aria-labelledby="denied-title">
      <h1 id="denied-title">
        <span aria-hidden="true">🔒</span> Access denied
      </h1>
      <p>Your account does not have permission to open this page.</p>
      <Link className="button" to={homePathFor(user)}>
        Go to my dashboard
      </Link>
    </section>
  );
}
