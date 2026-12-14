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
        this.canvas = new CanvasPanel();

        setLayout(new BorderLayout());
        add(canvas, BorderLayout.CENTER);

        canvas.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                handleClick(e.getX(), e.getY());
            }
        });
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
            if (display.getMode() == DisplaySystem.Mode.TRUCK && backToWarehouseId >= 0)
                display.displayWarehouse(backToWarehouseId);
            else
                display.displaySummary();
            backToWarehouseId = -1;
            return;
        }

        if (hit.isTruck()) {
            if (display.getMode() == DisplaySystem.Mode.TRUCK){
                backToWarehouseId = -1;
                display.displaySummary();
            }
            else {
                backToWarehouseId = (display.getMode() == DisplaySystem.Mode.WAREHOUSE)
                        ? display.getSelectedWarehouseId() : -1;
                display.displayTruck(hit.truck().getTruckId());
            }
        } else {
            backToWarehouseId = -1;
            display.displayWarehouse(hit.warehouse().getId());
        }
    }

    // ============================================================
    // Inner canvas: paint, and click-forward
    // ============================================================
    private final class CanvasPanel extends JPanel implements KeyListener, ActionListener {
        private static final double MOVE_SPEED = 2.0;
        private static final double SMOOTHING = 0.10;
        private double offsetX;
        private double offsetY;
        private double velocityX;
        private double velocityY;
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

            this.animationTimer = new Timer(TIMER_DELAY_MS, this);
            this.animationTimer.start();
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

            if (pressedKeys.contains(KeyEvent.VK_LEFT)) {
                targetVelocityX += MOVE_SPEED;
            }
            if (pressedKeys.contains(KeyEvent.VK_RIGHT)) {
                targetVelocityX -= MOVE_SPEED;
            }
            if (pressedKeys.contains(KeyEvent.VK_UP)) {
                targetVelocityY += MOVE_SPEED;
            }
            if (pressedKeys.contains(KeyEvent.VK_DOWN)) {
                targetVelocityY -= MOVE_SPEED;
            }

            velocityX += (targetVelocityX - velocityX) * SMOOTHING;
            velocityY += (targetVelocityY - velocityY) * SMOOTHING;

            if (Math.abs(velocityX) < 0.01 && targetVelocityX == 0) {
                velocityX = 0;
            }
            if (Math.abs(velocityY) < 0.01 && targetVelocityY == 0) {
                velocityY = 0;
            }

            offsetX += velocityX;
            offsetY += velocityY;

            repaint();
        }

        @Override
        public void keyPressed(KeyEvent e) {
            pressedKeys.add(e.getKeyCode());
        }

        @Override
        public void keyReleased(KeyEvent e) {
            pressedKeys.remove(e.getKeyCode());
        }

        @Override
        public void keyTyped(KeyEvent e) {
        }
    }
}

