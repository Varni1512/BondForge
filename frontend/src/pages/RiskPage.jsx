import { PageHeader } from '../components/layout/PageHeader';
import { EmptyState } from '../components/common/EmptyState';

export function RiskPage() {
  return (
    <div>
      <PageHeader
        title="Risk Analytics"
        description="Compute Macaulay duration, modified duration, convexity, and DV01."
      />
      <EmptyState
        title="Risk analytics workspace"
        description="Duration, convexity, and DV01 outputs will be implemented in Stage 2."
      />
    </div>
  );
}
