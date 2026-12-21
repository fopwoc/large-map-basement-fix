package io.github.fopwoc.pzbasementsfix;

import java.util.ArrayList;
import java.util.List;
import zombie.basements.BasementPlacement;
import zombie.iso.BuildingDef;
import zombie.iso.RoomDef;

public final class Coordinates {
    private static final String TAG = "[LargeMapBasementFix] ";

    @SuppressWarnings("unchecked")
    private static <T> List<T> field(Object owner, String name) {
        try {
            var field = owner.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return (List<T>) field.get(owner);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(TAG + "Unsupported basement layout", error);
        }
    }

    public static void restore(Object map) {
        List<BasementPlacement> placements = field(map, "basementPlacements");
        List<BuildingDef> buildings = field(map, "buildingDefs");
        restore(placements, buildings);
    }

    // The full placement is stored as int. Only the local displacement is small
    // enough for a signed short, even on maps spanning multiple 65536-tile bands.
    static int expand(int coordinate, int origin) {
        return Math.addExact(origin, (short)(coordinate - origin));
    }

    private static boolean fits(BasementPlacement p, BuildingDef b) {
        if (b.rooms.isEmpty()) return false;
        for (RoomDef room : b.rooms) {
            if (room.level != p.z || room.rects.isEmpty()) return false;
            for (var rect : room.rects) {
                int dx = (short)(rect.x - p.x);
                int dy = (short)(rect.y - p.y);
                // Some vanilla headers have a one-tile overhang.
                if (dx < -1 || dy < -1 || dx + rect.w > p.w + 1 || dy + rect.h > p.h + 1) return false;
            }
        }
        return true;
    }

    static int restore(List<BasementPlacement> places, List<BuildingDef> buildings) {
        boolean large = false;
        for (var p : places) {
            if (p.x < Short.MIN_VALUE || p.y < Short.MIN_VALUE ||
                (long)p.x + p.w > Short.MAX_VALUE || (long)p.y + p.h > Short.MAX_VALUE) {
                large = true;
                break;
            }
        }
        if (!large) return 0;

        // Access placements can lack buildings. The earliest and latest valid
        // ordered alignments must agree before any room is modified.
        int[] match = new int[buildings.size()];
        int next = 0;
        for (int i = 0; i < match.length; i++) {
            while (next < places.size() && !fits(places.get(next), buildings.get(i))) next++;
            if (next == places.size()) throw new IllegalStateException(TAG + "Unmatched building " + i);
            match[i] = next++;
        }
        next = places.size() - 1;
        for (int i = match.length - 1; i >= 0; i--) {
            while (next >= 0 && !fits(places.get(next), buildings.get(i))) next--;
            if (next-- != match[i]) throw new IllegalStateException(TAG + "Ambiguous building " + i);
        }

        int changed = 0;
        var scratch = new ArrayList<RoomDef>();
        for (int i = 0; i < match.length; i++) {
            var p = places.get(match[i]);
            var building = buildings.get(i);
            boolean moved = false;
            for (RoomDef room : building.rooms) {
                boolean dirty = false;
                for (var rect : room.rects) {
                    int x = expand(rect.x, p.x);
                    int y = expand(rect.y, p.y);
                    if (x != rect.x || y != rect.y) {
                        rect.x = x;
                        rect.y = y;
                        dirty = true;
                    }
                }
                if (dirty) {
                    room.CalculateBounds();
                    moved = true;
                }
            }
            if (moved) {
                building.CalculateBounds(scratch);
                changed++;
            }
        }
        System.out.println(TAG + "placements=" + places.size() + " buildings=" + match.length + " restored=" + changed);
        return changed;
    }
}
