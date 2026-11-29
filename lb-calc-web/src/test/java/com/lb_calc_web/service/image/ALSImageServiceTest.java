package com.lb_calc_web.service.image;

import com.lb_calc_web.TestDataFactory;
import com.lb_calc_web.domain.model.ALS;
import com.lb_calc_web.domain.model.Module;
import com.lb_calc_web.domain.model.StorageModule;
import org.junit.jupiter.api.Test;

import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ALSImageServiceTest {

    @Test
    void rendersCellNumbersOnTheSideOppositeToDoorOpening() {
        ALS als = TestDataFactory.validALS(901L);
        List<Module> modules = als.getModules();

        StorageModule leftModule = (StorageModule) modules.get(0);
        StorageModule rightModule = (StorageModule) modules.get(modules.size() - 1);

        BufferedImage image = (BufferedImage) ALSImageService.createALSImage(
                als, TestDataFactory.createSizeBounds());

        int leftModuleTopY = cellTopY(leftModule);
        int rightModuleTopY = cellTopY(rightModule);

        int leftModuleRightEdge = ALS_LEFT_MARGIN_FOR_TEST
                + leftModule.getWidth() / 10
                - leftModule.getServiceZoneWidth() / 10;
        int rightModuleX = ALS_LEFT_MARGIN_FOR_TEST
                + modules.subList(0, modules.size() - 1).stream()
                .mapToInt(module -> module.getWidth() / 10)
                .sum();
        int rightModuleLeftEdge = rightModuleX
                + rightModule.getServiceZoneWidth() / 10;

        assertTrue(countDarkPixels(
                        image,
                        leftModuleRightEdge * 3 - 20,
                        leftModuleTopY,
                        leftModuleRightEdge * 3,
                        leftModuleTopY + 22) > 0,
                "Для двери с открыванием влево номер должен находиться справа от ячейки");

        assertTrue(countDarkPixels(
                        image,
                        rightModuleLeftEdge * 3,
                        rightModuleTopY,
                        rightModuleLeftEdge * 3 + 20,
                        rightModuleTopY + 22) > 0,
                "Для двери с открыванием вправо номер должен находиться слева от ячейки");

        int bodyHeight = (als.getHeight() / 10 + 1) * 3;
        assertTrue(isDark(image.getRGB(ALS_LEFT_MARGIN_FOR_TEST * 3 - 58, bodyHeight / 2)),
                "Общая высота АКХ должна отображаться слева от конструкции");
    }

    @Test
    void numbersCellsFromTopToBottomInsideEachStorageModule() {
        ALS als = TestDataFactory.validALS(902L);

        for (Module module : als.getModules()) {
            if (!(module instanceof StorageModule storageModule)
                    || storageModule.getCells().size() < 2) {
                continue;
            }

            List<com.lb_calc_web.domain.model.StorageCell> cells =
                    storageModule.getCells();
            assertTrue(cells.get(cells.size() - 1).getNumber()
                            < cells.get(0).getNumber(),
                    "Верхняя ячейка должна иметь меньший номер, чем нижняя");
        }
    }

    private static final int ALS_LEFT_MARGIN_FOR_TEST = 32 * 3;

    private int cellTopY(StorageModule module) {
        int topCellIndex = module.getCells().size() - 1;
        double top = module.getHeight() - module.getBottomFrame()
                - (topCellIndex + 1.0) * module.getCellHeight()
                - (double) topCellIndex * module.getShelfThickness();
        return (int) Math.round(top / 10.0 * 3.0);
    }

    private boolean isDark(int rgb) {
        int red = (rgb >> 16) & 0xFF;
        int green = (rgb >> 8) & 0xFF;
        int blue = rgb & 0xFF;
        return red < 80 && green < 80 && blue < 80;
    }

    private long countDarkPixels(
            Image source,
            int left,
            int top,
            int right,
            int bottom
    ) {
        BufferedImage image = (BufferedImage) source;
        int startX = Math.max(0, left);
        int startY = Math.max(0, top);
        int endX = Math.min(image.getWidth(), right);
        int endY = Math.min(image.getHeight(), bottom);
        long count = 0;

        for (int y = startY; y < endY; y++) {
            for (int x = startX; x < endX; x++) {
                int rgb = image.getRGB(x, y);
                int red = (rgb >> 16) & 0xFF;
                int green = (rgb >> 8) & 0xFF;
                int blue = rgb & 0xFF;
                if (red < 80 && green < 80 && blue < 80) {
                    count++;
                }
            }
        }
        return count;
    }
}
