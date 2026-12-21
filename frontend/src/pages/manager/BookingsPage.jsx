import CentrePicker from '../../components/CentrePicker.jsx';
import CentreBookingsPanel from '../centre/CentreBookingsPanel.jsx';

export default function BookingsPage() {
  return (
    <>
      <h1>Bookings</h1>
      <CentrePicker>{(centre) => <CentreBookingsPanel key={centre.id} centre={centre} />}</CentrePicker>
    </>
  );
}
