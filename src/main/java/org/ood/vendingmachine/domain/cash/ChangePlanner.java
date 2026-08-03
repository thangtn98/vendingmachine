package org.ood.vendingmachine.domain.cash;

import org.ood.vendingmachine.domain.shared.Money;

import java.util.Map;
import java.util.Optional;

/**
 * Domain service: lập kế hoạch trả tiền thừa trong giới hạn kho xu hiện có.
 * Hàm thuần, không side effect — gọi bao nhiêu lần cũng an toàn.
 */
public interface ChangePlanner {

    /** @return empty nếu KHÔNG tồn tại tổ hợp nào cộng đúng bằng {@code amount}. */
    Optional<ChangePlan> plan(Money amount, Map<Coin, Integer> available);
}
