package com.yubi.bondforge.core.domain;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Present value breakdown for a single future cash flow.
 *
 * @param cashFlow                 Underlying scheduled cash flow
 * @param yearFractionFromSettle   Cumulative day-count year fraction from settlement to accrualEndDate
 * @param discountFactor           Present-value discount factor applied to {@code cashFlow.totalAmount()}
 * @param presentValue             Discounted monetary value ({@code totalAmount * discountFactor})
 */
public record CashFlowPresentValue(
        CashFlow cashFlow,
        BigDecimal yearFractionFromSettle,
        BigDecimal discountFactor,
        BigDecimal presentValue
) {
    public CashFlowPresentValue {
        Objects.requireNonNull(cashFlow, "cashFlow must not be null");
        Objects.requireNonNull(yearFractionFromSettle, "yearFractionFromSettle must not be null");
        Objects.requireNonNull(discountFactor, "discountFactor must not be null");
        Objects.requireNonNull(presentValue, "presentValue must not be null");
    }
}
