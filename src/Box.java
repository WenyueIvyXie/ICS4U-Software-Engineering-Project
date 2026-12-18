/**
 * Represents a single box instance placed inside a warehouse or truck.
 * Wraps a {@link BoxType} (defining dimensions) with an identity, weight,
 * and a mutable (x, y) position on the storage floor.
 */
public class Box {
    private final BoxType type;
    private final String id;
    private final int weight;
    private int x;
    private int y;
    private boolean shippable = true;

    public Box(BoxType type, String id, int weight) {
        this.type = type;
        this.id = id;
        this.weight = weight;
    }

    public void setPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public String getId() { return id; }
    public String getTypeId() { return type.id(); }
    public int getLength() { return type.length(); }
    public int getWidth() { return type.width(); }
    public int getHeight() { return type.height(); }
    public int getWeight() { return weight; }
    public int getX() { return x; }
    public int getY() { return y; }
    public boolean getShippable() { return shippable; }
}