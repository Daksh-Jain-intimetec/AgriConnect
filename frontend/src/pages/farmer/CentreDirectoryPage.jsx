import { AiTag } from '../advisor/advisorFormat.jsx';
import { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import DataTable from '../../components/DataTable.jsx';
import FormField from '../../components/FormField.jsx';
import LocationFields from '../../components/LocationFields.jsx';
import { Empty, ErrorMessage, Loading } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { formatDate, rupees, unitLabel } from '../../utils/format.js';

/** Centres that accept a crop, with today's rate and how many slots are open (FR-4.3). */
export default function CentreDirectoryPage() {
  const crops = useApiData('/api/crops');
  const [params, setParams] = useSearchParams();
  const cropId = params.get('cropId') ?? '';
  const profile = useApiData('/api/farmer/profile');
  const [text, setText] = useState(params.get('q') ?? '');
  const home = profile.data?.place;
  // Start in the farmer's own district; they can widen to the state or the whole country.
  const stateId = params.get('stateId') ?? (params.has('any') ? '' : home ? String(home.stateId) : '');
  const districtId = params.get('districtId') ?? (params.has('any') ? '' : home ? String(home.districtId) : '');

  const update = (changes) => {
    const next = new URLSearchParams(params);
    Object.entries(changes).forEach(([k, v]) => (v ? next.set(k, v) : next.delete(k)));
    setParams(next, { replace: true });
  };

  return (
    <>
      <h1>Centre directory</h1>
      <p className="muted">Choose your crop to see which centres are buying it, at what rate, and when they have free slots.</p>
      {crops.loading ? (
        <Loading />
      ) : crops.error ? (
        <ErrorMessage error={crops.error} onRetry={crops.reload} />
      ) : (
        <form
          className="grid-3"
          onSubmit={(e) => {
            e.preventDefault();
            update({ q: text.trim() });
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
          <FormField label="Centre name or code" name="q" value={text} onChange={(e) => setText(e.target.value)} />
          <div className="actions">
            <button type="submit" className="button button--secondary">
              Search
            </button>
          </div>
        </form>
      )}
      <LocationFields
        filter
        village="none"
        className="grid-3"
        value={{ stateId, districtId, villageId: '' }}
        onChange={(patch) => update({ stateId: patch.stateId ?? stateId, districtId: patch.districtId ?? '', any: '1' })}
      />
      {cropId ? (
        <CentreResults cropId={cropId} stateId={stateId} districtId={districtId} q={params.get('q')} />
      ) : (
        <Empty>Choose a crop to see centres.</Empty>
      )}
    </>
  );
}

function CentreResults({ cropId, stateId, districtId, q }) {
  const centres = useApiData('/api/directory/centres', { cropId, stateId, districtId, q });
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
        { key: 'place', header: 'Place', render: (c) => (c.address ? `${c.address}, ${c.place}` : c.place) },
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
