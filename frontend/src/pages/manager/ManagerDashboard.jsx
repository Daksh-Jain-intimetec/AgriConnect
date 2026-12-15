import { useAuth } from '../../auth/AuthContext.jsx';

export default function ManagerDashboard() {
  const { user } = useAuth();
  return (
    <>
      <h1>Centre dashboard</h1>
      <p>Welcome, {user.fullName}.</p>
      <div className="cards">
        {['Capacity and reserved quantity', 'Arrivals', 'Queue progress', 'Procurement summary'].map((title) => (
          <section key={title} className="card card--muted">
            <h2>{title}</h2>
            <p className="metric">
              <strong>—</strong>
            </p>
            <p>Fills in as slots, bookings and procurement are delivered (Phases 3 to 6).</p>
          </section>
        ))}
      </div>
    </>
  );
}
