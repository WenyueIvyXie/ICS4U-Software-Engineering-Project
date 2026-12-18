import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
/* A warehouse container: a rectangular floor area that holds boxes and
 * (optionally) trucks. Also acts as the base class for {@link Truck},
 * which shares the same 2D bin-packing logic but adds height and weight limits.
 * */
public class Warehouse {
    private final int id;
    private final int length;
    private final int width;
    private final List<Box> boxes = new ArrayList<>();
    private final List<Truck> trucks = new ArrayList<>();

    public Warehouse(int id, int length, int width) {
        this.id = id;
        this.length = length;
        this.width = width;
    }

    /**
     * Checks whether the box can be placed at (x, y) on the warehouse floor:
     * inside the bounds and not overlapping existing floor boxes.
     *
     * @param box the box to place
     * @param x   proposed x position
     * @param y   proposed y position
     * @return {@code true} if the box fits at (x, y)
     */
    public boolean canHold(Box box, int x, int y) {
        if (x < 0 || y < 0 || x + box.getLength() > length || y + box.getWidth() > width) {
            return false;
        }
        return findOverlap(box, x, y) == null;
    }

    /**
     * Returns the first floor box that overlaps the given rectangle, or
     * {@code null} if none does.
     *
     * @param box the candidate box (dimensions used, position ignored)
     * @param x   candidate x
     * @param y   candidate y
     * @return the blocking box, or {@code null}
     */
    private Box findOverlap(Box box, int x, int y) {
        for (Box other : boxes) {
            boolean overlaps = x < other.getX() + other.getLength() && x + box.getLength() > other.getX()
                    && y < other.getY() + other.getWidth() && y + box.getWidth() > other.getY();
            if (overlaps) {
                return other;
            }
        }
        return null;
    }

    /**
     * Finds the first valid {x, y} position for the box on the warehouse
     * floor by scanning rows top-to-bottom. When an overlap is found, x jumps
     * past the blocker's right edge.
     *
     * @param box the box to place
     * @return the first valid {x, y} position, or {@code null} if it does
     *         not fit anywhere
     */
    public int[] findFirstFit(Box box) {
        for (int y = 0; y <= width - box.getWidth(); y++) {
            for (int x = 0; x <= length - box.getLength(); x++) {
                Box blocker = findOverlap(box, x, y);
                if (blocker == null) {
                    return new int[]{x, y};
                }
                x = blocker.getX() + blocker.getLength() - 1;
            }
        }
        return null;
    }

    /**
     * Adds a box at a specific position. On success the box's position is
     * written and it is appended to the floor box list.
     *
     * @param box the box to add
     * @param x   x position
     * @param y   y position
     * @return {@code true} if the box was added
     */
    public boolean addBox(Box box, int x, int y) {
        if (!canHold(box, x, y)) {
            return false;
        }
        box.setPosition(x, y);
        boxes.add(box);
        return true;
    }


    /**
     * Convenience overload: finds the first valid position and adds the box
     * there.
     *
     * @param box the box to add
     * @return {@code true} if the box was placed
     */
    public boolean addBox(Box box) {
        int[] position = findFirstFit(box);
        return position != null && addBox(box, position[0], position[1]);
    }

    public void removeBox(Box box) {
        boxes.remove(box);
    }

    public Box findBox(String boxId) {
        for (Box box : boxes) {
            if (box.getId().equals(boxId)) {
                return box;
            }
        }
        return null;
    }

    public void addTruck(Truck truck) {
        trucks.add(truck);
    }

    public void removeTruck(Truck truck) {
        trucks.remove(truck);
    }

    public Truck findTruck(String truckId) {
        for (Truck truck : trucks) {
            if (truck.getTruckId().equals(truckId)) {
                return truck;
            }
        }
        return null;
    }

    public int getId() { return id; }
    public int getLength() { return length; }
    public int getWidth() { return width; }
    public List<Box> getBoxes() { return Collections.unmodifiableList(boxes); }
    public List<Truck> getTrucks() { return Collections.unmodifiableList(trucks); }
}