package com.lb_calc_web.controller;

import com.lb_calc_web.TestDataFactory;
import com.lb_calc_web.domain.model.Project;
import com.lb_calc_web.dto.ALSDTO;
import com.lb_calc_web.dto.ProjectDTO;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Проверяет сборку графических полей DTO проекта. */
class DtoImageAssemblerTest {

    @Test
    void toProjectDto_shouldAddImagesWithoutInvalidatingAlsMapKeys() {
        Project project = new Project(
                "Тестовый проект",
                "Тестовая компания",
                LocalDate.of(2026, 12, 3),
                null
        );
        project.addALS(TestDataFactory.validALS(null));

        ProjectDTO dto = DtoImageAssembler.toProjectDto(
                project,
                TestDataFactory.createSizeBounds()
        );

        ALSDTO alsDto = dto.getQuantityALS().keySet().iterator().next();

        assertNotNull(alsDto.getStringALSImage());
        assertEquals(1, dto.getQuantityALS().get(alsDto));
    }
}
