/* A truck is a specialized {@link Warehouse} with an additional vertical
 * height limit and a maximum cargo weight. It inherits the 2D placement
 * logic from {@link Warehouse} and adds the height/weight checks in
 * {@link #canHold} and {@link #findFirstFit}.
 */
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

    private boolean withinLimits(Box box) {
        return box.getHeight() <= height && getTotalWeight() + box.getWeight() <= maxWeight;
    }

    @Override
    public boolean canHold(Box box, int x, int y) {
        return withinLimits(box) && super.canHold(box, x, y);
    }

    @Override
    public int[] findFirstFit(Box box) {
        return withinLimits(box) ? super.findFirstFit(box) : null;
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