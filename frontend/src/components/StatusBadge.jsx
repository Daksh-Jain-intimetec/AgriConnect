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
