import { Link } from 'react-router-dom';
import { RoleLabels, Roles } from '../../auth/roles.js';
import { ErrorMessage, Loading } from '../../components/PageState.jsx';
import { humanise } from '../../components/StatusBadge.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { rupees } from '../../utils/format.js';

/** Users, centres, today's bookings, this month's procurement and payments across the system (FR-11.4). */
export default function AdminDashboard() {
  const dash = useApiData('/api/dashboard/admin');
  return (
    <>
      <h1>Admin dashboard</h1>
      {dash.loading ? (
        <Loading />
      ) : dash.error ? (
        <ErrorMessage error={dash.error} onRetry={dash.reload} />
      ) : (
        <AdminNumbers d={dash.data} />
      )}
      <ul className="link-list">
        <li>
          <Link to="/admin/users">Manage users and roles</Link>
        </li>
        <li>
          <Link to="/admin/centres">Centre master</Link> – centres, crop acceptance, rates and staff
        </li>
        <li>
          <Link to="/admin/reports">Reports</Link> – bookings, procurement and payments with CSV download
        </li>
        <li>
          <Link to="/admin/ai">AI enablement</Link> and <Link to="/admin/rule-sets">advisor rule sets</Link>
        </li>
        <li>
          <Link to="/admin/audit">Audit log</Link> and <Link to="/admin/health">system health</Link>
        </li>
      </ul>
    </>
  );
}

function AdminNumbers({ d }) {
  const p = d.procurementsThisMonth;
  const today = Object.values(d.bookingsToday).reduce((a, b) => a + b, 0);
  return (
    <div className="cards">
      <section className="card">
        <h2>Active users</h2>
        <ul className="link-list">
          {Object.values(Roles).map((r) => (
            <li key={r}>
              {RoleLabels[r]}s: <strong>{d.activeUsersByRole[r] ?? 0}</strong>
            </li>
          ))}
        </ul>
        <p className="field__hint">{d.usersByStatus.INACTIVE ?? 0} deactivated accounts</p>
      </section>
      <section className="card">
        <h2>Centres</h2>
        <p className="metric">
          <strong>{d.centresByStatus.ACTIVE ?? 0}</strong> active
        </p>
        <p className="field__hint">
          AI enabled at {d.centresWithAi} of {d.centres}
        </p>
      </section>
      <section className="card">
        <h2>Bookings today</h2>
        <p className="metric">
          <strong>{today}</strong>
        </p>
        <p className="field__hint">
          {Object.entries(d.bookingsToday)
            .map(([s, n]) => `${humanise(s)} ${n}`)
            .join(', ') || 'None'}
        </p>
      </section>
      <section className="card">
        <h2>Procured this month</h2>
        <p className="metric">
          <strong>{rupees(p.netApproved)}</strong>
        </p>
        <p className="field__hint">
          {p.approved} approved, {p.pending} waiting, {p.declined} declined
        </p>
      </section>
      <section className="card">
        <h2>Payments</h2>
        <ul className="link-list">
          {Object.entries(d.paymentsByStatus).map(([s, t]) => (
            <li key={s}>
              {humanise(s)}: {t.count} ({rupees(t.amount)})
            </li>
          ))}
        </ul>
      </section>
    </div>
  );
}
