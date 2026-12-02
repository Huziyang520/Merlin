// The JSON shape of the generic criterion: a condition id and an optional value bound.

package com.huziyang520.merlinlib.advancement;

import com.google.gson.JsonObject;
import net.minecraft.advancements.critereon.AbstractCriterionTriggerInstance;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.advancements.critereon.SerializationContext;
import net.minecraft.resources.ResourceLocation;

public class CustomTriggerInstance extends AbstractCriterionTriggerInstance {
    private final ResourceLocation condition;
    private final MinMaxBounds.Ints value;

    public CustomTriggerInstance(ResourceLocation condition, MinMaxBounds.Ints value, ContextAwarePredicate player) {
        super(CustomTrigger.ID, player);
        this.condition = condition;
        this.value = value == null ? MinMaxBounds.Ints.ANY : value;
    }

    public ResourceLocation condition() {
        return condition;
    }

    public boolean matches(ResourceLocation condition) {
        return this.condition != null && this.condition.equals(condition);
    }

    public boolean matches(ResourceLocation condition, int value) {
        return matches(condition) && this.value.matches(value);
    }

    @Override
    public JsonObject serializeToJson(SerializationContext context) {
        JsonObject json = super.serializeToJson(context);
        if (condition != null) {
            json.addProperty("condition", condition.toString());
        }
        if (value != MinMaxBounds.Ints.ANY) {
            json.add("value", value.serializeToJson());
        }
        return json;
    }
}
