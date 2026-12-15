/** Shared loading, empty and error states so every list behaves the same way. */
export function Loading({ label = 'Loading…' }) {
  return (
    <p className="state state--loading" role="status" aria-live="polite">
      <span className="spinner" aria-hidden="true" /> {label}
    </p>
  );
}

export function Empty({ children }) {
  return <p className="state state--empty">{children}</p>;
}

export function ErrorMessage({ error, onRetry }) {
  if (!error) return null;
  return (
    <div className="state state--error" role="alert">
      <span aria-hidden="true">⚠</span> {error.message ?? String(error)}
      {onRetry && (
        <button type="button" className="button button--link" onClick={onRetry}>
          Try again
        </button>
      )}
    </div>
  );
}

export function Success({ children }) {
  if (!children) return null;
  return (
    <p className="state state--success" role="status">
      <span aria-hidden="true">✓</span> {children}
    </p>
  );
}
