// The JSON shape of the generic criterion: a condition id and an optional value bound.

package com.huziyang520.merlinlib.advancement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import java.util.Optional;

public record CustomTriggerInstance(ResourceLocation condition, Optional<MinMaxBounds.Ints> value)
        implements SimpleCriterionTrigger.SimpleInstance {
    public static final Codec<CustomTriggerInstance> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    ResourceLocation.CODEC.fieldOf("condition").forGetter(CustomTriggerInstance::condition),
                    MinMaxBounds.Ints.CODEC.optionalFieldOf("value").forGetter(CustomTriggerInstance::value)
            ).apply(instance, CustomTriggerInstance::new));

    @Override
    public Optional<ContextAwarePredicate> player() {
        return Optional.empty();
    }
}
