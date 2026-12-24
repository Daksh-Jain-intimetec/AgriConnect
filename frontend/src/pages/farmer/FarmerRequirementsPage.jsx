import { Empty, ErrorMessage, Loading } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import RequirementCards from './RequirementCards.jsx';

export default function FarmerRequirementsPage() {
  const list = useApiData('/api/farmer/crop-requirements');
  return (
    <>
      <h1>Crop requirements</h1>
      <p className="muted">
        What procurement centres in your district want to buy right now. You also get a notification when a centre
        publishes a requirement for a crop you grow.
      </p>
      <section className="panel">
        {list.loading ? (
          <Loading />
        ) : list.error ? (
          <ErrorMessage error={list.error} onRetry={list.reload} />
        ) : list.data.length === 0 ? (
          <Empty>No centre in your district has published a requirement right now.</Empty>
        ) : (
          <RequirementCards items={list.data} />
        )}
      </section>
    </>
  );
}
