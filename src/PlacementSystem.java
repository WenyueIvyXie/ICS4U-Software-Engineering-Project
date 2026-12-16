import java.util.Collections;
import java.util.List;
/**
 * High-level service coordinating all warehouses, box types and trucks.
 * Provides lookup, add, remove, and move operations used by the UI.
 */
public class PlacementSystem {
    private List<Warehouse> warehouses;
    private List<BoxType> boxTypes;

    public PlacementSystem(List<Warehouse> warehouses, List<BoxType> boxTypes) {
        this.warehouses = warehouses;
        this.boxTypes = boxTypes;
    }

    public List<Warehouse> getWarehouses() {
        return Collections.unmodifiableList(warehouses);
    }

    public List<BoxType> getBoxTypes() {
        return Collections.unmodifiableList(boxTypes);
    }

    public void setWarehouses(List<Warehouse> warehouses) {
        this.warehouses = warehouses;
    }

    public void setBoxTypes(List<BoxType> boxTypes) {
        this.boxTypes = boxTypes;
    }

    public String addBox(int warehouseId, String boxId, char typeId, double weight) {
        if (findOwner(boxId) != null) return "Box ID already exists.";
        Warehouse w = findWarehouse(warehouseId);
        if (w == null) return "Warehouse " + warehouseId + " not found.";
        BoxType type = findBoxType(typeId);
        if (type == null) return "Box type " + typeId + " not found.";
        if (!w.addBox(new Box(type, boxId, weight))) return "No room in the warehouse.";
        return null;
    }

    public String addTruck(int warehouseId, String truckId, int length, int width, int height, double maxWeight) {
        if (findTruck(truckId) != null) return "Truck ID already exists.";
        Warehouse w = findWarehouse(warehouseId);
        if (w == null) return "Warehouse " + warehouseId + " not found.";
        Truck truck = new Truck(truckId, length, width, height, maxWeight);
        w.addTruck(truck);
        return null;
    }

    public String removeBox(String boxId) {
        for (Warehouse w : warehouses) {
            Box box = w.findBox(boxId);
            if (box != null) {
                w.removeBox(box);
                return null;
            }
            for (Truck t : w.getTrucks()) {
                Box tBox = t.findBox(boxId);
                if (tBox != null) {
                    t.removeBox(tBox);
                    return null;
                }
            }
        }
        return "Box " + boxId + " not found.";
    }

    public String removeTruck(String truckId) {
        for (Warehouse w : warehouses) {
            Truck truck = w.findTruck(truckId);
            if (truck != null) {
                w.removeTruck(truck);
                return null;
            }
        }
        return "Truck " + truckId + " not found.";
    }


    public String moveBoxToWarehouse(String boxId, int warehouseId) {
        return move(boxId, findWarehouse(warehouseId), "Warehouse " + warehouseId + " not found.");
    }

    public String moveBoxToTruck(String boxId, String truckId) {
        return move(boxId, findTruck(truckId), "Truck " + truckId + " not found.");
    }

    private String move(String boxId, Warehouse dest, String missingMsg) {
        Warehouse src = findOwner(boxId);
        if (src == null) return "Box " + boxId + " not found.";
        if (dest == null) return missingMsg;
        Box box = src.findBox(boxId);
        src.removeBox(box);
        if (!dest.addBox(box)) {
            src.addBox(box, box.getX(), box.getY());
            return "No room in the destination.";
        }
        return null;
    }

    private BoxType findBoxType(char id) {
        for (BoxType t : boxTypes) if (t.id() == id) return t;
        return null;
    }

    public Warehouse findWarehouse(int id) {
        for (Warehouse w : warehouses) if (w.getId() == id) return w;
        return null;
    }

    public Truck findTruck(String id) {
        for (Warehouse w : warehouses) {
            Truck t = w.findTruck(id);
            if (t != null) return t;
        }
        return null;
    }

    private Warehouse findOwner(String boxId) {
        for (Warehouse w : warehouses) {
            if (w.findBox(boxId) != null) return w;
            for (Truck t : w.getTrucks()) if (t.findBox(boxId) != null) return w;
        }
        return null;
    }
}
