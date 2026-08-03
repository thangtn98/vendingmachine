package org.ood.vendingmachine.domain.shared;

import java.util.Objects;

/**
 * Số tiền, biểu diễn bằng đơn vị nhỏ nhất (cent) dưới dạng số nguyên.
 *
 * <p>Không dùng {@code double} (sai số nhị phân) và không cần {@code BigDecimal}
 * (mọi giá trị đều là bội của 1 cent). Giả định một loại tiền tệ — INV-06.
 */
public final class Money implements Comparable<Money> {

    private static final Money ZERO = new Money(0);

    private final int cents;

    public Money(int cents) {
        if (cents < 0) {
            throw new DomainException("Money cannot be a negative number: " + cents);
        }
        this.cents = cents;
    }

    public static Money ofCents(int cents) {
        return cents == 0 ? Money.ZERO : new Money(cents);
    }

    public static Money zero() {
        return ZERO;
    }

    public Money add(Money other) {
        return ofCents(cents + other.cents);
    }

    /** @throws DomainException nếu kết quả âm. Caller phải kiểm tra trước */
    public Money subtract(Money other) {
        return ofCents(this.cents - other.cents);
    }

    public boolean isLessThan(Money other) {
        return this.cents < other.cents;
    }

    public boolean isGreaterOrEqual(Money other) {
        return this.cents >= other.cents;
    }

    public boolean isZero() {
        return cents == 0;
    }

    public int toCents() {
        return cents;
    }

    @Override
    public int compareTo(Money other) {
        return Integer.compare(this.cents, other.cents);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Money money && money.cents == this.cents;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(cents);
    }

    @Override
    public String toString() {
        return "$%d.%02d".formatted(cents / 100, cents % 100);
    }
}
