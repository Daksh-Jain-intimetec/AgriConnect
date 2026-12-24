import { useEffect, useRef, useState } from 'react';
import { useAuth } from '../../auth/AuthContext.jsx';
import DataTable from '../../components/DataTable.jsx';
import FormField from '../../components/FormField.jsx';
import Icon from '../../components/Icon.jsx';
import LocationFields, { EMPTY_PLACE, placeBody, placeValues, validatePlace } from '../../components/LocationFields.jsx';
import StatusBadge, { humanise } from '../../components/StatusBadge.jsx';
import { Empty, ErrorMessage, Loading, Success } from '../../components/PageState.jsx';
import { useApiData } from '../../hooks/useApiData.js';
import { useForm } from '../../hooks/useForm.js';
import * as rules from '../../hooks/validation.js';
import { fileSize, formatDateTime, saveBlob } from '../../utils/format.js';

const SEASONS = ['KHARIF', 'RABI', 'ZAID'];
const ACCEPT = '.pdf,.jpg,.jpeg,.png,application/pdf,image/jpeg,image/png';
const MAX_FILES = 5;
const MAX_BYTES = 5 * 1024 * 1024;

export default function LandAndCropsPage() {
  return (
    <>
      <h1>My land and crops</h1>
      <LandRecords />
      <DeclaredCrops />
    </>
  );
}

/** Checks chosen files before upload so the farmer hears about a problem straight away. */
export function checkFiles(files, { required = true } = {}) {
  if (files.length === 0) return required ? 'Attach at least one document (PDF, JPG or PNG).' : undefined;
  if (files.length > MAX_FILES) return `Attach at most ${MAX_FILES} files.`;
  const big = files.find((f) => f.size > MAX_BYTES);
  if (big) return `${big.name} is larger than 5 MB.`;
  const wrong = files.find((f) => !/\.(pdf|jpe?g|png)$/i.test(f.name));
  if (wrong) return `${wrong.name} is not a PDF, JPG or PNG file.`;
  return undefined;
}

function FileInput({ label, files, onChange, error, hint }) {
  return (
    <FormField
      label={label}
      name="files"
      type="file"
      accept={ACCEPT}
      multiple
      onChange={(e) => onChange(Array.from(e.target.files ?? []))}
      error={error}
      hint={hint ?? (files.length ? files.map((f) => f.name).join(', ') : 'PDF, JPG or PNG, up to 5 MB each, at most 5 files.')}
    />
  );
}

function LandRecords() {
  const lands = useApiData('/api/farmer/land-records');
  const profile = useApiData('/api/farmer/profile');
  const [message, setMessage] = useState(null);

  const reload = (text) => {
    setMessage(text ?? null);
    lands.reload();
  };

  return (
    <section className="panel" aria-labelledby="land-title">
      <div className="panel__header">
        <div>
          <h2 id="land-title">Land records</h2>
          <p className="muted">
            Add your land with the survey number, address and a document such as a patta, pahani or 7/12 extract. An
            administrator checks it before you can book.
          </p>
        </div>
      </div>
      <Success>{message}</Success>
      {lands.loading ? (
        <Loading />
      ) : lands.error ? (
        <ErrorMessage error={lands.error} onRetry={lands.reload} />
      ) : lands.data.length === 0 ? (
        <Empty>No land records yet. Add your first one below.</Empty>
      ) : (
        <ul className="record-list">
          {lands.data.map((land) => (
            <LandCard key={land.id} land={land} onChanged={reload} />
          ))}
        </ul>
      )}
      <AddLandForm defaultPlace={profile.data?.place} onAdded={() => reload('Land record sent for verification.')} />
    </section>
  );
}

