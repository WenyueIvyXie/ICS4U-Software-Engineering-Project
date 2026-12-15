import java.util.ArrayList;
import java.util.List;

public class Warehouse {
    private final int id;
    private ArrayList<Box> boxes;
    private ArrayList<Truck> trucks;
    private final int length;
    private final int width;

    public Warehouse(int id, int length, int width){
        if (length <= 0 || width <= 0) {
            throw new IllegalArgumentException("Warehouse dimensions must be positive.");
        }
        this.id = id;
        this.length = length;
        this.width = width;
        this.boxes = new ArrayList<>();
        this.trucks = new ArrayList<>();
    }


    // Add a box to the warehouse
    public boolean addBox(Box box) {
        if (box == null || findBox(box.getBoxId()) != null || !canFit(box, box.getXPos(), box.getYPos(), null)) {
            return false;
        }
        boxes.add(box);
        return true;
    }

    public int[] findFirstFit(Box box) {
        return findFirstFit(box, null);
    }

    int[] findFirstFit(Box box, Box ignoredBox) {
        if (box == null || box.getLength() > length || box.getWidth() > width) {
            return null;
        }
        for (int y = 0; y <= width - box.getWidth(); y++) {
            for (int x = 0; x <= length - box.getLength(); x++) {
                if (canFit(box, x, y, ignoredBox)) {
                    return new int[]{x, y};
                }
            }
        }
        return null;
    }

    private boolean canFit(Box box, int x, int y, Box ignoredBox) {
        if (box == null || x < 0 || y < 0
                || (long) x + box.getLength() > length
                || (long) y + box.getWidth() > width) {
            return false;
        }
        for (Box existing : boxes) {
            if (existing == ignoredBox) continue;
            boolean overlaps = x < (long) existing.getXPos() + existing.getLength()
                    && (long) x + box.getLength() > existing.getXPos()
                    && y < (long) existing.getYPos() + existing.getWidth()
                    && (long) y + box.getWidth() > existing.getYPos();
            if (overlaps) return false;
        }
        return true;
    }

    // Add a truck to the warehouse
    public void addTruck(Truck truck) {
        if (truck != null && findTruck(truck.getTruckId()) == null) {
            trucks.add(truck);
        }
    }

    // Remove a box from the warehouse
    public void removeBox(Box box) {
        if (box != null) {
            boxes.remove(box);
        }
    }

    // Remove a truck from the warehouse
    public void removeTruck(Truck truck) {
        if (truck != null) {
            trucks.remove(truck);
        }
    }
    // Find a box using its ID
    public Box findBox(String boxId) {
        for (Box box : boxes) {
            if (box.getBoxId().equals(boxId)) {
                return box;
            }
        }
        return null;
    }
    // Find a truck using its ID
    public Truck findTruck(String truckId) {
        for (Truck truck : trucks) {
            if (truck.getTruckId().equals(truckId)) {
                return truck;
            }
        }
        return null;
    }

    public int getLength(){return this.length;}
    public int getWidth(){return this.width;}
    public int getId(){return this.id;}
    public List<Box> getBoxes(){return List.copyOf(boxes);}
    public List<Truck> getTrucks(){return List.copyOf(trucks);}
}
