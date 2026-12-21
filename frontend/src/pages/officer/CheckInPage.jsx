import { useState } from 'react';
import { useAuth } from '../../auth/AuthContext.jsx';
import FormField from '../../components/FormField.jsx';
import { ErrorMessage, Loading } from '../../components/PageState.jsx';
import BookingDetailPanel from '../bookings/BookingDetailPanel.jsx';
import { StaffBookingActions } from '../centre/StaffBookingPage.jsx';

/** Look up a booking by the reference the farmer shows, verify it, and check it in (FR-6.1, FR-6.2). */
export default function CheckInPage() {
  const { api } = useAuth();
  const [reference, setReference] = useState('');
  const [fieldError, setFieldError] = useState(null);
  const [error, setError] = useState(null);
  const [detail, setDetail] = useState(null);
  const [loading, setLoading] = useState(false);

  const lookUp = async (value) => {
    setLoading(true);
    setError(null);
    setFieldError(null);
    try {
      setDetail(await api.get(`/api/bookings/by-reference/${encodeURIComponent(value)}`));
    } catch (e) {
      setDetail(null);
      if (e.fieldErrors?.length) setFieldError(e.fieldErrors[0].message);
      else if (e.status === 404) setError({ message: 'No booking with that reference at your centres.' });
      else setError(e);
    } finally {
      setLoading(false);
    }
  };

  return (
    <>
      <h1>Check in by reference</h1>
      <form
        className="grid-2"
        onSubmit={(e) => {
          e.preventDefault();
          if (!reference.trim()) setFieldError('Enter the booking reference.');
          else lookUp(reference.trim());
        }}
        noValidate
      >
        <FormField
          label="Booking reference"
          name="reference"
          value={reference}
          autoComplete="off"
          autoCapitalize="characters"
          placeholder="AC-7KQ2M9XD"
          hint="Type it from the farmer’s phone or slip. The AC- prefix is optional."
          error={fieldError}
          onChange={(e) => setReference(e.target.value)}
        />
        <div className="actions">
          <button type="submit" className="button" disabled={loading}>
            Find booking
          </button>
        </div>
      </form>
      {loading && <Loading />}
      <ErrorMessage error={error} />
      {detail && (
        <>
          <Verification detail={detail} />
          <StaffBookingActions detail={detail} onChanged={() => lookUp(detail.booking.reference)} />
          <BookingDetailPanel detail={detail} showFarmer />
        </>
      )}
    </>
  );
}

function Verification({ detail }) {
  const { booking, actions } = detail;
  if (actions.canCheckIn) {
    return <p className="state state--success">✓ Booking is confirmed for today at this centre. Ready to check in.</p>;
  }
  const reasons = {
    CHECKED_IN: `Already checked in with token ${booking.queue?.number}.`,
    CANCELLED: 'This booking was cancelled. Do not check it in.',
    NO_SHOW: 'This booking was marked as a no-show.',
    INSPECTED: 'This booking has already been inspected.',
    COMPLETED: 'This booking is complete.',
  };
  return (
    <p className="state state--error" role="alert">
      ⚠ {reasons[booking.status] ?? `This booking is for another day (${booking.slotDate}). It can only be checked in on its slot date.`}
    </p>
  );
}
