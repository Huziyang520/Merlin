// Loader-neutral entry point for the mod's generic criterion trigger.

package com.huziyang520.merlinlib.advancement;

import com.huziyang520.merlinlib.platform.Services;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class TriggerFacade {
    public static final Identifier ID = Identifier.fromNamespaceAndPath("merlinlib", "custom");

    private TriggerFacade() {
    }

    public static void register() {
        Services.REGISTRATIONS.register(BuiltInRegistries.TRIGGER_TYPES, ID, () -> CustomTrigger.INSTANCE);
    }

    public static void trigger(ServerPlayer player, Identifier condition) {
        CustomTrigger.INSTANCE.trigger(player, condition);
    }

    public static void trigger(ServerPlayer player, Identifier condition, int value) {
        CustomTrigger.INSTANCE.trigger(player, condition, value);
    }
}
