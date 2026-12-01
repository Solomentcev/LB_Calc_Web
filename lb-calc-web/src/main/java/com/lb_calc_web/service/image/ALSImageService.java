package com.lb_calc_web.service.image;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.lb_calc_web.domain.attributes.DirectionDoorOpening;
import com.lb_calc_web.domain.model.ALS;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.domain.model.Module;
import com.lb_calc_web.domain.model.StorageCell;
import com.lb_calc_web.domain.model.StorageModule;
import com.lb_calc_web.service.validation.size.SizeBounds;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.AffineTransformOp;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.List;

/** Генерирует графическое представление конфигурации ALS. */
public final class ALSImageService {

    private static final Logger logger = LoggerFactory.getLogger(ALSImageService.class);

    private static final int MILLIMETERS_PER_PIXEL = 10;
    private static final int IMAGE_SCALE = 3;
    private static final int ALS_LEFT_MARGIN = 32;
    private static final int CELL_NUMBER_FONT_SIZE = 18;
    private static final int CELL_NUMBER_MARGIN = 4;

    private ALSImageService() {
    }

    static Image createALSImage(ALS als, SizeBounds bounds) {
        logger.debug("Выполнение createALSImage: alsId={}", als == null ? null : als.getId());

        BufferedImage image = new BufferedImage(
                als.getWidth() / MILLIMETERS_PER_PIXEL + 1 + ALS_LEFT_MARGIN + 15,
                als.getHeight() / MILLIMETERS_PER_PIXEL + 1 + 45,
                BufferedImage.TYPE_INT_ARGB
        );
        AffineTransform transform = new AffineTransform();
        transform.scale(IMAGE_SCALE, IMAGE_SCALE);
        AffineTransformOp scaleOperation = new AffineTransformOp(
                transform, AffineTransformOp.TYPE_BILINEAR);
        drawALS(image, als, bounds, ALS_LEFT_MARGIN);

        BufferedImage scaledImage = new BufferedImage(
                image.getWidth() * IMAGE_SCALE,
                image.getHeight() * IMAGE_SCALE,
                BufferedImage.TYPE_INT_ARGB);
        BufferedImage result = scaleOperation.filter(image, scaledImage);
        drawCellNumbers(result, als, ALS_LEFT_MARGIN);

        int bodyWidth = (als.getWidth() / MILLIMETERS_PER_PIXEL + 1) * IMAGE_SCALE;
        int bodyHeight = (als.getHeight() / MILLIMETERS_PER_PIXEL + 1) * IMAGE_SCALE;
        int bodyLeft = ALS_LEFT_MARGIN * IMAGE_SCALE;
        ImageDimensionDrawer.drawVertical(result, bodyLeft - 58,
                0, bodyHeight - 3, bodyLeft, als.getHeight());

        int moduleX = ALS_LEFT_MARGIN;
        for (Module module : als.getModules()) {
            int moduleStart = moduleX * IMAGE_SCALE;
            moduleX += module.getWidth() / MILLIMETERS_PER_PIXEL;
            int moduleEnd = moduleX * IMAGE_SCALE;
            ImageDimensionDrawer.drawHorizontal(result, moduleStart, moduleEnd,
                    bodyHeight + 34, bodyHeight, module.getWidth());
        }
        ImageDimensionDrawer.drawHorizontal(result, bodyLeft,
                bodyLeft + ImageDimensionDrawer.px(als.getWidth()),
                bodyHeight + 78, bodyHeight, als.getWidth());
        return result;
    }

    /** Рисует модули ALS в их физическом порядке. */
    static void drawALS(BufferedImage image, ALS als, SizeBounds bounds, int leftOffset) {
        logger.debug("Выполнение drawALS: alsId={}, leftOffset={}", als == null ? null : als.getId(), leftOffset);

        int x = leftOffset;
        for (Module module : als.getModules()) {
            if (module instanceof LB lb) {
                LBImageService.drawLB(image, lb, x);
                x += lb.getWidth() / MILLIMETERS_PER_PIXEL;
            } else if (module instanceof com.lb_calc_web.domain.model.LC lc) {
                LCImageService.drawLC(image, lc, x, bounds);
                x += lc.getWidth() / MILLIMETERS_PER_PIXEL;
            } else if (module instanceof LBC lbc) {
                LBCImageService.drawLBC(image, lbc, x);
                x += lbc.getWidth() / MILLIMETERS_PER_PIXEL;
            } else {
                throw new IllegalStateException(
                        "Неизвестный тип модуля ALS: " + module.getClass().getName());
            }
        }
    }