function LandCard({ land, onChanged }) {
  const { api } = useAuth();
  const [error, setError] = useState(null);
  const [mode, setMode] = useState(null);
  const status = land.verificationStatus;

  const download = async (doc) => {
    setError(null);
    try {
      const { blob, fileName } = await api.download(`/api/land-records/${land.id}/documents/${doc.id}`);
      saveBlob(blob, fileName === 'download' ? doc.name : fileName);
    } catch (e) {
      setError(e);
    }
  };

  const remove = async () => {
    setError(null);
    try {
      await api.post(`/api/farmer/land-records/${land.id}/remove`);
      onChanged('Land record removed.');
    } catch (e) {
      setError(e);
    }
  };

  return (
    <li className="record">
      <div className="record__head">
        <div>
          <h3>
            Survey no. <span className="reference">{land.surveyNumber}</span>
          </h3>
          <p className="muted">
            <Icon name="map-pin" size={16} /> {land.place?.label} · {land.areaAcres} acres
          </p>
        </div>
        <StatusBadge status={status} />
      </div>
      <p className="record__address">{land.address}</p>
      {status === 'REJECTED' && land.rejectionReason && (
        <p className="state state--error">
          <span aria-hidden="true">⚠</span> Not accepted: {land.rejectionReason}
        </p>
      )}
      {status === 'PENDING' && <p className="muted">Sent {formatDateTime(land.submittedAt)}. Waiting for review.</p>}
      {land.documents.length > 0 && (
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
      )}
      <div className="actions">
        {status === 'REJECTED' && (
          <button type="button" className="button button--small" onClick={() => setMode(mode === 'resubmit' ? null : 'resubmit')}>
            Fix and resubmit
          </button>
        )}
        {status === 'PENDING' && (
          <button type="button" className="button button--secondary button--small" onClick={() => setMode(mode === 'docs' ? null : 'docs')}>
            <Icon name="upload" size={16} /> Add documents
          </button>
        )}
        <button type="button" className="button button--danger button--small" onClick={remove}>
          Remove <span className="visually-hidden">survey {land.surveyNumber}</span>
        </button>
      </div>
      {mode && (
        <UploadMore
          land={land}
          resubmit={mode === 'resubmit'}
          onDone={(text) => {
            setMode(null);
            onChanged(text);
          }}
        />
      )}
      <ErrorMessage error={error} />
    </li>
  );
}

function UploadMore({ land, resubmit, onDone }) {
  const { api } = useAuth();
  const [address, setAddress] = useState(land.address ?? '');
  const [files, setFiles] = useState([]);
  const [errors, setErrors] = useState({});
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  const submit = async (event) => {
    event.preventDefault();
    const fileError = checkFiles(files, { required: !resubmit });
    const addressError = resubmit ? rules.required(address, 'Address') : undefined;
    if (fileError || addressError) {
      setErrors({ files: fileError, address: addressError });
      return;
    }
    const data = new FormData();
    if (resubmit) data.append('address', address.trim());
    files.forEach((f) => data.append('files', f));
    setBusy(true);
    setError(null);
    try {
      await api.postForm(`/api/farmer/land-records/${land.id}/${resubmit ? 'resubmit' : 'documents'}`, data);
      onDone(resubmit ? 'Land record sent again for verification.' : 'Documents added.');
    } catch (e) {
      if (e.fieldErrors?.length) setErrors(e.fieldMessages());
      else setError(e);
    } finally {
      setBusy(false);
    }
  };

  return (
    <form className="subform" onSubmit={submit} noValidate aria-label={resubmit ? 'Resubmit land record' : 'Add documents'}>
      {resubmit && (
        <FormField as="textarea" label="Land address" name="address" rows={2} value={address} onChange={(e) => setAddress(e.target.value)} error={errors.address} />
      )}
      <FileInput
        label={resubmit ? 'New documents (optional)' : 'Documents'}
        files={files}
        onChange={(f) => {
          setFiles(f);
          setErrors((e) => ({ ...e, files: undefined }));
        }}
        error={errors.files}
      />
      <ErrorMessage error={error} />
      <button type="submit" className="button button--small" disabled={busy}>
        {busy ? 'Uploading…' : resubmit ? 'Resubmit' : 'Upload'}
      </button>
    </form>
  );
}

const EMPTY_LAND = { surveyNumber: '', areaAcres: '', address: '', ...EMPTY_PLACE };

