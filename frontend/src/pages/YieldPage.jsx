import { PageHeader } from '../components/layout/PageHeader';
import { EmptyState } from '../components/common/EmptyState';

export function YieldPage() {
  return (
    <div>
      <PageHeader
        title="Yield Analytics"
        description="Solve annualized yield to maturity from a target clean or dirty price."
      />
      <EmptyState
        title="Yield solver workspace"
        description="Target price and compounding inputs will be implemented in Stage 2."
      />
    </div>
  );
}
