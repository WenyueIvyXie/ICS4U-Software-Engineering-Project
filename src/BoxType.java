/**
 * Immutable description of a box category: its identity string and fixed
 * floor/height dimensions, plus a mutable instance counter.
 *
 * <p>One {@code BoxType} exists per category (e.g. {@code "A"}); every
 * {@link Box} instance of that category points at the same {@code BoxType}.
 * {@link #count} tracks how many {@link Box} instances of this type
 * currently exist in the system and is maintained by
 * {@link ReceivingSystem}.</p>
 */
public class BoxType {
    private final String id;
    private final int length;
    private final int width;
    private final int height;
    private int count;

    public BoxType(String id, int length, int width, int height) {
        this.id = id;
        this.length = length;
        this.width = width;
        this.height = height;
        this.count = 0;
    }

    public void incrementCount(){this.count++;}
    public void decrementCount(){this.count--;}
    public String id()   { return id; }
    public int length()  { return length; }
    public int width()   { return width; }
    public int height()  { return height; }
    public int getCount() { return count; }

}
