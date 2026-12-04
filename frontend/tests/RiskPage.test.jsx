import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { RiskPage } from '../src/pages/RiskPage';

describe('RiskPage', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('submits risk request and renders duration, convexity, DV01, and prices', async () => {
    const user = userEvent.setup();
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(
        JSON.stringify({
          isin: 'US912828ZT04',
          currency: 'USD',
          settlementDate: '2025-04-15',
          marketYield: '0.05',
          compoundingConvention: 'PERIODIC',
          effectiveCompoundingFrequency: 2,
          dirtyPrice: '1057.4282',
          cleanPrice: '1042.5111',
          accruedInterest: '14.9171',
          macaulayDuration: '4.182345',
          modifiedDuration: '4.080337',
          convexity: '19.451200',
          dv01: '0.431466',
          dv01Per100: '0.043147',
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } }
      )
    );

    render(
      <MemoryRouter>
        <RiskPage />
      </MemoryRouter>
    );
    await user.type(screen.getByLabelText(/^ISIN/), 'US912828ZT04');
    await user.type(screen.getByLabelText(/^Face Value/), '1000');
    await user.type(screen.getByLabelText(/^Coupon Rate/), '0.06');
    await user.type(screen.getByLabelText(/^Issue Date/), '2025-01-15');
    await user.type(screen.getByLabelText(/^Maturity Date/), '2030-01-15');
    await user.type(screen.getByLabelText(/^Settlement Date/), '2025-04-15');
    await user.type(screen.getByLabelText(/^Market Yield/), '0.05');

    await user.click(screen.getByRole('button', { name: 'Calculate Risk' }));

    expect(fetchSpy).toHaveBeenCalledWith(
      '/api/v1/pricing/risk',
      expect.objectContaining({ method: 'POST' })
    );

    expect(await screen.findByText('4.182345 yrs')).toBeInTheDocument();
    expect(screen.getByText('4.080337 yrs')).toBeInTheDocument();
    expect(screen.getByText('19.451200')).toBeInTheDocument();
    expect(screen.getByText('USD 0.431466')).toBeInTheDocument();
    expect(screen.getByText('Per 100: 0.043147')).toBeInTheDocument();
    expect(screen.getByText('USD 1,042.5111')).toBeInTheDocument();
  });
});
