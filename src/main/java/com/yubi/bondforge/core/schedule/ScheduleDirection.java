package com.yubi.bondforge.core.schedule;

/**
 * Direction in which regular coupon boundaries are stepped from the schedule anchor.
 */
public enum ScheduleDirection {
    /**
     * Anchors at maturity (or penultimateCouponDate) and steps backward toward issueDate (or firstCouponDate).
     */
    BACKWARD,

    /**
     * Anchors at issueDate (or firstCouponDate) and steps forward toward maturityDate (or penultimateCouponDate).
     */
    FORWARD
}
