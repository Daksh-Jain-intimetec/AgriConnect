/** Client-side checks mirror the backend rules for fast feedback; the backend still validates everything. */
const EMAIL = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;
const MOBILE = /^[6-9]\d{9}$/;

export const PASSWORD_MIN = 8;

export function required(value, label) {
  return String(value ?? '').trim() ? undefined : `${label} is required.`;
}

export function email(value) {
  return required(value, 'Email') ?? (EMAIL.test(value.trim()) ? undefined : 'Enter a valid email address.');
}

export function mobile(value) {
  return (
    required(value, 'Mobile number') ??
    (MOBILE.test(value.trim()) ? undefined : 'Enter a 10-digit mobile number starting with 6-9.')
  );
}

export function password(value) {
  if (!value) return 'Password is required.';
  if (value.length < PASSWORD_MIN) return `Password must be at least ${PASSWORD_MIN} characters.`;
  if (!/[A-Za-z]/.test(value) || !/\d/.test(value)) return 'Password must contain at least one letter and one number.';
  return undefined;
}

export function positiveNumber(value, label) {
  const n = Number(value);
  return required(value, label) ?? (Number.isFinite(n) && n > 0 ? undefined : `${label} must be greater than zero.`);
}
