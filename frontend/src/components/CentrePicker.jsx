import { useEffect, useState } from 'react';
import { useApiData } from '../hooks/useApiData.js';
import FormField from './FormField.jsx';
import { Empty, ErrorMessage, Loading } from './PageState.jsx';

/**
 * Lists the centres the signed-in user works at (GET /api/centres/mine) and renders children(centre) for the
 * chosen one. A user with a single centre gets no picker.
 */
export default function CentrePicker({ children }) {
  const mine = useApiData('/api/centres/mine');
  const [selectedId, setSelectedId] = useState('');
  const centres = mine.data ?? [];

  useEffect(() => {
    if (centres.length && !centres.some((c) => String(c.id) === selectedId)) {
      setSelectedId(String(centres[0].id));
    }
  }, [centres, selectedId]);

  if (mine.loading) return <Loading />;
  if (mine.error) return <ErrorMessage error={mine.error} onRetry={mine.reload} />;
  if (!centres.length) return <Empty>You are not assigned to any centre yet. Ask an admin to assign you.</Empty>;

  const centre = centres.find((c) => String(c.id) === selectedId) ?? centres[0];
  return (
    <>
      {centres.length > 1 && (
        <div className="grid-2">
          <FormField as="select" label="Centre" name="centre" value={String(centre.id)} onChange={(e) => setSelectedId(e.target.value)}>
            {centres.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name} ({c.code})
              </option>
            ))}
          </FormField>
        </div>
      )}
      {children(centre)}
    </>
  );
}
