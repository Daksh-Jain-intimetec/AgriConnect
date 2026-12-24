import { useState } from 'react';
import { useAuth } from '../../auth/AuthContext.jsx';
import FormField from '../../components/FormField.jsx';
import Icon from '../../components/Icon.jsx';
import Pagination from '../../components/Pagination.jsx';
import ReasonAction from '../../components/ReasonAction.jsx';
import StatusBadge from '../../components/StatusBadge.jsx';
import { Empty, ErrorMessage, Loading, Success } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { fileSize, formatDateTime, saveBlob } from '../../utils/format.js';

/** Admins check each land record and its documents before the farmer may book. */
export default function LandVerificationPage() {
  const [status, setStatus] = useState('PENDING');
  const [page, setPage] = useState(0);
  const queue = useApiData('/api/admin/land-verification', { status: status || undefined, page, size: 10 });
  const [message, setMessage] = useState(null);

  const done = (text) => {
    setMessage(text);
    queue.reload();
  };

  return (
    <>
      <h1>Land verification</h1>
      <section className="panel">
        <div className="grid-3">
          <FormField
            as="select"
            label="Show"
            name="status"
            value={status}
            onChange={(e) => {
              setStatus(e.target.value);
              setPage(0);
            }}
          >
            <option value="PENDING">Waiting for review</option>
            <option value="REJECTED">Not accepted</option>
            <option value="VERIFIED">Verified</option>
            <option value="">All</option>
          </FormField>
        </div>
        <Success>{message}</Success>
        {queue.loading ? (
          <Loading />
        ) : queue.error ? (
          <ErrorMessage error={queue.error} onRetry={queue.reload} />
        ) : queue.data.items.length === 0 ? (
          <Empty>{status === 'PENDING' ? 'Nothing is waiting for review.' : 'No land records here.'}</Empty>
        ) : (
          <ul className="record-list">
            {queue.data.items.map((item) => (
              <ReviewCard key={item.land.id} item={item} onDone={done} />
            ))}
          </ul>
        )}
        <Pagination page={page} totalPages={queue.data?.totalPages} onChange={setPage} />
      </section>
    </>
  );
}

function ReviewCard({ item, onDone }) {
  const { api } = useAuth();
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const { land } = item;

  const download = async (doc) => {
    setError(null);
    try {
      const { blob, fileName } = await api.download(`/api/land-records/${land.id}/documents/${doc.id}`);
      saveBlob(blob, fileName === 'download' ? doc.name : fileName);
    } catch (e) {
      setError(e);
    }
  };

  const approve = async () => {
    setBusy(true);
    setError(null);
    try {
      await api.post(`/api/admin/land-verification/${land.id}/approve`);
      onDone(`Verified survey ${land.surveyNumber} for ${item.farmerName}.`);
    } catch (e) {
      setError(e);
    } finally {
      setBusy(false);
    }
  };

  return (
    <li className="record">
      <div className="record__head">
        <div>
          <h3>
            {item.farmerName} <span className="muted reference">{item.farmerCode}</span>
          </h3>
          <p className="muted">
            <Icon name="phone" size={16} /> {item.farmerMobile} · account <StatusBadge status={item.farmerVerification} />
          </p>
        </div>
        <StatusBadge status={land.verificationStatus} />
      </div>
      <dl className="details">
        <dt>Survey no.</dt>
        <dd className="reference">{land.surveyNumber}</dd>
        <dt>Area</dt>
        <dd>{land.areaAcres} acres</dd>
        <dt>Village</dt>
        <dd>{land.place?.label}</dd>
        <dt>Address</dt>
        <dd>{land.address}</dd>
        <dt>Sent</dt>
        <dd>{formatDateTime(land.submittedAt)}</dd>
        {land.rejectionReason && (
          <>
            <dt>Reason</dt>
            <dd>{land.rejectionReason}</dd>
          </>
        )}
      </dl>
      {land.documents.length ? (
        <ul className="doc-list" aria-label="Documents">
          {land.documents.map((doc) => (
            <li key={doc.id}>
              <Icon name="file" size={18} />
              <button type="button" className="button button--link" onClick={() => download(doc)}>
                {doc.name}
              </button>
              <span className="muted">{fileSize(doc.sizeBytes)}</span>
            </li>
          ))}
        </ul>
      ) : (
        <p className="muted">No documents attached.</p>
      )}
      {land.verificationStatus === 'PENDING' && (
        <div className="actions">
          <button type="button" className="button button--small" onClick={approve} disabled={busy}>
            <Icon name="check" size={16} /> Verify
          </button>
          <ReasonAction
            label="Reject"
            confirmLabel="Reject land record"
            reasonLabel="Reason the farmer will see"
            buttonClass="button button--danger button--small"
            onConfirm={async (reason) => {
              await api.post(`/api/admin/land-verification/${land.id}/reject`, { reason });
              onDone(`Sent survey ${land.surveyNumber} back to ${item.farmerName}.`);
            }}
          />
        </div>
      )}
      <ErrorMessage error={error} />
    </li>
  );
}
