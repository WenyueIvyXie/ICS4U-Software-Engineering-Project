import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;

/**
 * Manages the receiving of boxes and trucks into warehouses.
 * Handles importing data, creating objects, and assigning boxes and trucks to their respective warehouses.
 */
public class ReceivingSystem {
    private final ArrayList<Warehouse> warehouses = new ArrayList<>();
    private final HashMap<Character, BoxType> types = new HashMap<>();


    public void loadTypes(File file) throws IOException {
        for (String[] f : readRecords(file)) {
            //id, length, width, height
            throwIfInvalid(inputType(f[0].charAt(0), Integer.parseInt(f[1]), Integer.parseInt(f[2]),
                    Integer.parseInt(f[3])), f);
        }
    }

    /**
     * Loads warehouse, truck, box, and pre-loaded-box records from the given
     * file. Record kind is taken from the first token. Warehouses are sorted
     * by ID afterwards.
     *
     * @param file the data file
     * @throws IOException              if the file cannot be read
     * @throws IllegalArgumentException if any record is rejected
     */
    public void loadData(File file) throws IOException {
        for (String[] f : readRecords(file)) {
            String error = null;
            if (f[0].equals("WAREHOUSE")) {
                //id, length, width
                error = inputWarehouse(Integer.parseInt(f[1]), Integer.parseInt(f[2]), Integer.parseInt(f[3]));
            } else if (f[0].equals("TRUCK")) {
                //truckID, warehouseID, length, width, height, maxWeight
                error = inputTruck(f[1], Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4]),
                        Integer.parseInt(f[5]), Double.parseDouble(f[6]));
            } else if (f[0].equals("BOX")) {
                //boxID, type, boxWeight, warehouseID
                error = inputBox(f[1], f[2].charAt(0), Double.parseDouble(f[3]), Integer.parseInt(f[4]));
            } else if (f[0].equals("LOAD")) {
                //boxID, type, boxWeight, truckID, x, y
                error = inputLoadedBox(f[1], f[2].charAt(0), Double.parseDouble(f[3]), f[4],
                        Integer.parseInt(f[5]), Integer.parseInt(f[6]));
            }
            throwIfInvalid(error, f);
        }
        warehouses.sort(Comparator.comparingInt(Warehouse::getId));
    }

    /**
     * Reads all non-blank, non-comment lines and splits each into
     * whitespace-separated tokens.
     *
     * @param file the file to read
     * @return the tokenized records
     * @throws IOException if the file cannot be read
     */
    private static List<String[]> readRecords(File file) throws IOException {
        List<String[]> records = new ArrayList<>();
        for (String line : Files.readAllLines(file.toPath())) {
            line = line.strip();
            if (!line.isEmpty() && !line.startsWith("#")) {
                records.add(line.split("\\s+"));
            }
        }
        return records;
    }

    private static void throwIfInvalid(String error, String[] record) {
        if (error != null) {
            throw new IllegalArgumentException(error + " Record: " + String.join(" ", record));
        }
    }

    /**
     * Creates a new BoxType using the specified dimensions and identifier, then stores it in the system's collection of box types.
     *
     * @param typeId     the single-character identifier of the box type
     * @param typeLength the length of the box type
     * @param typeWidth  the width of the box type
     * @param typeHeight the height of the box type
     * @return null if the type was created, otherwise the reason it was rejected
     */
    public String inputType(char typeId, int typeLength, int typeWidth, int typeHeight) {
        if (Character.isWhitespace(typeId) || typeLength <= 0 || typeWidth <= 0 || typeHeight <= 0) {
            return "Invalid box type ID or dimensions.";
        }
        if (types.containsKey(typeId)) {
            return "Duplicate box type: " + typeId;
        }
        types.put(typeId, new BoxType(typeId, typeLength, typeWidth, typeHeight));
        return null;
    }

    /**
     * Creates a warehouse with the specified dimensions and ID, then adds it to the system if its dimensions are valid and its ID is not already in use.
     *
     * @param warehouseID     the unique identifier of the warehouse
     * @param warehouseLength the length of the warehouse
     * @param warehouseWidth  the width of the warehouse
     * @return null if the warehouse was created, otherwise the reason it was rejected
     */
    public String inputWarehouse(int warehouseID, int warehouseLength, int warehouseWidth) {
        if (warehouseLength <= 0 || warehouseWidth <= 0) {
            return "Invalid warehouse dimensions.";
        }
        if (getWarehouse(warehouseID) != null) {
            return "Duplicate warehouse ID: " + warehouseID;
        }
        warehouses.add(new Warehouse(warehouseID, warehouseLength, warehouseWidth));
        return null;
    }

    /**
     * Creates a box using the specified ID, type, and weight and stores it in the specified warehouse.
     * Rejects boxes with invalid information, duplicate IDs, unknown box types, or no room in the warehouse.
     *
     * @param boxID       the unique identifier of the box
     * @param typeId      the identifier of the box type
     * @param boxWeight   the weight of the box
     * @param warehouseID the ID of the destination warehouse
     * @return null if the box was successfully stored, otherwise the reason it was rejected
     */
    public String inputBox(String boxID, char typeId, double boxWeight, int warehouseID) {
        boxID = boxID.trim();
        if (boxID.isEmpty() || boxWeight <= 0) {
            return "Invalid ID or weight: " + boxID;
        }
        if (findBoxWarehouse(boxID) != null || findBoxTruck(boxID) != null) {
            return "Duplicate box ID: " + boxID;
        }
        BoxType type = types.get(typeId);
        if (type == null) {
            return "Unknown box type: " + typeId;
        }
        Warehouse warehouse = getWarehouse(warehouseID);
        if (warehouse == null) {
            return "Warehouse not found: " + warehouseID;
        }
        if(warehouse.addBox(new Box(type, boxID, boxWeight))){
            types.get(typeId).incrementCount();
            return null;
        }
        else{
            return "No room in the warehouse.";
        }
    }

    /**
     * Creates a box that is already loaded on a truck at a given position.
     * Used by the {@code LOAD} record type in the data file.
     *
     * @param boxID     unique box ID
     * @param typeId    box type identifier
     * @param boxWeight weight in kilograms
     * @param truckID   truck the box is loaded on
     * @param x         x position on the truck floor
     * @param y         y position on the truck floor
     * @return {@code null} on success, otherwise the rejection reason
     */
    public String inputLoadedBox(String boxID, char typeId, double boxWeight, String truckID, int x, int y) {
        boxID = boxID.trim();
        if (boxID.isEmpty() || boxWeight <= 0) {
            return "Invalid ID or weight: " + boxID;
        }
        if (findBoxWarehouse(boxID) != null || findBoxTruck(boxID) != null) {
            return "Duplicate box ID: " + boxID;
        }
        BoxType type = types.get(typeId);
        if (type == null) {
            return "Unknown box type: " + typeId;
        }
        Truck truck = findTruck(truckID);
        if (truck == null) {
            return "Truck not found: " + truckID;
        }
        if (truck.addBox(new Box(type, boxID, boxWeight), x, y)){
            types.get(typeId).incrementCount();
            return null;
        }
        else {
            return "Box does not fit on truck " + truckID + ".";
        }
    }

    /**
     * Creates a truck with the specified dimensions, weight capacity, and ID and assigns it to a warehouse.
     * Rejects trucks with invalid information or duplicate IDs.
     *
     * @param truckID     the unique identifier of the truck
     * @param warehouseID the ID of the warehouse the truck belongs to
     * @param truckLength the length of the truck
     * @param truckWidth  the width of the truck
     * @param truckHeight the height of the truck
     * @param maxWeight   the maximum weight capacity of the truck
     * @return null if the truck was successfully created, otherwise the reason it was rejected
     */
    public String inputTruck(String truckID, int warehouseID, int truckLength, int truckWidth, int truckHeight,
                             double maxWeight) {
        truckID = truckID.trim();
        if (truckID.isEmpty() || truckLength <= 0 || truckWidth <= 0
                || truckHeight <= 0 || maxWeight <= 0) {
            return "Invalid truck ID, dimensions, or maximum weight.";
        }
        if (findTruck(truckID) != null) {
            return "Duplicate truck ID: " + truckID;
        }
        Warehouse warehouse = getWarehouse(warehouseID);
        if (warehouse == null) {
            return "Warehouse not found: " + warehouseID;
        }
        warehouse.addTruck(new Truck(truckID, truckLength, truckWidth, truckHeight, maxWeight));
        return null;
    }

    public ArrayList<Warehouse> getWarehouses() {
        return this.warehouses;
    }

    public HashMap<Character, BoxType> getTypes() {
        return this.types;
    }

    public Warehouse getWarehouse(int id) {
        for (Warehouse warehouse : warehouses) {
            if (warehouse.getId() == id) {
                return warehouse;
            }
        }
        return null;
    }

    public Truck findTruck(String id) {
        for (Warehouse warehouse : warehouses) {
            Truck truck = warehouse.findTruck(id);
            if (truck != null) {
                return truck;
            }
        }
        return null;
    }

    // Finds a box stored directly in a warehouse.
    public Warehouse findBoxWarehouse(String boxID) {
        for (Warehouse warehouse : warehouses) {
            if (warehouse.findBox(boxID) != null) {
                return warehouse;
            }
        }

        return null;
    }

    // Finds a box stored inside a truck.
    public Truck findBoxTruck(String boxID) {
        for (Warehouse warehouse : warehouses) {
            for (Truck truck : warehouse.getTrucks()) {
                if (truck.findBox(boxID) != null) {
                    return truck;
                }
            }
        }
        return null;
    }


        /**
         * Removes a box from whichever warehouse or truck holds it.
         * @param boxID the ID of the box to remove
         * @return null if the box was removed, otherwise the reason it was not
         */
        public String removeBox (String boxID){
            boxID = boxID.trim();
            Warehouse warehouse = findBoxWarehouse(boxID);

            if (warehouse != null) {
                Box box = warehouse.findBox(boxID);
                warehouse.removeBox(box);
                types.get(box.getTypeId()).decrementCount();
                return null;
            }

            Truck truck = findBoxTruck(boxID);

            if (truck != null) {
                Box box = truck.findBox(boxID);
                truck.removeBox(box);
                types.get(box.getTypeId()).decrementCount();
                return null;
            }


            return "Box " + boxID + " not found.";
        }

        /**
         * Removes a truck from the receiving system and its assigned warehouse.
         * A truck cannot be removed while it still contains boxes.
         *
         * @param truckID the ID of the truck to remove
         * @return null if the truck was removed, otherwise the reason it was not
         */
        public String removeTruck (String truckID){
            for (Warehouse warehouse : warehouses) {
                Truck truck = warehouse.findTruck(truckID);
                if (truck != null) {
                    if (!truck.getBoxes().isEmpty()) {
                        return "Unload the truck first.";
                    }
                    warehouse.removeTruck(truck);
                    return null;
                }
            }
            return "Truck " + truckID + " not found.";
        }

}
