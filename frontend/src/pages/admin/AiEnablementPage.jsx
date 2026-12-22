import { useState } from 'react';
import { useAuth } from '../../auth/AuthContext.jsx';
import DataTable from '../../components/DataTable.jsx';
import { ErrorMessage, Success } from '../../components/PageState.jsx';
import ReasonAction from '../../components/ReasonAction.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { formatDateTime } from '../../utils/format.js';

const STATUS_TEXT = { ENABLED: 'Enabled', COMING_SOON: 'Coming soon', DISABLED_BY_ADMIN: 'Switched off by admin' };

/**
 * AI features per centre (FR-12.6 to FR-12.10). A centre opens after it reaches the completed-booking threshold and
 * stays open; an admin can switch it off and back on with a reason.
 */
export default function AiEnablementPage() {
  const { api } = useAuth();
  const gates = useApiData('/api/admin/ai-enablement');
  const [message, setMessage] = useState(null);
  const [error, setError] = useState(null);

  const recount = async () => {
    setError(null);
    try {
      await api.post('/api/admin/ai-enablement/recount');
      setMessage('Recounted completed bookings for every centre.');
      gates.reload();
    } catch (e) {
      setError(e);
    }
  };

  return (
    <>
      <h1>AI enablement</h1>
      <p>
        Counts run every night and when the server starts. The threshold is the “AI enablement threshold” in shared
        configuration.
      </p>
      <div className="actions">
        <button type="button" className="button button--secondary" onClick={recount}>
          Recount now
        </button>
      </div>
      <Success>{message}</Success>
      <ErrorMessage error={error} />
      <DataTable
        caption="AI status by centre"
        rowKey="centreId"
        loading={gates.loading}
        error={gates.error}
        onRetry={gates.reload}
        rows={gates.data}
        emptyText="No centres yet."
        columns={[
          { key: 'name', header: 'Centre', render: (g) => `${g.name} (${g.code})${g.active ? '' : ' – inactive'}` },
          { key: 'status', header: 'Status', render: (g) => STATUS_TEXT[g.ai.aiStatus] },
          { key: 'progress', header: 'Progress', render: (g) => g.ai.progressLabel },
          { key: 'enabledAt', header: 'Threshold reached', render: (g) => formatDateTime(g.ai.enabledAt) },
          { key: 'counted', header: 'Last counted', render: (g) => formatDateTime(g.ai.lastCountedAt) },
          {
            key: 'action',
            header: 'Change',
            render: (g) => (
              <ReasonAction
                label={g.adminDisabled ? 'Switch on' : 'Switch off'}
                confirmLabel={g.adminDisabled ? 'Switch AI on' : 'Switch AI off'}
                onConfirm={(reason) =>
                  api.put(`/api/admin/ai-enablement/${g.centreId}`, { disabled: !g.adminDisabled, reason }).then(() => {
                    setMessage(`AI features ${g.adminDisabled ? 'switched on' : 'switched off'} at ${g.name}.`);
                    gates.reload();
                  })
                }
              />
            ),
          },
        ]}
      />
    </>
  );
}
