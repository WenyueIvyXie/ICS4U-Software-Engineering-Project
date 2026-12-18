import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Stroke;
import java.awt.geom.Rectangle2D;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JFrame;
/**
 * Renders the current state of the warehouses held by the {@link ReceivingSystem} in one of three
 * modes: a summary view of all warehouses, a single warehouse view, or a
 * single truck view. Handles hit-testing for mouse clicks, hover tooltips,
 * and keeps the {@link ViewPanel} synchronized with the model.
 */
public class DisplaySystem {
    public enum Mode { SUMMARY, WAREHOUSE, TRUCK }

    /**
     * A clickable screen-space region.
     *
     * @param bounds    the screen-space rectangle
     * @param item      the innermost entity under the cursor (Box, Truck, or Warehouse)
     * @param container the owning warehouse or truck, returned by {@link #containerAt}
     */
    private record Hit(Rectangle2D bounds, Object item, Object container) {}
    private record Placement(Truck truck, double x, double y) {}
    private record TruckLayout(List<Placement> placements, double width, double height) {}

    /**
     * A model-to-screen transform: scale factor plus translation offsets.
     *
     * @param scale the pixels-per-model-unit scale
     * @param offsetX the screen-space x offset for model x = 0
     * @param offsetY the screen-space y offset for model y = 0
     */
    private record Viewport(double scale, double offsetX, double offsetY) {
        Rectangle2D rect(double x, double y, double width, double height) {
            return new Rectangle2D.Double(offsetX + x * scale, offsetY + y * scale, width * scale, height * scale);
        }
    }

    private static final double PADDING = 40;
    private static final double TRUCK_GAP = 20;
    private static final double WAREHOUSE_GAP = 50;
    private static final double HEAD_OFFSET = 5;
    private static final double HEAD_RATIO = 0.25;
    private static final float MIN_LABEL_FONT_SIZE = 4;
    public static final Color BACKGROUND_COLOR = Color.BLACK;
    private static final Color WAREHOUSE_COLOR = Color.GRAY;
    private static final Color TRUCK_COLOR = Color.LIGHT_GRAY;
    private static final Color[] BOX_PALETTE = {
        new Color(0xE8575A), new Color(0xF5C842), new Color(0x5CBF6E), new Color(0x4A90E2),
        new Color(0xF39A3D), new Color(0x9B6BD6), new Color(0x3CBFB4), new Color(0xEC7FB3)
    };
    private static final DecimalFormat NUMBER = new DecimalFormat("0.##");

    private final ReceivingSystem receiving;
    private final PlacementSystem placement;
    private final ArrayList<Warehouse> warehouses;
    private final Map<Character, Color> boxColors = new HashMap<>();
    private final List<Hit> hits = new ArrayList<>();
    private Warehouse selectedWarehouse;
    private Truck selectedTruck;
    private Mode mode = Mode.SUMMARY;
    private ViewPanel viewPanel;
    private double zoom = 1;

    /**
     * Creates a display system bound to the given receiving and placement
     * systems. Assigns colours to each known box type.
     *
     * @param receiving the receiving system providing the model data
     * @param placement the placement system used for movement operations
     */
    public DisplaySystem(ReceivingSystem receiving, PlacementSystem placement) {
        this.receiving = receiving;
        this.placement = placement;
        this.warehouses = receiving.getWarehouses();
        rebuildBoxColors(receiving.getTypes());
    }

    public ReceivingSystem getReceiving() { return receiving; }
    public PlacementSystem getPlacement() { return placement; }

    /**
     * Opens the main application window and starts displaying the scene.
     * Requests focus so keyboard pan/zoom controls work immediately.
     */
    public void start() {
        JFrame frame = new JFrame("Warehouse View");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(800, 600);
        frame.setLocationRelativeTo(null);
        frame.add(getViewPanel());
        frame.setVisible(true);
        viewPanel.requestFocusInWindow();
    }

    public ViewPanel getViewPanel() {
        if (viewPanel == null) {
            viewPanel = new ViewPanel(this);
        }
        return viewPanel;
    }

