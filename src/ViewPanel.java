import java.awt.*;
import java.awt.event.*;
import java.util.HashSet;
import java.util.Set;

import javax.swing.*;

public class ViewPanel extends JPanel{
    private final DisplaySystem display;
    private final CanvasPanel canvas;

    /**
     * Warehouse to return to when leaving truck mode; -1 = summary.
     */
    private int backToWarehouseId = -1;

    public ViewPanel(DisplaySystem display) {
        this.display = display;
        canvas = new CanvasPanel();

        setLayout(new BorderLayout());
        add(canvas, BorderLayout.CENTER);
    }

    @Override
            public boolean requestFocusInWindow(){
        return canvas.requestFocusInWindow();
    }

    // ============================================================
    // Click navigation
    // ============================================================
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
            backToWarehouseId = (display.getMode() == DisplaySystem.Mode.WAREHOUSE)
                    ? display.getSelectedWarehouseId() : -1;
            canvas.resetZoom();
            display.displayTruck(hit.truck().getTruckId());
        } else {
            backToWarehouseId = -1;
            canvas.resetZoom();
            display.displayWarehouse(hit.warehouse().getId());
        }
    }

    // ============================================================
    // Inner canvas: paint, and click-forward
    // ============================================================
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

