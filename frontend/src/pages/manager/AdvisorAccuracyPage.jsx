import { useState } from 'react';
import { useAuth } from '../../auth/AuthContext.jsx';
import CentrePicker from '../../components/CentrePicker.jsx';
import DataTable from '../../components/DataTable.jsx';
import FormField from '../../components/FormField.jsx';
import { ErrorMessage, Loading } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { addDaysIso, todayIso } from '../../utils/format.js';

const BANDS = ['LIKELY', 'UNCERTAIN', 'UNLIKELY'];
const DECISIONS = ['ACCEPTED', 'PARTIALLY_ACCEPTED', 'REJECTED'];

/** Predicted bands against inspection decisions (FR-13.11). Admins see every centre. */
export default function AdvisorAccuracyPage() {
  const { user } = useAuth();
  const isAdmin = user.roles.includes('ADMIN');
  const [from, setFrom] = useState(addDaysIso(todayIso(), -90));
  const [to, setTo] = useState(todayIso());
  const range = (
    <div className="grid-2">
      <FormField label="From" name="from" type="date" value={from} onChange={(e) => setFrom(e.target.value)} />
      <FormField label="To" name="to" type="date" value={to} onChange={(e) => setTo(e.target.value)} />
    </div>
  );
  return (
    <>
      <h1>Advisor accuracy</h1>
      <p>
        How the readiness estimates compared with inspection decisions. “Likely” counts as right when the produce was accepted or
        partly accepted; “Unlikely” when it was rejected. “Uncertain” is shown but not scored.
      </p>
      {range}
      {isAdmin ? <AccuracyReport from={from} to={to} /> : <CentrePicker>{(c) => <AccuracyReport key={c.id} centreId={c.id} from={from} to={to} />}</CentrePicker>}
    </>
  );
}

function AccuracyReport({ centreId, from, to }) {
  const report = useApiData('/api/reports/readiness-accuracy', { centreId, from, to });
  if (report.loading) return <Loading />;
  if (report.error) return <ErrorMessage error={report.error} onRetry={report.reload} />;
  const r = report.data;
  return (
    <>
      <Accuracy title="All rule set versions" v={r.overall} />
      {r.byRuleSetVersion.map((v) => (
        <Accuracy key={v.ruleSetVersion} title={`Rule set v${v.ruleSetVersion}`} v={v} />
      ))}
    </>
  );
}

function Accuracy({ title, v }) {
  return (
    <section className="panel">
      <h2>{title}</h2>
      <p>
        {v.assessments} checks with an inspection; {v.scored} scored; {v.hits} right.{' '}
        {v.accuracy !== null && v.accuracy !== undefined ? (
          <strong>Accuracy {(Number(v.accuracy) * 100).toFixed(1)}%</strong>
        ) : (
          'Not enough scored checks yet.'
        )}
      </p>
      <DataTable
        caption={`${title}: predicted band against inspection decision`}
        rowKey="band"
        rows={BANDS.map((band) => ({ band, ...v.matrix[band] }))}
        columns={[
          { key: 'band', header: 'Predicted' },
          ...DECISIONS.map((d) => ({ key: d, header: d.replace('_', ' ').toLowerCase() })),
        ]}
      />
    </section>
  );
}
