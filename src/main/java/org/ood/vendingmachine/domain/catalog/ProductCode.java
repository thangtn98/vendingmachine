package org.ood.vendingmachine.domain.catalog;

import org.ood.vendingmachine.domain.shared.DomainException;

import java.util.regex.Pattern;

/** Mã slot trên bàn phím máy */
public final class ProductCode {

    private static final Pattern FORMAT = Pattern.compile("^[A-Z][0-9]{1,2}$");

    private final String value;

    public ProductCode(String value) {
        this.value = value;
    }

    public static ProductCode of(String value) {
        if (value == null || !FORMAT.matcher(value).matches()) {
            throw new DomainException("Product code is not valid: " + value);
        }
        return new ProductCode(value);
    }

    public String value() {
        return value;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ProductCode code && code.value.equals(this.value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }

    @Override
    public String toString() {
        return value;
    }
}
