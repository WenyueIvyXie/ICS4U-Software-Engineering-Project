import java.io.IOException;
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

    public static void main(String[] args) throws IOException {
        Main.main(args);
    }

    public boolean canHold(Box box, int x, int y) {
        if (x < 0 || y < 0 || x + box.getLength() > length || y + box.getWidth() > width) {
            return false;
        }
        return findOverlap(box, x, y) == null;
    }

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

    public boolean canFit(Box box) {
        return findFirstFit(box) != null;
    }

    public boolean addBox(Box box, int x, int y) {
        if (!canHold(box, x, y)) {
            return false;
        }
        box.setPosition(x, y);
        boxes.add(box);
        return true;
    }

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