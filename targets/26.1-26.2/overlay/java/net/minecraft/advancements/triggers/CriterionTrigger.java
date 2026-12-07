// Compile-time stub for the 26.2 layout. The range jar is built against 26.1.2, so the moved
// interface is not on the classpath; this declaration only exists for javac and is stripped from
// every jar by the net/minecraft/** exclusion in build-logic/multiloader-common.gradle.

package net.minecraft.advancements.triggers;

import com.mojang.serialization.Codec;

public interface CriterionTrigger<T> {
    Codec<T> codec();
}
