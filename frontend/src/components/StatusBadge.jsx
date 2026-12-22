/** Status shown with text and an icon, never colour alone. */
const TONES = {
  ACTIVE: ['success', '●'],
  VERIFIED: ['success', '✓'],
  COMPLETED: ['success', '✓'],
  CONFIRMED: ['info', '✓'],
  PENDING: ['warning', '◷'],
  INACTIVE: ['muted', '○'],
  REJECTED: ['danger', '✕'],
  CANCELLED: ['muted', '✕'],
  CURRENT: ['success', '●'],
  SCHEDULED: ['info', '◷'],
  ENDED: ['muted', '○'],
  ACCEPTING: ['success', '✓'],
  NOT_ACCEPTING: ['muted', '○'],
  OPEN: ['success', '●'],
  CLOSED: ['warning', '■'],
  CHECKED_IN: ['info', '➜'],
  INSPECTED: ['success', '✓'],
  NO_SHOW: ['danger', '✕'],
  WAITING: ['warning', '◷'],
  CALLED: ['info', '📣'],
  IN_SERVICE: ['info', '⚖'],
  ACCEPTED: ['success', '✓'],
  PARTIALLY_ACCEPTED: ['warning', '◐'],
  APPROVED: ['success', '✓'],
  PENDING_APPROVAL: ['warning', '◷'],
  PROCESSING: ['info', '⟳'],
  FAILED: ['danger', '✕'],
  ON_HOLD: ['warning', '■'],
};

export function humanise(value) {
  return String(value ?? '')
    .toLowerCase()
    .replaceAll('_', ' ')
    .replace(/^\w/, (c) => c.toUpperCase());
}

export default function StatusBadge({ status }) {
  const [tone, icon] = TONES[status] ?? ['muted', '•'];
  return (
    <span className={`badge badge--${tone}`}>
      <span aria-hidden="true">{icon}</span> {humanise(status)}
    </span>
  );
}
