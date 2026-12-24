/** Display helpers shared by the screens. */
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

const DATE_TIME = new Intl.DateTimeFormat('en-IN', { day: 'numeric', month: 'short', hour: 'numeric', minute: '2-digit' });
const WEEKDAY_DATE = new Intl.DateTimeFormat('en-IN', { weekday: 'short', day: 'numeric', month: 'short' });

/** "09:00" from "09:00:00". */
export function formatTime(time) {
  return time ? String(time).slice(0, 5) : '—';
}

export function timeRange(start, end) {
  return `${formatTime(start)}–${formatTime(end)}`;
}

/** An instant (ISO with zone) or a local date-time (no zone) shown in the browser's time. */
export function formatDateTime(value) {
  if (!value) return '—';
  return DATE_TIME.format(new Date(value));
}

export function weekdayDate(iso) {
  if (!iso) return '—';
  const [y, m, d] = iso.split('-').map(Number);
  return WEEKDAY_DATE.format(new Date(y, m - 1, d));
}

export function quantity(value, unit) {
  if (value === null || value === undefined || value === '') return '—';
  const n = Number(value);
  const text = Number.isInteger(n) ? String(n) : n.toFixed(2);
  return unit ? `${text} ${unitLabel(unit)}${n === 1 || unit === 'KG' ? '' : 's'}` : text;
}

/** yyyy-mm-dd for today plus n days, in the browser's local time. */
export function addDaysIso(iso, days) {
  const [y, m, d] = iso.split('-').map(Number);
  const date = new Date(y, m - 1, d + days);
  const pad = (n) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

/** Hands a downloaded file to the browser's save flow. */
export function saveBlob(blob, fileName) {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = fileName;
  document.body.appendChild(a);
  a.click();
  a.remove();
  setTimeout(() => URL.revokeObjectURL(url), 1000);
}

export function fileSize(bytes) {
  if (!bytes && bytes !== 0) return '';
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${Math.round(bytes / 1024)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`;
}
