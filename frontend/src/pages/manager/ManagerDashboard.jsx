import { useAuth } from '../../auth/AuthContext.jsx';
import { DashCard, Greeting, StatCard, StatGrid } from '../../components/Dashboard.jsx';
import DataTable from '../../components/DataTable.jsx';
import StatusBadge from '../../components/StatusBadge.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import CentrePicker from '../../components/CentrePicker.jsx';
import { TodayAtCentre } from '../officer/OfficerDashboard.jsx';
import { ErrorMessage, Loading } from '../../components/PageState.jsx';
import { quantity, rupees } from '../../utils/format.js';

export default function ManagerDashboard() {
  const { user } = useAuth();
  const centres = useApiData('/api/centres/mine');
  return (
    <>
      <Greeting name={user.fullName}>Centre manager</Greeting>
      <CentrePicker>
        {(centre) => (
          <div key={centre.id}>
            <CentreNumbers centre={centre} />
            <TodayAtCentre centre={centre} />
          </div>
        )}
      </CentrePicker>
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
  const aiOn = d.ai.reached && !d.ai.adminDisabled;
  return (
    <>
      <StatGrid>
        <StatCard icon="clipboard-check" tone="amber" label="To approve" value={p?.pending ?? 0} note={`${d.awaitingProcurement} inspected, not yet prepared`} />
        <StatCard icon="scale" label="Procured this month" value={rupees(p?.netApproved ?? 0)} note={p ? `${p.approved} approved, ${p.declined} declined` : undefined} />
        <StatCard icon="wallet" tone="blue" label="Payments completed" value={paid?.count ?? 0} note={`${rupees(paid?.amount ?? 0)} · ${open} still open`} />
        <StatCard
          icon="sparkles"
          tone="grey"
          label="AI features"
          value={aiOn ? 'On' : d.ai.adminDisabled ? 'Off' : 'Coming soon'}
          note={aiOn ? undefined : `${d.ai.completedBookings} / ${d.ai.threshold} completed bookings`}
        />
      </StatGrid>
      <div className="dash-grid">
        <DashCard title="Capacity today" icon="calendar">
          {d.capacityToday.length ? (
            <ul className="capacity">
              {d.capacityToday.map((c) => {
                const pct = Number(c.capacity) > 0 ? Math.min(100, Math.round((Number(c.reserved) / Number(c.capacity)) * 100)) : 0;
                return (
                  <li key={c.cropId}>
                    <span className="capacity__label">
                      <strong>{c.crop}</strong>
                      <span className="muted">
                        {quantity(c.reserved, c.unit)} of {quantity(c.capacity, c.unit)} · {c.slots} slots
                      </span>
                    </span>
                    <span className="capacity__bar" role="img" aria-label={`${pct}% booked`}>
                      <span style={{ width: `${pct}%` }} />
                    </span>
                  </li>
                );
              })}
            </ul>
          ) : (
            <p className="muted">No slots today.</p>
          )}
        </DashCard>
        {p && p.approvedByCrop.length > 0 && (
          <DashCard title="Approved this month by crop" icon="leaf">
            <dl className="details">
              {p.approvedByCrop.map((c) => (
                <FragmentPair key={c.crop} label={c.crop} value={quantity(c.quantity, c.unit)} />
              ))}
            </dl>
          </DashCard>
        )}
      </div>
    </>
  );
}

function FragmentPair({ label, value }) {
  return (
    <>
      <dt>{label}</dt>
      <dd>{value}</dd>
    </>
  );
}
