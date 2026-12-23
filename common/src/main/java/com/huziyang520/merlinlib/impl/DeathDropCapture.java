// Collects the item entities a living entity spawns while its death loot is being resolved.

package com.huziyang520.merlinlib.impl;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import net.minecraft.world.entity.item.ItemEntity;

public final class DeathDropCapture {
    private static final ThreadLocal<Deque<List<ItemEntity>>> STACK =
            ThreadLocal.withInitial(ArrayDeque::new);

    private DeathDropCapture() {
    }

    /// Opens a nested capture window, so a death caused inside another death stays separate.
    public static void open() {
        STACK.get().push(new ArrayList<>());
    }

    public static void capture(ItemEntity item) {
        Deque<List<ItemEntity>> stack = STACK.get();
        if (item != null && !stack.isEmpty()) {
            stack.peek().add(item);
        }
    }

    /// Closes the innermost window and hands back everything captured inside it.
    public static List<ItemEntity> close() {
        Deque<List<ItemEntity>> stack = STACK.get();
        List<ItemEntity> captured = stack.isEmpty() ? List.of() : stack.pop();
        if (stack.isEmpty()) {
            STACK.remove();
        }
        return captured;
    }
}
