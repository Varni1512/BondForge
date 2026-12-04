import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { App } from '../src/App';

describe('BondDetailPage', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('loads individual bond details and prefills Yield calculator on navigation', async () => {
    const user = userEvent.setup();
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          id: 42,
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
          createdAt: '2026-12-04T10:00:00Z',
        }),
        { status: 200, headers: { 'Content-Type': 'application/json' } }
      )
    );

    render(
      <MemoryRouter initialEntries={['/bonds/US912828ZT04']}>
        <App />
      </MemoryRouter>
    );

    expect(await screen.findByRole('heading', { name: 'Bond Details: US912828ZT04' })).toBeInTheDocument();
    expect(screen.getByText('42')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Solve Yield' }));
    expect(await screen.findByRole('heading', { name: 'Yield Analytics' })).toBeInTheDocument();
    expect(screen.getByLabelText(/^ISIN/)).toHaveValue('US912828ZT04');
    expect(screen.getByLabelText(/^Coupon Rate/)).toHaveValue('0.06');
    expect(screen.getByLabelText(/^Target Price/)).toHaveValue('');
  });

  it('shows RFC-7807 404 error when bond is not found', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValueOnce(
      new Response(
        JSON.stringify({
          title: 'Bond Not Found',
          status: 404,
          detail: 'Bond not found for ISIN: US0000000000',
        }),
        { status: 404, headers: { 'Content-Type': 'application/problem+json' } }
      )
    );

    render(
      <MemoryRouter initialEntries={['/bonds/US0000000000']}>
        <App />
      </MemoryRouter>
    );

    const alert = await screen.findByRole('alert');
    expect(alert).toHaveTextContent('Bond Not Found');
    expect(alert).toHaveTextContent('Bond not found for ISIN: US0000000000');
  });
});
