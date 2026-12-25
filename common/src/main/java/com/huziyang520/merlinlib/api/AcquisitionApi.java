// Query and edit which enchantments each acquisition channel may not produce.

package com.huziyang520.merlinlib.api;

import java.util.Collection;
import java.util.Set;
import net.minecraft.resources.Identifier;

public interface AcquisitionApi {
    boolean isDisabled(AcquisitionChannel channel, Identifier enchantment);

    Set<Identifier> disabled(AcquisitionChannel channel);

    void setDisabled(AcquisitionChannel channel, Collection<Identifier> enchantments);

    void reload();
}