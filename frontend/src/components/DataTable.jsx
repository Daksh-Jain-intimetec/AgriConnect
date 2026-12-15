import { Empty, ErrorMessage, Loading } from './PageState.jsx';

/**
 * Accessible table with built-in loading, empty and error states.
 * columns: [{ key, header, render?(row) }]
 */
export default function DataTable({ caption, columns, rows, loading, error, onRetry, emptyText, rowKey = 'id' }) {
  if (loading) return <Loading />;
  if (error) return <ErrorMessage error={error} onRetry={onRetry} />;
  if (!rows?.length) return <Empty>{emptyText ?? 'Nothing to show yet.'}</Empty>;

  return (
    <div className="table-wrap">
      <table className="table">
        <caption className={caption ? undefined : 'visually-hidden'}>{caption ?? 'Results'}</caption>
        <thead>
          <tr>
            {columns.map((c) => (
              <th key={c.key} scope="col">
                {c.header}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row[rowKey]}>
              {columns.map((c) => (
                <td key={c.key} data-label={c.header}>
                  {c.render ? c.render(row) : row[c.key]}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
