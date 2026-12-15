import java.awt.*;
import java.awt.event.*;
import java.util.HashSet;
import java.util.Set;
import javax.swing.*;

/**
 * Swing view for the visualization
 *
 * <p>a {@link CanvasPanel} that fills the whole panel and an overlaid
 * control panel (in a {@link JLayeredPane}) with two forms:</p>
 * <ul>
 *     <li><b>Add Box</b> — warehouse (dropdown), box id, type (dropdown), weight;</li>
 *     <li><b>Move Box</b> — box id, destination kind (Warehouse / Truck), destination id.</li>
 *</ul>
 *
 * <p>Form submissions and clicks are forwarded to {@link DisplaySystem}, which
 * validates model changes and chooses first-fit box positions.</p>
 */
public class ViewPanel extends JPanel{
    private final DisplaySystem display;
    private final CanvasPanel canvas;
    private final JPanel controlPanel;
    private JLabel statusLabel;

    /**
     * Warehouse to return to when leaving truck mode; -1 = summary.
     */
    private int backToWarehouseId = -1;

    // --- Add-box form widgets ---
    private JComboBox<Integer> addWarehouseCombo;
    private JTextField         addBoxIdField;
    private JComboBox<Character> addTypeCombo;
    private JTextField         addWeightField;
    // --- Move-box form widgets ---
    private JTextField          moveBoxIdField;
    private JComboBox<String>   moveDestTypeCombo;
    private JTextField          moveDestIdField;

    /**
     * Creates a view for the given display system.
     *
     * @param display the display system this panel renders and sends input to;
     *                must not be {@code null}
     */
    public ViewPanel(DisplaySystem display) {
        this.display = display;
        this.canvas = new CanvasPanel();
        this.controlPanel = buildControlPanel();

        setLayout(new BorderLayout());
        // Layered container: canvas fills it, controlPanel floats on top.
        JLayeredPane layered = new JLayeredPane() {
            @Override
            public void doLayout() {
                int w = getWidth(), h = getHeight();
                canvas.setBounds(0, 0, w, h);
                Dimension ps = controlPanel.getPreferredSize();
                controlPanel.setBounds(10, 10, ps.width, ps.height);
            }
        };
        layered.add(canvas, JLayeredPane.DEFAULT_LAYER);
        layered.add(controlPanel, JLayeredPane.PALETTE_LAYER);

        add(layered, BorderLayout.CENTER);

    }

    @Override
            public boolean requestFocusInWindow(){
        return canvas.requestFocusInWindow();
    }

    private JPanel buildControlPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        // --- Add box ---
        JPanel addPanel = new JPanel(new GridLayout(0, 1, 4, 4));
        addPanel.setBorder(BorderFactory.createTitledBorder("Add Box"));

        addWarehouseCombo = new JComboBox<>();
        refreshWarehouseCombo();
        addBoxIdField  = new JTextField();
        addTypeCombo   = new JComboBox<>();
        refreshBoxTypeCombo();
        addWeightField = new JTextField();
        JButton addSubmit = new JButton("Add");

        addPanel.add(new JLabel("Warehouse:"));
        addPanel.add(addWarehouseCombo);
        addPanel.add(new JLabel("Box ID:"));
        addPanel.add(addBoxIdField);
        addPanel.add(new JLabel("Type:"));
        addPanel.add(addTypeCombo);
        addPanel.add(new JLabel("Weight:"));
        addPanel.add(addWeightField);
        addPanel.add(addSubmit);

        addSubmit.addActionListener(e -> submitAddBox());

        // --- Move box ---
        JPanel movePanel = new JPanel(new GridLayout(0, 1, 4, 4));
        movePanel.setBorder(BorderFactory.createTitledBorder("Move Box"));

        moveBoxIdField      = new JTextField();
        moveDestTypeCombo   = new JComboBox<>(new String[]{"Warehouse", "Truck"});
        moveDestIdField     = new JTextField();
        JButton moveSubmit  = new JButton("Move");

        movePanel.add(new JLabel("Box ID:"));
        movePanel.add(moveBoxIdField);
        movePanel.add(new JLabel("Destination:"));
        movePanel.add(moveDestTypeCombo);
        movePanel.add(new JLabel("Destination ID:"));
        movePanel.add(moveDestIdField);
        movePanel.add(moveSubmit);
        moveSubmit.addActionListener(e -> submitMoveBox());

        panel.add(addPanel);
        panel.add(movePanel);
        statusLabel = new JLabel(" ");
        statusLabel.setForeground(Color.RED);
        panel.add(statusLabel);

