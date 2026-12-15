import { useAuth } from '../../auth/AuthContext.jsx';

export default function OfficerDashboard() {
  const { user } = useAuth();
  return (
    <>
      <h1>Officer dashboard</h1>
      <p>Welcome, {user.fullName}.</p>
      <div className="cards">
        {['Expected arrivals', 'Checked in', 'Live queue', 'Pending inspections'].map((title) => (
          <section key={title} className="card card--muted">
            <h2>{title}</h2>
            <p className="metric">
              <strong>—</strong>
            </p>
            <p>Available once centre operations go live in Phase 5.</p>
          </section>
        ))}
      </div>
    </>
  );
}
