import { afterEach, describe, expect, it, vi } from 'vitest';
import { createBond, getBondByIsin, getBonds } from '../src/api/bondsApi';
import {
  getPricingHistory,
  getRiskHistory,
  getYieldHistory,
} from '../src/api/historyApi';

describe('bondsApi and historyApi', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('calls bond registry endpoints with expected paths and params', async () => {
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockImplementation(() =>
      Promise.resolve(
        new Response(JSON.stringify({ content: [], page: 0, size: 20, totalElements: 0 }), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        })
      )
    );

    await getBonds({ page: 1, size: 10, sortBy: 'isin', sortDir: 'ASC' });
    expect(fetchSpy).toHaveBeenCalledWith(
      '/api/v1/bonds?page=1&size=10&sortBy=isin&sortDir=ASC',
      expect.objectContaining({ method: 'GET' })
    );

    await getBondByIsin('US912828ZT04');
    expect(fetchSpy).toHaveBeenCalledWith(
      '/api/v1/bonds/US912828ZT04',
      expect.objectContaining({ method: 'GET' })
    );

    await createBond({ isin: 'US912828ZT04' });
    expect(fetchSpy).toHaveBeenCalledWith(
      '/api/v1/bonds',
      expect.objectContaining({ method: 'POST', body: JSON.stringify({ isin: 'US912828ZT04' }) })
    );
  });

  it('calls history endpoints with expected paths and query params', async () => {
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockImplementation(() =>
      Promise.resolve(
        new Response(JSON.stringify({ content: [] }), {
          status: 200,
          headers: { 'Content-Type': 'application/json' },
        })
      )
    );

    await getPricingHistory({ isin: 'US912828ZT04', page: 0, size: 20, sortBy: 'createdAt', sortDir: 'DESC' });
    expect(fetchSpy).toHaveBeenCalledWith(
      '/api/v1/history/pricing?isin=US912828ZT04&page=0&size=20&sortBy=createdAt&sortDir=DESC',
      expect.objectContaining({ method: 'GET' })
    );

    await getYieldHistory({ page: 2, size: 10, sortBy: 'yieldToMaturity', sortDir: 'ASC' });
    expect(fetchSpy).toHaveBeenCalledWith(
      '/api/v1/history/yields?page=2&size=10&sortBy=yieldToMaturity&sortDir=ASC',
      expect.objectContaining({ method: 'GET' })
    );

    await getRiskHistory({ page: 0, size: 50, sortBy: 'dv01', sortDir: 'DESC' });
    expect(fetchSpy).toHaveBeenCalledWith(
      '/api/v1/history/risk?page=0&size=50&sortBy=dv01&sortDir=DESC',
      expect.objectContaining({ method: 'GET' })
    );
  });
});
