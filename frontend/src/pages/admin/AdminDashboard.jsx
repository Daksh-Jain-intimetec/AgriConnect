import { Link } from 'react-router-dom';
import { useApiData } from '../../hooks/useApiData.js';
import { Loading } from '../../components/PageState.jsx';
import { Roles, RoleLabels } from '../../auth/roles.js';

function RoleCount({ role }) {
  const result = useApiData('/api/admin/users', { role, size: 1 });
  return (
    <section className="card">
      <h2>{RoleLabels[role]}s</h2>
      {result.loading ? (
        <Loading />
      ) : (
        <p className="metric">
          <strong>{result.data?.totalItems ?? '—'}</strong> accounts
        </p>
      )}
    </section>
  );
}

export default function AdminDashboard() {
  return (
    <>
      <h1>Admin dashboard</h1>
      <div className="cards">
        {Object.values(Roles).map((role) => (
          <RoleCount key={role} role={role} />
        ))}
      </div>
      <ul className="link-list">
        <li>
          <Link to="/admin/users">Manage users and roles</Link>
        </li>
        <li>
          <Link to="/admin/crops">Crop master</Link> – crops and their quality parameters
        </li>
        <li>
          <Link to="/admin/centres">Centre master</Link> – centres, crop acceptance, rates and staff
        </li>
        <li>
          <Link to="/admin/settings">Shared configuration</Link>
        </li>
      </ul>
    </>
  );
}
