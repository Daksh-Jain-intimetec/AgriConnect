import { useAuth } from '../../auth/AuthContext.jsx';
import DataTable from '../../components/DataTable.jsx';
import FormField from '../../components/FormField.jsx';
import StatusBadge, { humanise } from '../../components/StatusBadge.jsx';
import { ErrorMessage } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { useForm } from '../../hooks/useForm.js';
import * as rules from '../../hooks/validation.js';

const SEASONS = ['KHARIF', 'RABI', 'ZAID'];

export default function LandAndCropsPage() {
  return (
    <>
      <h1>My land and crops</h1>
      <LandRecords />
      <DeclaredCrops />
    </>
  );
}

function LandRecords() {
  const { api } = useAuth();
  const lands = useApiData('/api/farmer/land-records');
  const form = useForm({ surveyNumber: '', village: '', areaAcres: '' }, (v) => ({
    surveyNumber: rules.required(v.surveyNumber, 'Survey or reference number'),
    village: rules.required(v.village, 'Village'),
    areaAcres: rules.positiveNumber(v.areaAcres, 'Area'),
  }));

  const onSubmit = form.submit(async (values) => {
    await api.post('/api/farmer/land-records', values);
    form.setValues({ surveyNumber: '', village: '', areaAcres: '' });
    lands.reload();
  });

  const remove = async (row) => {
    await api.post(`/api/farmer/land-records/${row.id}/remove`);
    lands.reload();
  };

  return (
    <section className="panel" aria-labelledby="land-title">
      <h2 id="land-title">Land records</h2>
      <DataTable
        caption="Your land records"
        loading={lands.loading}
        error={lands.error}
        onRetry={lands.reload}
        rows={lands.data}
        emptyText="No land records yet. Add your first one below."
        columns={[
          { key: 'surveyNumber', header: 'Survey no.' },
          { key: 'village', header: 'Village' },
          { key: 'areaAcres', header: 'Area (acres)' },
          { key: 'verificationStatus', header: 'Verification', render: (r) => <StatusBadge status={r.verificationStatus} /> },
          {
            key: 'actions',
            header: 'Actions',
            render: (r) => (
              <button type="button" className="button button--link" onClick={() => remove(r)}>
                Remove <span className="visually-hidden">survey {r.surveyNumber}</span>
              </button>
            ),
          },
        ]}
      />
      <form onSubmit={onSubmit} noValidate className="inline-form" aria-label="Add land record">
        <FormField label="Survey or reference no." name="surveyNumber" value={form.values.surveyNumber} onChange={form.onChange} error={form.errors.surveyNumber} />
        <FormField label="Village" name="village" value={form.values.village} onChange={form.onChange} error={form.errors.village} />
        <FormField label="Area (acres)" name="areaAcres" type="number" min="0.01" step="0.01" value={form.values.areaAcres} onChange={form.onChange} error={form.errors.areaAcres} />
        <button type="submit" className="button" disabled={form.submitting}>
          Add land
        </button>
      </form>
      <ErrorMessage error={form.formError} />
    </section>
  );
}

function DeclaredCrops() {
  const { api } = useAuth();
  const declared = useApiData('/api/farmer/crops');
  const catalogue = useApiData('/api/crops');
  const form = useForm({ cropId: '', season: '', areaAcres: '' }, (v) => ({
    cropId: rules.required(v.cropId, 'Crop'),
    season: rules.required(v.season, 'Season'),
    areaAcres: rules.positiveNumber(v.areaAcres, 'Area'),
  }));

  const onSubmit = form.submit(async (values) => {
    await api.post('/api/farmer/crops', { ...values, cropId: Number(values.cropId) });
    form.setValues({ cropId: '', season: '', areaAcres: '' });
    declared.reload();
  });

  const remove = async (row) => {
    await api.post(`/api/farmer/crops/${row.id}/remove`);
    declared.reload();
  };

  return (
    <section className="panel" aria-labelledby="crops-title">
      <h2 id="crops-title">Crops I grow</h2>
      <DataTable
        caption="Your declared crops"
        loading={declared.loading}
        error={declared.error}
        onRetry={declared.reload}
        rows={declared.data}
        emptyText="No crops declared yet."
        columns={[
          { key: 'cropName', header: 'Crop' },
          { key: 'season', header: 'Season', render: (r) => humanise(r.season) },
          { key: 'areaAcres', header: 'Area (acres)' },
          {
            key: 'actions',
            header: 'Actions',
            render: (r) => (
              <button type="button" className="button button--link" onClick={() => remove(r)}>
                Remove <span className="visually-hidden">{r.cropName}</span>
              </button>
            ),
          },
        ]}
      />
      <form onSubmit={onSubmit} noValidate className="inline-form" aria-label="Declare a crop">
        <FormField as="select" label="Crop" name="cropId" value={form.values.cropId} onChange={form.onChange} error={form.errors.cropId}>
          <option value="">Choose…</option>
          {(catalogue.data ?? []).map((c) => (
            <option key={c.id} value={c.id}>
              {c.name}
            </option>
          ))}
        </FormField>
        <FormField as="select" label="Season" name="season" value={form.values.season} onChange={form.onChange} error={form.errors.season}>
          <option value="">Choose…</option>
          {SEASONS.map((s) => (
            <option key={s} value={s}>
              {humanise(s)}
            </option>
          ))}
        </FormField>
        <FormField label="Area (acres)" name="areaAcres" type="number" min="0.01" step="0.01" value={form.values.areaAcres} onChange={form.onChange} error={form.errors.areaAcres} />
        <button type="submit" className="button" disabled={form.submitting}>
          Add crop
        </button>
      </form>
      <ErrorMessage error={form.formError} />
    </section>
  );
}
