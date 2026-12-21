import { useState } from 'react';
import FormField from './FormField.jsx';
import { ErrorMessage } from './PageState.jsx';

/**
 * A button that opens a short reason box before confirming, for actions such as cancel or no-show that are
 * recorded with a reason. onConfirm(reason) may throw an ApiError, which is shown inline.
 */
export default function ReasonAction({
  label,
  confirmLabel,
  reasonLabel = 'Reason',
  required = true,
  onConfirm,
  hint,
  buttonClass = 'button button--secondary',
}) {
  const [open, setOpen] = useState(false);
  const [reason, setReason] = useState('');
  const [error, setError] = useState(null);
  const [fieldError, setFieldError] = useState(null);
  const [busy, setBusy] = useState(false);

  if (!open) {
    return (
      <button type="button" className={buttonClass} onClick={() => setOpen(true)}>
        {label}
      </button>
    );
  }

  const confirm = async (event) => {
    event.preventDefault();
    if (required && !reason.trim()) {
      setFieldError(`${reasonLabel} is required.`);
      return;
    }
    setBusy(true);
    setError(null);
    try {
      await onConfirm(reason.trim());
      setOpen(false);
      setReason('');
    } catch (e) {
      if (e.fieldErrors?.length) setFieldError(e.fieldErrors[0].message);
      else setError(e);
    } finally {
      setBusy(false);
    }
  };

  return (
    <form className="reason-action" onSubmit={confirm} noValidate>
      <FormField
        label={reasonLabel + (required ? '' : ' (optional)')}
        name="reason"
        value={reason}
        maxLength={300}
        hint={hint}
        error={fieldError}
        onChange={(e) => {
          setReason(e.target.value);
          setFieldError(null);
        }}
      />
      <ErrorMessage error={error} />
      <div className="actions">
        <button type="submit" className="button" disabled={busy}>
          {busy ? 'Saving…' : confirmLabel ?? label}
        </button>
        <button type="button" className="button button--link" onClick={() => setOpen(false)}>
          Keep it
        </button>
      </div>
    </form>
  );
}
