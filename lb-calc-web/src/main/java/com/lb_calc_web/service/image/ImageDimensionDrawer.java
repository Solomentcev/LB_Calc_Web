package com.lb_calc_web.service.image;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/** Общие средства отрисовки размерных линий на изображениях модулей. */
final class ImageDimensionDrawer {

    private static final Logger logger = LoggerFactory.getLogger(ImageDimensionDrawer.class);

    static final int SCALE = 3;
    private static final int MILLIMETERS_PER_PIXEL = 10;
    private static final int FONT_SIZE = 12;
    private static final int ARROW_SIZE = 5;
    private static final Color DIMENSION_COLOR = Color.BLACK;

    private ImageDimensionDrawer() {
    }

    static BufferedImage addMargins(
            BufferedImage source, int left, int top, int right, int bottom) {
        logger.debug("Выполнение addMargins: left={}, top={}, right={}, bottom={}", left, top, right, bottom);

        BufferedImage result = new BufferedImage(
                source.getWidth() + left + right,
                source.getHeight() + top + bottom,
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = result.createGraphics();
        graphics.drawImage(source, left, top, null);
        graphics.dispose();
        return result;
    }

    static void drawHorizontal(
            BufferedImage image, int x1, int x2, int y, int objectY, int valueMm) {
        logger.debug("Выполнение drawHorizontal: x1={}, x2={}, y={}, objectY={}, valueMm={}", x1, x2, y, objectY, valueMm);

        if (valueMm <= 0 || x2 <= x1) {
            return;
        }
        Graphics2D graphics = prepare(image);
        graphics.setColor(DIMENSION_COLOR);
        graphics.setStroke(new BasicStroke(1f));
        graphics.drawLine(x1, objectY, x1, y);
        graphics.drawLine(x2, objectY, x2, y);
        graphics.drawLine(x1, y, x2, y);
        drawArrow(graphics, x1, y, 1, 0);
        drawArrow(graphics, x2, y, -1, 0);
        String label = valueMm + " мм";
        FontMetrics metrics = graphics.getFontMetrics();
        int labelWidth = metrics.stringWidth(label);
        int center = (x1 + x2) / 2;
        graphics.setColor(Color.WHITE);
        graphics.fillRect(center - labelWidth / 2 - 3, y - metrics.getAscent() - 3,
                labelWidth + 6, metrics.getHeight() + 2);
        graphics.setColor(DIMENSION_COLOR);
        graphics.drawString(label, center - labelWidth / 2, y - 4);
        graphics.dispose();
    }

    static void drawVertical(
            BufferedImage image, int x, int y1, int y2, int objectX, int valueMm) {
        logger.debug("Выполнение drawVertical: x={}, y1={}, y2={}, objectX={}, valueMm={}", x, y1, y2, objectX, valueMm);

        if (valueMm <= 0 || y2 <= y1) {
            return;
        }
        Graphics2D graphics = prepare(image);
        graphics.setColor(DIMENSION_COLOR);
        graphics.setStroke(new BasicStroke(1f));
        graphics.drawLine(objectX, y1, x, y1);
        graphics.drawLine(objectX, y2, x, y2);
        graphics.drawLine(x, y1, x, y2);
        drawArrow(graphics, x, y1, 0, 1);
        drawArrow(graphics, x, y2, 0, -1);

        String label = valueMm + " мм";
        FontMetrics metrics = graphics.getFontMetrics();
        int labelWidth = metrics.stringWidth(label);
        int centerY = (y1 + y2) / 2;
        Graphics2D labelGraphics = (Graphics2D) graphics.create();
        int labelCenterX = x - 12;
        labelGraphics.rotate(-Math.PI / 2, labelCenterX, centerY);
        labelGraphics.setColor(Color.WHITE);
        labelGraphics.fillRect(labelCenterX - labelWidth / 2 - 3,
                centerY - metrics.getAscent(), labelWidth + 6, metrics.getHeight());
        labelGraphics.setColor(DIMENSION_COLOR);
        labelGraphics.drawString(label, labelCenterX - labelWidth / 2,
                centerY + metrics.getAscent() / 2);
        labelGraphics.dispose();
        graphics.dispose();
    }

    static int px(int millimeters) {
        logger.debug("Выполнение px: millimeters={}", millimeters);

        return millimeters / MILLIMETERS_PER_PIXEL * SCALE;
    }

    private static Graphics2D prepare(BufferedImage image) {
        logger.debug("Выполнение метода prepare");

        Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, FONT_SIZE));
        return graphics;
    }

    private static void drawArrow(Graphics2D graphics, int x, int y, int dx, int dy) {
        logger.debug("Выполнение drawArrow: x={}, y={}, dx={}, dy={}", x, y, dx, dy);

        int sideX = -dy;
        int sideY = dx;
        graphics.drawLine(x, y, x + dx * ARROW_SIZE + sideX * 3,
                y + dy * ARROW_SIZE + sideY * 3);
        graphics.drawLine(x, y, x + dx * ARROW_SIZE - sideX * 3,
                y + dy * ARROW_SIZE - sideY * 3);
    }
}
