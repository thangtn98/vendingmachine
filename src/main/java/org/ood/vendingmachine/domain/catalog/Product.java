package org.ood.vendingmachine.domain.catalog;

import org.ood.vendingmachine.domain.shared.DomainException;
import org.ood.vendingmachine.domain.shared.Money;

/** Một mặt hàng trong danh mục. Bất biến. */
public final class Product {

    private final ProductCode code;
    private final String name;
    private final Money price;


    public Product(ProductCode code, String name, Money price) {
        if (name == null || name.isBlank()) {
            throw new DomainException("Product name is not empty");
        }
        this.code = code;
        this.name = name;
        this.price = price;
    }

    public Product withPrice(Money newPrice) {
        return new Product(code, name, newPrice);
    }

    public ProductCode code() {
        return code;
    }

    public String name() {
        return name;
    }

    public Money price() {
        return price;
    }

    @Override
    public String toString() {
        return "%s %s (%s)".formatted(code, name, price);
    }
}
