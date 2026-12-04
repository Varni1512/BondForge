import { PageHeader } from '../components/layout/PageHeader';
import { EmptyState } from '../components/common/EmptyState';

export function PricingPage() {
  return (
    <div>
      <PageHeader
        title="Bond Pricing Calculator"
        description="Calculate dirty price, clean price, accrued interest, and discounted cash flows."
      />
      <EmptyState
        title="Pricing calculator workspace"
        description="Bond term sheet and market yield inputs will be implemented in Stage 2."
      />
    </div>
  );
}
