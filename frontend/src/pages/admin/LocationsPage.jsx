import { useState } from 'react';
import { useAuth } from '../../auth/AuthContext.jsx';
import FormField from '../../components/FormField.jsx';
import { Empty, ErrorMessage, Loading, Success } from '../../components/PageState.jsx';
import StatusBadge from '../../components/StatusBadge.jsx';
import { useApiData } from '../../hooks/useApiData.js';

const BASE = '/api/admin/locations';

/**
 * The state → district → village lists that every address picklist in the system uses.
 * States and districts come preloaded; administrators add villages as farmers need them.
 */
export default function LocationsPage() {
  const [stateId, setStateId] = useState(null);
  const [districtId, setDistrictId] = useState(null);
  const [message, setMessage] = useState(null);

  return (
    <>
      <h1>Locations</h1>
      <p className="muted">
        Every address in AgriConnect is picked from these lists. Choose a state, then a district, to see and add its
        villages. Turning an entry off hides it from new forms but keeps existing addresses.
      </p>
      <Success>{message}</Success>
      <div className="location-columns">
        <LocationColumn
          title="States"
          listPath={`${BASE}/states`}
          addPath={`${BASE}/states`}
          updatePath={(id) => `${BASE}/states/${id}`}
          selected={stateId}
          onSelect={(id) => {
            setStateId(id);
            setDistrictId(null);
          }}
          onMessage={setMessage}
          noun="state"
        />
        {stateId ? (
          <LocationColumn
            key={`d${stateId}`}
            title="Districts"
            listPath={`${BASE}/states/${stateId}/districts`}
            addPath={`${BASE}/states/${stateId}/districts`}
            updatePath={(id) => `${BASE}/districts/${id}`}
            selected={districtId}
            onSelect={setDistrictId}
            onMessage={setMessage}
            noun="district"
          />
        ) : (
          <section className="panel location-column">
            <h2>Districts</h2>
            <Empty>Choose a state.</Empty>
          </section>
        )}
        {districtId ? (
          <LocationColumn
            key={`v${districtId}`}
            title="Villages"
            listPath={`${BASE}/districts/${districtId}/villages`}
            addPath={`${BASE}/districts/${districtId}/villages`}
            updatePath={(id) => `${BASE}/villages/${id}`}
            onMessage={setMessage}
            noun="village"
            bulk
          />
        ) : (
          <section className="panel location-column">
            <h2>Villages</h2>
            <Empty>Choose a district.</Empty>
          </section>
        )}
      </div>
    </>
  );
}

function LocationColumn({ title, listPath, addPath, updatePath, selected, onSelect, onMessage, noun, bulk = false }) {
  const { api } = useAuth();
  const list = useApiData(listPath);
  const [filter, setFilter] = useState('');
  const [name, setName] = useState('');
  const [fieldError, setFieldError] = useState(null);
  const [error, setError] = useState(null);
  const [editing, setEditing] = useState(null);
  const [busy, setBusy] = useState(false);

  const items = (list.data ?? []).filter((o) => o.name.toLowerCase().includes(filter.trim().toLowerCase()));

  const add = async (event) => {
    event.preventDefault();
    if (!name.trim()) {
      setFieldError(bulk ? 'Enter one or more village names.' : `Enter the ${noun} name.`);
      return;
    }
    setBusy(true);
    setError(null);
    setFieldError(null);
    try {
      if (bulk) {
        const result = await api.post(addPath, { names: name });
        const skipped = result.skipped.length ? ` Skipped ${result.skipped.length} already listed: ${result.skipped.join(', ')}.` : '';
        onMessage(`Added ${result.added.length} village${result.added.length === 1 ? '' : 's'}.${skipped}`);
      } else {
        await api.post(addPath, { name });
        onMessage(`Added ${name.trim()}.`);
      }
      setName('');
      list.reload();
    } catch (e) {
      if (e.fieldErrors?.length) setFieldError(e.fieldErrors[0].message);
      else setError(e);
    } finally {
      setBusy(false);
    }
  };

  const save = async (item, changes) => {
    setError(null);
    try {
      await api.put(updatePath(item.id), { name: changes.name ?? item.name, active: changes.active ?? item.active });
      setEditing(null);
      list.reload();
    } catch (e) {
      setError(e);
    }
  };

  return (
    <section className="panel location-column" aria-label={title}>
      <h2>
        {title} {list.data && <span className="muted">({list.data.length})</span>}
      </h2>
      <FormField label={`Find a ${noun}`} name="filter" value={filter} onChange={(e) => setFilter(e.target.value)} />
      {list.loading ? (
        <Loading />
      ) : list.error ? (
        <ErrorMessage error={list.error} onRetry={list.reload} />
      ) : items.length === 0 ? (
        <Empty>{filter ? 'No match.' : `No ${noun}s yet.`}</Empty>
      ) : (
        <ul className="pick-list">
          {items.map((item) => (
            <li key={item.id} className={item.id === selected ? 'pick-list__item pick-list__item--chosen' : 'pick-list__item'}>
              {editing === item.id ? (
                <RenameForm item={item} onSave={(n) => save(item, { name: n })} onCancel={() => setEditing(null)} />
              ) : (
                <>
                  {onSelect ? (
                    <button type="button" className="pick-list__name" onClick={() => onSelect(item.id)} aria-pressed={item.id === selected}>
                      {item.name}
                    </button>
                  ) : (
                    <span className="pick-list__name">{item.name}</span>
                  )}
                  {!item.active && <StatusBadge status="INACTIVE" />}
                  <span className="pick-list__actions">
                    <button type="button" className="button button--link" onClick={() => setEditing(item.id)}>
                      Rename<span className="visually-hidden"> {item.name}</span>
                    </button>
                    <button type="button" className="button button--link" onClick={() => save(item, { active: !item.active })}>
                      {item.active ? 'Turn off' : 'Turn on'}
                      <span className="visually-hidden"> {item.name}</span>
                    </button>
                  </span>
                </>
              )}
            </li>
          ))}
        </ul>
      )}
      <ErrorMessage error={error} />
      <form onSubmit={add} noValidate className="subform">
        <FormField
          as={bulk ? 'textarea' : 'input'}
          rows={bulk ? 3 : undefined}
          label={bulk ? 'Add villages' : `Add a ${noun}`}
          hint={bulk ? 'One per line, or separated by commas.' : undefined}
          name="name"
          value={name}
          onChange={(e) => {
            setName(e.target.value);
            setFieldError(null);
          }}
          error={fieldError}
        />
        <button type="submit" className="button button--small" disabled={busy}>
          {busy ? 'Adding…' : 'Add'}
        </button>
      </form>
    </section>
  );
}

function RenameForm({ item, onSave, onCancel }) {
  const [value, setValue] = useState(item.name);
  return (
    <form
      className="rename"
      onSubmit={(e) => {
        e.preventDefault();
        if (value.trim()) onSave(value.trim());
      }}
    >
      <label className="visually-hidden" htmlFor={`rename-${item.id}`}>
        New name for {item.name}
      </label>
      <input id={`rename-${item.id}`} value={value} onChange={(e) => setValue(e.target.value)} autoFocus />
      <button type="submit" className="button button--small">
        Save
      </button>
      <button type="button" className="button button--secondary button--small" onClick={onCancel}>
        Cancel
      </button>
    </form>
  );
}
