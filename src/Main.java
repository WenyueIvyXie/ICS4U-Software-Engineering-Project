import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class Main {
    public static void main(String[] args) throws IOException {
        DisplaySystem displaySystem = new DisplaySystem();
        loadFrom("textData.txt", displaySystem);
        displaySystem.start();
    }

    //Later replace by receiving and placement system
    static void loadFrom(String path, DisplaySystem display) throws IOException {
        Map<Character, BoxType> types = new HashMap<>();
        Map<Integer, Warehouse> whs   = new HashMap<>();
        Map<String, Truck>      trks  = new HashMap<>();

        for (String raw : Files.readAllLines(Path.of(path))) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] t = line.split("\\s+");
            switch (t[0]) {
                case "BOXTYPE" -> types.put(t[1].charAt(0),
                        new BoxType(t[1].charAt(0),
                                i(t[2]), i(t[3]), i(t[4])));
                case "WAREHOUSE" -> {
                    Warehouse w = new Warehouse(i(t[1]), i(t[2]), i(t[3]));
                    whs.put(w.getId(), w);
                }
                case "TRUCK" -> {
                    Truck tr = new Truck(t[1], i(t[3]), i(t[4]), i(t[5]), i(t[6]));
                    whs.get(i(t[2])).addTruck(tr);
                    trks.put(tr.getTruckId(), tr);
                }
                case "BOX" -> {Warehouse w = whs.get(i(t[4]));
                Box b = new Box(types.get(t[2].charAt(0)), t[1], i(t[3]));
                int bx = 0;
                for (Box existing : w.getBoxes()) {
                    bx = Math.max(bx, existing.getXPos() + existing.getLength() + 2);
                }
                b.setPosition(bx, 0);
                w.addBox(b);
            }
                case "LOAD"      -> { Box b = new Box(types.get(t[2].charAt(0)), t[1], i(t[3]));
                    trks.get(t[4]).addBox(b, i(t[5]), i(t[6])); }
                default -> System.err.println("Unknown line: " + line);
            }
        }
        display.setWarehouse(new ArrayList<>(whs.values()));
    }
    private static int i(String s) { return Integer.parseInt(s); }
}
