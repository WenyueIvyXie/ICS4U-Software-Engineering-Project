import java.util.ArrayList;
import java.util.List;

public class Truck {
    private final String truckId;
    private final int length;
    private final int width;
    private final int height;
    private final int maxWeight;
    private ArrayList<Box> boxesOnTruck;
    private int totalWeight;


    public Truck(String id, int length, int width, int height, int maxWeight){
        if (id == null || id.isBlank() || length <= 0 || width <= 0 || height <= 0 || maxWeight < 0) {
            throw new IllegalArgumentException("Truck requires an ID, positive dimensions, and non-negative capacity.");
        }
        this.truckId = id;
        this.length = length;
        this.width = width;
        this.height = height;
        this.maxWeight = maxWeight;
        this.boxesOnTruck = new ArrayList<>();
        this.totalWeight = 0;
    }

    public boolean canFit(Box box, int x, int y){
        return canFit(box, x, y, null);
    }

    private boolean canFit(Box box, int x, int y, Box ignoredBox) {
        if (box == null || x < 0 || y < 0) {
            return false;
        }
        int boxLength = box.getLength();
        int boxWidth = box.getWidth();
        int boxHeight = box.getHeight();

        // Check truck dimensions
        if (boxLength > length || boxWidth > width) {
            return false;
        }

        // Check truck height
        if (boxHeight > height) {
            return false;
        }

        // Check maximum weight
        long resultingWeight = (long) totalWeight + box.getWeight();
        if (ignoredBox != null && boxesOnTruck.contains(ignoredBox)) {
            resultingWeight -= ignoredBox.getWeight();
        }
        if (resultingWeight > maxWeight) {
            return false;
        }

        // Check whether the box fits within the truck boundaries
        if ((long) x + boxLength > length || (long) y + boxWidth > width) {
            return false;
        }

        // Check whether the box overlaps with existing boxes
        for (Box existing : boxesOnTruck) {
            if (existing == ignoredBox) {
                continue;
            }

            int existingX = existing.getXPos();
            int existingY = existing.getYPos();

            int existingLength = existing.getLength();
            int existingWidth = existing.getWidth();

            boolean overlaps =
                    x < (long) existingX + existingLength &&
                            (long) x + boxLength > existingX &&
                            y < (long) existingY + existingWidth &&
                            (long) y + boxWidth > existingY;

            if (overlaps) {
                return false;
            }
        }
        return true;
    }

    public int[] findFirstFit(Box box) {
        return findFirstFit(box, null);
    }

    int[] findFirstFit(Box box, Box ignoredBox) {
        if (box == null || box.getLength() > length || box.getWidth() > width || box.getHeight() > height) {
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

    public boolean addBox(Box box, int x, int y){
        if (box == null || boxesOnTruck.contains(box) || !canFit(box, x, y)) {
            return false;
        }
        for (Box existing : boxesOnTruck) {
            if (existing.getBoxId().equals(box.getBoxId())) return false;
        }
        box.setPosition(x, y);
        boxesOnTruck.add(box);
        totalWeight += box.getWeight();
        return true;
    }

    public void removeBox(Box box){
        if (boxesOnTruck.remove(box)) {
            totalWeight -= box.getWeight();
        }
    }

    public String getTruckId(){return this.truckId;}
    public int getLength(){return this.length;}
    public int getWidth(){return this.width;}
    public int getHeight(){return this.height;}
    public List<Box> getBoxesOnTruck(){return List.copyOf(boxesOnTruck);}
    public int getMaxWeight(){return this.maxWeight;}
    public int getTotalWeight(){return this.totalWeight;}
}
