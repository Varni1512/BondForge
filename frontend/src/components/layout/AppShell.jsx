import { Navbar } from './Navbar';

export function AppShell({ children }) {
  return (
    <div className="min-h-screen flex flex-col bg-bf-bg text-bf-text">
      <Navbar />
      <main className="flex-1 w-full max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-6">
        {children}
      </main>
    </div>
  );
}
