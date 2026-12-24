import { useState } from 'react';
import { useAuth } from '../../auth/AuthContext.jsx';
import DataTable from '../../components/DataTable.jsx';
import FormField from '../../components/FormField.jsx';
import { ErrorMessage, Success } from '../../components/PageState.jsx';
import Pagination from '../../components/Pagination.jsx';
import StatusBadge, { humanise } from '../../components/StatusBadge.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import Icon from '../../components/Icon.jsx';
import { addDaysIso, saveBlob, todayIso } from '../../utils/format.js';

const REPORTS = {
  bookings: ['Bookings', ['CONFIRMED', 'CANCELLED', 'CHECKED_IN', 'NO_SHOW', 'INSPECTED', 'COMPLETED']],
  procurements: ['Procurements', ['PENDING_APPROVAL', 'APPROVED', 'REJECTED']],
  payments: ['Payments', ['PENDING', 'PROCESSING', 'COMPLETED', 'FAILED', 'ON_HOLD']],
};
const STATUS_COLUMN = 'status';

/** Filterable reports with Excel (and CSV) download (FR-11.5). Managers see their centres; admins can see all. */
export default function ReportsPage() {
  const { user, api } = useAuth();
  const isAdmin = user.roles.includes('ADMIN');
  const centres = useApiData(isAdmin ? '/api/admin/centres' : '/api/centres/mine', isAdmin ? { size: 100 } : undefined);
  const crops = useApiData('/api/crops');
  const [type, setType] = useState('bookings');
  const [filters, setFilters] = useState({ from: addDaysIso(todayIso(), -30), to: todayIso(), centreId: '', cropId: '', status: '' });
  const [page, setPage] = useState(0);
  const [message, setMessage] = useState(null);
  const [error, setError] = useState(null);
  const centreList = Array.isArray(centres.data) ? centres.data : centres.data?.items ?? [];
  const centreId = filters.centreId || (isAdmin ? '' : String(centreList[0]?.id ?? ''));
  const query = { ...filters, centreId: centreId || undefined, page, size: 25 };
  const ready = isAdmin || centreId;

  const set = (name) => (e) => {
    setFilters((f) => ({ ...f, [name]: e.target.value }));
    setPage(0);
  };

  const download = async (format) => {
    setError(null);
    setMessage(null);
    try {
      const { blob, fileName, truncated } = await api.download(`/api/reports/${type}/export`, {
        ...filters,
        centreId: centreId || undefined,
        format,
      });
      saveBlob(blob, fileName);
      setMessage(truncated ? 'Downloaded the first 10,000 rows. Narrow the dates for the rest.' : `Downloaded ${fileName}.`);
    } catch (e) {
      setError(e);
    }
  };


  return (
    <>
      <h1>Reports</h1>
      <section className="panel">
      <div className="grid-3">
        <FormField as="select" label="Report" name="type" value={type} onChange={(e) => { setType(e.target.value); setFilters((f) => ({ ...f, status: '' })); setPage(0); }}>
          {Object.entries(REPORTS).map(([key, [label]]) => (
            <option key={key} value={key}>
              {label}
            </option>
          ))}
        </FormField>
        <FormField label="From" name="from" type="date" value={filters.from} onChange={set('from')} />
        <FormField label="To" name="to" type="date" value={filters.to} onChange={set('to')} />
        <FormField as="select" label="Centre" name="centreId" value={centreId} onChange={set('centreId')}>
          {isAdmin && <option value="">All centres</option>}
          {centreList.map((c) => (
            <option key={c.id} value={c.id}>
              {c.name} ({c.code})
            </option>
          ))}
        </FormField>
        <FormField as="select" label="Crop" name="cropId" value={filters.cropId} onChange={set('cropId')}>
          <option value="">All crops</option>
          {(crops.data ?? []).map((c) => (
            <option key={c.id} value={c.id}>
              {c.name}
            </option>
          ))}
        </FormField>
        <FormField as="select" label="Status" name="status" value={filters.status} onChange={set('status')}>
          <option value="">Any status</option>
          {REPORTS[type][1].map((s) => (
            <option key={s} value={s}>
              {humanise(s)}
            </option>
          ))}
        </FormField>
      </div>
      <div className="actions">
        <button type="button" className="button" onClick={() => download('xlsx')} disabled={!ready}>
          <Icon name="download" size={18} /> Download Excel
        </button>
        <button type="button" className="button button--secondary" onClick={() => download('csv')} disabled={!ready}>
          Download CSV
        </button>
      </div>
      <Success>{message}</Success>
      <ErrorMessage error={error} />
      </section>
      <section className="panel">
      {ready ? (
        <ReportResults type={type} query={query} onPage={setPage} />
      ) : (
        <p className="state state--empty">{centres.loading ? 'Loading…' : 'You are not assigned to any centre yet.'}</p>
      )}
      </section>
    </>
  );
}

function ReportResults({ type, query, onPage }) {
  const report = useApiData(`/api/reports/${type}`, query);
  const columns = (report.data?.columns ?? []).map((c) => ({
    key: c.key,
    header: c.label,
    render: c.key === STATUS_COLUMN ? (row) => <StatusBadge status={row.status} /> : undefined,
  }));
  return (
    <>
      {report.data && <p>{report.data.rows.totalItems} rows</p>}
      <DataTable
        caption={REPORTS[type][0]}
        rowKey="__key"
        loading={report.loading}
        error={report.error}
        onRetry={report.reload}
        rows={report.data?.rows.items.map((r, i) => ({ ...r, __key: i }))}
        emptyText="No rows for these filters."
        columns={columns}
      />
      <Pagination page={query.page} totalPages={report.data?.rows.totalPages} onChange={onPage} />
    </>
  );
}
