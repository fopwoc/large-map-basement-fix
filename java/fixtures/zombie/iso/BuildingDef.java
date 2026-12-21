package zombie.iso;

import java.util.ArrayList;

public final class BuildingDef {
    public final ArrayList<RoomDef> rooms = new ArrayList<>();
    public int updates;

    public void CalculateBounds(ArrayList<RoomDef> scratch) {
        updates++;
    }
}
