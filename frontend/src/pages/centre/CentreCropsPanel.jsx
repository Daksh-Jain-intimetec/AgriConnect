import { useState } from 'react';
import { useAuth } from '../../auth/AuthContext.jsx';
import DataTable from '../../components/DataTable.jsx';
import StatusBadge from '../../components/StatusBadge.jsx';
import { ErrorMessage, Success } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { formatDate, rupees, unitLabel } from '../../utils/format.js';
import RatesPanel from './RatesPanel.jsx';

/**
 * Crops a centre accepts, with today's and the next rate. Managers and admins toggle acceptance; rates open in
 * a panel below. centre carries the caller's permissions from the API.
 */
export default function CentreCropsPanel({ centre }) {
  const { api } = useAuth();
  const crops = useApiData(`/api/centres/${centre.id}/crops`);
  const [openCrop, setOpenCrop] = useState(null);
  const [message, setMessage] = useState(null);
  const [actionError, setActionError] = useState(null);

  const toggle = async (row) => {
    setMessage(null);
    setActionError(null);
    try {
      await api.put(`/api/centres/${centre.id}/crops/${row.cropId}/acceptance`, { accepting: !row.accepting });
      setMessage(`${row.name} is ${row.accepting ? 'no longer accepted' : 'now accepted'} at ${centre.name}.`);
      crops.reload();
    } catch (error) {
      setActionError(error);
    }
  };

  return (
    <section className="panel" aria-labelledby={`crops-${centre.id}`}>
      <h2 id={`crops-${centre.id}`}>Crops and rates</h2>
      <p>
        Farmers can book a crop here only when it is accepted and has a rate for the slot date.
        {!centre.canManageRates && ' You can view rates. Changing them needs rate permission from an admin.'}
      </p>
      <Success>{message}</Success>
      <ErrorMessage error={actionError} />
      <DataTable
        caption={`Crops at ${centre.name}`}
        rowKey="cropId"
        loading={crops.loading}
        error={crops.error}
        onRetry={crops.reload}
        rows={crops.data}
        emptyText="There are no active crops in the crop master yet."
        columns={[
          {
            key: 'name',
            header: 'Crop',
            render: (r) => (
              <>
                {r.name} {r.cropStatus === 'INACTIVE' && <span className="tag">Inactive crop</span>}
              </>
            ),
          },
          {
            key: 'accepting',
            header: 'Acceptance',
            render: (r) => <StatusBadge status={r.accepting ? 'ACCEPTING' : 'NOT_ACCEPTING'} />,
          },
          {
            key: 'currentRate',
            header: 'Rate today',
            render: (r) =>
              r.currentRate ? `${rupees(r.currentRate.ratePerUnit)} / ${unitLabel(r.unit)}` : <em>No rate</em>,
          },
          {
            key: 'nextRate',
            header: 'Next change',
            render: (r) =>
              r.nextRate ? `${rupees(r.nextRate.ratePerUnit)} from ${formatDate(r.nextRate.effectiveFrom)}` : '—',
          },
          {
            key: 'actions',
            header: 'Actions',
            render: (r) => (
              <span className="actions">
                {centre.canManage && (r.accepting || r.cropStatus === 'ACTIVE') && (
                  <button type="button" className="button button--link" onClick={() => toggle(r)}>
                    {r.accepting ? 'Stop accepting' : 'Accept'} <span className="visually-hidden">{r.name}</span>
                  </button>
                )}
                <button
                  type="button"
                  className="button button--link"
                  aria-expanded={openCrop?.cropId === r.cropId}
                  onClick={() => setOpenCrop(openCrop?.cropId === r.cropId ? null : r)}
                >
                  {openCrop?.cropId === r.cropId ? 'Hide rates' : 'Rates'} <span className="visually-hidden">for {r.name}</span>
                </button>
              </span>
            ),
          },
        ]}
      />
      {openCrop && (
        <RatesPanel key={openCrop.cropId} centre={centre} crop={openCrop} onChanged={crops.reload} onClose={() => setOpenCrop(null)} />
      )}
    </section>
  );
}
