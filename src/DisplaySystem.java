import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import javax.swing.*;

public class DisplaySystem {
    public enum Mode { SUMMARY, WAREHOUSE, TRUCK }
    public record HitTarget(Warehouse warehouse, Truck truck) {
        public boolean isTruck() { return truck != null; }
    }
    private record Hit(Rectangle2D bounds, Object target) {}
    private record BoxLocation(Box box, Warehouse warehouse, Truck truck) {}
    private record Viewport(double scale, double offsetX, double offsetY) {
        Rectangle2D rectangle(double x, double y, double width, double height) {
            return new Rectangle2D.Double(offsetX + x * scale, offsetY + y * scale, width * scale, height * scale);
        }
    }
    private record TruckLayout(ArrayList<ArrayList<ArrayList<Truck>>> columns, double width, double height) {}

    private static final double PADDING = 40.0;
    private static final double TRUCK_GAP = 20.0;
    private static final double TRUCK_HEAD_OFFSET = 5.0;
    private static final double WAREHOUSE_GAP = 50.0;

    private ArrayList<Warehouse> warehouses;
    private Map<Character, BoxType> boxTypes = new HashMap<>();
    private Warehouse selectedWarehouse;
    private Truck selectedTruck;
    private Mode mode = Mode.SUMMARY;
    private ViewPanel viewPanel;
    private final ArrayList<Hit> hits = new ArrayList<>();
    private double zoom = 1.0;

    public DisplaySystem() { this(new ArrayList<>()); }
    public DisplaySystem(ArrayList<Warehouse> whs) { this.warehouses = whs; }

    public void setWarehouse(ArrayList<Warehouse> whs) {
        warehouses = whs;
        selectedWarehouse = null;
        selectedTruck = null;
        mode = Mode.SUMMARY;
        hits.clear();
        if (viewPanel != null) viewPanel.refreshWarehouseCombo();
        refresh();
    }

    public void setBoxTypes(Map<Character, BoxType> types) {
        boxTypes = new HashMap<>(types);
        if (viewPanel != null) viewPanel.refreshBoxTypeCombo();
    }

    public void start() {
        JFrame frame = new JFrame("Warehouse View");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(800, 600);
        frame.setLocationRelativeTo(null);
        viewPanel = new ViewPanel(this);
        frame.add(viewPanel);
        frame.setVisible(true);
        viewPanel.requestFocusInWindow();
    }

    // --- State ---
    public Mode getMode() { return mode; }
    public int getSelectedWarehouseId() { return selectedWarehouse == null ? -1 : selectedWarehouse.getId(); }
    public ArrayList<Warehouse> getWarehouses() { return new ArrayList<>(warehouses); }
    public Map<Character, BoxType> getBoxTypes() { return Map.copyOf(boxTypes); }

    public void addBoxToWarehouse(int warehouseId, String boxId, char typeId, int weight) {
        if (boxId == null || boxId.isBlank()) {
            throw new IllegalArgumentException("Box ID is required.");
        }
        if (locateBox(boxId) != null) {
            throw new IllegalArgumentException("A box with ID " + boxId + " already exists.");
        }
        Warehouse warehouse = findWarehouse(warehouseId);
        if (warehouse == null) {
            throw new IllegalArgumentException("Warehouse " + warehouseId + " was not found.");
        }
        BoxType type = boxTypes.get(typeId);
        if (type == null) {
            throw new IllegalArgumentException("Box type " + typeId + " was not found.");
        }

        Box box = new Box(type, boxId, weight);
        int[] position = warehouse.findFirstFit(box);
        if (position == null) {
            throw new IllegalArgumentException("The box does not fit in warehouse " + warehouseId + ".");
        }
        box.setPosition(position[0], position[1]);
        if (!warehouse.addBox(box)) {
            throw new IllegalStateException("Could not add the box to warehouse " + warehouseId + ".");
        }
        refresh();
    }

