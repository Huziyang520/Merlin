// The two trigger implementations this range line can load, behind a moved-type-free surface.

package com.huziyang520.merlinlib.advancement;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public interface TriggerActor {
    Object instance();

    void trigger(ServerPlayer player, Identifier condition);

    void trigger(ServerPlayer player, Identifier condition, int value);
}
