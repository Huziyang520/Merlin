// The loot injection api, reached through MerlinApi#loot().

package com.huziyang520.merlinlib.api;

import com.huziyang520.merlinlib.loot.LootInjector;

public final class LootApi {
    public static final LootApi INSTANCE = new LootApi();

    private LootApi() {
    }

    public LootApi register(LootInjectionBuilder builder) {
        return register(builder.build());
    }

    public LootApi register(LootInjection injection) {
        LootInjector.add(injection);
        return this;
    }

    /**
     * Drops a book that holds exactly this one enchantment, only from the given tables. Use it for an
     * enchantment that is meant to be a treasure find; the book never joins a random enchantment pool.
     */
    public LootApi registerEnchantedBook(String enchantmentId, float chance, int weight, int quality,
                                         String... tables) {
        if (enchantmentId == null || enchantmentId.isBlank()) {
            throw new IllegalArgumentException("[MerlinLib] an enchanted book loot rule needs an enchantment id");
        }
        if (tables == null || tables.length == 0) {
            throw new IllegalArgumentException("[MerlinLib] an enchanted book loot rule needs at least one table");
        }
        return register(LootInjectionBuilder.create()
                .toTables(tables)
                .asBook()
                .withEnchantments(enchantmentId)
                .chance(chance)
                .weight(weight)
                .quality(quality));
    }

    public int size() {
        return LootInjector.size();
    }
}
