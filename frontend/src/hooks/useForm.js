import { useCallback, useState } from 'react';
import { ApiError } from '../api/ApiClient.js';

/**
 * Form state with client-side checks and server field errors in one place.
 * validate(values) returns { field: message } for problems found before submitting.
 */
export function useForm(initialValues, validate = () => ({})) {
  const [values, setValues] = useState(initialValues);
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  const onChange = useCallback((event) => {
    const { name, value } = event.target;
    setValues((v) => ({ ...v, [name]: value }));
    setErrors((e) => (e[name] ? { ...e, [name]: undefined } : e));
  }, []);

  const submit = useCallback(
    (action) => async (event) => {
      event?.preventDefault();
      const clientErrors = validate(values);
      if (Object.values(clientErrors).some(Boolean)) {
        setErrors(clientErrors);
        return;
      }
      setSubmitting(true);
      setFormError(null);
      try {
        await action(values);
      } catch (error) {
        if (error instanceof ApiError && error.fieldErrors.length) {
          setErrors(error.fieldMessages());
        } else {
          setFormError(error);
        }
      } finally {
        setSubmitting(false);
      }
    },
    [validate, values],
  );

  return { values, setValues, errors, formError, submitting, onChange, submit };
}
