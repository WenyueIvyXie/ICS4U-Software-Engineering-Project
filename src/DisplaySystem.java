import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import javax.swing.*;

/**
 * Top-level display system for visualization
 * 
 * <p> A {@code DisplaySystem} owns the model ({@code Warhouse} list, current selection) 
 * and the rendering pipeline. It supports three display modes</p>
 * <ul>
 *     <li>{@link Mode#SUMMARY}     - every warehouse side-by-side, each with its own trucks;</\li> 
 *     <li>{@link Mode#WAREHOUSE}   - a single warehouse with its trucks</li>
 *     <li>{@linkk Mode#Truck}      - a single truck with its loaded boxes</li>
 * </ul>
 * 
 * <p>Each call to {@link #drawScene} both draws the scene and records hit targets;
 *  * these are consumed by {@link #hitTest} to translate a click into a
 *  * {@link HitTarget}. Hit targets are stored in logical (component) coordinates so
 *  * they stay aligned with the visuals even on HiDPI displays.</p>
 */
public class DisplaySystem {
    public enum Mode { SUMMARY, WAREHOUSE, TRUCK }

    /**
     * Result of hit-testing a click.
     *
     * @param warehouse the warehouse under the click, or {@code null} if a truck was hit
     * @param truck     the truck under the click, or {@code null} if a warehouse wa hit
     */
    public record HitTarget(Warehouse warehouse, Truck truck) {
        public boolean isTruck() { return truck != null; }
    }

    /** Internal hit entry: a logical-space rectangle paired with its model target. */
    private record Hit(Rectangle2D bounds, Object target) {}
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
    private Warehouse selectedWarehouse;
    private Truck selectedTruck;
    private Mode mode = Mode.SUMMARY;
    private ViewPanel viewPanel;
    private final ArrayList<Hit> hits = new ArrayList<>();
    private double zoom = 1.0;

<<<<<<< HEAD
    public DisplaySystem() { this(new ArrayList<>()); }
    public DisplaySystem(ArrayList<Warehouse> whs) { this.warehouses = whs; }

    public void setWarehouse(ArrayList<Warehouse> whs) {
        warehouses = whs;
        selectedWarehouse = null;
        selectedTruck = null;
        mode = Mode.SUMMARY;
        hits.clear();
        refresh();
    }
=======
    /** Transform paintComponent stared with scaled on HiDPI. */
    private AffineTransform tInit = new AffineTransform();

    public DisplaySystem()                              { this.warehouses = new ArrayList<>(); }
    public DisplaySystem(ArrayList<Warehouse> whs)      { this.warehouses = whs; }
    public void setWarehouse(ArrayList<Warehouse> whs) {this.warehouses = whs;}
>>>>>>> 81548c4ac142f9c416f8c52d825d36349d068f64

    /** Creates and shows the Swing window, then begins rendering. */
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

    public void setZoom(double zoom) {
        if (Double.isFinite(zoom) && zoom > 0) this.zoom = zoom;
    }
    public ArrayList<Warehouse> getWarehouses(){return this.warehouses;}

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

