import { useState } from 'react';
import { Link, useLocation, useParams } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext.jsx';
import { ErrorMessage, Loading, Success } from '../../components/PageState.jsx';
import ReasonAction from '../../components/ReasonAction.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { usePolling } from '../../hooks/usePolling.js';
import { formatDateTime, unitLabel } from '../../utils/format.js';
import BookingDetailPanel from '../bookings/BookingDetailPanel.jsx';
import ProcurementPanel from '../procurement/ProcurementPanel.jsx';

const LIVE_STATUSES = ['CHECKED_IN'];

/** One booking for the farmer, with the live queue token on the day (FR-6.8) and cancellation (FR-5.5). */
export default function FarmerBookingPage() {
  const { bookingId } = useParams();
  const { api } = useAuth();
  const location = useLocation();
  const detail = useApiData(`/api/bookings/${bookingId}`);
  const [message, setMessage] = useState(location.state?.justBooked ? 'Booking confirmed. Keep the reference handy.' : null);
  const live = LIVE_STATUSES.includes(detail.data?.booking.status);
  usePolling(detail.reload, 15, live);

  if (detail.loading && !detail.data) return <Loading />;
  if (detail.error) return <ErrorMessage error={detail.error} onRetry={detail.reload} />;
  const { actions } = detail.data;

  return (
    <>
      <p>
        <Link to="/farmer/bookings">← My bookings</Link>
      </p>
      <h1>Booking details</h1>
      <Success>{message}</Success>
      {live && <p className="field__hint">This page refreshes every 15 seconds while you are in the queue.</p>}
      <BookingDetailPanel detail={detail.data} />
      {['INSPECTED', 'COMPLETED'].includes(detail.data.booking.status) && (
        <ProcurementPanel bookingId={bookingId} unit={unitLabel(detail.data.booking.crop.unit)} />
      )}
      {actions.canCancel && (
        <section className="panel" aria-labelledby="cancel-booking">
          <h2 id="cancel-booking">Cancel this booking</h2>
          <p>You can cancel until {formatDateTime(actions.cancelDeadline)}. The slot is then freed for other farmers.</p>
          <ReasonAction
            label="Cancel booking"
            confirmLabel="Yes, cancel booking"
            required={false}
            onConfirm={async (reason) => {
              await api.post(`/api/bookings/${bookingId}/cancel`, { reason });
              setMessage('Booking cancelled.');
              detail.reload();
            }}
          />
        </section>
      )}
      {detail.data.booking.status === 'CONFIRMED' && !actions.canCancel && (
        <p className="state state--info">The cancellation window has closed. Contact the centre if you cannot come.</p>
      )}
    </>
  );
}
