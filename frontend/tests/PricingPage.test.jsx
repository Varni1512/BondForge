import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { PricingPage } from '../src/pages/PricingPage';

function renderPricingPage() {
  return render(
    <MemoryRouter>
      <PricingPage />
    </MemoryRouter>
  );
}

async function fillRequiredBondAndMarket(user) {
  await user.type(screen.getByLabelText(/^ISIN/), 'US912828ZT04');
  await user.type(screen.getByLabelText(/^Face Value/), '1000');
  await user.type(screen.getByLabelText(/^Coupon Rate/), '0.06');
  await user.type(screen.getByLabelText(/^Issue Date/), '2025-01-15');
  await user.type(screen.getByLabelText(/^Maturity Date/), '2030-01-15');
  await user.type(screen.getByLabelText(/^Settlement Date/), '2025-04-15');
  await user.type(screen.getByLabelText(/^Market Yield/), '0.05');
}

describe('PricingPage', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('shows empty state initially and validates required fields without calling fetch', async () => {
    const user = userEvent.setup();
    const fetchSpy = vi.spyOn(globalThis, 'fetch');

    renderPricingPage();
    expect(screen.getByText('No pricing result yet')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Calculate Price' }));

    expect(screen.getByText('ISIN is required.')).toBeInTheDocument();
    expect(screen.getByText('Face value is required.')).toBeInTheDocument();
    expect(screen.getByText('Settlement date is required.')).toBeInTheDocument();
    expect(fetchSpy).not.toHaveBeenCalled();
  });

  it('submits exact payload, shows loading state, and renders decimal strings and cash flow table', async () => {
    const user = userEvent.setup();
    let resolveFetch;
    const fetchPromise = new Promise((resolve) => {
      resolveFetch = resolve;
    });
    const fetchSpy = vi.spyOn(globalThis, 'fetch').mockReturnValue(fetchPromise);

    renderPricingPage();
    await fillRequiredBondAndMarket(user);
    await user.click(screen.getByRole('button', { name: 'Calculate Price' }));

    const submitBtn = screen.getByRole('button', { name: 'Calculating...' });
    expect(submitBtn).toBeDisabled();
    expect(screen.getByRole('status')).toHaveTextContent('Running calculation');

    const [url, init] = fetchSpy.mock.calls[0];
    expect(url).toBe('/api/v1/pricing/price');
    expect(JSON.parse(init.body)).toEqual({
      bond: {
        isin: 'US912828ZT04',
        faceValue: '1000',
        couponRate: '0.06',
        issueDate: '2025-01-15',
        maturityDate: '2030-01-15',
        firstCouponDate: null,
        penultimateCouponDate: null,
        couponFrequency: 'SEMI_ANNUAL',
        dayCountConvention: 'ACT_ACT_ICMA',
        businessDayConvention: 'UNADJUSTED',
        endOfMonth: false,
        currency: 'USD',
      },
      settlementDate: '2025-04-15',
      marketYield: '0.05',
      compoundingFrequency: null,
      compoundingConvention: 'PERIODIC',
      scheduleOptions: {
        direction: 'BACKWARD',
        holidays: [],
      },
      persist: false,
    });

    resolveFetch(
      new Response(
        JSON.stringify({
          isin: 'US912828ZT04',
          currency: 'USD',
          settlementDate: '2025-04-15',
          marketYield: '0.05',
          compoundingConvention: 'PERIODIC',
          effectiveCompoundingFrequency: 2,
          dirtyPrice: '1057.4281991234567890',
          accruedInterest: '14.9171270718232044',
          cleanPrice: '1042.5110720516335846',
          dirtyPricePer100: '105.7428199123456789',
          accruedInterestPer100: '1.4917127071823204',
          cleanPricePer100: '104.2511072051633585',
          cashFlowPresentValues: [
            {
              periodIndex: 1,
              accrualStartDate: '2025-01-15',
              accrualEndDate: '2025-07-15',
              paymentDate: '2025-07-15',
              couponAmount: '30.0000',
              principalAmount: '0',
              totalAmount: '30.0000',
              yearFraction: '0.5',
              stub: false,
              yearFractionFromSettle: '0.2513812154696133',
              discountFactor: '0.9876601234',
              presentValue: '29.629803702',
            },
          ],
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } }
      )
    );

    expect(await screen.findByText('USD 1,042.5110')).toBeInTheDocument();
    expect(screen.getByText('USD 1,057.4281')).toBeInTheDocument();
    expect(screen.getByText('USD 14.9171')).toBeInTheDocument();
    expect(screen.getByText('Cash Flow Present Values (1)')).toBeInTheDocument();
    expect(screen.getAllByText('2025-07-15')).toHaveLength(2);
    expect(screen.getByRole('button', { name: 'Calculate Price' })).toBeEnabled();
  });

  it('displays RFC-7807 backend validation errors via AlertBanner', async () => {
    const user = userEvent.setup();
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response(
        JSON.stringify({
          title: 'Unprocessable Financial Request',
          status: 422,
          detail: 'Invalid ISIN check digit: US912828ZT09',
        }),
        { status: 422, headers: { 'Content-Type': 'application/problem+json' } }
      )
    );

    renderPricingPage();
    await fillRequiredBondAndMarket(user);
    await user.click(screen.getByRole('button', { name: 'Calculate Price' }));

    const alert = await screen.findByRole('alert');
    expect(alert).toHaveTextContent('Unprocessable Financial Request');
    expect(alert).toHaveTextContent('Invalid ISIN check digit: US912828ZT09');
  });

  it('displays network error cleanly via AlertBanner', async () => {
    const user = userEvent.setup();
    vi.spyOn(globalThis, 'fetch').mockRejectedValue(new TypeError('Failed to fetch'));

    renderPricingPage();
    await fillRequiredBondAndMarket(user);
    await user.click(screen.getByRole('button', { name: 'Calculate Price' }));

    const alert = await screen.findByRole('alert');
    expect(alert).toHaveTextContent('Network Error');
  });
});
