// Turns the registered LootInjection rules into one loot pool per table and enchantment set.

package com.huziyang520.merlinlib.loot;

import com.huziyang520.merlinlib.Constants;
import com.huziyang520.merlinlib.api.LootInjection;
import com.huziyang520.merlinlib.platform.Services;
import com.huziyang520.merlinlib.platform.services.ILootBridge;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.concurrent.CopyOnWriteArrayList;

public final class LootInjector {
    private static final List<LootInjection> INJECTIONS = new CopyOnWriteArrayList<>();
    private static boolean installed;

    private LootInjector() {
    }

    public static void add(LootInjection injection) {
        INJECTIONS.add(injection);
        Constants.LOG.debug("[MerlinLib] loot injection registered: {}", injection);
    }

    public static void install() {
        if (installed) {
            return;
        }
        installed = true;
        Services.LOOT.onTableLoad(LootInjector::inject);
        Constants.LOG.info("[MerlinLib] loot injection is active with {} rule(s)", INJECTIONS.size());
    }

    public static int size() {
        return INJECTIONS.size();
    }

    private static void inject(ResourceLocation tableId, ILootBridge.PoolSink sink, HolderGetter.Provider registries) {
        boolean isServerTable = tableId.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE);
        Map<String, List<LootInjection>> grouped = new LinkedHashMap<>();
        for (int index = 0; index < INJECTIONS.size(); index++) {
            LootInjection injection = INJECTIONS.get(index);
            if (!isServerTable && !injection.allowsModdedTables()) {
                continue;
            }
            if (!injection.getTargetTables().contains(tableId.toString())) {
                continue;
            }
            grouped.computeIfAbsent(poolKey(injection), key -> new ArrayList<>()).add(injection);
        }
        for (List<LootInjection> rules : grouped.values()) {
            LootPool.Builder pool = buildPool(rules, registries);
            if (pool != null) {
                sink.add(pool);
            }
        }
    }

    private static String poolKey(LootInjection injection) {
        return new TreeSet<>(injection.getEnchantments()).toString();
    }

    private static LootPool.Builder buildPool(List<LootInjection> rules, HolderGetter.Provider registries) {
        LootPool.Builder pool = LootPool.lootPool();
        boolean anyEntry = false;
        for (LootInjection rule : rules) {
            if (rule.getForm() == LootInjection.Form.RANDOM_BOOK) {
                pool.add(baseEntry(rule).apply(randomBook(registries)));
                anyEntry = true;
                continue;
            }
            if (rule.getForm() == LootInjection.Form.PLAIN_ITEM) {
                LootPoolSingletonContainer.Builder<?> entry = baseEntry(rule);
                for (LootItemFunction function : rule.getFunctions()) {
                    // 1.21.1 builders take a LootItemFunction.Builder, so wrap the finished function.
                    entry = entry.apply(() -> function);
                }
                pool.add(entry);
                anyEntry = true;
                continue;
            }
            for (String enchantmentId : rule.getEnchantments()) {
                Holder<Enchantment> enchantment = resolve(registries, enchantmentId);
                if (enchantment == null) {
                    Constants.LOG.warn("[MerlinLib] the loot injection for {} names {} into {}, which does not "
                            + "exist; the enchantment was skipped", enchantmentId, rule.getForm(),
                            rule.getTargetTables());
                    continue;
                }
                pool.add(baseEntry(rule).apply(
                        EnchantRandomlyFunction.randomEnchantment().withEnchantment(enchantment)));
                anyEntry = true;
            }
        }
        return anyEntry ? pool : null;
    }

    private static EnchantRandomlyFunction.Builder randomBook(HolderGetter.Provider registries) {
        EnchantRandomlyFunction.Builder builder = EnchantRandomlyFunction.randomEnchantment();
        registries.lookupOrThrow(Registries.ENCHANTMENT).get(EnchantmentTags.ON_RANDOM_LOOT)
                .ifPresent(builder::withOneOf);
        return builder;
    }

    private static LootPoolSingletonContainer.Builder<?> baseEntry(LootInjection injection) {
        Item item = injection.getForm() == LootInjection.Form.ITEM
                || injection.getForm() == LootInjection.Form.PLAIN_ITEM ? injection.getItem()
                : LootInjection.bookItem();
        LootPoolSingletonContainer.Builder<?> entry = LootItem.lootTableItem(item)
                .setWeight(injection.getWeight())
                .setQuality(injection.getQuality());
        if (injection.getChance() < 1.0F) {
            entry = entry.when(LootItemRandomChanceCondition.randomChance(injection.getChance()));
        }
        return entry;
    }

    private static Holder<Enchantment> resolve(HolderGetter.Provider registries, String id) {
        ResourceLocation parsed = ResourceLocation.tryParse(id);
        if (parsed == null) {
            return null;
        }
        try {
            return registries.lookupOrThrow(Registries.ENCHANTMENT)
                    .get(ResourceKey.create(Registries.ENCHANTMENT, parsed))
                    .orElse(null);
        } catch (RuntimeException error) {
            Constants.LOG.warn("[MerlinLib] could not resolve the enchantment {}: {}", id, error.toString());
            return null;
        }
    }

    public static void clear() {
        INJECTIONS.clear();
    }

    public static List<LootInjection> injections() {
        return List.copyOf(INJECTIONS);
    }
}
