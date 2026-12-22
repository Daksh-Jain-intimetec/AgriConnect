import { ErrorMessage, Loading } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { formatDateTime } from '../../utils/format.js';

function uptime(seconds) {
  const d = Math.floor(seconds / 86400);
  const h = Math.floor((seconds % 86400) / 3600);
  const m = Math.floor((seconds % 3600) / 60);
  return `${d ? `${d}d ` : ''}${h}h ${m}m`;
}

/** System health for admins (FR-14.6). */
export default function HealthPage() {
  const health = useApiData('/api/admin/health');
  if (health.loading) return <Loading />;
  if (health.error) return <ErrorMessage error={health.error} onRetry={health.reload} />;
  const h = health.data;
  return (
    <>
      <h1>System health</h1>
      <div className="cards">
        <section className="card">
          <h2>Server</h2>
          <p className="metric">
            <strong>{h.status}</strong>
          </p>
          <p className="field__hint">
            Up {uptime(h.uptimeSeconds)}, Java {h.javaVersion}
          </p>
        </section>
        <section className="card">
          <h2>Database</h2>
          <p className="metric">
            <strong>{h.databaseResponseMillis} ms</strong>
          </p>
          <p className="field__hint">MySQL {h.databaseVersion}</p>
        </section>
        <section className="card">
          <h2>Schema</h2>
          <p className="metric">
            <strong>V{h.latestMigration?.version ?? '?'}</strong>
          </p>
          <p className="field__hint">
            {h.latestMigration?.description}, applied {formatDateTime(h.latestMigration?.installedOn)}
          </p>
        </section>
        <section className="card">
          <h2>Memory</h2>
          <p className="metric">
            <strong>{h.memoryUsedMb} MB</strong>
          </p>
          <p className="field__hint">of {h.memoryMaxMb} MB</p>
        </section>
      </div>
      <section className="panel">
        <h2>Records</h2>
        <dl className="details">
          {Object.entries(h.rows).map(([k, v]) => (
            <div key={k}>
              <dt>{k.replace(/([A-Z])/g, ' $1').toLowerCase()}</dt>
              <dd>{v}</dd>
            </div>
          ))}
        </dl>
        <p className="field__hint">Checked {formatDateTime(h.time)}.</p>
        <button type="button" className="button button--secondary" onClick={health.reload}>
          Check again
        </button>
      </section>
    </>
  );
}