    public void moveBox(String boxId, String destinationType, String destinationId) {
        if (boxId == null || boxId.isBlank()) {
            throw new IllegalArgumentException("Box ID is required.");
        }
        BoxLocation source = locateBox(boxId);
        if (source == null) {
            throw new IllegalArgumentException("Box " + boxId + " was not found.");
        }
        if (destinationId == null || destinationId.isBlank()) {
            throw new IllegalArgumentException("Destination ID is required.");
        }

        Warehouse destinationWarehouse = null;
        Truck destinationTruck = null;
        int[] position;
        if ("Warehouse".equals(destinationType)) {
            int warehouseId;
            try {
                warehouseId = Integer.parseInt(destinationId);
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Warehouse ID must be a number.", ex);
            }
            destinationWarehouse = findWarehouse(warehouseId);
            if (destinationWarehouse == null) {
                throw new IllegalArgumentException("Warehouse " + warehouseId + " was not found.");
            }
            position = destinationWarehouse.findFirstFit(
                    source.box(), source.warehouse() == destinationWarehouse ? source.box() : null);
        } else if ("Truck".equals(destinationType)) {
            destinationTruck = findTruck(destinationId);
            if (destinationTruck == null) {
                throw new IllegalArgumentException("Truck " + destinationId + " was not found.");
            }
            position = destinationTruck.findFirstFit(
                    source.box(), source.truck() == destinationTruck ? source.box() : null);
        } else {
            throw new IllegalArgumentException("Unsupported destination type.");
        }
        if (position == null) {
            throw new IllegalArgumentException("The box does not fit in the selected destination.");
        }

        int oldX = source.box().getXPos();
        int oldY = source.box().getYPos();
        removeBox(source);
        source.box().setPosition(position[0], position[1]);
        boolean added = destinationWarehouse != null
                ? destinationWarehouse.addBox(source.box())
                : destinationTruck.addBox(source.box(), position[0], position[1]);
        if (!added) {
            source.box().setPosition(oldX, oldY);
            restoreBox(source);
            throw new IllegalStateException("The box could not be moved; its original location was restored.");
        }
        refresh();
    }

    private Warehouse findWarehouse(int id) {
        for (Warehouse warehouse : warehouses) {
            if (warehouse.getId() == id) return warehouse;
        }
        return null;
    }

    private Truck findTruck(String id) {
        for (Warehouse warehouse : warehouses) {
            Truck truck = warehouse.findTruck(id);
            if (truck != null) return truck;
        }
        return null;
    }

    private BoxLocation locateBox(String id) {
        for (Warehouse warehouse : warehouses) {
            Box warehouseBox = warehouse.findBox(id);
            if (warehouseBox != null) return new BoxLocation(warehouseBox, warehouse, null);
            for (Truck truck : warehouse.getTrucks()) {
                for (Box box : truck.getBoxesOnTruck()) {
                    if (box.getBoxId().equals(id)) return new BoxLocation(box, null, truck);
                }
            }
        }
        return null;
    }

    private void removeBox(BoxLocation location) {
        if (location.warehouse() != null) {
            location.warehouse().removeBox(location.box());
        } else {
            location.truck().removeBox(location.box());
        }
    }

    private void restoreBox(BoxLocation location) {
        if (location.warehouse() != null) {
            location.warehouse().addBox(location.box());
        } else {
            location.truck().addBox(location.box(), location.box().getXPos(), location.box().getYPos());
        }
    }

    public void setZoom(double zoom) {
        if (!Double.isFinite(zoom) || zoom <= 0) {
            throw new IllegalArgumentException("Zoom must be finite and positive.");
        }
        this.zoom = zoom;
    }

    public void displaySummary() {
        mode = Mode.SUMMARY;
        refresh();
    }

    public void displayWarehouse(int warehouseId) {
        for (Warehouse wh : warehouses) {
            if (wh.getId() == warehouseId) {
                selectedWarehouse = wh;
                mode = Mode.WAREHOUSE;
                refresh();
                return;
            }
        }
    }

    public void displayTruck(String truckId) {
        for (Warehouse wh : warehouses) {
            Truck t = wh.findTruck(truckId);
            if (t != null) {
                selectedTruck = t;
                mode = Mode.TRUCK;
                refresh();
                return;
            }
        }
    }

    private void refresh() { if (viewPanel != null) viewPanel.repaint(); }

