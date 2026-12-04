import { useState } from 'react';
import { NavLink } from 'react-router-dom';

const NAV_ITEMS = [
  { to: '/pricing', label: 'Pricing' },
  { to: '/yield', label: 'Yield' },
  { to: '/risk', label: 'Risk' },
  { to: '/bonds', label: 'Bonds' },
  { to: '/history', label: 'History' },
];

export function Navbar() {
  const [mobileOpen, setMobileOpen] = useState(false);

  const linkClass = ({ isActive }) =>
    [
      'px-3 py-2 text-sm font-medium rounded border transition-colors',
      isActive
        ? 'text-bf-accent bg-bf-hover border-bf-border'
        : 'text-bf-muted border-transparent hover:text-bf-text hover:bg-bf-hover',
    ].join(' ');

  return (
    <header className="bg-bf-surface border-b border-bf-border">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex items-center justify-between h-14">
          <div className="flex items-center gap-8">
            <NavLink
              to="/pricing"
              className="text-base font-semibold tracking-tight text-bf-text"
            >
              BondForge
            </NavLink>

            <nav aria-label="Primary" className="hidden md:flex items-center gap-1">
              {NAV_ITEMS.map((item) => (
                <NavLink key={item.to} to={item.to} className={linkClass}>
                  {item.label}
                </NavLink>
              ))}
            </nav>
          </div>

          <div className="hidden md:block text-xs text-bf-muted">
            Fixed-Income Analytics
          </div>

          <button
            type="button"
            onClick={() => setMobileOpen((prev) => !prev)}
            aria-expanded={mobileOpen}
            aria-label="Toggle navigation"
            className="md:hidden px-2.5 py-1.5 text-sm font-medium text-bf-text bg-bf-surface border border-bf-border rounded hover:bg-bf-hover"
          >
            {mobileOpen ? 'Close' : 'Menu'}
          </button>
        </div>

        {mobileOpen && (
          <nav
            aria-label="Mobile"
            className="md:hidden pb-3 pt-2 border-t border-bf-border flex flex-col gap-1"
          >
            {NAV_ITEMS.map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                className={linkClass}
                onClick={() => setMobileOpen(false)}
              >
                {item.label}
              </NavLink>
            ))}
          </nav>
        )}
      </div>
    </header>
  );
}
