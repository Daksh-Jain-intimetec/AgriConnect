import CentrePicker from '../../components/CentrePicker.jsx';
import CentreBookingsPanel from '../centre/CentreBookingsPanel.jsx';

export default function ArrivalsPage() {
  return (
    <>
      <h1>Arrivals today</h1>
      <p>Check the farmer’s booking reference before checking them in. A token is issued only on check-in.</p>
      <CentrePicker>{(centre) => <CentreBookingsPanel key={centre.id} centre={centre} arrivals />}</CentrePicker>
    </>
  );
}