function AddLandForm({ defaultPlace, onAdded }) {
  const { api } = useAuth();
  const [files, setFiles] = useState([]);
  const [fileError, setFileError] = useState(null);
  const fileKey = useRef(0);
  const form = useForm(EMPTY_LAND, (v) => ({
    surveyNumber: rules.required(v.surveyNumber, 'Survey or reference number'),
    areaAcres: rules.positiveNumber(v.areaAcres, 'Area'),
    address: rules.required(v.address, 'Land address'),
    ...validatePlace(v),
  }));

  const { setValues } = form;
  // Start from the farmer's own village; most land is close to home.
  useEffect(() => {
    if (defaultPlace) setValues((v) => (v.stateId ? v : { ...v, ...placeValues(defaultPlace) }));
  }, [defaultPlace, setValues]);

  const onSubmit = form.submit(async (chosen) => {
    const problem = checkFiles(files);
    if (problem) {
      setFileError(problem);
      return;
    }
    const body = placeBody(chosen);
    const data = new FormData();
    data.append('surveyNumber', chosen.surveyNumber.trim());
    data.append('areaAcres', chosen.areaAcres);
    data.append('address', chosen.address.trim());
    data.append('stateId', body.stateId);
    data.append('districtId', body.districtId);
    data.append('villageId', body.villageId);
    files.forEach((f) => data.append('files', f));
    await api.postForm('/api/farmer/land-records', data);
    form.setValues({ ...EMPTY_LAND, ...placeValues(defaultPlace) });
    setFiles([]);
    fileKey.current += 1;
    onAdded();
  });

  const field = (name) => ({ name, value: form.values[name], onChange: form.onChange, error: form.errors[name] });

  return (
    <form onSubmit={onSubmit} noValidate className="subpanel" aria-label="Add land record">
      <h3>Add a land record</h3>
      <div className="grid-2">
        <FormField label="Survey or reference no." {...field('surveyNumber')} />
        <FormField label="Area (acres)" type="number" min="0.01" step="0.01" {...field('areaAcres')} />
      </div>
      <LocationFields
        value={form.values}
        errors={form.errors}
        onChange={(patch) => form.setValues((v) => ({ ...v, ...patch }))}
      />
      <FormField as="textarea" rows={2} label="Land address" hint="Field name, landmark or road, so the officer can find it." {...field('address')} />
      <FileInput
        key={fileKey.current}
        label="Land documents"
        files={files}
        onChange={(f) => {
          setFiles(f);
          setFileError(null);
        }}
        error={fileError}
      />
      <ErrorMessage error={form.formError} />
      <button type="submit" className="button" disabled={form.submitting}>
        {form.submitting ? 'Uploading…' : 'Send for verification'}
      </button>
    </form>
  );
}

function DeclaredCrops() {
  const { api } = useAuth();
  const declared = useApiData('/api/farmer/crops');
  const catalogue = useApiData('/api/crops');
  const form = useForm({ cropId: '', season: '', areaAcres: '' }, (v) => ({
    cropId: rules.required(v.cropId, 'Crop'),
    season: rules.required(v.season, 'Season'),
    areaAcres: rules.positiveNumber(v.areaAcres, 'Area'),
  }));

  const onSubmit = form.submit(async (values) => {
    await api.post('/api/farmer/crops', { ...values, cropId: Number(values.cropId) });
    form.setValues({ cropId: '', season: '', areaAcres: '' });
    declared.reload();
  });

  const remove = async (row) => {
    await api.post(`/api/farmer/crops/${row.id}/remove`);
    declared.reload();
  };

  return (
    <section className="panel" aria-labelledby="crops-title">
      <h2 id="crops-title">Crops I grow</h2>
      <DataTable
        caption="Your declared crops"
        loading={declared.loading}
        error={declared.error}
        onRetry={declared.reload}
        rows={declared.data}
        emptyText="No crops declared yet."
        columns={[
          { key: 'cropName', header: 'Crop' },
          { key: 'season', header: 'Season', render: (r) => humanise(r.season) },
          { key: 'areaAcres', header: 'Area (acres)' },
          {
            key: 'actions',
            header: 'Actions',
            render: (r) => (
              <button type="button" className="button button--link" onClick={() => remove(r)}>
                Remove <span className="visually-hidden">{r.cropName}</span>
              </button>
            ),
          },
        ]}
      />
      <form onSubmit={onSubmit} noValidate className="inline-form" aria-label="Declare a crop">
        <FormField as="select" label="Crop" name="cropId" value={form.values.cropId} onChange={form.onChange} error={form.errors.cropId}>
          <option value="">Choose…</option>
          {(catalogue.data ?? []).map((c) => (
            <option key={c.id} value={c.id}>
              {c.name}
            </option>
          ))}
        </FormField>
        <FormField as="select" label="Season" name="season" value={form.values.season} onChange={form.onChange} error={form.errors.season}>
          <option value="">Choose…</option>
          {SEASONS.map((s) => (
            <option key={s} value={s}>
              {humanise(s)}
            </option>
          ))}
        </FormField>
        <FormField label="Area (acres)" name="areaAcres" type="number" min="0.01" step="0.01" value={form.values.areaAcres} onChange={form.onChange} error={form.errors.areaAcres} />
        <button type="submit" className="button" disabled={form.submitting}>
          Add crop
        </button>
      </form>
      <ErrorMessage error={form.formError} />
    </section>
  );
}
