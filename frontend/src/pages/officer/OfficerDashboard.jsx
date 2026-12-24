import { useAuth } from '../../auth/AuthContext.jsx';
import CentrePicker from '../../components/CentrePicker.jsx';
import { Greeting, StatCard, StatGrid } from '../../components/Dashboard.jsx';
import { ErrorMessage, Loading } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { usePolling } from '../../hooks/usePolling.js';

export default function OfficerDashboard() {
  const { user } = useAuth();
  return (
    <>
      <Greeting name={user.fullName}>Procurement officer</Greeting>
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
  return (
    <>
      <h2 className="section-title">
        Today at {centre.name} <span className="muted reference">{centre.code}</span>
      </h2>
      <StatGrid>
        <StatCard icon="calendar" label="Still expected" value={b.CONFIRMED} note="Booked, not yet checked in" />
        <StatCard icon="queue" tone="amber" label="Waiting in queue" value={q.WAITING} note="Checked in, not yet called" />
        <StatCard icon="scale" tone="blue" label="At the counter" value={q.CALLED + q.IN_SERVICE} note="Called or being inspected" />
        <StatCard icon="clipboard-check" label="Inspected today" value={b.INSPECTED + b.COMPLETED} note="Inspection recorded" />
        <StatCard icon="alert" tone="rose" label="No-shows" value={b.NO_SHOW} note="Marked absent today" />
        <StatCard icon="close" tone="grey" label="Cancelled" value={b.CANCELLED} note="Cancelled for today" />
      </StatGrid>
    </>
  );
}
