// The JSON shape of the generic criterion on 26.2: a condition id and an optional value bound.

package com.huziyang520.merlinlib.advancement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.predicates.ContextAwarePredicate;
import net.minecraft.advancements.predicates.MinMaxBounds;
import net.minecraft.advancements.triggers.SimpleCriterionTrigger;
import net.minecraft.resources.Identifier;
import java.util.Optional;

public record CustomTrigger262Instance(Identifier condition, Optional<MinMaxBounds.Ints> value)
        implements SimpleCriterionTrigger.SimpleInstance {
    public static final Codec<CustomTrigger262Instance> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    Identifier.CODEC.fieldOf("condition").forGetter(CustomTrigger262Instance::condition),
                    MinMaxBounds.Ints.CODEC.optionalFieldOf("value").forGetter(CustomTrigger262Instance::value)
            ).apply(instance, CustomTrigger262Instance::new));

    @Override
    public Optional<ContextAwarePredicate> player() {
        return Optional.empty();
    }
}
