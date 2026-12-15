import { describe, expect, it, vi } from 'vitest';
import { ApiClient, ApiError } from '../api/ApiClient.js';

const jsonResponse = (status, body) => ({
  status,
  ok: status >= 200 && status < 300,
  text: async () => (body === undefined ? '' : JSON.stringify(body)),
});

describe('ApiClient', () => {
  it('sends the bearer token and JSON body', async () => {
    const fetchImpl = vi.fn().mockResolvedValue(jsonResponse(200, { ok: true }));
    const client = new ApiClient({ getToken: () => 'abc', fetchImpl });

    await client.post('/api/x', { a: 1 });

    const [, options] = fetchImpl.mock.calls[0];
    expect(options.headers.Authorization).toBe('Bearer abc');
    expect(options.body).toBe('{"a":1}');
  });

  it('turns field errors into a per-field message map', async () => {
    const fetchImpl = vi.fn().mockResolvedValue(
      jsonResponse(400, { code: 'VALIDATION_FAILED', message: 'Fix', fieldErrors: [{ field: 'email', message: 'Bad' }] }),
    );
    const client = new ApiClient({ fetchImpl });

    const error = await client.post('/api/x', {}).catch((e) => e);

    expect(error).toBeInstanceOf(ApiError);
    expect(error.fieldMessages()).toEqual({ email: 'Bad' });
  });

  it('signals an expired session only when a token was sent', async () => {
    const fetchImpl = vi.fn().mockResolvedValue(jsonResponse(401, { message: 'expired' }));
    const onUnauthorized = vi.fn();

    await new ApiClient({ fetchImpl, onUnauthorized }).get('/api/x').catch(() => {});
    expect(onUnauthorized).not.toHaveBeenCalled();

    await new ApiClient({ fetchImpl, onUnauthorized, getToken: () => 't' }).get('/api/x').catch(() => {});
    expect(onUnauthorized).toHaveBeenCalledOnce();
  });

  it('leaves out empty query parameters', async () => {
    const fetchImpl = vi.fn().mockResolvedValue(jsonResponse(200, {}));

    await new ApiClient({ fetchImpl }).get('/api/users', { q: '', role: 'ADMIN', page: 0 });

    expect(fetchImpl.mock.calls[0][0]).toBe('/api/users?role=ADMIN&page=0');
  });

  it('reports a network failure with a readable message', async () => {
    const fetchImpl = vi.fn().mockRejectedValue(new TypeError('Failed to fetch'));

    const error = await new ApiClient({ fetchImpl }).get('/api/x').catch((e) => e);

    expect(error.code).toBe('NETWORK_ERROR');
  });
});