    /**
     * Rebuilds the box-type-to-colour map. Types beyond the built-in palette
     * are assigned generated HSB colours.
     *
     * @param types the box types to assign colours to
     */
    private void rebuildBoxColors(Map<Character, BoxType> types) {
        boxColors.clear();
        int i = 0;
        for (char typeId : types.keySet().stream().sorted().toList()) {
            Color c = i < BOX_PALETTE.length
                    ? BOX_PALETTE[i]
                    : Color.getHSBColor(((i - BOX_PALETTE.length) * 0.15f) % 1f, 0.7f, 0.9f);
            boxColors.put(typeId, c);
            i++;
        }
    }

    public Mode getMode() { return mode; }
    public int getSelectedWarehouseId() { return selectedWarehouse == null ? -1 : selectedWarehouse.getId(); }

    public void setZoom(double zoom) { this.zoom = zoom; }

    /** Requests a repaint of the view panel, if present. */
    public void refresh() {
        if (viewPanel != null) viewPanel.repaint();
    }

    /** Switches to summary mode (all warehouses). */
    public void displaySummary() {
        mode = Mode.SUMMARY;
        refresh();
    }

    /**
     * Switches to warehouse mode for the given warehouse.
     *
     * @param warehouseId the warehouse to view
     */
    public void displayWarehouse(int warehouseId) {
        selectedWarehouse = receiving.getWarehouse(warehouseId);
        mode = Mode.WAREHOUSE;
        refresh();
    }

    /**
     * Switches to truck mode for the given truck.
     *
     * @param truckId the truck to view
     */
    public void displayTruck(String truckId) {
        selectedTruck = receiving.findTruck(truckId);
        mode = Mode.TRUCK;
        refresh();
    }

