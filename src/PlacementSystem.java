/*
Placement System for Warehouses
Ethan Oh, Baron Yuan
December 15, 2026
Greedy-based heuristic considered by box density and floor area
*/

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;

public class PlacementSystem {
    private final ArrayList<Warehouse> warehouses;
    private final HashMap<Box, Truck> forcedBoxes;
    private final HashSet<Box> unplaceable;
    private final ReceivingSystem receiving;

    public PlacementSystem(ReceivingSystem receiving) {
        this.receiving = receiving;
        this.warehouses = receiving.getWarehouses();
        this.forcedBoxes = new HashMap<>();
        this.unplaceable = new HashSet<>();
    }

    public void placeBoxes() {
        unplaceable.clear();
        // Snapshot forced boxes sorted by footprint so the biggest ones go
        // first into their forced trucks.
        ArrayList<Box> forcedList = new ArrayList<>(forcedBoxes.keySet());
        forcedList.sort((b1, b2) -> Integer.compare(b2.getWidth()*b2.getLength(), b1.getWidth()*b1.getLength()));
        for (Warehouse warehouse : warehouses) {
            //Phase 1: forced boxes
            for (Box b : forcedList) {
                if (warehouse.getBoxes().contains(b)) {
                    Truck forcedTruck = forcedBoxes.get(b);

                    //The forced truck must actually be assigned to this warehouse
                    if (!warehouse.getTrucks().contains(forcedTruck)){
                        unplaceable.add(b);
                        continue;
                    }
                    if (forcedTruck.canFit(b)) {
                        placeBox(warehouse, forcedTruck, b);
                    }
                    else {
                        unplaceable.add(b);
                    }
                }
            }
            //Phase 2: greedy placement of the remaining boxes.
            ArrayList<Box> toAdd = new ArrayList<>(warehouse.getBoxes());
            //Sort by biggest floor area taken up first; place biggest boxes first
            toAdd.sort((b1, b2) -> Integer.compare(b2.getWidth()*b2.getLength(), b1.getWidth()*b1.getLength()));
            for (Box b : toAdd) {
                //don't consider unshippable boxes
                if (!b.getShippable()) {
                    unplaceable.add(b);
                    continue;
                }
                if (unplaceable.contains(b)) {continue;}
                //find best truck based on which truck's available density is closest to the box's
                Truck bestTruck = null;
                double bestDifferential = 1000000;
                for (Truck t : warehouse.getTrucks()) {
                    if (t.canFit(b)) {
                        double curDiff = getBoxDensity(b) - getTargetDensity(t);
                        //note target density includes all free  space including a random 1x1, so true target is lower
                        //thus weight boxes under the density better (skew it to be lower)
                        if (curDiff <= 0) {
                            curDiff = curDiff*(-0.8);
                        }
                        if (curDiff < bestDifferential) {
                            bestDifferential = curDiff;
                            bestTruck = t;
                        }
                    }
                }
                if (bestTruck == null) { //doesnt fit in any truck
                    unplaceable.add(b);
                }
                else {
                    placeBox(warehouse, bestTruck, b);
                }
            }
        }
    }

    //place at first valid position found, which is at the back of the truck (work back forward)
    public void placeBox(Warehouse warehouse, Truck truck, Box box) {
        if (truck.addBox(box)) {
            warehouse.removeBox(box);
        }
        else {
            unplaceable.add(box);
        }
    }

    public void forceBox(Truck truck, Box box) {
        forcedBoxes.put(box, truck);
    }

    public int getUnplaceableCount() {
        return unplaceable.size();
    }

    public String moveBoxToWarehouse(String boxId, int warehouseId) {
        Warehouse dest = receiving.getWarehouse(warehouseId);

        if (dest == null) {
            return "Warehouse " + warehouseId + " not found.";
        }

        Warehouse srcWarehouse =
                receiving.findBoxWarehouse(boxId);

        Truck srcTruck =
                receiving.findBoxTruck(boxId);

        if (srcWarehouse == null && srcTruck == null) {
            return "Box " + boxId + " not found.";
        }

        Box box = srcWarehouse != null
                ? srcWarehouse.findBox(boxId)
                : srcTruck.findBox(boxId);

        int oldX = box.getX();
        int oldY = box.getY();

        // Remove from the original container.
        if (srcWarehouse != null) {
            srcWarehouse.removeBox(box);
        } else {
            srcTruck.removeBox(box);
        }

        // Try adding to the destination warehouse.
        if (!dest.addBox(box)) {

            // Restore original position if movement fails.
            if (srcWarehouse != null) {
                srcWarehouse.addBox(box, oldX, oldY);
            } else {
                srcTruck.addBox(box, oldX, oldY);
            }

            return "No room in the destination.";
        }

        return null;    }

    public String moveBoxToTruck(String boxId, String truckId) {
        Truck dest = receiving.findTruck(truckId);

        if (dest == null) {
            return "Truck " + truckId + " not found.";
        }

        Warehouse srcWarehouse =
                receiving.findBoxWarehouse(boxId);

        Truck srcTruck =
                receiving.findBoxTruck(boxId);

        if (srcWarehouse == null && srcTruck == null) {
            return "Box " + boxId + " not found.";
        }

        Box box = srcWarehouse != null
                ? srcWarehouse.findBox(boxId)
                : srcTruck.findBox(boxId);

        int oldX = box.getX();
        int oldY = box.getY();

        // Remove from the original container.
        if (srcWarehouse != null) {
            srcWarehouse.removeBox(box);
        } else {
            srcTruck.removeBox(box);
        }

        // Try adding to the destination truck.
        if (!dest.addBox(box)) {

            // Restore original position if movement fails.
            if (srcWarehouse != null) {
                srcWarehouse.addBox(box, oldX, oldY);
            } else {
                srcTruck.addBox(box, oldX, oldY);
            }

            return "Box does not fit in the destination truck.";
        }

        return null;
    }

    /*
     * Remaining density of a truck: remaining weight capacity divided by
     * remaining floor area. Returns 0 when the floor is completely full.
     *
     * @param t the truck
     * @return remaining density, or 0 if the floor is full
     */
    private double getTargetDensity(Truck t) {
        int remainingSpace = t.getWidth()*t.getLength();
        for (Box b : t.getBoxes()) {
            remainingSpace -= b.getLength()*b.getWidth();
        }

        if (remainingSpace <= 0){
            return 0;
        }
        return (t.getMaxWeight() - t.getTotalWeight()) / remainingSpace;
    }
    private double getBoxDensity(Box b) {
        return b.getWeight() / ((b.getLength())*(b.getWidth()));
    }
}
