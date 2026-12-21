package io.github.fopwoc.pzbasementsfix;

import me.zed_0xff.zombie_buddy.Patch;

// At this boundary the save has been decoded but no room is indexed by cell yet.
@Patch(className = "zombie.basements.Basements", methodName = "addBasementBuildingDefsToLotHeaders")
public final class Registration {
    @Patch.OnEnter
    public static void beforeIndex(@Patch.This Object map) {
        Coordinates.restore(map);
    }
}
