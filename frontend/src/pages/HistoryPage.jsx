import { PageHeader } from '../components/layout/PageHeader';
import { EmptyState } from '../components/common/EmptyState';

export function HistoryPage() {
  return (
    <div>
      <PageHeader
        title="Calculation History"
        description="Review persisted pricing, yield, and risk analytics records."
      />
      <EmptyState
        title="Calculation history workspace"
        description="Paginated pricing, yield, and risk history tables will be implemented in Stage 3."
      />
    </div>
  );
}
