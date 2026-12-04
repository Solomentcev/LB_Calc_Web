package com.lb_calc_web.mapper.dto;

import com.lb_calc_web.dto.ALSDTO;
import com.lb_calc_web.dto.ProjectDTO;
import com.lb_calc_web.TestDataFactory;
import com.lb_calc_web.domain.model.Project;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ProjectDtoMapperTest {

    @Test
    void toDomain_shouldMapSubmittedProjectFieldsWithoutServerState() {
        ProjectDTO dto = new ProjectDTO();
        dto.setId(5L);
        dto.setName("Изменённое название");
        dto.setCompany("Изменённая компания");

        Project result = ProjectDtoMapper.toDomain(dto, TestDataFactory.createSizeBounds());

        assertEquals("Изменённое название", result.getName());
        assertEquals("Изменённая компания", result.getCompany());
        assertEquals(5L, result.getId());
        assertEquals(0, result.getQuantityALS().size());
    }

    @Test
    void toDomain_shouldMapALSListFromSubmittedDto() {
        ALSDTO alsDto = TestDataFactory.validALSDTO(10L);

        ProjectDTO dto = new ProjectDTO();
        dto.setName("Проект");
        dto.setCompany("Компания");
        dto.setAlsList(List.of(alsDto));

        Project result = ProjectDtoMapper.toDomain(dto, TestDataFactory.createSizeBounds());

        assertEquals(1, result.getQuantityALS().size());
        assertEquals(1, result.getQuantityALS().values().iterator().next());
    }

    @Test
    void toDto_withBounds_shouldAddImagesWithoutInvalidatingAlsMapKeys() {
        Project project = new Project(
                "Тестовый проект",
                "Тестовая компания",
                java.time.LocalDate.of(2026, 12, 3),
                null
        );
        project.addALS(TestDataFactory.validALS(null));

        ProjectDTO dto = ProjectDtoMapper.toDto(
                project,
                TestDataFactory.createSizeBounds()
        );

        ALSDTO alsDto = dto.getQuantityALS().keySet().iterator().next();

        assertNotNull(alsDto.getStringALSImage());
        assertNotNull(alsDto.getLC().getStringLCImage());
        assertNotNull(alsDto.getLbList().get(0).getStringLBImage());
        assertEquals(1, dto.getQuantityALS().get(alsDto));
    }

    @Test
    void recalculateQuantityALS_shouldCountEqualConfigurationsAfterFormBinding() {
        ALSDTO first = new ALSDTO();
        first.setHeight(1940);

        ALSDTO second = new ALSDTO();
        second.setHeight(1940);

        ALSDTO third = new ALSDTO();
        third.setHeight(2100);

        ProjectDTO project = new ProjectDTO();
        project.setAlsList(List.of(first, second, third));

        ProjectDtoMapper.recalculateQuantityALS(project);

        assertEquals(2, project.getQuantityALS().get(first));
        assertEquals(1, project.getQuantityALS().get(third));
        assertEquals(2, project.getQuantityALS().size());
    }
}
