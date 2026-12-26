// One rule that turns an enchantment on an item into another enchantment; chances are absolute.

package com.huziyang520.merlinlib.api;

import java.util.List;
import java.util.Objects;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class EvolutionRule {
    private final Identifier from;
    private final Identifier to;
    private final float evolveChance;
    private final float transmuteChance;
    private final int lapisCost;
    private final int ticks;
    private final int minSourceLevel;
    private final boolean keepSource;
    private final TagKey<Item> requiredItemTag;
    private final int emeraldCost;
    private final List<Identifier> transmuteTargets;

    public EvolutionRule(Identifier from, Identifier to, float evolveChance, float transmuteChance, int lapisCost,
                         int ticks) {
        this(from, to, evolveChance, transmuteChance, lapisCost, ticks, 1, false, null);
    }

    public EvolutionRule(Identifier from, Identifier to, float evolveChance, float transmuteChance, int lapisCost,
                         int ticks, int minSourceLevel, boolean keepSource, TagKey<Item> requiredItemTag) {
        this(from, to, evolveChance, transmuteChance, lapisCost, ticks, minSourceLevel, keepSource, requiredItemTag, 0);
    }

    public EvolutionRule(Identifier from, Identifier to, float evolveChance, float transmuteChance, int lapisCost,
                         int ticks, int minSourceLevel, boolean keepSource, TagKey<Item> requiredItemTag,
                         int emeraldCost) {
        this(from, to, evolveChance, transmuteChance, lapisCost, ticks, minSourceLevel, keepSource, requiredItemTag,
                emeraldCost, List.of());
    }

    public EvolutionRule(Identifier from, Identifier to, float evolveChance, float transmuteChance, int lapisCost,
                         int ticks, int minSourceLevel, boolean keepSource, TagKey<Item> requiredItemTag,
                         int emeraldCost, List<Identifier> transmuteTargets) {
        if (from == null || to == null) {
            throw new IllegalArgumentException("[MerlinLib] an evolution rule needs both ids");
        }
        this.from = from;
        this.to = to;
        this.evolveChance = clamp(evolveChance);
        this.transmuteChance = clamp(transmuteChance);
        if (this.evolveChance + this.transmuteChance > 1.0F + 1.0E-4F) {
            throw new IllegalArgumentException("[MerlinLib] evolve + transmute chance exceeds 1 for " + from + " -> " + to);
        }
        this.lapisCost = Math.max(0, lapisCost);
        this.ticks = Math.max(20, ticks);
        this.minSourceLevel = Math.max(1, minSourceLevel);
        this.keepSource = keepSource;
        this.requiredItemTag = requiredItemTag;
        this.emeraldCost = Math.max(0, emeraldCost);
        this.transmuteTargets = transmuteTargets == null ? List.of() : List.copyOf(transmuteTargets);
    }

    public Identifier from() {
        return this.from;
    }

    public Identifier to() {
        return this.to;
    }

    public float evolveChance() {
        return this.evolveChance;
    }

    public float transmuteChance() {
        return this.transmuteChance;
    }

    public int lapisCost() {
        return this.lapisCost;
    }

    public int ticks() {
        return this.ticks;
    }

    public int minSourceLevel() {
        return this.minSourceLevel;
    }

    public boolean keepSource() {
        return this.keepSource;
    }

    public int emeraldCost() {
        return this.emeraldCost;
    }

    public List<Identifier> transmuteTargets() {
        return this.transmuteTargets;
    }

    public TagKey<Item> requiredItemTag() {
        return this.requiredItemTag;
    }

    public boolean accepts(ItemStack stack) {
        return this.requiredItemTag == null || stack != null && !stack.isEmpty() && stack.is(this.requiredItemTag);
    }

    public float failureChance() {
        return Math.max(0.0F, 1.0F - this.evolveChance - this.transmuteChance);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof EvolutionRule rule)) {
            return false;
        }
        return Float.compare(this.evolveChance, rule.evolveChance) == 0
                && Float.compare(this.transmuteChance, rule.transmuteChance) == 0
                && this.lapisCost == rule.lapisCost
                && this.ticks == rule.ticks
                && this.minSourceLevel == rule.minSourceLevel
                && this.keepSource == rule.keepSource
                && this.emeraldCost == rule.emeraldCost
                && this.transmuteTargets.equals(rule.transmuteTargets)
                && this.from.equals(rule.from)
                && this.to.equals(rule.to)
                && Objects.equals(this.requiredItemTag, rule.requiredItemTag);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.from, this.to, this.evolveChance, this.transmuteChance, this.lapisCost, this.ticks,
                this.minSourceLevel, this.keepSource, this.requiredItemTag, this.emeraldCost, this.transmuteTargets);
    }

    @Override
    public String toString() {
        return "EvolutionRule[from=" + this.from + ", to=" + this.to + ", evolveChance=" + this.evolveChance
                + ", transmuteChance=" + this.transmuteChance + ", lapisCost=" + this.lapisCost
                + ", ticks=" + this.ticks + ", minSourceLevel=" + this.minSourceLevel
                + ", keepSource=" + this.keepSource + ", requiredItemTag=" + this.requiredItemTag
                + ", emeraldCost=" + this.emeraldCost + ", transmuteTargets=" + this.transmuteTargets + "]";
    }

    private static float clamp(float value) {
        if (Float.isNaN(value)) {
            return 0.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
