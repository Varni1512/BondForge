import { Navigate, Route, Routes } from 'react-router-dom';
import { AppShell } from './components/layout/AppShell';
import { PricingPage } from './pages/PricingPage';
import { YieldPage } from './pages/YieldPage';
import { RiskPage } from './pages/RiskPage';
import { BondsPage } from './pages/BondsPage';
import { BondDetailPage } from './pages/BondDetailPage';
import { HistoryPage } from './pages/HistoryPage';

export function App() {
  return (
    <AppShell>
      <Routes>
        <Route path="/" element={<Navigate to="/pricing" replace />} />
        <Route path="/pricing" element={<PricingPage />} />
        <Route path="/yield" element={<YieldPage />} />
        <Route path="/risk" element={<RiskPage />} />
        <Route path="/bonds" element={<BondsPage />} />
        <Route path="/bonds/:isin" element={<BondDetailPage />} />
        <Route path="/history" element={<HistoryPage />} />
        <Route path="*" element={<Navigate to="/pricing" replace />} />
      </Routes>
    </AppShell>
  );
}

export default App;
