import { useState } from 'react';
import { useAuth } from '../../auth/AuthContext.jsx';
import FormField from '../../components/FormField.jsx';
import { ErrorMessage, Loading, Success } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { ApiError } from '../../api/ApiClient.js';

const LABELS = {
  'ai.enablement.threshold': 'AI enablement threshold',
  'booking.cancellation.min-hours-before-slot': 'Cancellation cut-off',
  'farmer.verification.enabled': 'Farmer and land verification',
};

export default function SettingsPage() {
  const settings = useApiData('/api/admin/settings');
  const [message, setMessage] = useState(null);

  return (
    <>
      <h1>Shared configuration</h1>
      <p>These values apply across every centre. Each change is recorded in the audit log.</p>
      <Success>{message}</Success>
      {settings.loading && <Loading />}
      <ErrorMessage error={settings.error} onRetry={settings.reload} />
      {settings.data?.map((s) => (
        <SettingRow
          key={s.key}
          setting={s}
          onSaved={(saved) => {
            setMessage(`${LABELS[saved.key] ?? saved.key} saved.`);
            settings.reload();
          }}
        />
      ))}
    </>
  );
}

function SettingRow({ setting, onSaved }) {
  const { api } = useAuth();
  const [value, setValue] = useState(setting.value);
  const [error, setError] = useState(null);
  const [formError, setFormError] = useState(null);
  const [saving, setSaving] = useState(false);
  const label = LABELS[setting.key] ?? setting.key;

  const onSubmit = async (event) => {
    event.preventDefault();
    setError(null);
    setFormError(null);
    setSaving(true);
    try {
      onSaved(await api.put(`/api/admin/settings/${encodeURIComponent(setting.key)}`, { value }));
    } catch (e) {
      if (e instanceof ApiError && e.fieldErrors.length) setError(e.fieldMessages().value);
      else setFormError(e);
    } finally {
      setSaving(false);
    }
  };

  const hint = [setting.description, setting.unit && `In ${setting.unit}.`, setting.min !== undefined && `Allowed ${setting.min} to ${setting.max}.`]
    .filter(Boolean)
    .join(' ');

  return (
    <section className="panel">
      <form onSubmit={onSubmit} noValidate className="inline-form" aria-label={label}>
        {setting.type === 'BOOLEAN' ? (
          <FormField as="select" label={label} name="value" value={value} hint={hint} error={error} disabled={!setting.editable} onChange={(e) => setValue(e.target.value)}>
            <option value="true">Yes</option>
            <option value="false">No</option>
          </FormField>
        ) : (
          <FormField
            label={label}
            name="value"
            type={setting.type === 'INTEGER' ? 'number' : 'text'}
            min={setting.min}
            max={setting.max}
            value={value}
            hint={hint}
            error={error}
            disabled={!setting.editable}
            onChange={(e) => setValue(e.target.value)}
          />
        )}
        {setting.editable && (
          <button type="submit" className="button" disabled={saving || value === setting.value}>
            {saving ? 'Saving…' : 'Save'}
          </button>
        )}
      </form>
      <ErrorMessage error={formError} />
    </section>
  );
}
