import { Link } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext.jsx';
import { DashCard, Greeting, StatCard, StatGrid } from '../../components/Dashboard.jsx';
import Icon from '../../components/Icon.jsx';
import StatusBadge from '../../components/StatusBadge.jsx';
import { ErrorMessage, Loading } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { formatDate, timeRange } from '../../utils/format.js';
import RequirementCards from './RequirementCards.jsx';

/** What the farmer should do next before they can book, with the one page that does it. */
const NEXT_STEPS = {
  VERIFY_MOBILE: {
    title: 'Verify your mobile number',
    text: 'We need to confirm your number with a one-time code before you can book a slot.',
    to: '/farmer/verify-mobile',
    action: 'Verify now',
  },
  ADD_LAND: {
    title: 'Add your land record',
    text: 'Add the survey number, address and a land document. An administrator checks it before you can book.',
    to: '/farmer/land-and-crops',
    action: 'Add land',
  },
  FIX_LAND: {
    title: 'Your land record needs a fix',
    text: 'An administrator could not accept your land record. See the reason and send it again.',
    to: '/farmer/land-and-crops',
    action: 'See the reason',
  },
  WAIT_FOR_LAND_REVIEW: {
    title: 'Your land record is being checked',
    text: 'An administrator is reviewing your land documents. We will notify you as soon as it is done.',
  },
  ACCOUNT_REJECTED: {
    title: 'Your account is on hold',
    text: 'An administrator has put your account on hold. Please contact your procurement centre.',
  },
};

export default function FarmerDashboard() {
  const { user } = useAuth();
  const profile = useApiData('/api/farmer/profile');
  const lands = useApiData('/api/farmer/land-records');
  const crops = useApiData('/api/farmer/crops');
  const dash = useApiData('/api/dashboard/farmer');
  const payments = useApiData('/api/payments/my', { size: 1, status: 'PENDING' });
  const onboarding = profile.data?.onboarding;

  return (
    <>
      <Greeting name={user.fullName}>
        {profile.data?.farmerCode && (
          <>
            Farmer ID <strong className="reference">{profile.data.farmerCode}</strong>
          </>
        )}
      </Greeting>
      <ErrorMessage error={profile.error} onRetry={profile.reload} />
      {onboarding && !onboarding.canBook && <NextStep onboarding={onboarding} />}

      <StatGrid>
        <StatCard icon="sprout" label="Land records" value={lands.data?.length} note={landNote(lands.data)} />
        <StatCard icon="leaf" tone="amber" label="Crops I grow" value={crops.data?.length} />
        <StatCard
          icon="calendar"
          tone="blue"
          label="Completed bookings"
          value={dash.data ? dash.data.bookingsByStatus.COMPLETED ?? 0 : undefined}
        />
        <StatCard icon="wallet" tone="rose" label="Payments pending" value={payments.data?.totalItems} />
      </StatGrid>

      <div className="dash-grid">
        <UpcomingBookings />
        <RequirementsCard />
        {profile.data && <ProfileCard profile={profile.data} />}
        <OutcomesCard dash={dash} />
      </div>
    </>
  );
}

function landNote(lands) {
  if (!lands) return undefined;
  const verified = lands.filter((l) => l.verificationStatus === 'VERIFIED').length;
  return lands.length ? `${verified} verified` : 'None added yet';
}

function NextStep({ onboarding }) {
  const step = NEXT_STEPS[onboarding.nextStep];
  if (!step) return null;
  return (
    <section className="next-step" aria-label="Next step">
      <span className="next-step__icon" aria-hidden="true">
        <Icon name={onboarding.nextStep === 'WAIT_FOR_LAND_REVIEW' ? 'clock' : 'info'} />
      </span>
      <div className="next-step__body">
        <h2>{step.title}</h2>
        <p>{step.text}</p>
        <ol className="steps" aria-label="Before you can book">
          <li className={onboarding.mobileVerified ? 'steps__done' : ''}>
            {onboarding.mobileVerified && <Icon name="check" size={14} />} Mobile verified
          </li>
          <li className={onboarding.landVerified ? 'steps__done' : ''}>
            {onboarding.landVerified && <Icon name="check" size={14} />} Land record verified
          </li>
        </ol>
      </div>
      {step.to && (
        <Link className="button" to={step.to}>
          {step.action}
        </Link>
      )}
    </section>
  );
}

