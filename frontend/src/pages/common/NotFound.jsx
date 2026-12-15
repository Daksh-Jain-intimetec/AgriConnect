import { Link } from 'react-router-dom';

export default function NotFound() {
  return (
    <section className="panel">
      <h1>Page not found</h1>
      <p>The page you asked for does not exist.</p>
      <Link className="button" to="/">
        Go home
      </Link>
    </section>
  );
}
