import { Link } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext.jsx';
import DataTable from '../../components/DataTable.jsx';
import StatusBadge from '../../components/StatusBadge.jsx';
import { useApiData } from '../../hooks/useApiData.js';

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
          <Link to="/manager/crops">Crop acceptance and rates</Link>
          <Link to="/manager/staff">Staff assignment</Link>
        </p>
      </section>
      <div className="cards">
        {['Capacity and reserved quantity', 'Arrivals', 'Queue progress', 'Procurement summary'].map((title) => (
          <section key={title} className="card card--muted">
            <h2>{title}</h2>
            <p className="metric">
              <strong>—</strong>
            </p>
            <p>Fills in as slots, bookings and procurement are delivered (Phases 4 to 6).</p>
          </section>
        ))}
      </div>
    </>
  );
}