        // BoxLayout now reports the real content height; only pin the width.
        Dimension pref = panel.getPreferredSize();
        panel.setPreferredSize(new Dimension(220, pref.height));

        return panel;
    }

    /** Repopulates the warehouse dropdown from the current model. */
    public void refreshWarehouseCombo() {
        if (addWarehouseCombo == null) return;
        addWarehouseCombo.removeAllItems();
        for (Warehouse wh : display.getWarehouses()) {
            addWarehouseCombo.addItem(wh.getId());
        }
    }

    public void refreshBoxTypeCombo() {
        if (addTypeCombo == null) return;
        addTypeCombo.removeAllItems();
        display.getBoxTypes().keySet().stream().sorted().forEach(addTypeCombo::addItem);
    }

    private void submitAddBox() {
        Integer whId  = (Integer)   addWarehouseCombo.getSelectedItem();
        String  boxId =             addBoxIdField.getText().trim();
        Character type = (Character) addTypeCombo.getSelectedItem();
        String  wtStr =             addWeightField.getText().trim();

        if (whId == null || boxId.isEmpty() || type == null || wtStr.isEmpty()) {
            showStatus("Select a warehouse and enter the box details.", false);
            return;
        }
        int weight;
        try {
            weight = Integer.parseInt(wtStr);
        } catch (NumberFormatException ex) {
            showStatus("Weight must be a whole number.", false);
            return;
        }

        try {
            display.addBoxToWarehouse(whId, boxId, type, weight);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            showStatus(ex.getMessage(), false);
            return;
        }
        clearAddForm();
        showStatus("Box added.", true);
    }

    private void submitMoveBox() {
        String boxId     = moveBoxIdField.getText().trim();
        String destType  = (String) moveDestTypeCombo.getSelectedItem();
        String destIdStr = moveDestIdField.getText().trim();

        if (boxId.isEmpty() || destType == null || destIdStr.isEmpty()) {
            showStatus("Enter a box ID and destination.", false);
            return;
        }

        try {
            display.moveBox(boxId, destType, destIdStr);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            showStatus(ex.getMessage(), false);
            return;
        }
        clearMoveForm();
        showStatus("Box moved.", true);
    }

    private void showStatus(String message, boolean success) {
        statusLabel.setForeground(success ? new Color(0, 120, 0) : Color.RED);
        statusLabel.setText(message);
    }

    private void clearAddForm()  { addBoxIdField.setText("");  addWeightField.setText(""); }
    private void clearMoveForm() { moveBoxIdField.setText(""); moveDestIdField.setText(""); }

    // ============================================================
    // Click navigation
    // ============================================================
    /**
    * Routes a canvas click to the display system: clicking a warehouse focuses
    * it; clicking a truck focuses it (or returns to summary if already in
    * truck mode); clicking empty space leaves truck mode (back to its
    * originating warehouse if any) or returns to summary.
    *
    * @param x horizontal click coordinate in canvas pixels
    * @param y vertical click coordinate in canvas pixels
    **/
    void handleClick(int x, int y) {
        DisplaySystem.HitTarget hit = display.hitTest(x, y);

        if (hit == null) {
            if (display.getMode() == DisplaySystem.Mode.TRUCK && backToWarehouseId >= 0) {
                canvas.resetZoom();
                display.displayWarehouse(backToWarehouseId);
            } else {
                if (display.getMode() != DisplaySystem.Mode.SUMMARY) {
                    canvas.resetZoom();
                }
                display.displaySummary();
            }
            backToWarehouseId = -1;
            return;
        }

        if (hit.isTruck()) {
            if (display.getMode() == DisplaySystem.Mode.TRUCK) {
                backToWarehouseId = -1;
                canvas.resetZoom();
                display.displaySummary();
            } else {
                backToWarehouseId = (display.getMode() == DisplaySystem.Mode.WAREHOUSE)
                        ? display.getSelectedWarehouseId() : -1;
                canvas.resetZoom();
                display.displayTruck(hit.truck().getTruckId());
            }
        } else {
            backToWarehouseId = -1;
            canvas.resetZoom();
            display.displayWarehouse(hit.warehouse().getId());
        }
    }

    // ============================================================
    // Inner canvas: paint, and click-forward
    // ============================================================

     /** Canvas that renders the scene via {@link DisplaySystem#drawScene} and
        * implements smooth arrow-key panning.
      **/
    private final class CanvasPanel extends JPanel implements KeyListener, ActionListener {
        private static final double MOVE_SPEED = 8.0;
        private static final double HORIZONTAL_MOVE_SPEED = 12.0;
        private static final double SHIFT_MOVE_MULTIPLIER = 60.0;
        private static final double MAX_ZOOM = 15.0;
        private static final double SMOOTHING = 0.10;
        private double offsetX;
        private double offsetY;
        private double velocityX;
        private double velocityY;
        private boolean shiftDown;
        private double zoom = 1.0;
        private double targetZoom = 1.0;
        private final Set<Integer> pressedKeys;
        private final Timer animationTimer;
        private static final int TIMER_DELAY_MS = 15;

        CanvasPanel() {
            this.offsetX = 0;
            this.offsetY = 0;
            this.velocityX = 0;
            this.velocityY = 0;
            this.pressedKeys = new HashSet<>();

            setBackground(DisplayConst.backgroundColor);
            setFocusable(true);
            addKeyListener(this);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    canvas.requestFocusInWindow();
                    ViewPanel.this.handleClick(e.getX(), e.getY());
                }
            });
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusLost(FocusEvent e) {
                    pressedKeys.clear();
                    shiftDown = false;
                    velocityX = 0;
                    velocityY = 0;
                }
            });

            this.animationTimer = new Timer(TIMER_DELAY_MS, this);
            this.animationTimer.start();
        }

        private void resetZoom() {
            zoom = 1.0;
            targetZoom = 1.0;
            offsetX = 0;
            offsetY = 0;
            velocityX = 0;
            velocityY = 0;
            display.setZoom(zoom);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            display.drawScene(g2, getWidth(), getHeight(), offsetX, offsetY);

            g2.dispose();
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            double targetVelocityX = 0;
            double targetVelocityY = 0;
            double movementMultiplier = shiftDown
                    ? SHIFT_MOVE_MULTIPLIER * zoom : 1.0;

            if (pressedKeys.contains(KeyEvent.VK_LEFT)) {
                targetVelocityX += HORIZONTAL_MOVE_SPEED * movementMultiplier;
            }
            if (pressedKeys.contains(KeyEvent.VK_RIGHT)) {
                targetVelocityX -= HORIZONTAL_MOVE_SPEED * movementMultiplier;
            }
            if (pressedKeys.contains(KeyEvent.VK_UP)) {
                targetVelocityY += MOVE_SPEED * movementMultiplier;
            }
            if (pressedKeys.contains(KeyEvent.VK_DOWN)) {
                targetVelocityY -= MOVE_SPEED * movementMultiplier;
            }

            double smoothing = shiftDown ? 1.0 : SMOOTHING;
            velocityX += (targetVelocityX - velocityX) * smoothing;
            velocityY += (targetVelocityY - velocityY) * smoothing;

            if (Math.abs(velocityX) < 0.01 && targetVelocityX == 0) {
                velocityX = 0;
            }
            if (Math.abs(velocityY) < 0.01 && targetVelocityY == 0) {
                velocityY = 0;
            }

            offsetX += velocityX;
            offsetY += velocityY;

            if (pressedKeys.contains(KeyEvent.VK_I)) {
                targetZoom = Math.min(MAX_ZOOM, targetZoom * 1.02);
            }
            if (pressedKeys.contains(KeyEvent.VK_O)) {
                targetZoom = Math.max(0.1, targetZoom / 1.02);
            }
            double previousZoom = zoom;
            zoom += (targetZoom - zoom) * 0.2;
            if (Math.abs(targetZoom - zoom) < 0.001) zoom = targetZoom;
            double zoomRatio = zoom / previousZoom;
            offsetX *= zoomRatio;
            offsetY *= zoomRatio;
            display.setZoom(zoom);
            repaint();
        }

        @Override
        public void keyPressed(KeyEvent e) {
            shiftDown = e.isShiftDown() || e.getKeyCode() == KeyEvent.VK_SHIFT;
            if (pressedKeys.add(e.getKeyCode())) {
                if (e.getKeyCode() == KeyEvent.VK_I) {
                    targetZoom = Math.min(MAX_ZOOM, targetZoom * 1.1);
                } else if (e.getKeyCode() == KeyEvent.VK_O) {
                    targetZoom = Math.max(0.1, targetZoom / 1.1);
                }
            }
        }

        @Override
        public void keyReleased(KeyEvent e) {
            pressedKeys.remove(e.getKeyCode());
            shiftDown = e.isShiftDown();
        }

        @Override
        public void keyTyped(KeyEvent e) {
        }
    }
}

