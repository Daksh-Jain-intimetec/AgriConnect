/** Labels for advisor results. Bands always read as estimates, never as a promise. */
const BANDS = {
  LIKELY: ['success', '✓', 'Likely to be accepted'],
  UNCERTAIN: ['warning', '◐', 'Uncertain'],
  UNLIKELY: ['danger', '✕', 'Unlikely to be accepted'],
};

export function BandBadge({ band }) {
  const [tone, icon, label] = BANDS[band] ?? ['muted', '•', band];
  return (
    <span className={`badge badge--${tone}`}>
      <span aria-hidden="true">{icon}</span> {label} (estimate)
    </span>
  );
}

const WAITS = { LOW: 'Low', MEDIUM: 'Medium', HIGH: 'High', UNKNOWN: 'No history yet' };

export function waitLabel(band) {
  return WAITS[band] ?? band;
}

/** "Coming soon" or "AI off" tag for centres where the advisor is not open. */
export function AiTag({ ai }) {
  if (!ai || ai.aiEnabled) return null;
  if (ai.aiStatus === 'DISABLED_BY_ADMIN') return <span className="tag">AI off</span>;
  return (
    <span className="tag" title={ai.progressLabel}>
      AI coming soon <span className="visually-hidden">({ai.progressLabel})</span>
    </span>
  );
}
