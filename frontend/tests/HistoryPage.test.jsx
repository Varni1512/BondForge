import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { App } from '../src/App';

describe('HistoryPage', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('switches across Pricing, Yield, and Risk history tabs and filters by ISIN', async () => {
    const user = userEvent.setup();
    const fetchSpy = vi
      .spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            content: [
              {
                id: 1,
                bondId: 10,
                isin: 'US912828ZT04',
                currency: 'USD',
                settlementDate: '2025-04-15',
                marketYield: '0.05',
                compoundingConvention: 'PERIODIC',
                effectiveCompoundingFrequency: 2,
                scheduleDirection: 'BACKWARD',
                dirtyPrice: '1057.4282',
                accruedInterest: '14.9171',
                cleanPrice: '1042.5111',
                dirtyPricePer100: '105.7428',
                accruedInterestPer100: '1.4917',
                cleanPricePer100: '104.2511',
                cashFlowCount: 10,
                createdAt: '2026-12-04T11:00:00Z',
              },
            ],
            page: 0,
            size: 20,
            totalElements: 1,
            totalPages: 1,
            first: true,
            last: true,
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } }
        )
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            content: [
              {
                id: 2,
                bondId: 10,
                isin: 'US912828ZT04',
                settlementDate: '2025-04-15',
                targetPrice: '1042.5111',
                priceType: 'CLEAN',
                compoundingConvention: 'PERIODIC',
                compoundingFrequency: 2,
                yieldToMaturity: '0.05',
                createdAt: '2026-12-04T11:05:00Z',
              },
            ],
            page: 0,
            size: 20,
            totalElements: 1,
            totalPages: 1,
            first: true,
            last: true,
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } }
        )
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            content: [
              {
                id: 3,
                bondId: 10,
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
                createdAt: '2026-12-04T11:10:00Z',
              },
            ],
            page: 0,
            size: 20,
            totalElements: 1,
            totalPages: 1,
            first: true,
            last: true,
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } }
        )
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            content: [],
            page: 0,
            size: 20,
            totalElements: 0,
            totalPages: 0,
            first: true,
            last: true,
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } }
        )
      );

    render(
      <MemoryRouter initialEntries={['/history']}>
        <App />
      </MemoryRouter>
    );

    expect(await screen.findByText('USD 1,042.5111')).toBeInTheDocument();

    await user.click(screen.getByRole('tab', { name: 'Yield History' }));
    expect(await screen.findByText('5.000000%')).toBeInTheDocument();

    await user.click(screen.getByRole('tab', { name: 'Risk History' }));
    expect(await screen.findByText('4.182345')).toBeInTheDocument();
    expect(screen.getByText('USD 0.431466')).toBeInTheDocument();

    await user.type(screen.getByLabelText(/Filter by ISIN/), 'US0378331005');
    await user.click(screen.getByRole('button', { name: 'Filter' }));

    expect(await screen.findByText('No risk history records')).toBeInTheDocument();
    expect(fetchSpy).toHaveBeenLastCalledWith(
      '/api/v1/history/risk?isin=US0378331005&page=0&size=20&sortBy=createdAt&sortDir=DESC',
      expect.objectContaining({ method: 'GET' })
    );
  });

  it('displays network error when history endpoint fails', async () => {
    vi.spyOn(globalThis, 'fetch').mockRejectedValueOnce(new TypeError('Failed to fetch'));

    render(
      <MemoryRouter initialEntries={['/history']}>
        <App />
      </MemoryRouter>
    );

    const alert = await screen.findByRole('alert');
    expect(alert).toHaveTextContent('Network Error');
  });
});
