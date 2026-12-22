import { Link, useParams } from 'react-router-dom';
import DataTable from '../../components/DataTable.jsx';
import { ErrorMessage, Loading } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { formatDateTime, timeRange, weekdayDate } from '../../utils/format.js';
import { BandBadge, waitLabel } from '../advisor/advisorFormat.jsx';

/** The saved result of one readiness check, with its factors and ranked slots (FR-13.5 to FR-13.8). */
export default function ReadinessResultPage() {
  const { assessmentId } = useParams();
  const result = useApiData(`/api/readiness/assessments/${assessmentId}`);
  if (result.loading) return <Loading />;
  if (result.error) return <ErrorMessage error={result.error} onRetry={result.reload} />;
  const a = result.data;
  const bookLink = (slot) =>
    `/farmer/book?cropId=${a.cropId}&centreId=${a.centreId}&slotId=${slot.slotId}&quantity=${a.quantity}&assessmentId=${a.id}`;

  return (
    <>
      <p>
        <Link to="/farmer/readiness">← Readiness check</Link>
      </p>
      <h1>Readiness result</h1>
      <section className="panel" aria-labelledby="estimate">
        <h2 id="estimate">
          <BandBadge band={a.band} />
        </h2>
        <p className="metric">
          <strong>{a.score}</strong> / 100
        </p>
        <p>
          {a.cropName}, {a.moisturePercent}% moisture, {a.daysSinceHarvest} days since harvest, {a.storageCondition}. Checked{' '}
          {formatDateTime(a.createdAt)} with rule set v{a.ruleSetVersion}.
        </p>
        {a.lowConfidence && (
          <p className="state state--info">
            Low confidence: this centre has only {a.evidenceSamples} past inspections for produce like yours, so the estimate
            can’t say “Likely” yet.
          </p>
        )}
        <p className="field__hint">{a.disclaimer}</p>
      </section>
      {a.actions.length > 0 && (
        <section className="panel" aria-labelledby="what-helps">
          <h2 id="what-helps">What would help</h2>
          <ul>
            {a.actions.map((x) => (
              <li key={x}>{x}</li>
            ))}
          </ul>
        </section>
      )}
      <section className="panel" aria-labelledby="factors">
        <h2 id="factors">How the score was worked out</h2>
        <DataTable
          caption="Score factors"
          rowKey="code"
          rows={a.factors}
          columns={[
            { key: 'label', header: 'Factor', render: (f) => (f.top ? <strong>{f.label}</strong> : f.label) },
            { key: 'points', header: 'Points', render: (f) => `${Number(f.points).toFixed(1)} of ${f.weight}` },
            { key: 'explanation', header: 'Why' },
          ]}
        />
      </section>
      <section className="panel" aria-labelledby="slots">
        <h2 id="slots">Suggested slots</h2>
        {a.bookingId ? (
          <p>
            You booked from this check. <Link to={`/farmer/bookings/${a.bookingId}`}>See the booking</Link>.
          </p>
        ) : (
          <p>Best first. You choose: nothing is booked until you confirm.</p>
        )}
        <DataTable
          caption="Ranked slots"
          rowKey="slotId"
          rows={a.rankedSlots}
          emptyText="No open slots at this centre in the next two weeks."
          columns={[
            { key: 'rank', header: 'Rank' },
            { key: 'date', header: 'Slot', render: (s) => `${weekdayDate(s.date)}, ${timeRange(s.startTime, s.endTime)}` },
            { key: 'combinedScore', header: 'Match', render: (s) => `${Math.round(Number(s.combinedScore))} / 100` },
            { key: 'waitBand', header: 'Usual wait', render: (s) => waitLabel(s.waitBand) },
            { key: 'note', header: 'Why' },
            {
              key: 'book',
              header: 'Book',
              render: (s) => (!a.bookingId && s.stillBookable ? <Link to={bookLink(s)}>Book this slot</Link> : '—'),
            },
          ]}
        />
      </section>
    </>
  );
}
