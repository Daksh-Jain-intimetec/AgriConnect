import { Link } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext.jsx';
import CentrePicker from '../../components/CentrePicker.jsx';
import { ErrorMessage, Loading } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { usePolling } from '../../hooks/usePolling.js';

export default function OfficerDashboard() {
  const { user } = useAuth();
  return (
    <>
      <h1>Officer dashboard</h1>
      <p>Welcome, {user.fullName}.</p>
      <CentrePicker>{(centre) => <TodayAtCentre key={centre.id} centre={centre} />}</CentrePicker>
    </>
  );
}

/** Today's arrivals and queue at one centre, refreshed every 30 seconds. */
export function TodayAtCentre({ centre }) {
  const summary = useApiData(`/api/centres/${centre.id}/day-summary`);
  usePolling(summary.reload, 30);
  if (summary.loading && !summary.data) return <Loading />;
  if (summary.error) return <ErrorMessage error={summary.error} onRetry={summary.reload} />;
  const b = summary.data.bookings;
  const q = summary.data.queue;
  const cards = [
    ['Still expected', b.CONFIRMED, 'Confirmed bookings not yet checked in', '/officer/arrivals'],
    ['Waiting in queue', q.WAITING, 'Checked in, not yet called', '/officer/queue'],
    ['At the counter', q.CALLED + q.IN_SERVICE, 'Called or being inspected', '/officer/inspections'],
    ['Inspected today', b.INSPECTED + b.COMPLETED, 'Inspection recorded', '/officer/arrivals'],
    ['No-shows', b.NO_SHOW, 'Marked absent today', '/officer/arrivals'],
    ['Cancelled', b.CANCELLED, 'Cancelled bookings for today', '/officer/arrivals'],
  ];
  return (
    <div className="cards">
      {cards.map(([title, value, hint, to]) => (
        <section key={title} className="card">
          <h2>{title}</h2>
          <p className="metric">
            <strong>{value}</strong>
          </p>
          <p className="field__hint">{hint}</p>
          <Link to={to}>Open</Link>
        </section>
      ))}
    </div>
  );
}
