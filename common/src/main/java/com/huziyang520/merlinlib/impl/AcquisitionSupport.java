// Channel checks shared by the loot, trade and enchanting table hooks.

package com.huziyang520.merlinlib.impl;

import com.huziyang520.merlinlib.api.AcquisitionChannel;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

public final class AcquisitionSupport {
    private AcquisitionSupport() {
    }

    public static AcquisitionChannel lootChannel(LootContext context) {
        if (context == null) {
            return null;
        }
        Object entity = context.getOptional(LootContextParams.THIS_ENTITY);
        if (entity instanceof AbstractVillager) {
            return AcquisitionChannel.TRADE;
        }
        // Mob equipment drops carry the mob as THIS_ENTITY; only chests and fishing count as loot.
        if (entity instanceof LivingEntity && !(entity instanceof Player)) {
            return null;
        }
        return AcquisitionChannel.LOOT;
    }

    public static boolean blocked(AcquisitionChannel channel, Holder<Enchantment> holder) {
        return channel != null && holder != null && holder.unwrapKey()
                .map(ResourceKey::identifier)
                .map(id -> AcquisitionRegistry.INSTANCE.isDisabled(channel, id))
                .orElse(false);
    }
}
