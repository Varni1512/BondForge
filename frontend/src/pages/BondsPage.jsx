import { PageHeader } from '../components/layout/PageHeader';
import { EmptyState } from '../components/common/EmptyState';

export function BondsPage() {
  return (
    <div>
      <PageHeader
        title="Bond Registry"
        description="Register fixed-rate bond term sheets and browse saved instruments."
      />
      <EmptyState
        title="Bond registry workspace"
        description="Bond registration and paginated registry table will be implemented in Stage 3."
      />
    </div>
  );
}
