import { afterEach, describe, expect, it, vi } from 'vitest';
import { ApiError, apiGet, apiPost, resolveApiBase } from '../src/api/client';

describe('API client', () => {
  afterEach(() => {
    vi.unstubAllEnvs();
    vi.restoreAllMocks();
  });

  it('resolves /api by default and normalizes VITE_API_BASE_URL when set', () => {
    expect(resolveApiBase(undefined)).toBe('/api');
    expect(resolveApiBase('')).toBe('/api');
    expect(resolveApiBase('https://bondforge.example.com')).toBe('https://bondforge.example.com/api');
    expect(resolveApiBase('https://bondforge.example.com///')).toBe('https://bondforge.example.com/api');
    expect(resolveApiBase('https://bondforge.example.com/api/')).toBe('https://bondforge.example.com/api');
  });

  it('uses VITE_API_BASE_URL for requests when defined', async () => {
    vi.stubEnv('VITE_API_BASE_URL', 'https://bondforge.example.com/');
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(JSON.stringify({ content: [] }), {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      })
    );

    await apiGet('/v1/bonds', { page: 0 });
    expect(fetchSpy).toHaveBeenCalledWith(
      'https://bondforge.example.com/api/v1/bonds?page=0',
      expect.objectContaining({ method: 'GET' })
    );
  });

  it('performs GET with query parameters and returns parsed JSON', async () => {
    const mockPayload = { content: [], page: 0, size: 20, totalElements: 0 };
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(JSON.stringify(mockPayload), {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      })
    );

    const result = await apiGet('/v1/bonds', { page: 0, size: 20, isin: '' });

    expect(result).toEqual(mockPayload);
    expect(fetchSpy).toHaveBeenCalledWith(
      '/api/v1/bonds?page=0&size=20',
      expect.objectContaining({ method: 'GET' })
    );
  });

  it('performs POST with JSON body and returns parsed JSON', async () => {
    const responseBody = { cleanPrice: '104.25' };
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(JSON.stringify(responseBody), {
        status: 200,
        headers: { 'Content-Type': 'application/json' },
      })
    );

    const result = await apiPost('/v1/pricing/price', { marketYield: '0.05' });

    expect(result).toEqual(responseBody);
    expect(fetchSpy).toHaveBeenCalledWith(
      '/api/v1/pricing/price',
      expect.objectContaining({
        method: 'POST',
        body: JSON.stringify({ marketYield: '0.05' }),
        headers: expect.objectContaining({
          'Content-Type': 'application/json',
        }),
      })
    );
  });

  it('parses RFC-7807 ProblemDetail responses into ApiError', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(
        JSON.stringify({
          type: 'about:blank',
          title: 'Unprocessable Financial Request',
          status: 422,
          detail: 'Invalid ISIN check digit: US0000000001',
        }),
        {
          status: 422,
          headers: { 'Content-Type': 'application/problem+json' },
        }
      )
    );

    await expect(apiPost('/v1/bonds', {})).rejects.toMatchObject({
      name: 'ApiError',
      status: 422,
      title: 'Unprocessable Financial Request',
      detail: 'Invalid ISIN check digit: US0000000001',
    });
  });

  it('wraps network failures in ApiError with status 0', async () => {
    vi.spyOn(globalThis, 'fetch').mockRejectedValue(new TypeError('Failed to fetch'));

    let caught;
    try {
      await apiGet('/v1/bonds');
    } catch (err) {
      caught = err;
    }

    expect(caught).toBeInstanceOf(ApiError);
    expect(caught.status).toBe(0);
    expect(caught.title).toBe('Network Error');
    expect(caught.detail).toContain('Unable to reach the BondForge API');
  });
});
