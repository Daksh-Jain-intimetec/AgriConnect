import { useApiData } from '../../hooks/useApiData.js';
import { formatDateTime } from '../../utils/format.js';
import { BandBadge } from './advisorFormat.jsx';

/**
 * The farmer's own readiness check, if the booking was made from one (FR-13.10). Shown to staff as a note only:
 * it never decides the inspection.
 */
export default function ReadinessNotePanel({ bookingId }) {
  const note = useApiData(`/api/bookings/${bookingId}/readiness-note`);
  if (note.loading || note.error || !note.data) return null;
  const n = note.data;
  return (
    <section className="panel panel--note" aria-labelledby="readiness-note">
      <h2 id="readiness-note">Farmer’s readiness check</h2>
      <p>
        <BandBadge band={n.band} /> Score {n.score} / 100, rule set v{n.ruleSetVersion}, checked {formatDateTime(n.createdAt)}.
        {n.lowConfidence && ` Low confidence (${n.evidenceSamples} past inspections in this moisture band).`}
      </p>
      {n.topFactors.length > 0 && (
        <ul>
          {n.topFactors.map((f) => (
            <li key={f}>{f}</li>
          ))}
        </ul>
      )}
      <p className="field__hint">{n.disclaimer}</p>
    </section>
  );
}
