package org.ood.vendingmachine.domain.machine;

import org.ood.vendingmachine.domain.cash.ChangePlan;
import org.ood.vendingmachine.domain.cash.Coin;
import org.ood.vendingmachine.domain.catalog.ProductCode;
import org.ood.vendingmachine.domain.shared.Money;

import java.time.Instant;

/**
 * State Pattern: hành vi của máy theo từng trạng thái.
 * <p>
 * Interface trần, KHÔNG có abstract class với cài đặt mặc định — để việc
 * quên hiện thực một thao tác thành lỗi biên dịch, không phải lỗi im lặng.
 */
public interface MachineState {

    OperationResult insertCoin(Coin coin);

    /**
     * Chốt giao dịch và chuyển sang DISPENSING.
     * <p>
     * {@code reservedChange} và {@code startedAt} do Application layer cung cấp:
     * tiền lẻ thuộc aggregate CashBox, còn thời gian đến từ Clock được tiêm vào —
     * domain không tự gọi {@code Instant.now()}.
     */
    OperationResult selectProduct(ProductCode code, Money price, ChangePlan reservedChange, Instant startedAt);

    OperationResult refund();

    OperationResult confirmDispensed();

    OperationResult dispenseFailed();

    /** Mỗi state tự khai báo mã persist của nó — không so sánh reference ở ngoài. */
    MachineStatus status();
}
