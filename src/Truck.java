public class Truck extends Warehouse {
    private final String id;
    private final int height;
    private final double maxWeight;

    public Truck(String id, int length, int width, int height, double maxWeight) {
        super(0, length, width);
        this.id = id;
        this.height = height;
        this.maxWeight = maxWeight;
    }

    @Override
    public boolean canHold(Box box, int x, int y) {
        return box.getHeight() <= height
                && getTotalWeight() + box.getWeight() <= maxWeight
                && super.canHold(box, x, y);
    }

    public double getTotalWeight() {
        double total = 0;
        for (Box box : getBoxes()) {
            total += box.getWeight();
        }
        return total;
    }

    public String getTruckId() { return id; }
    public int getHeight() { return height; }
    public double getMaxWeight() { return maxWeight; }
}