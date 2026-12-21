package zombie.iso;

import java.util.ArrayList;

public final class RoomDef {
    public final ArrayList<RoomRect> rects = new ArrayList<>();
    public int level;
    public int updates;

    public void CalculateBounds() {
        updates++;
    }

    public static final class RoomRect {
        public int x, y, w, h;
    }
}
