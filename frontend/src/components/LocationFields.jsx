import { useEffect, useState } from 'react';
import { useAuth } from '../auth/AuthContext.jsx';
import FormField from './FormField.jsx';

/** Loads one picklist; a null path means "nothing chosen above yet". */
function useOptions(path) {
  const { api } = useAuth();
  const [state, setState] = useState({ options: [], loading: false, failed: false });
  useEffect(() => {
    if (!path) {
      setState({ options: [], loading: false, failed: false });
      return undefined;
    }
    let live = true;
    setState((s) => ({ ...s, loading: true, failed: false }));
    api
      .get(path)
      .then((options) => live && setState({ options: options ?? [], loading: false, failed: false }))
      .catch(() => live && setState({ options: [], loading: false, failed: true }));
    return () => {
      live = false;
    };
  }, [api, path]);
  return state;
}

export const EMPTY_PLACE = { stateId: '', districtId: '', villageId: '' };

/** Copies the ids of a place returned by the server (PlaceView) into form values. */
export function placeValues(place) {
  if (!place) return { ...EMPTY_PLACE };
  return {
    stateId: place.stateId ? String(place.stateId) : '',
    districtId: place.districtId ? String(place.districtId) : '',
    villageId: place.villageId ? String(place.villageId) : '',
  };
}

/** Turns form values into the numbers the API expects; empty choices become null. */
export function placeBody(values) {
  const n = (v) => (v === '' || v === undefined || v === null ? null : Number(v));
  return { stateId: n(values.stateId), districtId: n(values.districtId), villageId: n(values.villageId) };
}

export function validatePlace(values, { village = true } = {}) {
  return {
    stateId: values.stateId ? undefined : 'Choose a state.',
    districtId: values.districtId ? undefined : 'Choose a district.',
    villageId: !village || values.villageId ? undefined : 'Choose a village.',
  };
}

/**
 * State → district → village picklists. Choosing a state reloads its districts and clears the
 * choices below it, so a district from another state can never be sent.
 *
 * village: 'required' | 'optional' | 'none'. With filter, every list starts with an "Any" choice.
 */
export default function LocationFields({
  value,
  onChange,
  errors = {},
  village = 'required',
  filter = false,
  disabled = false,
  className = 'grid-3',
}) {
  const states = useOptions('/api/locations/states');
  const districts = useOptions(value.stateId ? `/api/locations/states/${value.stateId}/districts` : null);
  const villages = useOptions(
    village !== 'none' && value.districtId ? `/api/locations/districts/${value.districtId}/villages` : null,
  );

  const pick = (name) => (event) => {
    const chosen = event.target.value;
    if (name === 'stateId') onChange({ stateId: chosen, districtId: '', villageId: '' });
    else if (name === 'districtId') onChange({ districtId: chosen, villageId: '' });
    else onChange({ villageId: chosen });
  };

  const first = (what, ready) => {
    if (filter) return `Any ${what}`;
    return ready ? `Choose ${what}…` : '—';
  };

  const noVillages = village !== 'none' && value.districtId && !villages.loading && villages.options.length === 0;

  return (
    <div className={className}>
      <FormField
        as="select"
        label="State"
        name="stateId"
        value={value.stateId}
        onChange={pick('stateId')}
        error={errors.stateId}
        disabled={disabled}
        hint={states.failed ? 'Could not load states. Reload the page to try again.' : undefined}
      >
        <option value="">{first('state', true)}</option>
        {states.options.map((o) => (
          <option key={o.id} value={o.id}>
            {o.name}
          </option>
        ))}
      </FormField>
      <FormField
        as="select"
        label="District"
        name="districtId"
        value={value.districtId}
        onChange={pick('districtId')}
        error={errors.districtId}
        disabled={disabled || !value.stateId}
      >
        <option value="">{first('district', Boolean(value.stateId))}</option>
        {districts.options.map((o) => (
          <option key={o.id} value={o.id}>
            {o.name}
          </option>
        ))}
      </FormField>
      {village !== 'none' && (
        <FormField
          as="select"
          label={village === 'optional' ? 'Village (optional)' : 'Village'}
          name="villageId"
          value={value.villageId}
          onChange={pick('villageId')}
          error={errors.villageId}
          disabled={disabled || !value.districtId || noVillages}
          hint={noVillages ? 'No villages listed for this district yet. Ask the administrator to add yours.' : undefined}
        >
          <option value="">{first('village', Boolean(value.districtId))}</option>
          {villages.options.map((o) => (
            <option key={o.id} value={o.id}>
              {o.name}
            </option>
          ))}
        </FormField>
      )}
    </div>
  );
}
