// Static facade over the custom trigger and the vanilla advancement stores.

package com.huziyang520.merlinlib.api;

import com.huziyang520.merlinlib.advancement.CustomTrigger;
import java.util.Map;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public final class AdvancementApi {
    public static final AdvancementApi INSTANCE = new AdvancementApi();
    public static final String DEFAULT_CRITERION = "code";

    private AdvancementApi() {
    }

    public static void trigger(ServerPlayer player, ResourceLocation condition) {
        if (player != null && condition != null) {
            CustomTrigger.INSTANCE.trigger(player, condition);
        }
    }

    public static void trigger(ServerPlayer player, ResourceLocation condition, int value) {
        if (player != null && condition != null) {
            CustomTrigger.INSTANCE.trigger(player, condition, value);
        }
    }

    public static boolean award(ServerPlayer player, ResourceLocation advancementId) {
        return INSTANCE.awardCriterion(player, advancementId, DEFAULT_CRITERION);
    }

    public boolean awardCriterion(ServerPlayer player, ResourceLocation advancementId, String criterion) {
        if (player == null || advancementId == null) {
            return false;
        }
        try {
            Advancement holder = player.level().getServer().getAdvancements().getAdvancement(advancementId);
            if (holder == null) {
                return false;
            }
            AdvancementProgress progress = player.getAdvancements().getOrStartProgress(holder);
            if (progress.isDone()) {
                return false;
            }
            return player.getAdvancements().award(holder, criterion);
        } catch (RuntimeException error) {
            return false;
        }
    }

    public boolean isDone(ServerPlayer player, ResourceLocation advancementId) {
        if (player == null || advancementId == null) {
            return false;
        }
        try {
            Advancement holder = player.level().getServer().getAdvancements().getAdvancement(advancementId);
            return holder != null && player.getAdvancements().getOrStartProgress(holder).isDone();
        } catch (RuntimeException error) {
            return false;
        }
    }

    public boolean holdsAny(ServerPlayer player, TagKey<Enchantment> tag) {
        return this.findAny(player, tag) != null;
    }

    public ItemStack findAny(ServerPlayer player, TagKey<Enchantment> tag) {
        if (player == null || tag == null) {
            return null;
        }
        for (ItemStack stack : player.getInventory().items) {
            if (this.matches(stack, tag)) {
                return stack;
            }
        }
        for (ItemStack stack : player.getInventory().armor) {
            if (this.matches(stack, tag)) {
                return stack;
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (this.matches(stack, tag)) {
                return stack;
            }
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            if (this.matches(stack, tag)) {
                return stack;
            }
        }
        for (int index = 0; index < player.getEnderChestInventory().getContainerSize(); index++) {
            ItemStack stack = player.getEnderChestInventory().getItem(index);
            if (this.matches(stack, tag)) {
                return stack;
            }
        }
        return null;
    }

    private boolean matches(ItemStack stack, TagKey<Enchantment> tag) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        Map<Enchantment, Integer> enchantments = enchantmentsOf(stack);
        for (Enchantment enchantment : enchantments.keySet()) {
            if (BuiltInRegistries.ENCHANTMENT.wrapAsHolder(enchantment).is(tag)) {
                return true;
            }
        }
        return false;
    }

    /** 1.20.1 keeps enchantments in item NBT, and an enchanted book stores them under its own tag. */
    static Map<Enchantment, Integer> enchantmentsOf(ItemStack stack) {
        Map<Enchantment, Integer> enchantments = EnchantmentHelper.getEnchantments(stack);
        if (enchantments.isEmpty()) {
            enchantments = EnchantmentHelper.deserializeEnchantments(EnchantedBookItem.getEnchantments(stack));
        }
        return enchantments;
    }
}
