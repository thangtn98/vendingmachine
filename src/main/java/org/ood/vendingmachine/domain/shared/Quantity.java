package org.ood.vendingmachine.domain.shared;

/** Số lượng hàng trong 1 slot. Không bao giờ âm */
public final class Quantity {

    private static final Quantity ZERO = new Quantity(0);

    private final int value;

    private Quantity(int value) {
        if (value < 0) {
            throw new DomainException("Quantity cannot be a negative number: " + value);
        }
        this.value = value;
    }

    public static Quantity of(int value) {
        return value == 0 ? ZERO : new Quantity(value);
    }

    public static Quantity zero() {
        return ZERO;
    }

    public Quantity increaseBy(int amount) {
        return of(value + amount);
    }

    public Quantity decreaseBy(int amount) {
        return of(value - amount);
    }

    public boolean isZero() {
        return value == 0;
    }

    public boolean isPositive() {
        return value > 0;
    }

    public int value() {
        return value;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Quantity quantity && quantity.value == this.value;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(value);
    }

    @Override
    public String toString() {
        return Integer.toString(value);
    }
}
