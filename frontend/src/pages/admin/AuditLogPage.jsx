import { useState } from 'react';
import DataTable from '../../components/DataTable.jsx';
import FormField from '../../components/FormField.jsx';
import Pagination from '../../components/Pagination.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { formatDateTime } from '../../utils/format.js';

/** Read-only audit log with filters (FR-14.4). Entries can never be edited or deleted. */
export default function AuditLogPage() {
  const [filters, setFilters] = useState({ action: '', entityType: '', entityId: '', from: '', to: '' });
  const [applied, setApplied] = useState(filters);
  const [page, setPage] = useState(0);
  const log = useApiData('/api/admin/audit-log', { ...applied, page, size: 25 });
  const set = (name) => (e) => setFilters((f) => ({ ...f, [name]: e.target.value }));

  return (
    <>
      <h1>Audit log</h1>
      <form
        className="grid-3"
        onSubmit={(e) => {
          e.preventDefault();
          setApplied(filters);
          setPage(0);
        }}
      >
        <FormField label="Action" name="action" value={filters.action} hint="For example PAYMENT_STATUS_CHANGED" onChange={set('action')} />
        <FormField label="Record type" name="entityType" value={filters.entityType} hint="For example Payment" onChange={set('entityType')} />
        <FormField label="Record id" name="entityId" value={filters.entityId} onChange={set('entityId')} />
        <FormField label="From" name="from" type="date" value={filters.from} onChange={set('from')} />
        <FormField label="To" name="to" type="date" value={filters.to} onChange={set('to')} />
        <div className="actions">
          <button type="submit" className="button">
            Filter
          </button>
        </div>
      </form>
      <DataTable
        caption="Audit entries, newest first"
        loading={log.loading}
        error={log.error}
        onRetry={log.reload}
        rows={log.data?.items}
        emptyText="No entries match."
        columns={[
          { key: 'createdAt', header: 'When', render: (r) => formatDateTime(r.createdAt) },
          { key: 'actor', header: 'Who', render: (r) => r.actorName ?? (r.actorId ? `User ${r.actorId}` : 'System') },
          { key: 'action', header: 'Action' },
          { key: 'entity', header: 'Record', render: (r) => `${r.entityType} ${r.entityId}` },
          { key: 'reason', header: 'Reason', render: (r) => r.reason ?? '—' },
          {
            key: 'change',
            header: 'Change',
            render: (r) =>
              r.beforeValue || r.afterValue ? (
                <details>
                  <summary>Show</summary>
                  {r.beforeValue && <pre>Before: {r.beforeValue}</pre>}
                  {r.afterValue && <pre>After: {r.afterValue}</pre>}
                </details>
              ) : (
                '—'
              ),
          },
        ]}
      />
      <Pagination page={page} totalPages={log.data?.totalPages} onChange={setPage} />
    </>
  );
}
