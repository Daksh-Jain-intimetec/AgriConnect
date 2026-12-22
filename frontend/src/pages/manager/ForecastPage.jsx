import { useState } from 'react';
import CentrePicker from '../../components/CentrePicker.jsx';
import DataTable from '../../components/DataTable.jsx';
import FormField from '../../components/FormField.jsx';
import { Empty, ErrorMessage, Loading } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { unitLabel, weekdayDate } from '../../utils/format.js';

/** Demand estimate for planning capacity (section 10.3). Only at centres where AI features are enabled. */
export default function ForecastPage() {
  return (
    <>
      <h1>Demand forecast</h1>
      <p>An estimate to help plan slot capacity. It does not change any slot by itself.</p>
      <CentrePicker>{(centre) => <CentreForecast key={centre.id} centre={centre} />}</CentrePicker>
    </>
  );
}

function CentreForecast({ centre }) {
  const crops = useApiData(`/api/centres/${centre.id}/crops`);
  const [cropId, setCropId] = useState('');
  const accepted = (crops.data ?? []).filter((c) => c.accepting);
  if (crops.loading) return <Loading />;
  if (crops.error) return <ErrorMessage error={crops.error} onRetry={crops.reload} />;
  return (
    <>
      <div className="grid-2">
        <FormField as="select" label="Crop" name="cropId" value={cropId} onChange={(e) => setCropId(e.target.value)}>
          <option value="">Choose a crop</option>
          {accepted.map((c) => (
            <option key={c.cropId} value={c.cropId}>
              {c.name}
            </option>
          ))}
        </FormField>
      </div>
      {cropId ? <ForecastTable key={cropId} centreId={centre.id} cropId={cropId} /> : <Empty>Choose a crop.</Empty>}
    </>
  );
}

function ForecastTable({ centreId, cropId }) {
  const f = useApiData(`/api/centres/${centreId}/forecast`, { cropId, days: 14 });
  if (f.loading) return <Loading />;
  if (f.error) {
    if (f.error.code === 'AI_NOT_ENABLED')
      return <p className="state state--info">Forecasting is coming soon at this centre. It opens after enough completed bookings.</p>;
    return <ErrorMessage error={f.error} onRetry={f.reload} />;
  }
  const d = f.data;
  return (
    <section className="panel">
      <p>
        {d.method} Average miss over the last {d.windowWeeks} weeks: {d.meanAbsoluteError} {unitLabel(d.unit)}s per day.
      </p>
      <DataTable
        caption={`Estimated ${d.cropName} demand`}
        rowKey="date"
        rows={d.days}
        columns={[
          { key: 'date', header: 'Day', render: (x) => weekdayDate(x.date) },
          { key: 'estimate', header: `Estimate (${unitLabel(d.unit)}s)` },
          { key: 'bookedSoFar', header: 'Booked so far' },
        ]}
      />
    </section>
  );
}
