import { priceBond } from '../api/pricingApi';
import { CalculatorWorkspace } from '../components/calculators/CalculatorWorkspace';
import { PricingResult } from '../components/calculators/PricingResult';

export function PricingPage() {
  return (
    <CalculatorWorkspace
      title="Bond Pricing Calculator"
      description="Calculate dirty price, clean price, accrued interest, and discounted cash flows."
      mode="price"
      submitLabel="Calculate Price"
      emptyTitle="No pricing result yet"
      emptyDescription="Enter bond term sheet and market yield details, then submit to compute prices."
      onCalculate={priceBond}
      renderResult={(result) => <PricingResult result={result} />}
    />
  );
}
