package org.ood.vendingmachine.domain.machine;

import org.ood.vendingmachine.domain.shared.DomainException;
import org.ood.vendingmachine.domain.shared.Money;

/**
 * Kết quả một thao tác trên máy.
 */
public final class OperationResult {

    public enum Status {
        /** Hợp lệ, giao dịch chưa kết thúc (vd bỏ thêm xu). */
        OK,
        /** Đủ điều kiện, máy chuyển sang DISPENSING, motor bắt đầu chạy. */
        ACCEPTED,
        /** Đã nhả hàng xong, kèm tiền thừa. */
        DISPENSED,
        /** Đã hoàn tiền, kèm số tiền hoàn. */
        REFUNDED,
        INSUFFICIENT_FUNDS,
        OUT_OF_STOCK,
        NO_CHANGE_AVAILABLE,
        INVALID_STATE
    }

    private final Status status;
    private final Money amount;

    public OperationResult(Status status, Money amount) {
        this.status = status;
        this.amount = amount;
    }

    public static OperationResult ok() {
        return new OperationResult(Status.OK, null);
    }

    public static OperationResult accepted() {
        return new OperationResult(Status.ACCEPTED, null);
    }

    public static OperationResult dispensed(Money change) {
        return new OperationResult(Status.DISPENSED, change);
    }

    public static OperationResult refunded(Money refunded) {
        return new OperationResult(Status.REFUNDED, refunded);
    }

    public static OperationResult error(Status status) {
        return new OperationResult(status, null);
    }

    public Status status() {
        return status;
    }

    public boolean isSuccess() {
        return status == Status.OK || status == Status.ACCEPTED || status == Status.DISPENSED || status == Status.REFUNDED;
    }

    public Money changeDue() {
        if (status != Status.DISPENSED) {
            throw new DomainException("No Change Due in the status " + status);
        }
        return amount;
    }

    public Money refundedAmount() {
        if (status != Status.REFUNDED) {
            throw new DomainException("There is no refund amount in the status " + status);
        }
        return amount;
    }

    @Override
    public String toString() {
        return amount == null ? status.name() : status + "(" + amount + ")";
    }
}
