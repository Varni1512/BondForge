import { calculateRisk } from '../api/pricingApi';
import { CalculatorWorkspace } from '../components/calculators/CalculatorWorkspace';
import { RiskResult } from '../components/calculators/RiskResult';

export function RiskPage() {
  return (
    <CalculatorWorkspace
      title="Risk Analytics"
      description="Compute Macaulay duration, modified duration, convexity, and DV01."
      mode="risk"
      submitLabel="Calculate Risk"
      emptyTitle="No risk metrics yet"
      emptyDescription="Enter bond term sheet and market yield details, then submit to compute risk metrics."
      onCalculate={calculateRisk}
      renderResult={(result) => <RiskResult result={result} />}
    />
  );
}
