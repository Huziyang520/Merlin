// A generic criterion any dependent mod can fire by condition id.

package com.huziyang520.merlinlib.advancement;

import com.google.gson.JsonObject;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.DeserializationContext;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public class CustomTrigger extends SimpleCriterionTrigger<CustomTriggerInstance> {
    public static final CustomTrigger INSTANCE = new CustomTrigger();
    public static final ResourceLocation ID = new ResourceLocation("merlinlib", "custom");

    public CustomTrigger() {
    }

    @Override
    public ResourceLocation getId() {
        return ID;
    }

    @Override
    protected CustomTriggerInstance createInstance(JsonObject json, ContextAwarePredicate player,
                                                   DeserializationContext context) {
        ResourceLocation condition = new ResourceLocation(json.get("condition").getAsString());
        MinMaxBounds.Ints value = json.has("value")
                ? MinMaxBounds.Ints.fromJson(json.get("value"))
                : MinMaxBounds.Ints.ANY;
        return new CustomTriggerInstance(condition, value, player);
    }

    public void trigger(ServerPlayer player, ResourceLocation condition) {
        this.trigger(player, instance -> instance.matches(condition));
    }

    public void trigger(ServerPlayer player, ResourceLocation condition, int value) {
        this.trigger(player, instance -> instance.matches(condition, value));
    }
}
