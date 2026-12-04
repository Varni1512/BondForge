package com.yubi.bondforge.api.mapper;

import com.yubi.bondforge.api.dto.BondTermSheetRequest;
import com.yubi.bondforge.api.dto.PriceBondRequest;
import com.yubi.bondforge.api.dto.ScheduleOptionsRequest;
import com.yubi.bondforge.core.domain.Bond;
import com.yubi.bondforge.core.domain.BusinessDayConvention;
import com.yubi.bondforge.core.domain.CompoundingConvention;
import com.yubi.bondforge.core.domain.CouponFrequency;
import com.yubi.bondforge.core.domain.DayCountConvention;
import com.yubi.bondforge.core.domain.MarketDataSnapshot;
import com.yubi.bondforge.core.schedule.HolidayCalendar;
import com.yubi.bondforge.core.schedule.ScheduleDirection;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BondApiMapperTest {

    @Test
    void mapsTermSheetAndMarketDataWithSensibleDefaults() {
        BondTermSheetRequest termSheet = new BondTermSheetRequest(
                "US912828ZT04",
                new BigDecimal("1000"),
                new BigDecimal("-0.0025"),
                LocalDate.of(2025, 1, 15),
                LocalDate.of(2030, 1, 15),
                null,
                null,
                CouponFrequency.SEMI_ANNUAL,
                DayCountConvention.ACT_ACT_ICMA,
                null,
                false,
                null
        );

        Bond bond = BondApiMapper.toDomain(termSheet);
        assertEquals("US912828ZT04", bond.isin());
        assertEquals(BusinessDayConvention.UNADJUSTED, bond.businessDayConvention());
        assertEquals("USD", bond.currency());
        assertEquals(new BigDecimal("-0.0025"), bond.couponRate());

        PriceBondRequest priceReq = new PriceBondRequest(
                termSheet, LocalDate.of(2025, 6, 1), new BigDecimal("-0.005"), null, null, null);
        MarketDataSnapshot market = BondApiMapper.toMarketData(priceReq);
        assertEquals(CompoundingConvention.PERIODIC, market.compoundingConvention());
        assertEquals(ScheduleDirection.BACKWARD, BondApiMapper.toScheduleDirection(null));
        assertTrue(BondApiMapper.toHolidayCalendar(null).isBusinessDay(LocalDate.of(2025, 6, 2)));
    }

    @Test
    void mapsExplicitScheduleDirectionAndHolidays() {
        LocalDate holiday = LocalDate.of(2025, 7, 4);
        ScheduleOptionsRequest options = new ScheduleOptionsRequest(
                ScheduleDirection.FORWARD, Set.of(holiday));

        assertEquals(ScheduleDirection.FORWARD, BondApiMapper.toScheduleDirection(options));
        HolidayCalendar cal = BondApiMapper.toHolidayCalendar(options);
        assertFalse(cal.isBusinessDay(holiday));
        assertTrue(cal.isBusinessDay(LocalDate.of(2025, 7, 3)));
    }
}