    /**
     * Returns the topmost hit region containing the given screen-space point.
     *
     * @param x screen x
     * @param y screen y
     * @return the matching hit, or {@code null} if none
     */
    private Hit topHit(int x, int y) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            if (hits.get(i).bounds().contains(x, y)) return hits.get(i);
        }
        return null;
    }

    /**
     * @return the warehouse or truck whose clickable region contains (x, y),
     *         or {@code null} if the click was on empty space.
     */
    public Object containerAt(int x, int y) {
        Hit hit = topHit(x, y);
        return hit == null ? null : hit.container();
    }

    public List<String> hoverLines(int x, int y) {
        Hit hit = topHit(x, y);
        if (hit == null) return List.of();
        if (hit.item() instanceof Box b) {
            return List.of("Box ID: " + b.getId(), "Type: " + b.getTypeId(),
                    "Weight: " + NUMBER.format(b.getWeight()),
                    "Length: " + b.getLength() + "  Width: " + b.getWidth() + "  Height: " + b.getHeight(),
                    "Position: " + b.getX() + ", " + b.getY());
        }
        if (hit.item() instanceof Truck t) {
            return List.of("Truck ID: " + t.getTruckId(),
                    "Length: " + t.getLength() + "  Width: " + t.getWidth() + "  Height: " + t.getHeight(),
                    "Max weight: " + NUMBER.format(t.getMaxWeight()),
                    "Current weight: " + NUMBER.format(t.getTotalWeight()),
                    "Boxes: " + t.getBoxes().size());
        }
        Warehouse w = (Warehouse) hit.item();
        return List.of("Warehouse ID: " + w.getId(),
                "Length: " + w.getLength() + "  Width: " + w.getWidth(),
                "Boxes: " + w.getBoxes().size(), "Trucks: " + w.getTrucks().size());
    }

    /**
     * Draws the current mode's scene onto the given graphics context.
     * Also rebuilds internal hit regions used by {@link #containerAt} and
     * {@link #hoverLines}.
     *
     * @param panX horizontal pan offset in pixels
     * @param panY vertical pan offset in pixels
     */
    public void drawScene(Graphics2D g2, int panelWidth, int panelHeight, double panX, double panY) {
        hits.clear();
        if (mode == Mode.SUMMARY) {
            drawSummary(g2, panelWidth, panelHeight, panX, panY);
        } else if (mode == Mode.WAREHOUSE && selectedWarehouse != null) {
            TruckLayout layout = layoutTrucks(selectedWarehouse);
            Viewport vp = createViewport(panelWidth, panelHeight, panX, panY, layout.width(), layout.height());
            drawWarehouse(g2, selectedWarehouse, layout, vp, 0, 0);
        } else if (mode == Mode.TRUCK && selectedTruck != null) {
            double footprint = selectedTruck.getLength() + HEAD_OFFSET + selectedTruck.getLength() * HEAD_RATIO;
            Viewport vp = createViewport(panelWidth, panelHeight, panX, panY, footprint, selectedTruck.getWidth());
            drawTruck(g2, selectedTruck, vp, 0, 0);
        }
    }

    /**
     * Draws the summary view: every warehouse stacked vertically with its
     * trucks laid out beside it.
     */
    private void drawSummary(Graphics2D g2, int panelWidth, int panelHeight, double panX, double panY) {
        List<TruckLayout> layouts = new ArrayList<>();
        double totalHeight = 0;
        double maxWhLen = 0;
        double maxTruckAreaW = 0;
        for (int i = 0; i < warehouses.size(); i++) {
            Warehouse w = warehouses.get(i);
            TruckLayout layout = layoutTrucks(w);
            layouts.add(layout);
            totalHeight += layout.height() + (i > 0 ? WAREHOUSE_GAP : 0);
            maxWhLen = Math.max(maxWhLen, w.getLength());
            maxTruckAreaW = Math.max(maxTruckAreaW, layout.width() - w.getLength());
        }
        Viewport vp = createViewport(panelWidth, panelHeight, panX, panY, maxWhLen + maxTruckAreaW, totalHeight);
        double y = 0;
        for (int i = 0; i < warehouses.size(); i++) {
            Warehouse w = warehouses.get(i);
            drawWarehouse(g2, w, layouts.get(i), vp, maxWhLen - w.getLength(), y);
            y += layouts.get(i).height() + WAREHOUSE_GAP;
        }
    }

    /**
     * Splits a warehouse's trucks into rows that fit within the warehouse's
     * length. Trucks are grouped greedily; a new row is started when the next
     * truck would not fit on the current row.
     *
     * @param warehouse the warehouse whose trucks to arrange
     * @return a list of rows, each row being a list of trucks
     */
    private List<List<Truck>> splitIntoRows(Warehouse warehouse) {
        List<List<Truck>> rows = new ArrayList<>();
        double rowWidth = 0;
        for (Truck truck : warehouse.getTrucks()) {
            double footprint = truck.getLength() + HEAD_OFFSET + truck.getLength() * HEAD_RATIO;
            if (rows.isEmpty() || rowWidth + footprint > warehouse.getLength()) {
                rows.add(new ArrayList<>());
                rowWidth = 0;
            }
            rows.getLast().add(truck);
            rowWidth += footprint + TRUCK_GAP;
        }
        return rows;
    }

    /**
     * Lays out a warehouse's trucks in columns to the right of the warehouse
     * body. Each column contains one or more rows of trucks; when a new column
     * is needed (because a row would not fit vertically), it is placed to the
     * right of the previous column.
     *
     * @param warehouse the warehouse whose trucks to lay out
     * @return the layout (positions plus overall width and height)
     */
    private TruckLayout layoutTrucks(Warehouse warehouse) {
        List<Placement> placements = new ArrayList<>();
        double colX = warehouse.getLength() + TRUCK_GAP;
        double colW = 0;
        double y = 0;
        double totalH = warehouse.getWidth();
        for (List<Truck> row : splitIntoRows(warehouse)) {
            double rowH = 0;
            for (Truck t : row) rowH = Math.max(rowH, t.getWidth());
            if (y > 0 && y + rowH > warehouse.getWidth()) {
                colX += colW + TRUCK_GAP;
                colW = 0;
                y = 0;
            }
            double x = colX;
            for (Truck t : row) {
                double footprint = t.getLength() + HEAD_OFFSET + t.getLength() * HEAD_RATIO;
                placements.add(new Placement(t, x, y));
                x += footprint + TRUCK_GAP;
            }
            colW = Math.max(colW, x - TRUCK_GAP - colX);
            y += rowH + TRUCK_GAP;
            totalH = Math.max(totalH, y - TRUCK_GAP);
        }
        double totalW = placements.isEmpty() ? warehouse.getLength() : colX + colW;
        return new TruckLayout(placements, totalW, totalH);
    }

    /**
     * Builds a viewport that fits the given model dimensions into the panel
     * with {@link #PADDING} on all sides, scaled by the current {@link #zoom}
     * and translated by the given pan offsets.
     *
     * @param panelWidth panel width in pixels
     * @param panelHeight panel height in pixels
     * @param panX pan offset in pixels
     * @param panY pan offset in pixels
     * @param modelWidth model-space width to fit
     * @param modelHeight model-space height to fit
     * @return the computed viewport
     */
    private Viewport createViewport(int panelWidth, int panelHeight, double panX, double panY,
                                    double modelWidth, double modelHeight) {
        double scale = Math.min((panelWidth - 2 * PADDING) / modelWidth,
                (panelHeight - 2 * PADDING) / modelHeight) * zoom;
        return new Viewport(scale,
                panelWidth / 2.0 + panX - modelWidth * scale / 2,
                panelHeight / 2.0 + panY - modelHeight * scale / 2);
    }

    private void drawWarehouse(Graphics2D g2, Warehouse warehouse, TruckLayout layout,
                               Viewport vp, double originX, double originY) {
        Rectangle2D bounds = vp.rect(originX, originY, warehouse.getLength(), warehouse.getWidth());
        hits.add(new Hit(bounds, warehouse, warehouse));
        g2.setColor(WAREHOUSE_COLOR);
        g2.fill(bounds);
        drawBoxes(g2, warehouse.getBoxes(), warehouse, vp, originX, originY);
        for (Placement p : layout.placements()) {
            drawTruck(g2, p.truck(), vp, originX + p.x(), originY + p.y());
        }
    }

    private void drawTruck(Graphics2D g2, Truck truck, Viewport vp, double originX, double originY) {
        double headLen = truck.getLength() * HEAD_RATIO;
        double footprint = truck.getLength() + HEAD_OFFSET + headLen;
        hits.add(new Hit(vp.rect(originX, originY, footprint, truck.getWidth()), truck, truck));
        g2.setColor(TRUCK_COLOR);
        g2.fill(vp.rect(originX, originY, truck.getLength(), truck.getWidth()));
        drawBoxes(g2, truck.getBoxes(), truck, vp, originX, originY);
        g2.setColor(Color.GRAY);
        g2.fill(vp.rect(originX + truck.getLength() + HEAD_OFFSET, originY, headLen, truck.getWidth()));
    }

    private void drawBoxes(Graphics2D g2, List<Box> boxes, Object container, Viewport vp, double originX, double originY) {
        for (Box box : boxes) {
            Rectangle2D bounds = vp.rect(originX + box.getX(), originY + box.getY(),
                    box.getLength(), box.getWidth());
            hits.add(new Hit(bounds, box, container));
            g2.setColor(boxColors.getOrDefault(box.getTypeId(), Color.LIGHT_GRAY));
            g2.fill(bounds);
            Stroke oldStroke = g2.getStroke();
            g2.setStroke(new BasicStroke((float) (0.5 * vp.scale())));
            g2.setColor(Color.BLACK);
            g2.draw(bounds);
            g2.setStroke(oldStroke);
            drawLabel(g2, box, bounds, vp.scale());
        }
    }

    private void drawLabel(Graphics2D g2, Box box, Rectangle2D bounds, double scale) {
        float fontSize = (float) (Math.min(box.getLength(), box.getWidth()) * 0.6 * scale);
        if (fontSize < MIN_LABEL_FONT_SIZE) return;
        Font oldFont = g2.getFont();
        g2.setFont(oldFont.deriveFont(Font.BOLD, fontSize));
        FontMetrics m = g2.getFontMetrics();
        String label = String.valueOf(box.getTypeId());
        g2.drawString(label,
                (float) (bounds.getCenterX() - m.stringWidth(label) / 2.0),
                (float) (bounds.getCenterY() + (m.getAscent() - m.getDescent()) / 2.0));
        g2.setFont(oldFont);
    }
}
