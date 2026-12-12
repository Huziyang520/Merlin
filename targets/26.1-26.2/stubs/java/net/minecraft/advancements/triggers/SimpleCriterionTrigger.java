// Compile-time stub for the 26.2 layout; javac only, never packaged.

package net.minecraft.advancements.triggers;

import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.advancements.CriterionTriggerInstance;
import net.minecraft.advancements.predicates.ContextAwarePredicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.loot.ValidationContextSource;

public abstract class SimpleCriterionTrigger<T extends SimpleCriterionTrigger.SimpleInstance> implements CriterionTrigger<T> {
    protected void trigger(ServerPlayer player, Predicate<T> test) {
    }

    public interface SimpleInstance extends CriterionTriggerInstance {
        Optional<ContextAwarePredicate> player();

        default void validate(ValidationContextSource source) {
        }
    }
}
