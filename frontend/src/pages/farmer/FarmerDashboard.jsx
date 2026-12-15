import { Link } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import StatusBadge from '../../components/StatusBadge.jsx';
import { ErrorMessage, Loading } from '../../components/PageState.jsx';

export default function FarmerDashboard() {
  const { user } = useAuth();
  const profile = useApiData('/api/farmer/profile');
  const lands = useApiData('/api/farmer/land-records');
  const crops = useApiData('/api/farmer/crops');

  return (
    <>
      <h1>Welcome, {user.fullName}</h1>
      <div className="cards">
        <section className="card" aria-labelledby="profile-card">
          <h2 id="profile-card">Profile</h2>
          {profile.loading ? (
            <Loading />
          ) : profile.error ? (
            <ErrorMessage error={profile.error} onRetry={profile.reload} />
          ) : (
            <>
              <p>
                Verification: <StatusBadge status={profile.data.verificationStatus} />
              </p>
              <p>District: {profile.data.district}</p>
              <Link to="/farmer/profile">Edit profile</Link>
            </>
          )}
        </section>
        <section className="card" aria-labelledby="land-card">
          <h2 id="land-card">Land and crops</h2>
          {lands.loading || crops.loading ? (
            <Loading />
          ) : (
            <>
              <p className="metric">
                <strong>{lands.data?.length ?? 0}</strong> land records
              </p>
              <p className="metric">
                <strong>{crops.data?.length ?? 0}</strong> declared crops
              </p>
              <Link to="/farmer/land-and-crops">Manage land and crops</Link>
            </>
          )}
        </section>
        <section className="card card--muted" aria-labelledby="bookings-card">
          <h2 id="bookings-card">Upcoming bookings</h2>
          <p>Slot booking opens in Phase 4. Your bookings, queue tokens and payments will appear here.</p>
        </section>
        <section className="card card--muted" aria-labelledby="readiness-card">
          <h2 id="readiness-card">Readiness check</h2>
          <p>
            <span className="tag">Coming soon</span> The Readiness and Dispatch Advisor estimates how likely your produce
            is to be accepted before you travel.
          </p>
        </section>
      </div>
    </>
  );
}
