import { Link } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext.jsx';
import DataTable from '../../components/DataTable.jsx';
import StatusBadge from '../../components/StatusBadge.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import CentrePicker from '../../components/CentrePicker.jsx';
import { TodayAtCentre } from '../officer/OfficerDashboard.jsx';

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
