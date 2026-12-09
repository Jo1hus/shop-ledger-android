package io.github.jo1hus.shopledger;

final class LedgerRulesTest {
    private static int checks;

    public static void main(String[] args) {
        equal("Soap", LedgerRules.name(" Soap "));
        equal("চাল", LedgerRules.name("চাল"));
        rejects(() -> LedgerRules.name(" "));
        rejects(() -> LedgerRules.name("x".repeat(101)));
        equal(12550L, LedgerRules.price("125.50"));
        equal(12500L, LedgerRules.price("125"));
        equal(0L, LedgerRules.price("0.00"));
        equal(9_999_999_999L, LedgerRules.price("99999999.99"));
        rejects(() -> LedgerRules.price("0.001"));
        rejects(() -> LedgerRules.price("-1"));
        rejects(() -> LedgerRules.price("1e3"));
        rejects(() -> LedgerRules.price("100000000"));
        equal("125.50", LedgerRules.decimal(12550));
        equal(0, LedgerRules.quantity("0", true));
        equal(1_000_000, LedgerRules.quantity("1000000", false));
        rejects(() -> LedgerRules.quantity("0", false));
        rejects(() -> LedgerRules.quantity("1000001", false));
        rejects(() -> LedgerRules.quantity("1.5", false));
        equal(1, LedgerRules.remaining(3, 2));
        equal(0, LedgerRules.remaining(2, 2));
        rejects(() -> LedgerRules.remaining(1, 2));
        rejects(() -> LedgerRules.remaining(1, 0));
        equal(1_000_000, LedgerRules.restocked(999_999, 1));
        rejects(() -> LedgerRules.restocked(1_000_000, 1));
        rejects(() -> LedgerRules.restocked(1, -1));
        equal("\"Rice, large\"", LedgerRules.csvText("Rice, large"));
        equal("\"5\"\" screen\"", LedgerRules.csvText("5\" screen"));
        equal("\"'=1+1\"", LedgerRules.csvText("=1+1"));
        equal("\"'  @SUM(A1)\"", LedgerRules.csvText("  @SUM(A1)"));
        equal("\"'\tname\"", LedgerRules.csvText("\tname"));
        System.out.println(checks + " ledger checks passed");
    }

    private static void equal(Object expected, Object actual) {
        if (!expected.equals(actual)) throw new AssertionError("Expected " + expected + ", got " + actual);
        checks++;
    }

    private static void rejects(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            checks++;
            return;
        }
        throw new AssertionError("Accepted invalid input");
    }
}
