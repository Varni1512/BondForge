import { calculateYield } from '../api/pricingApi';
import { CalculatorWorkspace } from '../components/calculators/CalculatorWorkspace';
import { YieldResult } from '../components/calculators/YieldResult';

export function YieldPage() {
  return (
    <CalculatorWorkspace
      title="Yield Analytics"
      description="Solve annualized yield to maturity from a target clean or dirty price."
      mode="yield"
      submitLabel="Calculate Yield"
      emptyTitle="No yield result yet"
      emptyDescription="Enter bond term sheet and target price details, then submit to solve YTM."
      onCalculate={calculateYield}
      renderResult={(result) => <YieldResult result={result} />}
    />
  );
}