    /**
     * Выводит номера складских ячеек поверх общего изображения ALS.
     *
     * <p>Номер размещается у боковой границы ячейки, противоположной
     * направлению открывания двери: справа для LEFT и слева для RIGHT.
     * Порядок номеров берётся из доменной модели ALS и не пересчитывается
     * на уровне визуализации.</p>
     */
    private static void drawCellNumbers(BufferedImage image, ALS als, int leftOffset) {
        logger.debug("Выполнение drawCellNumbers: alsId={}, leftOffset={}", als == null ? null : als.getId(), leftOffset);

        Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, CELL_NUMBER_FONT_SIZE));
        FontMetrics metrics = graphics.getFontMetrics();

        int moduleX = leftOffset;
        for (Module module : als.getModules()) {
            if (module instanceof StorageModule storageModule) {
                drawStorageModuleCellNumbers(
                        graphics, metrics, storageModule, moduleX);
            }
            moduleX += module.getWidth() / MILLIMETERS_PER_PIXEL;
        }

        graphics.dispose();
    }

    private static void drawStorageModuleCellNumbers(
            Graphics2D graphics,
            FontMetrics metrics,
            StorageModule module,
            int moduleX
    ) {
        logger.debug("Выполнение drawStorageModuleCellNumbers: moduleId={}, moduleX={}", module == null ? null : module.getId(), moduleX);

        List<StorageCell> cells = module.getCells();
        if (cells.isEmpty()) {
            return;
        }

        boolean numberOnRight =
                module.getDirectionDoorOpening() == DirectionDoorOpening.LEFT;
        int serviceZoneWidth = module.getServiceZoneWidth() / MILLIMETERS_PER_PIXEL;
        int moduleWidth = module.getWidth() / MILLIMETERS_PER_PIXEL;

        int cellEdgeX = numberOnRight
                ? moduleX + moduleWidth - serviceZoneWidth
                : moduleX + serviceZoneWidth;
        int textX;
        if (numberOnRight) {
            textX = cellEdgeX * IMAGE_SCALE - CELL_NUMBER_MARGIN;
        } else {
            textX = cellEdgeX * IMAGE_SCALE + CELL_NUMBER_MARGIN;
        }

        int cellHeight = module.getCellHeight();
        int shelfThickness = module.getShelfThickness();

        if (module instanceof LBC lbc) {
            drawLbcCellNumbers(
                    graphics, metrics, cells, lbc, textX, numberOnRight,
                    cellHeight, shelfThickness);
            return;
        }

        for (int index = 0; index < cells.size(); index++) {
            double cellTop = module.getHeight() - module.getBottomFrame()
                    - (index + 1.0) * cellHeight
                    - (double) index * shelfThickness;
            drawCellNumber(graphics, metrics, cells.get(index).getNumber(),
                    textX, toImageY(cellTop), numberOnRight);
        }
    }

    /**
     * В LBC складские ячейки в списке идут сначала снизу от технической,
     * затем сверху. Техническая ячейка номера не имеет.
     */
    private static void drawLbcCellNumbers(
            Graphics2D graphics,
            FontMetrics metrics,
            List<StorageCell> cells,
            LBC lbc,
            int textX,
            boolean numberOnRight,
            int cellHeight,
            int shelfThickness
    ) {
        logger.debug("Выполнение drawLbcCellNumbers: lbcId={}, textX={}, numberOnRight={}, cellHeight={}, shelfThickness={}", lbc == null ? null : lbc.getId(), textX, numberOnRight, cellHeight, shelfThickness);

        int below = lbc.getStorageCellsBelow();
        int above = lbc.getStorageCellsAbove();

        for (int index = 0; index < cells.size(); index++) {
            double cellTop;
            if (index < below) {
                cellTop = lbc.getHeight() - lbc.getBottomFrame()
                        - (index + 1.0) * cellHeight
                        - (double) index * shelfThickness;
            } else {
                int upperIndex = index - below;
                cellTop = lbc.getTechnicalCellTop()
                        - (upperIndex + 1.0) * (shelfThickness + cellHeight);
            }

            drawCellNumber(graphics, metrics, cells.get(index).getNumber(),
                    textX, toImageY(cellTop), numberOnRight);
        }

        if (below + above != cells.size()) {
            throw new IllegalStateException(
                    "Распределение складских ячеек LBC не соответствует их количеству");
        }
    }

    private static int toImageY(double millimeters) {
        logger.debug("Выполнение toImageY: millimeters={}", millimeters);

        return (int) Math.round(millimeters / MILLIMETERS_PER_PIXEL * IMAGE_SCALE);
    }

    private static void drawCellNumber(
            Graphics2D graphics,
            FontMetrics metrics,
            int number,
            int x,
            int cellTopY,
            boolean alignRight
    ) {
        logger.debug("Выполнение drawCellNumber: number={}, x={}, cellTopY={}, alignRight={}", number, x, cellTopY, alignRight);

        if (number <= 0) {
            return;
        }

        String text = Integer.toString(number);
        int textX = alignRight
                ? x - metrics.stringWidth(text)
                : x;
        int baseline = cellTopY + metrics.getAscent() + CELL_NUMBER_MARGIN;

        // Светлая обводка сохраняет читаемость номера на корпусе любого цвета.
        graphics.setColor(Color.WHITE);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) {
                    graphics.drawString(text, textX + dx, baseline + dy);
                }
            }
        }
        graphics.setColor(Color.BLACK);
        graphics.drawString(text, textX, baseline);
    }

    /** Создаёт PNG-файл изображения ALS. */
    public static byte[] getBytesArrayALSImage(ALS als, SizeBounds bounds) {
        logger.debug("Выполнение getBytesArrayALSImage: alsId={}", als == null ? null : als.getId());

        BufferedImage image = (BufferedImage) createALSImage(als, bounds);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            ImageIO.write(image, "png", output);
        } catch (IOException exception) {
            throw new RuntimeException("Не удалось сформировать изображение ALS", exception);
        }
        return output.toByteArray();
    }

    /** Возвращает изображение ALS в кодировке Base64. */
    public static String getStringALSImage(ALS als, SizeBounds bounds) {
        logger.debug("Выполнение getStringALSImage: alsId={}", als == null ? null : als.getId());

        return Base64.getEncoder().encodeToString(getBytesArrayALSImage(als, bounds));
    }
}
