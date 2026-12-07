// 26.2 flavour: the trigger moved to net.minecraft.advancements.triggers.

package com.huziyang520.merlinlib.advancement;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class TriggerActor262 implements TriggerActor {
    public static final TriggerActor INSTANCE = new TriggerActor262();

    private TriggerActor262() {
    }

    @Override
    public Object instance() {
        return CustomTrigger262.INSTANCE;
    }

    @Override
    public void trigger(ServerPlayer player, Identifier condition) {
        CustomTrigger262.INSTANCE.trigger(player, condition);
    }

    @Override
    public void trigger(ServerPlayer player, Identifier condition, int value) {
        CustomTrigger262.INSTANCE.trigger(player, condition, value);
    }
}
