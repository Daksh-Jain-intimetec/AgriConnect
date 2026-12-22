import { AiTag } from '../advisor/advisorFormat.jsx';
import { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import DataTable from '../../components/DataTable.jsx';
import FormField from '../../components/FormField.jsx';
import { Empty, ErrorMessage, Loading } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { formatDate, rupees, unitLabel } from '../../utils/format.js';

/** Centres that accept a crop, with today's rate and how many slots are open (FR-4.3). */
export default function CentreDirectoryPage() {
  const crops = useApiData('/api/crops');
  const [params, setParams] = useSearchParams();
  const cropId = params.get('cropId') ?? '';
  const [district, setDistrict] = useState(params.get('district') ?? '');
  const [text, setText] = useState(params.get('q') ?? '');

  const update = (changes) => {
    const next = new URLSearchParams(params);
    Object.entries(changes).forEach(([k, v]) => (v ? next.set(k, v) : next.delete(k)));
    setParams(next, { replace: true });
  };

  return (
    <>
      <h1>Centre directory</h1>
      <p>Choose your crop to see which centres are buying it, at what rate, and when they have free slots.</p>
      {crops.loading ? (
        <Loading />
      ) : crops.error ? (
        <ErrorMessage error={crops.error} onRetry={crops.reload} />
      ) : (
        <form
          className="grid-3"
          onSubmit={(e) => {
            e.preventDefault();
            update({ district: district.trim(), q: text.trim() });
          }}
        >
          <FormField as="select" label="Crop" name="cropId" value={cropId} onChange={(e) => update({ cropId: e.target.value })}>
            <option value="">Choose a crop</option>
            {crops.data.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </FormField>
          <FormField label="District" name="district" value={district} onChange={(e) => setDistrict(e.target.value)} />
          <FormField label="Centre name or code" name="q" value={text} onChange={(e) => setText(e.target.value)} />
          <div className="actions">
            <button type="submit" className="button button--secondary">
              Search
            </button>
          </div>
        </form>
      )}
      {cropId ? (
        <CentreResults cropId={cropId} district={params.get('district')} q={params.get('q')} />
      ) : (
        <Empty>Choose a crop to see centres.</Empty>
      )}
    </>
  );
}

function CentreResults({ cropId, district, q }) {
  const centres = useApiData('/api/directory/centres', { cropId, district, q });
  return (
    <DataTable
      caption="Centres accepting this crop"
      loading={centres.loading}
      error={centres.error}
      onRetry={centres.reload}
      rows={centres.data}
      rowKey="centreId"
      emptyText="No centre is accepting this crop right now. Try another district or check back later."
      columns={[
        { key: 'name', header: 'Centre', render: (c) => (<>{c.name} ({c.code}) <AiTag ai={c.ai} /></>) },
        { key: 'location', header: 'Location', render: (c) => `${c.location}, ${c.district}` },
        {
          key: 'rate',
          header: "Today's rate",
          render: (c) => (c.currentRate ? `${rupees(c.currentRate.ratePerUnit)} per ${unitLabel(c.unit)}` : 'Not set'),
        },
        {
          key: 'slots',
          header: 'Open slots',
          render: (c) => (c.openSlots ? `${c.openSlots}, next on ${formatDate(c.nextSlotDate)}` : 'None in the next 30 days'),
        },
        {
          key: 'book',
          header: 'Book',
          render: (c) =>
            c.openSlots ? <Link to={`/farmer/book?centreId=${c.centreId}&cropId=${c.cropId}`}>See slots</Link> : '—',
        },
      ]}
    />
  );
}
