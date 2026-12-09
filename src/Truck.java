import java.util.ArrayList;

public class Truck {
    private final String truckId;
    private final int length;
    private final int width;
    private final int height;
    private final int maxWeight;
    private ArrayList<Box> boxesOnTruck;
    private int totalWeight;


    public Truck(String id, int length, int width, int height, int maxWeight){
        this.truckId = id;
        this.length = length;
        this.width = width;
        this.height = height;
        this.maxWeight = maxWeight;
        this.boxesOnTruck = new ArrayList<>();
        this.totalWeight = 0;
    }

    public boolean canFit(Box box, int x, int y){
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
        if (totalWeight + box.getWeight() > maxWeight) {
            return false;
        }

        // Check whether the box fits within the truck boundaries
        if (x + boxLength > length || y + boxWidth > width
                || x < 0 || y < 0) {
            return false;
        }

        // Check whether the box overlaps with existing boxes
        for (Box existing : boxesOnTruck) {

            int existingX = existing.getXPos();
            int existingY = existing.getYPos();

            int existingLength = existing.getLength();
            int existingWidth = existing.getWidth();

            boolean overlaps =
                    x < existingX + existingLength &&
                            x + boxLength > existingX &&
                            y < existingY + existingWidth &&
                            y + boxWidth > existingY;

            if (overlaps) {
                return false;
            }
        }
        return true;
    }

    public void addBox(Box box, int x, int y){
        if (canFit(box, x, y)) {
            box.setPosition(x, y);
            boxesOnTruck.add(box);
            totalWeight += box.getWeight();
        }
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
    public ArrayList<Box> getBoxesOnTruck(){return this.boxesOnTruck;}
    public int getMaxWeight(){return this.maxWeight;}
    public int getTotalWeight(){return this.totalWeight;}
}
