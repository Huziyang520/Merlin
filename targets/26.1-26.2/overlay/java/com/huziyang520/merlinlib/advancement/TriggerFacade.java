// Loader-neutral entry point for the generic criterion trigger.
// 26.2 moved the trigger interfaces into net.minecraft.advancements.triggers, so the matching
// implementation is picked once at startup; no moved type may appear in this class's bytecode.

package com.huziyang520.merlinlib.advancement;

import com.huziyang520.merlinlib.Constants;
import com.huziyang520.merlinlib.platform.Services;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class TriggerFacade {
    public static final Identifier ID = Identifier.fromNamespaceAndPath("merlinlib", "custom");

    private static final String NEW_TRIGGER = "net.minecraft.advancements.triggers.CriterionTrigger";
    private static final String ACTOR_261 = "com.huziyang520.merlinlib.advancement.TriggerActor261";
    private static final String ACTOR_262 = "com.huziyang520.merlinlib.advancement.TriggerActor262";
    private static final TriggerActor ACTOR = resolve();

    private TriggerFacade() {
    }

    public static void register() {
        // The registry holds CriterionTrigger<?>; the value is handed over as Object and the call
        // stays raw, because a typed lambda would bake the 26.1 package into this class.
        @SuppressWarnings({ "rawtypes", "unchecked" })
        Registry registry = BuiltInRegistries.TRIGGER_TYPES;
        Supplier<Object> value = ACTOR::instance;
        registerRaw(registry, value);
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static void registerRaw(Registry registry, Supplier<Object> value) {
        Services.REGISTRATIONS.register(registry, ID, value);
    }

    public static void trigger(ServerPlayer player, Identifier condition) {
        ACTOR.trigger(player, condition);
    }

    public static void trigger(ServerPlayer player, Identifier condition, int value) {
        ACTOR.trigger(player, condition, value);
    }

    private static TriggerActor resolve() {
        if (hasClass(NEW_TRIGGER)) {
            Constants.LOG.info("[MerlinLib] 26.2 trigger packages found; registering the 26.2 criterion");
            return load(ACTOR_262);
        }
        Constants.LOG.info("[MerlinLib] 26.1 trigger packages found; registering the 26.1 criterion");
        return load(ACTOR_261);
    }

    private static boolean hasClass(String name) {
        try {
            Class.forName(name, false, TriggerFacade.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError absent) {
            return false;
        }
    }

    private static TriggerActor load(String name) {
        try {
            return (TriggerActor) Class.forName(name).getField("INSTANCE").get(null);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException("MerlinLib could not load " + name, error);
        }
    }
}