    // --- Hit testing (topmost drawn wins) ---
    public HitTarget hitTest(int x, int y) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (h.bounds().contains(x, y)) {
                if (h.target() instanceof Truck tr) return new HitTarget(null, tr);
                return new HitTarget((Warehouse) h.target(), null);
            }
        }
        return null;
    }

    // --- Rendering entry ---
    public void drawScene(Graphics2D g2, int pw, int ph, double panX, double panY) {
        hits.clear();
        if (pw <= 0 || ph <= 0) return;
        if (mode == Mode.SUMMARY) {
            drawSummary(g2, pw, ph, panX, panY, zoom);
        } else if (mode == Mode.WAREHOUSE && selectedWarehouse != null) {
            drawWarehouseView(g2, selectedWarehouse, pw, ph, panX, panY, zoom);
        } else if (mode == Mode.TRUCK && selectedTruck != null) {
            drawTruckView(g2, selectedTruck, pw, ph, panX, panY, zoom);
        }
    }

    private void drawTruckView(Graphics2D g2, Truck truck, int pw, int ph, double px, double py, double zoom) {
        Viewport viewport = createViewport(pw, ph, px, py, truckFootprint(truck), truck.getWidth(), zoom);
        drawTruck(g2, truck, viewport, 0, 0);
    }

    private void drawWarehouseView(Graphics2D g2, Warehouse wh, int pw, int ph, double px, double py, double zoom) {
        TruckLayout layout = truckLayout(wh);
        Viewport viewport = createViewport(pw, ph, px, py, layout.width(), layout.height(), zoom);
        drawWarehouseLayout(g2, wh, layout, viewport, 0, 0);
    }

    private void drawSummary(Graphics2D g2, int pw, int ph, double px, double py, double zoom) {
        if (warehouses.isEmpty()) return;

        double totalH = -WAREHOUSE_GAP, maxWarehouseWidth = 0, maxTruckAreaWidth = 0;
        ArrayList<TruckLayout> layouts = new ArrayList<>();
        for (Warehouse wh : warehouses) {
            TruckLayout layout = truckLayout(wh);
            layouts.add(layout);
            totalH += layout.height() + WAREHOUSE_GAP;
            maxWarehouseWidth = Math.max(maxWarehouseWidth, wh.getLength());
            maxTruckAreaWidth = Math.max(maxTruckAreaWidth, layout.width() - wh.getLength());
        }
        double maxW = maxWarehouseWidth + maxTruckAreaWidth;

        Viewport viewport = createViewport(pw, ph, px, py, maxW, totalH, zoom);

        double cursorY = 0;
        for (int i = 0; i < warehouses.size(); i++) {
            Warehouse wh = warehouses.get(i);
            TruckLayout layout = layouts.get(i);
            drawWarehouseLayout(g2, wh, layout, viewport, maxWarehouseWidth - wh.getLength(), cursorY);
            cursorY += layout.height() + WAREHOUSE_GAP;
        }
    }

    // --- Layout ---
    private double truckHeadLength(Truck truck) { return truck.getLength() / 3.0; }

    private double truckFootprint(Truck truck) {
        return truck.getLength() + TRUCK_HEAD_OFFSET + truckHeadLength(truck);
    }

    private double rowWidth(ArrayList<Truck> row) {
        double width = TRUCK_GAP * (row.size() - 1);
        for (Truck truck : row) width += truckFootprint(truck);
        return width;
    }

    private double rowHeight(ArrayList<Truck> row) {
        double height = 0;
        for (Truck truck : row) height = Math.max(height, truck.getWidth());
        return height;
    }

    private double columnWidth(ArrayList<ArrayList<Truck>> column) {
        double width = 0;
        for (ArrayList<Truck> row : column) width = Math.max(width, rowWidth(row));
        return width;
    }

    private double columnHeight(ArrayList<ArrayList<Truck>> column) {
        double height = TRUCK_GAP * (column.size() - 1);
        for (ArrayList<Truck> row : column) height += rowHeight(row);
        return height;
    }

    private ArrayList<ArrayList<Truck>> truckRows(Warehouse wh) {
        ArrayList<ArrayList<Truck>> rows = new ArrayList<>();
        ArrayList<Truck> row = new ArrayList<>();
        for (Truck truck : wh.getTrucks()) {
            if (!row.isEmpty() && rowWidth(row) + TRUCK_GAP + truckFootprint(truck) > wh.getLength()) {
                rows.add(row);
                row = new ArrayList<>();
            }
            row.add(truck);
        }
        if (!row.isEmpty()) rows.add(row);
        return rows;
    }

    // Rows are stacked into columns; a new column starts when the stack would exceed the warehouse width.
    private TruckLayout truckLayout(Warehouse wh) {
        ArrayList<ArrayList<ArrayList<Truck>>> columns = new ArrayList<>();
        ArrayList<ArrayList<Truck>> column = new ArrayList<>();
        for (ArrayList<Truck> row : truckRows(wh)) {
            column.add(row);
            if (column.size() > 1 && columnHeight(column) > wh.getWidth()) {
                column.remove(row);
                columns.add(column);
                column = new ArrayList<>();
                column.add(row);
            }
        }
        if (!column.isEmpty()) columns.add(column);

        double totalColumnsWidth = TRUCK_GAP * (columns.size() - 1);
        double maxColumnHeight = 0;
        for (ArrayList<ArrayList<Truck>> c : columns) {
            totalColumnsWidth += columnWidth(c);
            maxColumnHeight = Math.max(maxColumnHeight, columnHeight(c));
        }

        double width = wh.getLength() + (columns.isEmpty() ? 0 : TRUCK_GAP + totalColumnsWidth);
        return new TruckLayout(columns, width, Math.max(wh.getWidth(), maxColumnHeight));
    }

    // --- Drawing ---
    private void drawWarehouseLayout(Graphics2D g2, Warehouse wh, TruckLayout layout,
                                     Viewport viewport, double originX, double originY) {
        g2.setColor(DisplayConst.warehouseColor);
        Rectangle2D warehouseBounds = viewport.rectangle(originX, originY, wh.getLength(), wh.getWidth());
        g2.fill(warehouseBounds);
        hits.add(new Hit(warehouseBounds, wh));
        for (Box box : wh.getBoxes()) {
            drawBox(g2, box, viewport, originX, originY);
        }

        double columnX = wh.getLength() + TRUCK_GAP;
        for (ArrayList<ArrayList<Truck>> column : layout.columns()) {
            double y = 0;
            for (ArrayList<Truck> row : column) {
                double x = columnX;
                for (Truck truck : row) {
                    drawTruck(g2, truck, viewport, originX + x, originY + y);
                    hits.add(new Hit(viewport.rectangle(originX + x, originY + y,
                            truckFootprint(truck), truck.getWidth()), truck));
                    x += truckFootprint(truck) + TRUCK_GAP;
                }
                y += rowHeight(row) + TRUCK_GAP;
            }
            columnX += columnWidth(column) + TRUCK_GAP;
        }
    }

    private void drawTruck(Graphics2D g2, Truck truck, Viewport viewport, double originX, double originY) {
        g2.setColor(DisplayConst.truckColor);
        g2.fill(viewport.rectangle(originX, originY, truck.getLength(), truck.getWidth()));
        for (Box box : truck.getBoxesOnTruck()) {
            drawBox(g2, box, viewport, originX, originY);
        }
        g2.setColor(Color.GRAY);
        g2.fill(viewport.rectangle(originX + truck.getLength() + TRUCK_HEAD_OFFSET,
                originY, truckHeadLength(truck), truck.getWidth()));
    }

    private void drawBox(Graphics2D g2, Box box, Viewport viewport, double originX, double originY) {
        double len = box.getLength(), wid = box.getWidth();
        Rectangle2D r = viewport.rectangle(originX + box.getXPos(), originY + box.getYPos(), len, wid);

        g2.setColor(DisplayConst.boxColors.getOrDefault(box.getBoxType(), Color.PINK));
        g2.fill(r);
        Stroke oldStroke = g2.getStroke();
        g2.setStroke(new BasicStroke((float) (0.5 * viewport.scale())));
        g2.setColor(Color.BLACK);
        g2.draw(r);
        g2.setStroke(oldStroke);

        // centered label
        String s = String.valueOf(box.getBoxType());
        Font old = g2.getFont();
        g2.setFont(old.deriveFont(Font.BOLD, (float) (Math.max(1.0, Math.min(len, wid) * 0.6) * viewport.scale())));
        FontMetrics fm = g2.getFontMetrics();
        float tx = (float) (r.getCenterX() - fm.stringWidth(s) / 2.0);
        float ty = (float) (r.getCenterY() + (fm.getAscent() - fm.getDescent()) / 2.0);
        g2.drawString(s, tx, ty);
        g2.setFont(old);
    }

    // --- Scale logic ---
    private Viewport createViewport(int panelW, int panelH, double panX, double panY,
                                    double modelW, double modelH, double zoom) {
        double scale = Math.min((panelW - 2 * PADDING) / modelW, (panelH - 2 * PADDING) / modelH) * zoom;
        if (!Double.isFinite(scale) || scale <= 0) scale = 0.001;
        return new Viewport(scale,
                panelW / 2.0 + panX - modelW * scale / 2.0,
                panelH / 2.0 + panY - modelH * scale / 2.0);
    }
}