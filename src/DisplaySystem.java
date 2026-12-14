import java.awt.*;
import java.awt.geom.*;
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

    private static final double PADDING       = 40.0;
    private static final double TRUCK_GAP     = 20.0;
    private static final double WAREHOUSE_GAP = 50.0;

    private ArrayList<Warehouse> warehouses;
    private Warehouse selectedWarehouse;
    private Truck     selectedTruck;
    private Mode      mode = Mode.SUMMARY;
    private ViewPanel viewPanel;
    private final ArrayList<Hit> hits = new ArrayList<>();

    /** Transform paintComponent stared with scaled on HiDPI. */
    private AffineTransform tInit = new AffineTransform();

    public DisplaySystem()                              { this.warehouses = new ArrayList<>(); }
    public DisplaySystem(ArrayList<Warehouse> whs)      { this.warehouses = whs; }
    public void setWarehouse(ArrayList<Warehouse> whs) {this.warehouses = whs;}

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
    public int  getSelectedWarehouseId() {
        return selectedWarehouse == null ? -1 : selectedWarehouse.getId();
    }
    public ArrayList<Warehouse> getWarehouses(){return this.warehouses;}

    public void displaySummary() {
        mode = Mode.SUMMARY;
        refresh();
    }

    public void displayWarehouse(int warehouseId) {
        Warehouse wh = findWarehouse(warehouseId);
        if (wh == null) return;
        selectedWarehouse = wh;
        mode = Mode.WAREHOUSE;
        refresh();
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

    private Warehouse findWarehouse(int id) {
        for (Warehouse wh : warehouses) if (wh.getId() == id) return wh;
        return null;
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
                return h.target() instanceof Truck tr
                        ? new HitTarget(null, tr)
                        : new HitTarget((Warehouse) h.target(), null);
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
    }

    private void drawSummary(Graphics2D g2, int pw, int ph, double px, double py) {
        if (warehouses.isEmpty()) return;
        //First pass: total width and tallest colume across all warehouses.
        double totalW = 0, maxH = 0;
        for (Warehouse wh : warehouses) {
            double[] tb = truckRowBounds(wh);
            totalW += Math.max(wh.getLength(), tb[0]) + WAREHOUSE_GAP;
            maxH   = Math.max(maxH, tb[1]);
        }
        totalW -= WAREHOUSE_GAP;

        AffineTransform saved = g2.getTransform();
        applyFitTransform(g2, pw, ph, px, py, totalW, maxH);

        //Second pass: draw each warehouse at its own horizontal offset.
        double cursorX = 0;
        for (Warehouse wh : warehouses) {
            AffineTransform sW = g2.getTransform();
            g2.translate(cursorX, 0);

            drawWarehouse(g2, wh);
            registerHit(g2, wh.getLength(), wh.getWidth(), wh);
            for (Box b : wh.getBoxes()) drawBox(g2, b);

            double x = 0, y = wh.getWidth() + TRUCK_GAP;
            for (Truck t : wh.getTrucks()) {
                AffineTransform s = g2.getTransform();
                g2.translate(x, y);
                drawTruck(g2, t);
                registerHit(g2, t.getLength(), t.getWidth(), t);
                g2.setTransform(s);
                x += t.getLength() + TRUCK_GAP;
            }

            g2.setTransform(sW);
            cursorX += Math.max(wh.getLength(), truckRowBounds(wh)[0]) + WAREHOUSE_GAP;
        }
        g2.setTransform(saved);
    }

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
        }
        if (w > 0) w -= TRUCK_GAP;
        return new double[]{ w, h };
    }

    /** Draws a truck (origin at top-left) and its loaded boxes. */
    private void drawTruck(Graphics2D g2, Truck truck) {
        Rectangle2D r = new Rectangle2D.Double(0, 0, truck.getLength(), truck.getWidth());
        g2.setColor(DisplayConst.truckColor);
        g2.fill(r);
        g2.setColor(Color.DARK_GRAY);
        g2.draw(r);
        for (Box box : truck.getBoxesOnTruck()) drawBox(g2, box);
    }

    /** Draws a box at its stored position, filled by type(centered). */
    private void drawBox(Graphics2D g2, Box box) {
        double x = box.getXPos(), y = box.getYPos();
        double len = box.getLength(), wid = box.getWidth();
        Rectangle2D r = new Rectangle2D.Double(x, y, len, wid);
        g2.setColor(DisplayConst.boxColors.getOrDefault(box.getBoxType(), Color.PINK));
        g2.fill(r);
        g2.setColor(Color.BLACK);
        g2.draw(r);

        //Scale the label font with the smaller box dimension so it fits.
        String s = String.valueOf(box.getBoxType());
        float fs = (float) Math.max(1.0, Math.min(len, wid) * 0.6);
        java.awt.Font old = g2.getFont();
        g2.setFont(old.deriveFont(java.awt.Font.BOLD, fs));
        java.awt.FontMetrics fm = g2.getFontMetrics();
        float tx = (float) (x + (len - fm.stringWidth(s)) / 2.0);
        float ty = (float) (y + (wid + fm.getAscent() - fm.getDescent()) / 2.0);
        g2.drawString(s, tx, ty);
        g2.setFont(old);
    }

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
    }
}