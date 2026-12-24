import { useAuth } from '../../auth/AuthContext.jsx';
import { RoleLabels, Roles } from '../../auth/roles.js';
import { DashCard, Greeting, StatCard, StatGrid } from '../../components/Dashboard.jsx';
import { ErrorMessage, Loading } from '../../components/PageState.jsx';
import { humanise } from '../../components/StatusBadge.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { rupees } from '../../utils/format.js';

/** Users, centres, today's bookings, this month's procurement and payments across the system (FR-11.4). */
export default function AdminDashboard() {
  const { user } = useAuth();
  const dash = useApiData('/api/dashboard/admin');
  const landQueue = useApiData('/api/admin/land-verification', { status: 'PENDING', size: 1 });
  return (
    <>
      <Greeting name={user.fullName}>Administrator</Greeting>
      {dash.loading ? (
        <Loading />
      ) : dash.error ? (
        <ErrorMessage error={dash.error} onRetry={dash.reload} />
      ) : (
        <AdminNumbers d={dash.data} landPending={landQueue.data?.totalItems} />
      )}
    </>
  );
}

function AdminNumbers({ d, landPending }) {
  const p = d.procurementsThisMonth;
  const today = Object.values(d.bookingsToday).reduce((a, b) => a + b, 0);
  const users = Object.values(d.activeUsersByRole).reduce((a, b) => a + b, 0);
  return (
    <>
      <StatGrid>
        <StatCard icon="users" label="Active users" value={users} note={`${d.usersByStatus.INACTIVE ?? 0} deactivated`} />
        <StatCard icon="building" tone="blue" label="Active centres" value={d.centresByStatus.ACTIVE ?? 0} note={`AI enabled at ${d.centresWithAi} of ${d.centres}`} />
        <StatCard icon="calendar" tone="amber" label="Bookings today" value={today} />
        <StatCard icon="shield" tone="rose" label="Land records to review" value={landPending} />
      </StatGrid>
      <div className="dash-grid">
        <DashCard title="People by role" icon="users">
          <dl className="details">
            {Object.values(Roles).map((r) => (
              <FragmentRow key={r} label={`${RoleLabels[r]}s`} value={d.activeUsersByRole[r] ?? 0} />
            ))}
          </dl>
        </DashCard>
        <DashCard title="Procured this month" icon="scale">
          <p className="metric">
            <strong>{rupees(p.netApproved)}</strong>
          </p>
          <p className="muted">
            {p.approved} approved, {p.pending} waiting, {p.declined} declined
          </p>
        </DashCard>
        <DashCard title="Bookings today by status" icon="calendar">
          {Object.keys(d.bookingsToday).length ? (
            <dl className="details">
              {Object.entries(d.bookingsToday).map(([s, n]) => (
                <FragmentRow key={s} label={humanise(s)} value={n} />
              ))}
            </dl>
          ) : (
            <p className="muted">No bookings today.</p>
          )}
        </DashCard>
        <DashCard title="Payments" icon="wallet">
          {Object.keys(d.paymentsByStatus).length ? (
            <dl className="details">
              {Object.entries(d.paymentsByStatus).map(([s, t]) => (
                <FragmentRow key={s} label={humanise(s)} value={`${t.count} · ${rupees(t.amount)}`} />
              ))}
            </dl>
          ) : (
            <p className="muted">No payments yet.</p>
          )}
        </DashCard>
      </div>
    </>
  );
}

function FragmentRow({ label, value }) {
  return (
    <>
      <dt>{label}</dt>
      <dd>{value}</dd>
    </>
  );
}
