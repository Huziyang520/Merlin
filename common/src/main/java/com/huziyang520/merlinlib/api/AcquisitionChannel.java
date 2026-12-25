// The four ways an enchantment can be obtained.

package com.huziyang520.merlinlib.api;

public enum AcquisitionChannel {
    LOOT("loot"),
    TRADE("trade"),
    ENCHANTING_TABLE("enchanting_table"),
    EVOLUTION("evolution");

    private final String key;

    AcquisitionChannel(String key) {
        this.key = key;
    }

    public String key() {
        return this.key;
    }
}