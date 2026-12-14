import java.awt.Color;
import java.util.HashMap;

public class DisplayConst {

    public static final HashMap<Character, Color> boxColors = new HashMap<>();

    public static final Color truckColor = Color.lightGray;
    public static final Color backgroundColor = Color.WHITE;
    public static final Color warehouseColor = Color.gray;
    public static final Color warehouseOutlineColor = Color.black;

    static {
        boxColors.put('A', new Color(255, 150, 150)); // Red
        boxColors.put('B', new Color(150, 200, 255)); // Blue
        boxColors.put('C', new Color(150, 220, 150)); // Green
        boxColors.put('D', new Color(255, 220, 130)); // Orange
    }

    // Prevent instantiation
    private DisplayConst() {
    }
}
