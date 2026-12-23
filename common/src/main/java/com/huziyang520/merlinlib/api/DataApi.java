// Data driven content, reached through MerlinApi#data().

package com.huziyang520.merlinlib.api;

import com.huziyang520.merlinlib.platform.Services;
import com.huziyang520.merlinlib.reload.DataReloadListener;
import com.mojang.serialization.Codec;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.resources.Identifier;

public final class DataApi {
    public static final DataApi INSTANCE = new DataApi();

    private DataApi() {
    }

    /// Reads every {@code data/<namespace>/<directory>/<name>.json}, parses it with the codec and
    /// hands the whole map (id -> value) to the consumer on each resource reload.
    public <T> DataApi register(String directory, Codec<T> codec, Consumer<Map<Identifier, T>> consumer) {
        Identifier listenerId = Identifier.fromNamespaceAndPath("merlinlib", "data/" + directory);
        Services.PACK.registerServerReloadListener(listenerId,
                new DataReloadListener<>(directory, codec, consumer));
        return this;
    }
}
