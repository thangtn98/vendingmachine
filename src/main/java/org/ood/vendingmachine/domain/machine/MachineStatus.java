package org.ood.vendingmachine.domain.machine;

/** Trạng thái vận hành của máy — Giá trị được persist xuống cột machine.status. */
public enum MachineStatus {
    IDLE,
    HAS_MONEY,
    DISPENSING,
    MAINTENANCE
}
