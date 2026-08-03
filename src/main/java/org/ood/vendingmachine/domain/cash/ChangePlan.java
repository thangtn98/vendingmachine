package org.ood.vendingmachine.domain.cash;

import org.ood.vendingmachine.domain.shared.Money;

import java.util.EnumMap;
import java.util.Map;

/** Tổ hợp xu cụ thể dùng để trả tiền thừa. Bất biến. */
public final class ChangePlan {

    private static final ChangePlan EMPTY = new ChangePlan(new EnumMap<>(Coin.class));

    private final Map<Coin, Integer> coins;

    public ChangePlan(Map<Coin, Integer> coins) {
        this.coins = Map.copyOf(coins);
    }

    public static ChangePlan of(Map<Coin, Integer> coins) {
        return coins.isEmpty() ? EMPTY : new ChangePlan(coins);
    }

    public static ChangePlan empty() {
        return EMPTY;
    }

    public Map<Coin, Integer> coins() {
        return coins;
    }

    public int coinCount() {
        return coins.values().stream().mapToInt(Integer::intValue).sum();
    }

    public Money totalValue() {
        int total = coins.entrySet().stream()
                .mapToInt(entry -> entry.getKey().cents() * entry.getValue())
                .sum();
        return Money.ofCents(total);
    }

    public boolean isEmpty() {
        return coins.isEmpty();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ChangePlan plan && plan.coins.equals(this.coins);
    }

    @Override
    public int hashCode() {
        return coins.hashCode();
    }

    @Override
    public String toString() {
        return coins.toString();
    }
}
