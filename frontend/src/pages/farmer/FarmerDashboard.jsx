import { Link } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import StatusBadge from '../../components/StatusBadge.jsx';
import { ErrorMessage, Loading } from '../../components/PageState.jsx';
import { formatDate, timeRange } from '../../utils/format.js';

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
        <UpcomingBookings />
        <section className="card" aria-labelledby="readiness-card">
          <h2 id="readiness-card">Readiness check</h2>
          <p>Get an estimate of how likely your produce is to be accepted, and the slots that suit it, before you travel.</p>
          <Link to="/farmer/readiness">Check readiness</Link>
        </section>
        <OutcomesCard />
      </div>
    </>
  );
}

function UpcomingBookings() {
  const confirmed = useApiData('/api/bookings/my', { status: 'CONFIRMED', size: 3 });
  const checkedIn = useApiData('/api/bookings/my', { status: 'CHECKED_IN', size: 3 });
  const items = [...(checkedIn.data?.items ?? []), ...(confirmed.data?.items ?? [])]
    .sort((a, b) => `${a.slotDate}${a.startTime}`.localeCompare(`${b.slotDate}${b.startTime}`))
    .slice(0, 3);
  return (
    <section className="card" aria-labelledby="bookings-card">
      <h2 id="bookings-card">Upcoming bookings</h2>
      {confirmed.loading || checkedIn.loading ? (
        <Loading />
      ) : confirmed.error ? (
        <ErrorMessage error={confirmed.error} onRetry={confirmed.reload} />
      ) : items.length ? (
        <ul className="link-list">
          {items.map((b) => (
            <li key={b.id}>
              <Link to={`/farmer/bookings/${b.id}`}>
                {formatDate(b.slotDate)}, {timeRange(b.startTime, b.endTime)} at {b.centre.name}
              </Link>{' '}
              {b.queue ? <span className="tag">Token {b.queue.number}</span> : <StatusBadge status={b.status} />}
            </li>
          ))}
        </ul>
      ) : (
        <p>No upcoming bookings.</p>
      )}
      <p className="actions">
        <Link to="/farmer/book">Book a slot</Link>
        <Link to="/farmer/bookings">All bookings</Link>
      </p>
    </section>
  );
}

function OutcomesCard() {
  const dash = useApiData('/api/dashboard/farmer');
  const payments = useApiData('/api/payments/my', { size: 1, status: 'PENDING' });
  return (
    <section className="card" aria-labelledby="outcomes-card">
      <h2 id="outcomes-card">Results and payments</h2>
      {dash.loading ? (
        <Loading />
      ) : dash.error ? (
        <ErrorMessage error={dash.error} onRetry={dash.reload} />
      ) : (
        <>
          <p className="metric">
            <strong>{dash.data.bookingsByStatus.COMPLETED ?? 0}</strong> completed bookings
          </p>
          <p className="metric">
            <strong>{payments.data?.totalItems ?? 0}</strong> payments pending
          </p>
          <p className="metric">
            <strong>{dash.data.unreadNotifications}</strong> unread notifications
          </p>
          <p className="actions">
            <Link to="/farmer/results">Results</Link>
            <Link to="/farmer/payments">Payments</Link>
            <Link to="/notifications">Notifications</Link>
          </p>
        </>
      )}
    </section>
  );
}
