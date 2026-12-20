/** Display helpers shared by the master-data screens. */
const RUPEES = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' });
const DATE = new Intl.DateTimeFormat('en-IN', { day: 'numeric', month: 'short', year: 'numeric' });

export function rupees(amount) {
  if (amount === null || amount === undefined || amount === '') return '—';
  return RUPEES.format(Number(amount));
}

/** Formats an ISO date (yyyy-mm-dd) without shifting it through the browser's time zone. */
export function formatDate(iso) {
  if (!iso) return '—';
  const [y, m, d] = iso.split('-').map(Number);
  return DATE.format(new Date(y, m - 1, d));
}

export function dateRange(from, to) {
  return `${formatDate(from)} → ${to ? formatDate(to) : 'open-ended'}`;
}

/** Today as yyyy-mm-dd in the browser's local time, for date inputs. */
export function todayIso() {
  const now = new Date();
  const pad = (n) => String(n).padStart(2, '0');
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

const UNIT_LABELS = { KG: 'kg', QUINTAL: 'quintal', TONNE: 'tonne' };

export function unitLabel(unit) {
  return UNIT_LABELS[unit] ?? String(unit ?? '').toLowerCase();
}
