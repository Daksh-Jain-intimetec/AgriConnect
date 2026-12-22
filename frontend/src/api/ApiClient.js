/**
 * The single HTTP client for the website, built on the native fetch function.
 * Every request goes through here so auth headers, JSON handling and error shapes are consistent.
 */
export class ApiError extends Error {
  constructor(status, code, message, fieldErrors = []) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.code = code;
    this.fieldErrors = fieldErrors;
  }

  /** Field errors as { fieldName: message } for showing next to inputs. */
  fieldMessages() {
    return Object.fromEntries(this.fieldErrors.map((e) => [e.field, e.message]));
  }
}

const NETWORK_ERROR_MESSAGE = 'Cannot reach the server. Check your connection and try again.';

export class ApiClient {
  #baseUrl;
  #getToken;
  #onUnauthorized;
  #fetch;

  constructor({ baseUrl = '', getToken = () => null, onUnauthorized = () => {}, fetchImpl } = {}) {
    this.#baseUrl = baseUrl;
    this.#getToken = getToken;
    this.#onUnauthorized = onUnauthorized;
    this.#fetch = fetchImpl ?? ((...args) => globalThis.fetch(...args));
  }

  get(path, query) {
    return this.#request('GET', withQuery(path, query));
  }

  post(path, body) {
    return this.#request('POST', path, body);
  }

  put(path, body) {
    return this.#request('PUT', path, body);
  }

  /** Downloads a file (such as a CSV report) with the same auth and error handling. Returns { blob, fileName }. */
  async download(path, query) {
    const headers = {};
    const token = this.#getToken();
    if (token) headers.Authorization = `Bearer ${token}`;
    let response;
    try {
      response = await this.#fetch(this.#baseUrl + withQuery(path, query), { method: 'GET', headers });
    } catch {
      throw new ApiError(0, 'NETWORK_ERROR', NETWORK_ERROR_MESSAGE);
    }
    if (!response.ok) return this.#handle(response, Boolean(token));
    const disposition = response.headers.get('Content-Disposition') ?? '';
    const match = /filename="?([^";]+)"?/.exec(disposition);
    return {
      blob: await response.blob(),
      fileName: match ? match[1] : 'download.csv',
      truncated: response.headers.get('X-Report-Truncated') === 'true',
    };
  }

  async #request(method, path, body) {
    const headers = { Accept: 'application/json' };
    const token = this.#getToken();
    if (token) headers.Authorization = `Bearer ${token}`;
    if (body !== undefined) headers['Content-Type'] = 'application/json';

    let response;
    try {
      response = await this.#fetch(this.#baseUrl + path, {
        method,
        headers,
        body: body === undefined ? undefined : JSON.stringify(body),
      });
    } catch {
      throw new ApiError(0, 'NETWORK_ERROR', NETWORK_ERROR_MESSAGE);
    }
    return this.#handle(response, Boolean(token));
  }

  async #handle(response, hadToken) {
    if (response.status === 204) return null;
    const payload = await readJson(response);
    if (response.ok) return payload;

    const error = new ApiError(
      response.status,
      payload?.code ?? 'HTTP_' + response.status,
      payload?.message ?? 'Something went wrong. Please try again.',
      payload?.fieldErrors ?? [],
    );
    if (response.status === 401 && hadToken) this.#onUnauthorized(error);
    throw error;
  }
}

async function readJson(response) {
  const text = await response.text();
  if (!text) return null;
  try {
    return JSON.parse(text);
  } catch {
    return null;
  }
}

function withQuery(path, query) {
  if (!query) return path;
  const params = new URLSearchParams();
  Object.entries(query).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') params.append(key, value);
  });
  const qs = params.toString();
  return qs ? `${path}?${qs}` : path;
}
