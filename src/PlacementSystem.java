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
    private ArrayList<Warehouse> warehouses;
    private HashMap<Box, Truck> forcedBoxes;
    private HashSet<Box> unplaceable;
    private ReceivingSystem receiving;

    public PlacementSystem(ReceivingSystem receiving) {
        this.receiving = receiving;
        this.warehouses = receiving.getWarehouses();
        this.forcedBoxes = new HashMap<>();
        this.unplaceable = new HashSet<>();
    }

    public void placeBoxes() {
        unplaceable.clear();
        ArrayList<Box> forcedList = new ArrayList<>(forcedBoxes.keySet());
        forcedList.sort((b1, b2) -> Integer.compare(b2.getWidth()*b2.getLength(), b1.getWidth()*b1.getLength()));
        for (Warehouse warehouse : warehouses) {
            //First check what boxes must be placed in certain trucks
            for (Box b : forcedList) {
                if (warehouse.getBoxes().contains(b)) {
                    Truck forcedTruck = forcedBoxes.get(b);
                    if (forcedTruck.canFit(b)) {
                        placeBox(warehouse, forcedTruck, b);
                    }
                    else {
                        unplaceable.add(b);
                    }
                }
            }
            //now place other boxes in a greedy algorithm
            ArrayList<Box> toAdd = new ArrayList<>(warehouse.getBoxes());
            //Sort by biggest floor area taken up first; place biggest boxes first
            toAdd.sort((b1, b2) -> Integer.compare(b2.getWidth()*b2.getLength(), b1.getWidth()*b1.getLength()));
            for (Box b : toAdd) {
                //dont consider unshippable boxes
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
        return move(boxId, receiving.getWarehouse(warehouseId), "Warehouse " + warehouseId + " not found.");
    }

    public String moveBoxToTruck(String boxId, String truckId) {
        return move(boxId, receiving.findTruck(truckId), "Truck " + truckId + " not found.");
    }

    private String move(String boxId, Warehouse dest, String missingMsg) {
        Warehouse src = receiving.findBoxOwner(boxId);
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

    private double getTargetDensity(Truck t) {
        int remainingSpace = t.getWidth()*t.getLength();
        for (Box b : t.getBoxes()) {
            remainingSpace -= b.getLength()*b.getWidth();
        }
        return (t.getMaxWeight() - t.getTotalWeight()) / remainingSpace;
    }
    private double getBoxDensity(Box b) {
        return ((double) b.getWeight()) / ((b.getLength())*(b.getWidth()));
    }
}
