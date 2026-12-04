import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { App } from '../src/App';

const SAMPLE_BOND = {
  id: 1,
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
};

describe('BondsPage', () => {
  afterEach(() => {
    vi.restoreAllMocks();
  });

  it('renders empty state when no bonds exist and handles pagination', async () => {
    const user = userEvent.setup();
    const fetchSpy = vi
      .spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            content: [SAMPLE_BOND],
            page: 0,
            size: 20,
            totalElements: 25,
            totalPages: 2,
            first: true,
            last: false,
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } }
        )
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            content: [],
            page: 1,
            size: 20,
            totalElements: 0,
            totalPages: 0,
            first: false,
            last: true,
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } }
        )
      );

    render(
      <MemoryRouter initialEntries={['/bonds']}>
        <App />
      </MemoryRouter>
    );

    expect(await screen.findByText('US912828ZT04')).toBeInTheDocument();
    expect(screen.getByText('6.0000%')).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Next' }));
    expect(await screen.findByText('No registered bonds found')).toBeInTheDocument();
    expect(fetchSpy).toHaveBeenLastCalledWith(
      '/api/v1/bonds?page=1&size=20&sortBy=createdAt&sortDir=DESC',
      expect.objectContaining({ method: 'GET' })
    );
  });

  it('registers a bond with exact DTO payload and refreshes list', async () => {
    const user = userEvent.setup();
    const fetchSpy = vi
      .spyOn(globalThis, 'fetch')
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
      )
      .mockResolvedValueOnce(
        new Response(JSON.stringify(SAMPLE_BOND), {
          status: 201,
          headers: { 'Content-Type': 'application/json' },
        })
      )
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            content: [SAMPLE_BOND],
            page: 0,
            size: 20,
            totalElements: 1,
            totalPages: 1,
            first: true,
            last: true,
          }),
          { status: 200, headers: { 'Content-Type': 'application/json' } }
        )
      );

    render(
      <MemoryRouter initialEntries={['/bonds']}>
        <App />
      </MemoryRouter>
    );

    await screen.findByText('No registered bonds found');
    await user.click(screen.getByRole('button', { name: 'Register Bond' }));

    await user.type(screen.getByLabelText(/^ISIN/), 'US912828ZT04');
    await user.type(screen.getByLabelText(/^Face Value/), '1000');
    await user.type(screen.getByLabelText(/^Coupon Rate/), '0.06');
    await user.type(screen.getByLabelText(/^Issue Date/), '2025-01-15');
    await user.type(screen.getByLabelText(/^Maturity Date/), '2030-01-15');

    await user.click(screen.getByRole('button', { name: 'Save Bond' }));

    expect(await screen.findByText(/Registered bond US912828ZT04/)).toBeInTheDocument();
    expect(await screen.findByRole('link', { name: 'US912828ZT04' })).toBeInTheDocument();

    const postCall = fetchSpy.mock.calls.find(([url, init]) => url === '/api/v1/bonds' && init?.method === 'POST');
    expect(JSON.parse(postCall[1].body)).toEqual({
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
    });
  });

  it('displays API conflict error when registering duplicate bond and prefills Pricing on action click', async () => {
    const user = userEvent.setup();
    vi.spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(
        new Response(
          JSON.stringify({
            content: [SAMPLE_BOND],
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
            title: 'Resource Conflict',
            status: 409,
            detail: 'Bond already registered with ISIN: US912828ZT04',
          }),
          { status: 409, headers: { 'Content-Type': 'application/problem+json' } }
        )
      );

    render(
      <MemoryRouter initialEntries={['/bonds']}>
        <App />
      </MemoryRouter>
    );

    await screen.findByText('US912828ZT04');
    await user.click(screen.getByRole('button', { name: 'Register Bond' }));
    await user.type(screen.getByLabelText(/^ISIN/), 'US912828ZT04');
    await user.type(screen.getByLabelText(/^Face Value/), '1000');
    await user.type(screen.getByLabelText(/^Coupon Rate/), '0.06');
    await user.type(screen.getByLabelText(/^Issue Date/), '2025-01-15');
    await user.type(screen.getByLabelText(/^Maturity Date/), '2030-01-15');
    await user.click(screen.getByRole('button', { name: 'Save Bond' }));

    const alert = await screen.findByRole('alert');
    expect(alert).toHaveTextContent('Bond already registered with ISIN: US912828ZT04');

    await user.click(screen.getByRole('button', { name: 'Price' }));
    expect(await screen.findByRole('heading', { name: 'Bond Pricing Calculator' })).toBeInTheDocument();
    expect(screen.getByLabelText(/^ISIN/)).toHaveValue('US912828ZT04');
    expect(screen.getByLabelText(/^Face Value/)).toHaveValue('1000');
    expect(screen.getByLabelText(/^Market Yield/)).toHaveValue('');
  });
});
