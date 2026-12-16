public class Box {
    private final BoxType type;
    private final String id;
    private final double weight;
    private int x;
    private int y;

    public Box(BoxType type, String id, double weight) {
        this.type = type;
        this.id = id;
        this.weight = weight;
    }

    public void setPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public String getId() { return id; }
    public char getTypeId() { return type.id(); }
    public int getLength() { return type.length(); }
    public int getWidth() { return type.width(); }
    public int getHeight() { return type.height(); }
    public double getWeight() { return weight; }
    public int getX() { return x; }
    public int getY() { return y; }
}