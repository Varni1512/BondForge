import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it } from 'vitest';
import { App } from '../src/App';

function renderAt(initialEntry = '/pricing') {
  return render(
    <MemoryRouter initialEntries={[initialEntry]}>
      <App />
    </MemoryRouter>
  );
}

describe('App navigation and layout', () => {
  it('renders BondForge branding and all five navigation links', () => {
    renderAt('/pricing');

    expect(screen.getByText('BondForge')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Pricing' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Yield' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Risk' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Bonds' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'History' })).toBeInTheDocument();
  });

  it('navigates across all five routes and updates active navigation state', async () => {
    const user = userEvent.setup();
    renderAt('/pricing');

    expect(screen.getByRole('heading', { name: 'Bond Pricing Calculator' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Pricing' })).toHaveAttribute('aria-current', 'page');

    await user.click(screen.getByRole('link', { name: 'Yield' }));
    expect(screen.getByRole('heading', { name: 'Yield Analytics' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Yield' })).toHaveAttribute('aria-current', 'page');

    await user.click(screen.getByRole('link', { name: 'Risk' }));
    expect(screen.getByRole('heading', { name: 'Risk Analytics' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Risk' })).toHaveAttribute('aria-current', 'page');

    await user.click(screen.getByRole('link', { name: 'Bonds' }));
    expect(screen.getByRole('heading', { name: 'Bond Registry' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Bonds' })).toHaveAttribute('aria-current', 'page');

    await user.click(screen.getByRole('link', { name: 'History' }));
    expect(screen.getByRole('heading', { name: 'Calculation History' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'History' })).toHaveAttribute('aria-current', 'page');
  });

  it('redirects root path to /pricing', () => {
    renderAt('/');
    expect(screen.getByRole('heading', { name: 'Bond Pricing Calculator' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Pricing' })).toHaveAttribute('aria-current', 'page');
  });
});
