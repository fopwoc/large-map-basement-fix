package io.github.fopwoc.pzbasementsfix;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import zombie.basements.BasementPlacement;
import zombie.iso.BuildingDef;
import zombie.iso.RoomDef;

final class CoordinatesTest {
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

    @ParameterizedTest
    @ValueSource(ints = {-65540, 4, 32767, 32768, 65535, 65536, 112226, 131072})
    void restoresCoordinatesAndRecalculatesBoundsOnlyOnce(int origin) {
        var places = List.of(place(0, 0, 0), place(origin, 70000, -1));
        var b = building(origin - 1, 70001);
        var room = b.rooms.get(0);
        var rect = room.rects.get(0);
        assertEquals(1, Coordinates.restore(places, List.of(b)));
        assertEquals(origin - 1, rect.x);
        assertEquals(70001, rect.y);
        assertEquals(0, Coordinates.restore(places, List.of(b)));
        assertEquals(1, b.updates);
        assertEquals(1, room.updates);
    }

    @Test
    void leavesSmallCoordinatesAlone() {
        var vanilla = building(6, 9);
        assertEquals(0, Coordinates.restore(List.of(place(5, 6, -1)), List.of(vanilla)));
    }

    @Test
    void rejectsAmbiguousAndMissingPlacementsBeforeMutation() {
        var first = building(65540, 0);
        for (var places : List.of(List.of(place(65540, 0, -1), place(4, 0, -1)),
                                  List.of(place(70000, 0, -1)))) {
            assertThrows(IllegalStateException.class, () -> Coordinates.restore(places, List.of(first)));
            assertEquals(0, first.updates);
            assertEquals(4, first.rooms.get(0).rects.get(0).x);
        }
    }
}
