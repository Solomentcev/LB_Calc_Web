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

        int leftModuleCenterY = cellCenterY(leftModule);
        int rightModuleCenterY = cellCenterY(rightModule);

        int leftModuleRightEdge = leftModule.getWidth() / 10
                - leftModule.getServiceZoneWidth() / 10;
        int rightModuleX = modules.subList(0, modules.size() - 1).stream()
                .mapToInt(module -> module.getWidth() / 10)
                .sum();
        int rightModuleLeftEdge = rightModuleX
                + rightModule.getServiceZoneWidth() / 10;

        assertTrue(countDarkPixels(
                        image,
                        leftModuleRightEdge * 3 - 20,
                        leftModuleCenterY - 8,
                        leftModuleRightEdge * 3,
                        leftModuleCenterY + 8) > 0,
                "Для двери с открыванием влево номер должен находиться справа от ячейки");

        assertTrue(countDarkPixels(
                        image,
                        rightModuleLeftEdge * 3,
                        rightModuleCenterY - 8,
                        rightModuleLeftEdge * 3 + 20,
                        rightModuleCenterY + 8) > 0,
                "Для двери с открыванием вправо номер должен находиться слева от ячейки");
    }

    private int cellCenterY(StorageModule module) {
        return (int) Math.round(
                (module.getHeight() - module.getBottomFrame()
                        - module.getCellHeight() / 2.0) / 10.0 * 3.0);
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
