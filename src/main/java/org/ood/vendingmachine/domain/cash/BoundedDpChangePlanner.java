package org.ood.vendingmachine.domain.cash;

import org.ood.vendingmachine.domain.shared.Money;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/**
 * Bounded coin change bằng quy hoạch động — bảo đảm INV-04.
 *
 * <p><b>Vì sao không dùng greedy:</b> với kho xu hữu hạn, greedy không chỉ
 * "không tối ưu" mà còn từ chối SAI những giao dịch trả thừa được. Ví dụ:
 * cần 30¢, kho có QUARTER×1 + DIME×3. Greedy lấy 25 rồi kẹt ở 5¢ và báo thất bại,
 * trong khi DIME×3 = 30¢ hoàn toàn hợp lệ.
 *
 * <p>Độ phức tạp O(n × amount²/value) ≈ 250K phép tính với amount ≤ 500 — dưới 1 ms.
 */
public final class BoundedDpChangePlanner implements ChangePlanner {

    private static final int INFEASIBLE = Integer.MAX_VALUE / 2;

    @Override
    public Optional<ChangePlan> plan(Money amount, Map<Coin, Integer> available) {
        int target = amount.toCents();
        if (target == 0) {
            return Optional.of(ChangePlan.empty());
        }

        Coin[] coins = Coin.values();
        int coinTypes = coins.length;

        // dp[i][v]   = số đồng ít nhất tạo ra đúng v cent, chỉ dùng i loại xu đầu tiên
        // take[i][v] = tại ô đó dùng bao nhiêu đồng coins[i-1], để truy vết ngược
        int[][] dp = new int[coinTypes + 1][target + 1];
        int[][] take = new int[coinTypes + 1][target + 1];
        for (int[] row : dp) {
            Arrays.fill(row, INFEASIBLE);
        }
        dp[0][0] = 0;

        for (int i = 1; i <= coinTypes; i++) {
            int value = coins[i - 1].cents();
            int stock = available.getOrDefault(coins[i - 1], 0);
            for (int v = 0; v <= target; v++) {
                int maxUse = Math.min(stock, v / value);
                for (int k = 0; k <= maxUse; k++) {
                    int previous = dp[i - 1][v - k * value];
                    if (previous + k < dp[i][v]) {
                        dp[i][v] = previous + k;
                        take[i][v] = k;
                    }
                }
            }
        }

        if (dp[coinTypes][target] >= INFEASIBLE) {
            return Optional.empty();
        }

        Map<Coin, Integer> result = new EnumMap<>(Coin.class);
        int remaining = target;
        for (int i = coinTypes; i >= 1; i--) {
            int used = take[i][remaining];
            if (used > 0) {
                result.put(coins[i - 1], used);
            }
            remaining -= used * coins[i - 1].cents();
        }
        return Optional.of(ChangePlan.of(result));
    }
}
