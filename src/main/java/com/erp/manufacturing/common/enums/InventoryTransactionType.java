package com.erp.manufacturing.common.enums;

public enum InventoryTransactionType {
    StockIn("Stock In"),
    StockOut("Stock Out"),
    Transfer("Transfer"),
    Reserve("Reserve"),
    ReleaseReservation("Release Reservation"),
    AdjustmentIn("Adjustment In"),
    AdjustmentOut("Adjustment Out"),
    PhysicalCount("Physical Count");

    private final String value;

    InventoryTransactionType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public boolean matches(String candidate) {
        return normalize(value).equals(normalize(candidate)) || normalize(name()).equals(normalize(candidate));
    }

    public static InventoryTransactionType fromValue(String candidate) {
        for (InventoryTransactionType type : values()) {
            if (type.matches(candidate)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unsupported inventory transaction type: " + candidate);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.replaceAll("[\\s_-]", "").toLowerCase();
    }
}
