package com.retailconnect.enums;

public enum OrderStatus {
    AWAITING_PAYMENT, PENDING, ACCEPTED, REJECTED, PREPARING, READY_FOR_DELIVERY, DISPATCHED, DELIVERED, CANCELLED;

    /** The only allowed order status transitions. */
    public boolean canMoveTo(OrderStatus next) {
        return switch (this) {
            case AWAITING_PAYMENT -> next == PENDING || next == CANCELLED;
            case PENDING -> next == ACCEPTED || next == REJECTED || next == CANCELLED;
            case ACCEPTED -> next == PREPARING || next == CANCELLED;
            case PREPARING -> next == READY_FOR_DELIVERY;
            case READY_FOR_DELIVERY -> next == DISPATCHED;
            case DISPATCHED -> next == DELIVERED;
            default -> false;
        };
    }
}
