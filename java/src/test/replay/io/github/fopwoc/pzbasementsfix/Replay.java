package io.github.fopwoc.pzbasementsfix;

import java.io.*;
import java.util.*;
import zombie.basements.*;
import zombie.iso.*;

public final class Replay {
    public static void main(String[] args) throws Exception {
        for (int origin : new int[]{-65540, 0, 32767, 32768, 65535, 65536, 100000, 131072}) {
            for (int delta = -1; delta < 32; delta++) {
                if (Coordinates.expand((short)(origin + delta), origin) != origin + delta) throw new AssertionError();
            }
        }
        var first = new BasementPlacement();
        first.x = 65540;
        first.w = first.h = 8;
        var alias = new BasementPlacement();
        alias.x = 4;
        alias.w = alias.h = 8;
        var building = new BuildingDef();
        var room = new RoomDef(0, "test");
        room.rects.add(new RoomDef.RoomRect(4, 0, 3, 4));
        building.rooms.add(room);
        try {
            Coordinates.restore(List.of(first, alias), List.of(building));
            throw new AssertionError("Ambiguous mapping accepted");
        } catch (IllegalStateException expected) {
            if (room.rects.get(0).x != 4) throw new AssertionError("Partial update");
        }
        var map = new Basements();
        var loader = Basements.class.getDeclaredMethod("loadSavefile", File.class, DataInputStream.class);
        loader.setAccessible(true);
        var file = new File(args[0]);
        try (var in = new DataInputStream(new BufferedInputStream(new FileInputStream(file)))) {
            loader.invoke(map, file, in);
            if (in.read() != -1) throw new AssertionError();
        }
        var field = Basements.class.getDeclaredField("buildingDefs");
        field.setAccessible(true);
        var buildings = (List<?>) field.get(map);
        int[] originalX = buildings.stream().mapToInt(b -> ((BuildingDef)b).x).toArray();
        int[] originalY = buildings.stream().mapToInt(b -> ((BuildingDef)b).y).toArray();
        Registration.beforeIndex(map);
        int count = 0;
        for (int i = 0; i < buildings.size(); i++) {
            var b = (BuildingDef) buildings.get(i);
            if (b.x != originalX[i] || b.y != originalY[i]) count++;
        }
        if (count != Integer.parseInt(args[1])) throw new AssertionError(count);
        int[] fixedX = buildings.stream().mapToInt(b -> ((BuildingDef)b).x).toArray();
        int[] fixedY = buildings.stream().mapToInt(b -> ((BuildingDef)b).y).toArray();
        Registration.beforeIndex(map);
        for (int i = 0; i < buildings.size(); i++) {
            var b = (BuildingDef) buildings.get(i);
            if (b.x != fixedX[i] || b.y != fixedY[i]) throw new AssertionError(i);
        }
        var out = new ByteArrayOutputStream();
        var writer = Basements.class.getDeclaredMethod("writeSavefile", DataOutputStream.class);
        writer.setAccessible(true);
        writer.invoke(map, new DataOutputStream(out));
        if (!Arrays.equals(out.toByteArray(),java.nio.file.Files.readAllBytes(file.toPath()))) throw new AssertionError();
        System.out.println("Roundtrip OK");
    }
}
