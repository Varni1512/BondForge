import { formatDecimal, rawDecimalTitle } from '../../utils/formatters';

export function CashFlowTable({ cashFlows = [] }) {
  if (!cashFlows.length) {
    return null;
  }

  return (
    <div className="bg-bf-surface border border-bf-border rounded">
      <div className="px-4 py-3 border-b border-bf-border flex items-center justify-between">
        <h2 className="text-sm font-semibold text-bf-text">
          Cash Flow Present Values ({cashFlows.length})
        </h2>
      </div>
      <div className="overflow-x-auto">
        <table className="min-w-full text-xs text-left border-collapse">
          <thead>
            <tr className="bg-bf-bg border-b border-bf-border text-bf-muted uppercase">
              <th className="px-3 py-2 font-medium">#</th>
              <th className="px-3 py-2 font-medium">Accrual Start</th>
              <th className="px-3 py-2 font-medium">Accrual End</th>
              <th className="px-3 py-2 font-medium">Payment Date</th>
              <th className="px-3 py-2 font-medium text-right">Coupon</th>
              <th className="px-3 py-2 font-medium text-right">Principal</th>
              <th className="px-3 py-2 font-medium text-right">Total</th>
              <th className="px-3 py-2 font-medium text-right">Tau</th>
              <th className="px-3 py-2 font-medium text-right">Discount Factor</th>
              <th className="px-3 py-2 font-medium text-right">Present Value</th>
              <th className="px-3 py-2 font-medium text-center">Stub</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-bf-border">
            {cashFlows.map((cf) => (
              <tr key={cf.periodIndex} className="hover:bg-bf-hover">
                <td className="px-3 py-2 tabular-nums text-bf-muted">{cf.periodIndex}</td>
                <td className="px-3 py-2 tabular-nums whitespace-nowrap">{cf.accrualStartDate}</td>
                <td className="px-3 py-2 tabular-nums whitespace-nowrap">{cf.accrualEndDate}</td>
                <td className="px-3 py-2 tabular-nums whitespace-nowrap">{cf.paymentDate}</td>
                <td
                  className="px-3 py-2 tabular-nums text-right"
                  title={rawDecimalTitle(cf.couponAmount)}
                >
                  {formatDecimal(cf.couponAmount, 4)}
                </td>
                <td
                  className="px-3 py-2 tabular-nums text-right"
                  title={rawDecimalTitle(cf.principalAmount)}
                >
                  {formatDecimal(cf.principalAmount, 4)}
                </td>
                <td
                  className="px-3 py-2 tabular-nums text-right font-medium"
                  title={rawDecimalTitle(cf.totalAmount)}
                >
                  {formatDecimal(cf.totalAmount, 4)}
                </td>
                <td
                  className="px-3 py-2 tabular-nums text-right text-bf-muted"
                  title={rawDecimalTitle(cf.yearFractionFromSettle)}
                >
                  {formatDecimal(cf.yearFractionFromSettle, 6)}
                </td>
                <td
                  className="px-3 py-2 tabular-nums text-right text-bf-muted"
                  title={rawDecimalTitle(cf.discountFactor)}
                >
                  {formatDecimal(cf.discountFactor, 6)}
                </td>
                <td
                  className="px-3 py-2 tabular-nums text-right font-medium"
                  title={rawDecimalTitle(cf.presentValue)}
                >
                  {formatDecimal(cf.presentValue, 4)}
                </td>
                <td className="px-3 py-2 text-center text-bf-muted">
                  {cf.stub ? 'Yes' : 'No'}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
