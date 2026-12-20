import FormField from './FormField.jsx';

/**
 * Edits a small list of objects (quality parameters, deductions) as rows of fields.
 * errors is a { 'prefix[0].field': message } map, as returned by the API or client checks.
 */
export default function ListEditor({ legend, hint, rows, onChange, fields, errors = {}, errorPrefix, newRow, addLabel, max }) {
  const update = (index, name, value) => onChange(rows.map((row, i) => (i === index ? { ...row, [name]: value } : row)));
  const remove = (index) => onChange(rows.filter((_, i) => i !== index));
  const listError = errors[errorPrefix];

  return (
    <fieldset className="list-editor">
      <legend>{legend}</legend>
      {hint && <p className="field__hint">{hint}</p>}
      {rows.length === 0 && <p className="state state--empty">None added.</p>}
      {rows.map((row, index) => (
        <div className="list-editor__row" key={index} style={{ '--list-columns': fields.length }}>
          {fields.map((f) => (
            <FormField
              key={f.name}
              as={f.options ? 'select' : 'input'}
              label={`${f.label} (row ${index + 1})`}
              name={`${errorPrefix}[${index}].${f.name}`}
              value={row[f.name] ?? ''}
              onChange={(e) => update(index, f.name, e.target.value)}
              error={errors[`${errorPrefix}[${index}].${f.name}`]}
              {...(f.inputProps ?? {})}
            >
              {f.options?.map(([value, label]) => (
                <option key={value} value={value}>
                  {label}
                </option>
              ))}
            </FormField>
          ))}
          <button type="button" className="button button--link list-editor__remove" onClick={() => remove(index)}>
            Remove <span className="visually-hidden">row {index + 1}</span>
          </button>
        </div>
      ))}
      {listError && (
        <p className="field__error" role="alert">
          <span aria-hidden="true">⚠ </span>
          {listError}
        </p>
      )}
      {(!max || rows.length < max) && (
        <button type="button" className="button button--secondary" onClick={() => onChange([...rows, newRow()])}>
          + {addLabel}
        </button>
      )}
    </fieldset>
  );
}
