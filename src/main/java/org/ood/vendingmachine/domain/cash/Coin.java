package org.ood.vendingmachine.domain.cash;

import org.ood.vendingmachine.domain.shared.Money;

import java.util.Optional;

/** Mệnh giá xu máy chấp nhận */
public enum Coin {

    PENNY(1),
    NICKEL(5),
    DIME(10),
    QUARTER(25);
    private final int cents;

    Coin(int cents) {
        this.cents = cents;
    }

    public int cents() {
        return cents;
    }

    public Money toMoney() {
        return Money.ofCents(cents);
    }

    public static Optional<Coin> fromCents(int cents) {
        for (Coin coin : values()) {
            if (coin.cents == cents) {
                return Optional.of(coin);
            }
        }
        return Optional.empty();
    }

    public static Optional<Coin> fromName(String name) {
        if (name == null) {
            return Optional.empty();
        }
        for (Coin coin : values()) {
            if (coin.name().equals(name)) {
                return Optional.of(coin);
            }
        }
        return Optional.empty();
    }
}
