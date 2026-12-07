// 26.1 flavour: the trigger lives under net.minecraft.advancements.criterion.

package com.huziyang520.merlinlib.advancement;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class TriggerActor261 implements TriggerActor {
    public static final TriggerActor INSTANCE = new TriggerActor261();

    private TriggerActor261() {
    }

    @Override
    public Object instance() {
        return CustomTrigger.INSTANCE;
    }

    @Override
    public void trigger(ServerPlayer player, Identifier condition) {
        CustomTrigger.INSTANCE.trigger(player, condition);
    }

    @Override
    public void trigger(ServerPlayer player, Identifier condition, int value) {
        CustomTrigger.INSTANCE.trigger(player, condition, value);
    }
}
