import CentrePicker from '../../components/CentrePicker.jsx';
import CentreStaffPanel from '../centre/CentreStaffPanel.jsx';

export default function StaffAssignmentPage() {
  return (
    <>
      <h1>Staff assignment</h1>
      <CentrePicker>{(centre) => <CentreStaffPanel key={centre.id} centre={centre} />}</CentrePicker>
    </>
  );
}
