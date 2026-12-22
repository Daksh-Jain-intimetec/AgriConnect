import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useAuth } from '../../auth/AuthContext.jsx';
import { ErrorMessage, Loading, Success } from '../../components/PageState.jsx';
import ReasonAction from '../../components/ReasonAction.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import BookingDetailPanel from '../bookings/BookingDetailPanel.jsx';
import ReadinessNotePanel from '../advisor/ReadinessNotePanel.jsx';
import ProcurementPanel from '../procurement/ProcurementPanel.jsx';
import { unitLabel } from '../../utils/format.js';

/** One booking as centre staff see it, with the actions their role allows right now. */
export default function StaffBookingPage() {
  const { bookingId } = useParams();
  const detail = useApiData(`/api/bookings/${bookingId}`);
  if (detail.loading && !detail.data) return <Loading />;
  if (detail.error) return <ErrorMessage error={detail.error} onRetry={detail.reload} />;
  return (
    <>
      <h1>Booking {detail.data.booking.reference}</h1>
      <StaffBookingActions detail={detail.data} onChanged={detail.reload} />
      <ProcurementPanel bookingId={bookingId} unit={unitLabel(detail.data.booking.crop.unit)} onChanged={detail.reload} />
      <BookingDetailPanel detail={detail.data} showFarmer />
      <ReadinessNotePanel bookingId={bookingId} />
    </>
  );
}

/** Check in, cancel, no-show and inspect, shown only when the server says they are allowed. */
export function StaffBookingActions({ detail, onChanged }) {
  const { api } = useAuth();
  const [message, setMessage] = useState(null);
  const [error, setError] = useState(null);
  const { booking, actions } = detail;

  const run = async (action) => {
    setMessage(null);
    setError(null);
    try {
      setMessage(await action());
      onChanged();
    } catch (e) {
      setError(e);
    }
  };

  const any = actions.canCheckIn || actions.canCancel || actions.canMarkNoShow || actions.canInspect;
  return (
    <>
      <Success>{message}</Success>
      <ErrorMessage error={error} />
      {any && (
        <section className="panel" aria-label="Actions">
          <div className="actions">
            {actions.canCheckIn && (
              <button
                type="button"
                className="button"
                onClick={() =>
                  run(async () => {
                    const row = await api.post(`/api/queue/check-in/${booking.id}`);
                    return `Checked in. Token ${row.entry.number}.`;
                  })
                }
              >
                Check in
              </button>
            )}
            {actions.canInspect && (
              <Link className="button" to={`/officer/inspections/${booking.id}`}>
                Record inspection
              </Link>
            )}
          </div>
          {actions.canCancel && (
            <ReasonAction
              label="Cancel booking"
              confirmLabel="Cancel booking"
              hint="The farmer sees this reason."
              onConfirm={(reason) => api.post(`/api/bookings/${booking.id}/cancel`, { reason }).then(() => {
                setMessage('Booking cancelled and capacity released.');
                onChanged();
              })}
            />
          )}
          {actions.canMarkNoShow && (
            <ReasonAction
              label="Mark no-show"
              onConfirm={(reason) => api.post(`/api/bookings/${booking.id}/no-show`, { reason }).then(() => {
                setMessage('Marked as no-show.');
                onChanged();
              })}
            />
          )}
        </section>
      )}
    </>
  );
}
