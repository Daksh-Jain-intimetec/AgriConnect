import CentrePicker from '../../components/CentrePicker.jsx';
import CentreCropsPanel from '../centre/CentreCropsPanel.jsx';

export default function CropAcceptancePage() {
  return (
    <>
      <h1>Crop acceptance</h1>
      <CentrePicker>{(centre) => <CentreCropsPanel key={centre.id} centre={centre} />}</CentrePicker>
    </>
  );
}
