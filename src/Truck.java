import java.util.ArrayList;
/**
 * A truck: a movable container with its own list of loaded boxes and a
 * rectangular floor area, plus a vertical height limit and a maximum cargo
 * weight
 *
 *  <p>Boxes are stored in this truck's own {@link #boxes} list. All box
 *  operations ({@link #addBox}, {@link #removeBox}, {@link #findBox},
 *  {@link #getBoxes}) work on that list. The running {@link #totalWeight}
 *  is maintained on every add/remove to keep the weight check in
 *  {@link #canHold} and {@link #findFirstFit} cheap.</p>
 *  */
public class Truck{
    private final String id;
    private final int height;
    private final double maxWeight;
    private double totalWeight;
    private final int length;
    private final int width;
    private ArrayList<Box> boxes = new ArrayList<>();

    public Truck(String id, int length, int width, int height, double maxWeight) {
        this.id = id;
        this.length = length;
        this.width = width;
        this.height = height;
        this.maxWeight = maxWeight;
        this.totalWeight = 0;
    }

    /**
     * Checks whether the box can be placed at (x, y) on this truck: height
     * limit, weight limit, floor bounds, and overlap with existing boxes.
     *
     * @param box the box to place
     * @param x   proposed x position
     * @param y   proposed y position
     * @return {@code true} if the box can be placed at (x, y)
     */
    public boolean canHold(Box box, int x, int y){
        if (box.getHeight() > height || getTotalWeight() + box.getWeight() > maxWeight){
            return false;
        }
        if (x < 0 || y < 0 || x + box.getLength() > length || y + box.getWidth() > width) {
            return false;
        }
        return findOverlap(box, x, y) == null;
    }

    /**
     * Returns the first box on this truck that overlaps the given rectangle,
     * or {@code null} if none does.
     *
     * @param box the candidate box (its dimensions are used, not its position)
     * @param x   candidate x position
     * @param y   candidate y position
     * @return the blocking box, or {@code null} if the rectangle is free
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
     * Finds the first valid {x, y} position for the box by scanning rows
     * top-to-bottom. When an overlap is found, the x cursor jumps past the
     * blocking box (its right edge) to skip impossible positions.
     *
     * @param box the box to place
     * @return the first valid {x, y} position, or {@code null} if the box
     *         does not fit anywhere (also {@code null} when the box exceeds
     *         the truck's height or weight limits, because
     *         {@link #addBox(Box, int, int)} rejects those)
     */
    public int[] findFirstFit(Box box){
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
     * @param box the box to test
     * @return {@code true} if the box fits somewhere on the truck
     */
    public boolean canFit(Box box){
        return findFirstFit(box) != null;
    }

    public String getTruckId() { return id; }
    public int getHeight() { return height; }
    public double getMaxWeight() { return maxWeight; }
    public ArrayList<Box> getBoxes(){return this.boxes;}
    public int getLength(){return this.length;}
    public int getWidth(){return this.width;}
    public double getTotalWeight() {return this.totalWeight;}

    /**
     * Adds a box at a specific position. On success the box's position is
     * recorded, it is appended to the truck's box list, and the running
     * weight total is updated.
     *
     * @param box the box to add
     * @param x   x position on the truck floor
     * @param y   y position on the truck floor
     * @return {@code true} if the box was added, {@code false} if it violates
     *         the height/weight limits or overlaps existing boxes
     */
    public boolean addBox(Box box,int x, int y ){
        if (!canHold(box, x, y)) {
            return false;
        }
        box.setPosition(x, y);
        boxes.add(box);
        totalWeight += box.getWeight();
        return true;
    }

    /**
     * Convenience overload: finds the first valid position with
     * {@link #findFirstFit(Box)} and then adds the box there.
     *
     * @param box the box to add
     * @return {@code true} if the box was placed
     */
    public boolean addBox(Box box){
        int[] position = findFirstFit(box);
        return position != null && addBox(box, position[0], position[1]);
    }

    public Box findBox(String boxId) {
        for (Box box : boxes) {
            if (box.getId().equals(boxId)) {
                return box;
            }
        }
        return null;
    }

    public void removeBox(Box box){
        boxes.remove(box);
        totalWeight -= box.getWeight();
    }
}