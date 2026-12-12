// Compile-time stub for the 26.2 layout; javac only, never packaged.

package net.minecraft.advancements.predicates;

import com.mojang.serialization.Codec;

public interface MinMaxBounds<T> {
    final class Ints implements MinMaxBounds<Integer> {
        public static final Codec<Ints> CODEC = null;

        public boolean matches(int value) {
            return false;
        }
    }
}
