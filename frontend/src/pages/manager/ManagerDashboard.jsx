import { Link } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext.jsx';
import DataTable from '../../components/DataTable.jsx';
import StatusBadge from '../../components/StatusBadge.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import CentrePicker from '../../components/CentrePicker.jsx';
import { TodayAtCentre } from '../officer/OfficerDashboard.jsx';
import { ErrorMessage, Loading } from '../../components/PageState.jsx';
import { quantity, rupees } from '../../utils/format.js';
import { AiTag } from '../advisor/advisorFormat.jsx';

export default function ManagerDashboard() {
  const { user } = useAuth();
  const centres = useApiData('/api/centres/mine');
  return (
    <>
      <h1>Centre dashboard</h1>
      <p>Welcome, {user.fullName}.</p>
      <section className="panel" aria-labelledby="my-centres">
        <h2 id="my-centres">Your centres</h2>
        <DataTable
          caption="Centres you manage"
          loading={centres.loading}
          error={centres.error}
          onRetry={centres.reload}
          rows={centres.data}
          emptyText="You are not assigned to any centre yet. Ask an admin to assign you."
          columns={[
            { key: 'name', header: 'Centre', render: (c) => `${c.name} (${c.code})` },
            { key: 'district', header: 'District' },
            { key: 'status', header: 'Status', render: (c) => <StatusBadge status={c.status} /> },
            { key: 'canManageRates', header: 'Can change rates', render: (c) => (c.canManageRates ? 'Yes' : 'No') },
          ]}
        />
        <p className="actions">
          <Link to="/manager/slots">Slots and capacity</Link>
          <Link to="/manager/bookings">Bookings</Link>
          <Link to="/manager/crops">Crop acceptance and rates</Link>
          <Link to="/manager/staff">Staff assignment</Link>
        </p>
      </section>
      <section className="panel" aria-labelledby="centre-numbers">
        <h2 id="centre-numbers">Centre numbers</h2>
        <CentrePicker>{(centre) => <CentreNumbers key={centre.id} centre={centre} />}</CentrePicker>
      </section>
      <section className="panel" aria-labelledby="today">
        <h2 id="today">Today at the counter</h2>
        <p className="actions">
          <Link to="/officer/arrivals">Arrivals</Link>
          <Link to="/officer/check-in">Check in by reference</Link>
          <Link to="/officer/queue">Queue</Link>
        </p>
        <CentrePicker>{(centre) => <TodayAtCentre key={centre.id} centre={centre} />}</CentrePicker>
      </section>
    </>
  );
}

/** Capacity today, procurement this month, payments and AI status for one centre (FR-11.3). */
export function CentreNumbers({ centre }) {
  const dash = useApiData('/api/dashboard/centre', { centreId: centre.id });
  if (dash.loading) return <Loading />;
  if (dash.error) return <ErrorMessage error={dash.error} onRetry={dash.reload} />;
  const d = dash.data;
  const p = d.procurementsThisMonth;
  const paid = d.paymentsByStatus.COMPLETED;
  const open = ['PENDING', 'PROCESSING', 'FAILED', 'ON_HOLD'].reduce((n, s) => n + (d.paymentsByStatus[s]?.count ?? 0), 0);
  return (
    <>
      <p>
        AI features: {d.ai.reached && !d.ai.adminDisabled ? 'enabled' : <AiTag ai={{ aiEnabled: false, aiStatus: d.ai.adminDisabled ? 'DISABLED_BY_ADMIN' : 'COMING_SOON', progressLabel: `${d.ai.completedBookings} / ${d.ai.threshold} completed bookings` }} />}
      </p>
      <div className="cards">
        <section className="card">
          <h3>Capacity today</h3>
          {d.capacityToday.length ? (
            <ul className="link-list">
              {d.capacityToday.map((c) => (
                <li key={c.cropId}>
                  {c.crop}: {quantity(c.reserved, c.unit)} booked of {quantity(c.capacity, c.unit)} ({c.slots} slots)
                </li>
              ))}
            </ul>
          ) : (
            <p>No slots today.</p>
          )}
        </section>
        <section className="card">
          <h3>Waiting on you</h3>
          <p className="metric">
            <strong>{p?.pending ?? 0}</strong> to approve
          </p>
          <p className="metric">
            <strong>{d.awaitingProcurement}</strong> inspected, not yet prepared
          </p>
          <Link to="/manager/approvals">Approvals</Link>
        </section>
        {p && (
          <section className="card">
            <h3>Procured this month</h3>
            <p className="metric">
              <strong>{rupees(p.netApproved)}</strong>
            </p>
            <p className="field__hint">
              {p.approved} approved, {p.declined} declined
              {p.approvedByCrop.map((c) => `; ${c.crop} ${quantity(c.quantity, c.unit)}`).join('')}
            </p>
          </section>
        )}
        <section className="card">
          <h3>Payments</h3>
          <p className="metric">
            <strong>{paid?.count ?? 0}</strong> completed ({rupees(paid?.amount ?? 0)})
          </p>
          <p className="field__hint">{open} still open</p>
          <Link to="/manager/payments">Payment summary</Link>
        </section>
      </div>
    </>
  );
}
