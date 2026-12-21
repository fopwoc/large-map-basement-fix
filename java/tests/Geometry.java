package fopwoc.basements;

import java.util.List;
import zombie.basements.BasementPlacement;
import zombie.iso.BuildingDef;
import zombie.iso.RoomDef;

public final class Geometry {
    private static BasementPlacement place(int x, int y, int z) {
        var p = new BasementPlacement();
        p.x = x;
        p.y = y;
        p.z = z;
        p.w = p.h = 12;
        return p;
    }

    private static BuildingDef building(int x, int y) {
        var building = new BuildingDef();
        var room = new RoomDef();
        room.level = -1;
        var rect = new RoomDef.RoomRect();
        rect.x = (short) x;
        rect.y = (short) y;
        rect.w = rect.h = 4;
        room.rects.add(rect);
        building.rooms.add(room);
        return building;
    }

    public static void main(String[] args) {
        for (int origin : new int[]{-65540, 4, 32767, 32768, 65535, 65536, 112226, 131072}) {
            var places = List.of(place(0, 0, 0), place(origin, 70000, -1));
            var b = building(origin - 1, 70001);
            var room = b.rooms.get(0);
            var rect = room.rects.get(0);
            assert Coordinates.restore(places, List.of(b)) == 1;
            assert rect.x == origin - 1 && rect.y == 70001;
            assert Coordinates.restore(places, List.of(b)) == 0;
            assert b.updates == 1 && room.updates == 1;
        }
        var vanilla = building(6, 9);
        assert Coordinates.restore(List.of(place(5, 6, -1)), List.of(vanilla)) == 0;
        var first = building(65540, 0);
        for (var places : List.of(List.of(place(65540, 0, -1), place(4, 0, -1)),
                                   List.of(place(70000, 0, -1)))) {
            try {
                Coordinates.restore(places, List.of(first));
                throw new AssertionError("Expected invalid alignment");
            } catch (IllegalStateException expected) {
                assert first.updates == 0 && first.rooms.get(0).rects.get(0).x == 4;
            }
        }
    }
}