function UpcomingBookings() {
  const confirmed = useApiData('/api/bookings/my', { status: 'CONFIRMED', size: 3 });
  const checkedIn = useApiData('/api/bookings/my', { status: 'CHECKED_IN', size: 3 });
  const items = [...(checkedIn.data?.items ?? []), ...(confirmed.data?.items ?? [])]
    .sort((a, b) => `${a.slotDate}${a.startTime}`.localeCompare(`${b.slotDate}${b.startTime}`))
    .slice(0, 3);
  return (
    <DashCard title="Upcoming bookings" icon="calendar">
      {confirmed.loading || checkedIn.loading ? (
        <Loading />
      ) : confirmed.error ? (
        <ErrorMessage error={confirmed.error} onRetry={confirmed.reload} />
      ) : items.length ? (
        <ul className="dash-list">
          {items.map((b) => (
            <li key={b.id}>
              <span className="dash-list__date">
                <strong>{formatDate(b.slotDate)}</strong>
                <span className="muted">{timeRange(b.startTime, b.endTime)}</span>
              </span>
              <span className="dash-list__main">
                {b.crop?.name ? `${b.crop.name} · ` : ''}
                {b.centre.name}
                <span className="muted reference"> {b.reference}</span>
              </span>
              {b.queue ? <span className="tag">Token {b.queue.number}</span> : <StatusBadge status={b.status} />}
            </li>
          ))}
        </ul>
      ) : (
        <p className="muted">No upcoming bookings.</p>
      )}
    </DashCard>
  );
}

function RequirementsCard() {
  const list = useApiData('/api/farmer/crop-requirements');
  return (
    <DashCard title="Centres are buying" icon="megaphone">
      {list.loading ? (
        <Loading />
      ) : list.error ? (
        <ErrorMessage error={list.error} onRetry={list.reload} />
      ) : list.data.length ? (
        <>
          <RequirementCards items={list.data} limit={3} />
          {list.data.length > 3 && <p className="muted">And {list.data.length - 3} more under Crop requirements.</p>}
        </>
      ) : (
        <p className="muted">No centre in your district has published a requirement right now.</p>
      )}
    </DashCard>
  );
}

function ProfileCard({ profile }) {
  return (
    <DashCard title="My details" icon="user">
      <dl className="details">
        <dt>Farmer ID</dt>
        <dd className="reference">{profile.farmerCode}</dd>
        <dt>Mobile</dt>
        <dd>
          {profile.mobile} <StatusBadge status={profile.mobileVerifiedAt ? 'VERIFIED' : 'PENDING'} />
        </dd>
        <dt>Village</dt>
        <dd>{profile.place?.label ?? '—'}</dd>
        <dt>Account</dt>
        <dd>
          <StatusBadge status={profile.verificationStatus} />
        </dd>
      </dl>
    </DashCard>
  );
}

function OutcomesCard({ dash }) {
  return (
    <DashCard title="Activity" icon="activity">
      {dash.loading ? (
        <Loading />
      ) : dash.error ? (
        <ErrorMessage error={dash.error} onRetry={dash.reload} />
      ) : (
        <dl className="details">
          <dt>Confirmed bookings</dt>
          <dd>{dash.data.bookingsByStatus.CONFIRMED ?? 0}</dd>
          <dt>Inspected</dt>
          <dd>{dash.data.bookingsByStatus.INSPECTED ?? 0}</dd>
          <dt>Completed</dt>
          <dd>{dash.data.bookingsByStatus.COMPLETED ?? 0}</dd>
          <dt>Unread notifications</dt>
          <dd>{dash.data.unreadNotifications}</dd>
        </dl>
      )}
    </DashCard>
  );
}
