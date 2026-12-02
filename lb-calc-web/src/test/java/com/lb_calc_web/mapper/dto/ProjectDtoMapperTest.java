package com.lb_calc_web.mapper.dto;

import com.lb_calc_web.dto.ALSDTO;
import com.lb_calc_web.dto.ProjectDTO;
import com.lb_calc_web.TestDataFactory;
import com.lb_calc_web.domain.attributes.Role;
import com.lb_calc_web.domain.model.Employee;
import com.lb_calc_web.domain.model.Project;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProjectDtoMapperTest {

    @Test
    void toDomain_shouldTakeMetadataAndCompositionFromServerState() {
        Employee employee = new Employee(
                1L,
                "Иван",
                "Иванов",
                "ivan@example.com",
                LocalDate.of(2026, 9, 18),
                Role.ROLE_MANAGER
        );
        Project serverState = new Project(
                "Исходное название",
                "Исходная компания",
                LocalDate.of(2026, 9, 18),
                employee
        );
        serverState.addALS(TestDataFactory.validALS(10L));

        ProjectDTO dto = new ProjectDTO();
        dto.setId(5L);
        dto.setName("Изменённое название");
        dto.setCompany("Изменённая компания");

        Project result = ProjectDtoMapper.toDomain(
                dto,
                alsDto -> {
                    throw new AssertionError("Состав должен браться из серверной модели");
                },
                serverState
        );

        assertEquals("Изменённое название", result.getName());
        assertEquals("Изменённая компания", result.getCompany());
        assertEquals(serverState.getCreatedAt(), result.getCreatedAt());
        assertEquals(serverState.getCreatedBy(), result.getCreatedBy());
        assertEquals(serverState.getUpdatedAt(), result.getUpdatedAt());
        assertEquals(serverState.getUpdatedBy(), result.getUpdatedBy());
        assertEquals(serverState.getQuantityALS().size(), result.getQuantityALS().size());
        assertEquals(1, result.getQuantityALS().values().iterator().next());
        assertEquals(5L, result.getId());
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
