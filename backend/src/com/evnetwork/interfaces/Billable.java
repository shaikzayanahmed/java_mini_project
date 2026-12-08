package com.evnetwork.interfaces;

/**
 * Billing contract demonstrating abstract, default, static, and private interface methods (Module 3).
 */
public interface Billable {
    double TAX_RATE = 0.05; // implicit public static final

    double calculateCost(double kwhDelivered, double ratePerKwh);

    default double applyOffPeakDiscount(double rawAmount, boolean isOffPeak) {
        validateAmount(rawAmount);
        if (!isOffPeak) {
            return rawAmount;
        }
        return rawAmount * 0.85; // 15% off-peak discount
    }

    default double applyTax(double amount) {
        validateAmount(amount);
        return amount + (amount * TAX_RATE);
    }

    static String formatCurrency(double amount) {
        return String.format("$%.2f", amount);
    }

    private void validateAmount(double amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("Billing amount cannot be negative: " + amount);
        }
    }
}

