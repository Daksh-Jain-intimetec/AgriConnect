import { useId } from 'react';

/** Labelled input with its validation message announced to screen readers. */
export default function FormField({ label, name, error, hint, as = 'input', children, ...inputProps }) {
  const id = useId();
  const messageId = `${id}-message`;
  const Control = as;
  const describedBy = error || hint ? messageId : undefined;

  return (
    <div className={`field${error ? ' field--invalid' : ''}`}>
      <label htmlFor={id}>{label}</label>
      <Control id={id} name={name} aria-invalid={Boolean(error)} aria-describedby={describedBy} {...inputProps}>
        {children}
      </Control>
      {error ? (
        <p id={messageId} className="field__error" role="alert">
          <span aria-hidden="true">⚠ </span>
          {error}
        </p>
      ) : (
        hint && (
          <p id={messageId} className="field__hint">
            {hint}
          </p>
        )
      )}
    </div>
  );
}
