package com.lb_calc_web.service.export;

import com.lb_calc_web.domain.attributes.PositionControlModule;
import com.lb_calc_web.domain.model.ALS;
import com.lb_calc_web.domain.model.Employee;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.domain.model.Project;
import com.lb_calc_web.service.image.ALSImageService;
import com.lb_calc_web.service.validation.size.SizeBounds;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

class ProjectExcelExportServiceTest {

    private static final byte[] PNG_IMAGE = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/pWQAAAAASUVORK5CYII="
    );

    @Test
    void exportsProjectAndAlsInformationShownInHtmlTemplate() throws Exception {
        SizeBounds sizeBounds = mock(SizeBounds.class);
        Project project = mock(Project.class);
        ALS als = mock(ALS.class);
        Employee creator = mock(Employee.class);
        Employee editor = mock(Employee.class);
        LC lc = mock(LC.class);
        LB lb = mock(LB.class);

        when(project.getName()).thenReturn("Тестовый проект");
        when(project.getId()).thenReturn(15L);
        when(project.getCompany()).thenReturn("Заказчик");
        when(project.getDescription()).thenReturn("Описание проекта");
        when(project.getCreatedBy()).thenReturn(creator);
        when(project.getCreatedAt()).thenReturn(LocalDate.of(2026, 11, 1));
        when(project.getUpdatedBy()).thenReturn(editor);
        when(project.getUpdatedAt()).thenReturn(LocalDate.of(2026, 11, 20));
        when(creator.getFirstName()).thenReturn("Иван");
        when(creator.getLastName()).thenReturn("Иванов");
        when(editor.getFirstName()).thenReturn("Пётр");
        when(editor.getLastName()).thenReturn("Петров");

        when(als.getId()).thenReturn(27L);
        when(als.getName()).thenReturn("АКХ тест");
        when(als.getHeight()).thenReturn(2000);
        when(als.getWidth()).thenReturn(900);
        when(als.getDepth()).thenReturn(500);
        when(als.getCountCells()).thenReturn(12);
        when(als.getPositionControlModule()).thenReturn(PositionControlModule.CENTER);
        when(als.getModules()).thenReturn(List.of(lc, lb));
        when(lc.getDescription()).thenReturn("Описание управляющего модуля");
        when(lb.getDescription()).thenReturn("Описание модуля хранения");

        Map<ALS, Integer> composition = new LinkedHashMap<>();
        composition.put(als, 2);
        when(project.getQuantityALS()).thenReturn(composition);

        ProjectExcelExportService exportService = new ProjectExcelExportService(sizeBounds);

        try (MockedStatic<ALSImageService> imageService = mockStatic(ALSImageService.class)) {
            imageService.when(() -> ALSImageService.getBytesArrayALSImage(als, sizeBounds))
                    .thenReturn(PNG_IMAGE);

            ByteArrayInputStream exported = exportService.exportToExcel(project);
            try (XSSFWorkbook workbook = new XSSFWorkbook(exported)) {
                StringBuilder content = new StringBuilder();
                workbook.getSheetAt(0).forEach(row ->
                        row.forEach(cell -> content.append(cell.toString()).append(' ')));

                String result = content.toString();
                assertTrue(result.contains("ID проекта"));
                assertTrue(result.contains("15"));
                assertTrue(result.contains("Изменил"));
                assertTrue(result.contains("Пётр Петров"));
                assertTrue(result.contains("Дата изменения"));
                assertTrue(result.contains("20.11.2026"));
                assertTrue(result.contains("ID АКХ"));
                assertTrue(result.contains("27"));
                assertTrue(result.contains("Количество ячеек") || result.contains("Ячеек"));
                assertTrue(result.contains("12"));
                assertTrue(result.contains("2000 × 900 × 500 мм"));
                assertTrue(result.contains("Модуль управления (LC)"));
                assertTrue(result.contains("Описание управляющего модуля"));
                assertTrue(result.contains("Модуль хранения (LB 1)"));
                assertTrue(result.contains("Описание модуля хранения"));
            }
        }
    }
}
