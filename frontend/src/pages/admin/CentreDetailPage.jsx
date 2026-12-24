import { Link, useParams } from 'react-router-dom';
import StatusBadge from '../../components/StatusBadge.jsx';
import { ErrorMessage, Loading } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import CentreCropsPanel from '../centre/CentreCropsPanel.jsx';
import CentreStaffPanel from '../centre/CentreStaffPanel.jsx';

export default function CentreDetailPage() {
  const { centreId } = useParams();
  const centre = useApiData(`/api/centres/${centreId}`);

  return (
    <>
      <p>
        <Link to="/admin/centres">← All centres</Link>
      </p>
      {centre.loading && <Loading />}
      <ErrorMessage error={centre.error} onRetry={centre.reload} />
      {centre.data && (
        <>
          <h1>
            {centre.data.name} <small>({centre.data.code})</small>
          </h1>
          <p>
            {centre.data.place?.label ?? centre.data.district}
            {centre.data.address ? ` · ${centre.data.address}` : ''} · <StatusBadge status={centre.data.status} />
          </p>
          <CentreCropsPanel centre={centre.data} />
          <CentreStaffPanel centre={centre.data} />
        </>
      )}
    </>
  );
}
