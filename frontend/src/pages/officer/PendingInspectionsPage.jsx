import CentrePicker from '../../components/CentrePicker.jsx';
import { CentreQueue } from './QueuePage.jsx';

export default function PendingInspectionsPage() {
  return (
    <>
      <h1>Pending inspections</h1>
      <p>Farmers who have been called to the counter and are waiting for their inspection to be recorded.</p>
      <CentrePicker>{(centre) => <CentreQueue key={centre.id} centre={centre} atCounterOnly />}</CentrePicker>
    </>
  );
}
