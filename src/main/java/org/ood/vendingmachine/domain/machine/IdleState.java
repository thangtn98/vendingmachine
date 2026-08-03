package org.ood.vendingmachine.domain.machine;

import org.ood.vendingmachine.domain.cash.ChangePlan;
import org.ood.vendingmachine.domain.cash.Coin;
import org.ood.vendingmachine.domain.catalog.ProductCode;
import org.ood.vendingmachine.domain.shared.Money;

import java.time.Instant;

/** Chưa có tiền: chỉ nhận xu, mọi thao tác khác đều vô nghĩa. */
public class IdleState implements MachineState{

    private final VendingMachine machine;

    @Override
    public OperationResult insertCoin(Coin coin) {
        return null;
    }

    @Override
    public OperationResult selectProduct(ProductCode code, Money price, ChangePlan reservedChange, Instant startedAt) {
        return null;
    }

    @Override
    public OperationResult refund() {
        return null;
    }

    @Override
    public OperationResult confirmDispensed() {
        return null;
    }

    @Override
    public OperationResult dispenseFailed() {
        return null;
    }

    @Override
    public MachineStatus status() {
        return null;
    }
}