    /**
     * Tests a click position against the hit targets from the most recent {@Link #drawScene} pass.
     *
     * @param x horizontal click coordinate in logical panel pixels
     * @param y vertical click coordinate in logical panel pixels
     * @return the matching {@link HitTarget}, or {@code null} if the click hit empty space
     */
    public HitTarget hitTest(int x, int y) {
        // Walk backwards so the topmost drawn primitive wins.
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

    /**
     * Renders one frame of the scene for the current mode.
     *
     * @param g2
     * @param pw panel width in logical pixels
     * @param ph panel height in logical pixels
     * @param panX horizontal pan offset applied to the fitted scene
     * @param panY vertical pan offset applied to the fitted scene
     */
    public void drawScene(Graphics2D g2, int pw, int ph, double panX, double panY) {
        hits.clear();
        if (pw <= 0 || ph <= 0) return;
<<<<<<< HEAD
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
=======
        // Capture the outer transform (HiDPI scale) so registerHit can stripe it later.
        tInit = g2.getTransform();

        switch (mode) {
            case SUMMARY   -> drawSummary(g2, pw, ph, panX, panY);
            case WAREHOUSE -> { if (selectedWarehouse != null) drawWarehouseView(g2, selectedWarehouse, pw, ph, panX, panY); }
            case TRUCK     -> { if (selectedTruck     != null) drawTruckView    (g2, selectedTruck,     pw, ph, panX, panY); }
        }
    }

    private void drawTruckView(Graphics2D g2, Truck truck, int pw, int ph, double px, double py) {
        AffineTransform saved = g2.getTransform();
        applyFitTransform(g2, pw, ph, px, py,
                truck.getLength(),
                truck.getWidth());
        drawTruck(g2, truck);
        registerHit(g2, truck.getLength(), truck.getWidth(), truck);
        g2.setTransform(saved);
    }

    private void drawWarehouseView(Graphics2D g2, Warehouse wh, int pw, int ph, double px, double py) {
        // Fir using the combined bounds of the warehouse and its truck row below it
        double[] tb = truckRowBounds(wh);
        AffineTransform saved = g2.getTransform();
        applyFitTransform(g2, pw, ph, px, py, Math.max(wh.getLength(), tb[0]), tb[1]);

        drawWarehouse(g2, wh);
        for (Box b : wh.getBoxes()) drawBox(g2, b);

        // Draw the truck row below the warehouse, one gap apart
        double x = 0, y = wh.getWidth() + TRUCK_GAP;
        for (Truck t : wh.getTrucks()) {
            AffineTransform s = g2.getTransform();
            g2.translate(x, y);
            drawTruck(g2, t);
            registerHit(g2, t.getLength(), t.getWidth(), t);
            g2.setTransform(s);
            x += t.getLength() + TRUCK_GAP;
        }
        g2.setTransform(saved);
>>>>>>> 81548c4ac142f9c416f8c52d825d36349d068f64
    }

    private void drawSummary(Graphics2D g2, int pw, int ph, double px, double py, double zoom) {
        if (warehouses.isEmpty()) return;
<<<<<<< HEAD

        double totalH = -WAREHOUSE_GAP, maxWarehouseWidth = 0, maxTruckAreaWidth = 0;
        ArrayList<TruckLayout> layouts = new ArrayList<>();
=======
        //First pass: total width and tallest colume across all warehouses.
        double totalW = 0, maxH = 0;
>>>>>>> 81548c4ac142f9c416f8c52d825d36349d068f64
        for (Warehouse wh : warehouses) {
            TruckLayout layout = truckLayout(wh);
            layouts.add(layout);
            totalH += layout.height() + WAREHOUSE_GAP;
            maxWarehouseWidth = Math.max(maxWarehouseWidth, wh.getLength());
            maxTruckAreaWidth = Math.max(maxTruckAreaWidth, layout.width() - wh.getLength());
        }
        double maxW = maxWarehouseWidth + maxTruckAreaWidth;

        Viewport viewport = createViewport(pw, ph, px, py, maxW, totalH, zoom);

<<<<<<< HEAD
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
=======
        //Second pass: draw each warehouse at its own horizontal offset.
        double cursorX = 0;
        for (Warehouse wh : warehouses) {
            AffineTransform sW = g2.getTransform();
            g2.translate(cursorX, 0);

            drawWarehouse(g2, wh);
            registerHit(g2, wh.getLength(), wh.getWidth(), wh);
            for (Box b : wh.getBoxes()) drawBox(g2, b);
>>>>>>> 81548c4ac142f9c416f8c52d825d36349d068f64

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

<<<<<<< HEAD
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
=======
    // --- Primitives ---

    /**
     * Returns {width, height} of a warehouse's truck row.
     * Width is the sum of truck lengths plus gaps
     * Height is the larger of the warehouse width and the truck row's bottom edge.
     */
    private double[] truckRowBounds(Warehouse wh) {
        double w = 0, h = wh.getWidth();
        for (Truck t : wh.getTrucks()) {
            w += t.getLength() + TRUCK_GAP;
            h = Math.max(h, wh.getWidth() + TRUCK_GAP + t.getWidth());
>>>>>>> 81548c4ac142f9c416f8c52d825d36349d068f64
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

<<<<<<< HEAD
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
=======
    /** Draws a truck (origin at top-left) and its loaded boxes. */
    private void drawTruck(Graphics2D g2, Truck truck) {
        Rectangle2D r = new Rectangle2D.Double(0, 0, truck.getLength(), truck.getWidth());
>>>>>>> 81548c4ac142f9c416f8c52d825d36349d068f64
        g2.setColor(DisplayConst.truckColor);
        g2.fill(viewport.rectangle(originX, originY, truck.getLength(), truck.getWidth()));
        for (Box box : truck.getBoxesOnTruck()) {
            drawBox(g2, box, viewport, originX, originY);
        }
        g2.setColor(Color.GRAY);
        g2.fill(viewport.rectangle(originX + truck.getLength() + TRUCK_HEAD_OFFSET,
                originY, truckHeadLength(truck), truck.getWidth()));
    }

<<<<<<< HEAD
    private void drawBox(Graphics2D g2, Box box, Viewport viewport, double originX, double originY) {
=======
    /** Draws a box at its stored position, filled by type(centered). */
    private void drawBox(Graphics2D g2, Box box) {
        double x = box.getXPos(), y = box.getYPos();
>>>>>>> 81548c4ac142f9c416f8c52d825d36349d068f64
        double len = box.getLength(), wid = box.getWidth();
        Rectangle2D r = viewport.rectangle(originX + box.getXPos(), originY + box.getYPos(), len, wid);

        g2.setColor(DisplayConst.boxColors.getOrDefault(box.getBoxType(), Color.PINK));
        g2.fill(r);
        Stroke oldStroke = g2.getStroke();
        g2.setStroke(new BasicStroke((float) (0.5 * viewport.scale())));
        g2.setColor(Color.BLACK);
        g2.draw(r);
        g2.setStroke(oldStroke);

<<<<<<< HEAD
        // centered label
=======
        //Scale the label font with the smaller box dimension so it fits.
>>>>>>> 81548c4ac142f9c416f8c52d825d36349d068f64
        String s = String.valueOf(box.getBoxType());
        Font old = g2.getFont();
        g2.setFont(old.deriveFont(Font.BOLD, (float) (Math.max(1.0, Math.min(len, wid) * 0.6) * viewport.scale())));
        FontMetrics fm = g2.getFontMetrics();
        float tx = (float) (r.getCenterX() - fm.stringWidth(s) / 2.0);
        float ty = (float) (r.getCenterY() + (fm.getAscent() - fm.getDescent()) / 2.0);
        g2.drawString(s, tx, ty);
        g2.setFont(old);
    }

<<<<<<< HEAD
    // --- Scale logic ---
    private Viewport createViewport(int panelW, int panelH, double panX, double panY,
                                    double modelW, double modelH, double zoom) {
        double scale = Math.min((panelW - 2 * PADDING) / modelW, (panelH - 2 * PADDING) / modelH) * zoom;
        if (!Double.isFinite(scale) || scale <= 0) scale = 0.001;
        return new Viewport(scale,
                panelW / 2.0 + panX - modelW * scale / 2.0,
                panelH / 2.0 + panY - modelH * scale / 2.0);
=======
    /** Draws a warehouse (origin at top-left). */
    private void drawWarehouse(Graphics2D g2, Warehouse wh) {
        Rectangle2D r = new Rectangle2D.Double(0, 0, wh.getLength(), wh.getWidth());
        g2.setColor(DisplayConst.warehouseColor);
        g2.fill(r);
        g2.setColor(DisplayConst.warehouseOutlineColor);
        g2.draw(r);
    }

    /**
     * Registers a rectangle (in current model space) as a click target.
     *
     * The transformed used is (Init⁻¹ · current), i.e. the outer HiDPI scale is
     * stripped, so stored bounds are in logical coordinates and match
     * MouseEvent.getX/getY.
     * */
    private void registerHit(Graphics2D g2, double modelW, double modelH, Object target) {
        try {
            AffineTransform logical = new AffineTransform(tInit);
            logical.invert();
            logical.concatenate(g2.getTransform());

            Shape shape = logical.createTransformedShape(
                    new Rectangle2D.Double(0, 0, modelW, modelH));
            hits.add(new Hit(shape.getBounds2D(), target));
        } catch (NoninvertibleTransformException e) {
        }
    }

    // --- Scale logic ---

    /**
     * Concatenates a transform onto {@code g2} that fits a {@code modelW x modelH}
     * rectangle (centred on model origin) into the panel with {@link #PADDING}
     * margin, then shifts it by {@code (panX, panY}.
     */
    private void applyFitTransform(Graphics2D g2, int panelW, int panelH,
                                   double panX, double panY,
                                   double modelW, double modelH) {
        if (modelW <= 0 || modelH <= 0) return;
        double scale = Math.min(
                (panelW - 2 * PADDING) / modelW,
                (panelH - 2 * PADDING) / modelH);
        if (scale <= 0 || !Double.isFinite(scale)) scale = 0.001;

        g2.translate(panelW / 2.0 + panX, panelH / 2.0 + panY);
        g2.scale(scale, scale);
        g2.translate(-modelW / 2.0, -modelH / 2.0);
>>>>>>> 81548c4ac142f9c416f8c52d825d36349d068f64
    }
}