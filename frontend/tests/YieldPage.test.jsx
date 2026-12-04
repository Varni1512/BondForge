import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { YieldPage } from '../src/pages/YieldPage';

describe('YieldPage', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('submits yield request with targetPrice, priceType, persist and renders YTM result', async () => {
    const user = userEvent.setup();
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(
        JSON.stringify({
          isin: 'US912828ZT04',
          settlementDate: '2025-04-15',
          targetPrice: '1042.5110',
          priceType: 'CLEAN',
          compoundingConvention: 'PERIODIC',
          compoundingFrequency: 2,
          yieldToMaturity: '0.0500001234',
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } }
      )
    );

    render(
      <MemoryRouter>
        <YieldPage />
      </MemoryRouter>
    );
    await user.type(screen.getByLabelText(/^ISIN/), 'US912828ZT04');
    await user.type(screen.getByLabelText(/^Face Value/), '1000');
    await user.type(screen.getByLabelText(/^Coupon Rate/), '0.06');
    await user.type(screen.getByLabelText(/^Issue Date/), '2025-01-15');
    await user.type(screen.getByLabelText(/^Maturity Date/), '2030-01-15');
    await user.type(screen.getByLabelText(/^Settlement Date/), '2025-04-15');
    await user.type(screen.getByLabelText(/^Target Price/), '1042.5110');
    await user.click(screen.getByLabelText(/Persist calculation to history/));

    await user.click(screen.getByRole('button', { name: 'Calculate Yield' }));

    const [url, init] = fetchSpy.mock.calls[0];
    expect(url).toBe('/api/v1/pricing/yield');
    const parsed = JSON.parse(init.body);
    expect(parsed.targetPrice).toBe('1042.5110');
    expect(parsed.priceType).toBe('CLEAN');
    expect(parsed.persist).toBe(true);

    expect(await screen.findByText('5.000012%')).toBeInTheDocument();
    expect(screen.getByText('Decimal: 0.0500001234')).toBeInTheDocument();
  });
});
