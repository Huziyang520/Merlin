// A generic criterion any dependent mod can fire by condition id, 26.2 package layout.
// Loaded only when the runtime has net.minecraft.advancements.triggers.

package com.huziyang520.merlinlib.advancement;

import com.mojang.serialization.Codec;
import net.minecraft.advancements.triggers.SimpleCriterionTrigger;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public class CustomTrigger262 extends SimpleCriterionTrigger<CustomTrigger262Instance> {
    public static final CustomTrigger262 INSTANCE = new CustomTrigger262();

    public CustomTrigger262() {
    }

    @Override
    public Codec<CustomTrigger262Instance> codec() {
        return CustomTrigger262Instance.CODEC;
    }

    public void trigger(ServerPlayer player, Identifier condition) {
        super.trigger(player, instance -> instance.condition().equals(condition));
    }

    public void trigger(ServerPlayer player, Identifier condition, int value) {
        super.trigger(player, instance -> instance.condition().equals(condition)
                && instance.value().map(bounds -> bounds.matches(value)).orElse(true));
    }
}
