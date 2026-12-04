package com.yubi.bondforge.api.dto;

import com.yubi.bondforge.core.schedule.ScheduleDirection;

import java.time.LocalDate;
import java.util.Set;

public record ScheduleOptionsRequest(
        ScheduleDirection direction,
        Set<LocalDate> holidays
) {
}
