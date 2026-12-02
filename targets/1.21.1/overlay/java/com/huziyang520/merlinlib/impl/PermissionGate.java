// Operator check shared by the commands that change server state.

package com.huziyang520.merlinlib.impl;

import net.minecraft.world.entity.player.Player;

public final class PermissionGate {
    // 1.21.1 has no permission registry yet; level 2 is the gamemaster threshold.
    private static final int GAMEMASTER_LEVEL = 2;

    private PermissionGate() {
    }

    public static boolean isOperator(Player player) {
        return player != null && player.hasPermissions(GAMEMASTER_LEVEL);
    }
}
