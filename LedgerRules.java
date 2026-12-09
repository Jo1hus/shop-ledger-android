package io.github.jo1hus.shopledger;

import java.math.BigDecimal;

final class LedgerRules {
    static final int MAX_STOCK = 1_000_000;

    static String name(String input) {
        String value = input.trim();
        if (value.isEmpty() || value.length() > 100) {
            throw new IllegalArgumentException("Enter a product name of 1–100 characters.");
        }
        return value;
    }

    static int quantity(String input, boolean allowZero) {
        String value = input.trim();
        if (!value.matches("[0-9]{1,7}")) {
            throw new IllegalArgumentException("Enter a whole-number quantity.");
        }
        int quantity = Integer.parseInt(value);
        if (quantity > MAX_STOCK || (quantity == 0 && !allowZero)) {
            throw new IllegalArgumentException("Quantity must be " + (allowZero ? "0" : "1") + "–1,000,000.");
        }
        return quantity;
    }

    static long price(String input) {
        String value = input.trim();
        if (!value.matches("[0-9]{1,8}(\\.[0-9]{1,2})?")) {
            throw new IllegalArgumentException("Enter a price such as 125 or 125.50.");
        }
        return new BigDecimal(value).movePointRight(2).longValueExact();
    }

    static int remaining(int stock, int sold) {
        if (sold < 1 || sold > stock) {
            throw new IllegalArgumentException("Sale quantity exceeds available stock.");
        }
        return stock - sold;
    }

    static int restocked(int stock, int added) {
        if (added < 1 || added > MAX_STOCK - stock) {
            throw new IllegalArgumentException("Stock cannot exceed 1,000,000 units.");
        }
        return stock + added;
    }

    static String decimal(long paisa) {
        return BigDecimal.valueOf(paisa, 2).toPlainString();
    }

    static String csvText(String input) {
        String trimmed = input.trim();
        if ((!trimmed.isEmpty() && "=+-@".indexOf(trimmed.charAt(0)) >= 0)
                || input.startsWith("\t") || input.startsWith("\r") || input.startsWith("\n")) {
            input = "'" + input;
        }
        return "\"" + input.replace("\"", "\"\"") + "\"";
    }
}
