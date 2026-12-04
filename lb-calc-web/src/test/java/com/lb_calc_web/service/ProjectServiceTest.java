package com.lb_calc_web.service;

import com.lb_calc_web.TestDataFactory;
import com.lb_calc_web.domain.attributes.Role;
import com.lb_calc_web.dto.ALSDTO;
import com.lb_calc_web.domain.attributes.TypeLb;
import com.lb_calc_web.mapper.dto.ALSDtoMapper;
import com.lb_calc_web.mapper.dto.LBDtoMapper;
import com.lb_calc_web.mapper.dto.ProjectDtoMapper;
import com.lb_calc_web.mapper.dto.EmployeeDtoMapper;
import com.lb_calc_web.domain.model.Employee;
import com.lb_calc_web.dto.LBDTO;
import com.lb_calc_web.dto.ProjectDTO;
import com.lb_calc_web.entity.EmployeeEntity;
import com.lb_calc_web.entity.ProjectEntity;
import org.springframework.security.access.AccessDeniedException;
import com.lb_calc_web.service.validation.ValidationSizeException;
import com.lb_calc_web.repository.ProjectRepository;
import com.lb_calc_web.repository.ALSRepository;
import com.lb_calc_web.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProjectServiceTest {

    private ProjectRepository projectRepository;
    private ALSRepository alsRepository;
    private EmployeeRepository employeeRepository;
    private ALSService alsService;
    private EmployeeService employeeService;
    private ProjectService projectService;

    @BeforeEach
    void setUp() {
        projectRepository = mock(ProjectRepository.class);
        alsRepository = mock(ALSRepository.class);
        employeeRepository = mock(EmployeeRepository.class);
        alsService = mock(ALSService.class);
        when(alsService.prepareConfiguration(nullable(com.lb_calc_web.domain.model.ALS.class),
                any(com.lb_calc_web.domain.model.ALS.class)))
                .thenAnswer(invocation -> invocation.getArgument(1));
        when(alsService.prepareConfigurations(anyList(), anyList()))
                .thenAnswer(invocation -> invocation.getArgument(1));
        employeeService = mock(EmployeeService.class);
        projectService =
                new ProjectService(
                        projectRepository,
                        alsRepository,
                        employeeRepository,
                        alsService,
                        employeeService,
                        TestDataFactory.createSizeValidator(),
                        TestDataFactory.createSizeBounds(),
                        "TEST_COMPANY"
                );
    }

    @Test
    void initProject_shouldUseCurrentEmployee() {
        Employee employee = new Employee(1L, "Иван", "Иванов", "ivan@example.com",
                java.time.LocalDate.of(2026, 9, 18), Role.ROLE_MANAGER);

        when(employeeService.findById(1L))
                .thenReturn(employee);

        com.lb_calc_web.domain.model.Project result =
                projectService.initProject("TEST_COMPANY", 1L);

        assertEquals("TEST_COMPANY", result.getCompany());
        assertNotNull(result.getCreatedAt());
        assertNotNull(result.getCreatedBy());
        assertTrue(result.getName().startsWith("TEST_COMPANY_"));
    }

    @Test
    void createProject_shouldAddInitialALS() {
        Employee employee = new Employee(1L, "Иван", "Иванов", "ivan@example.com",
                java.time.LocalDate.of(2026, 9, 18), Role.ROLE_MANAGER);

        when(employeeService.findById(1L))
                .thenReturn(employee);

        ALSDTO alsDto = TestDataFactory.validALSDTO(10L);
        com.lb_calc_web.domain.model.ALS als = TestDataFactory.restoreALS(alsDto);

        when(alsService.createALS()).thenReturn(als);

        com.lb_calc_web.domain.model.Project result = projectService.createProject(1L);

        assertEquals(1, result.getQuantity(als));
    }

    @Test
    void saveProject_domain_shouldDelegateALSValidationToALSService() {
        Employee employee = new Employee(1L, "Иван", "Иванов", "ivan@example.com",
                java.time.LocalDate.of(2026, 9, 18), Role.ROLE_MANAGER);
        when(employeeService.findById(1L)).thenReturn(employee);
        when(alsService.findByIds(anyList())).thenReturn(List.of(TestDataFactory.validALS(10L)));
        com.lb_calc_web.service.validation.ValidationResult validation =
                new com.lb_calc_web.service.validation.ValidationResult("ALS", 10L);
        validation.addError("height", "Некорректная высота", 10, 100, 3000);
        when(alsService.savePreparedALSBatch(anyList()))
                .thenThrow(new ValidationSizeException(validation));

        ProjectDTO dto = TestDataFactory.validProject(1L);
        dto.setId(null);
        dto.setCreatedBy(EmployeeDtoMapper.toDto(employee));
        dto.setUpdatedBy(EmployeeDtoMapper.toDto(employee));
        dto.setCreatedAt(java.time.LocalDate.of(2026, 9, 18));
        dto.setUpdatedAt(java.time.LocalDate.of(2026, 9, 18));
        ALSDTO invalidALS = TestDataFactory.validALSDTO(10L);
        invalidALS.setHeight(10);
        dto.setAlsList(java.util.List.of(invalidALS));

        com.lb_calc_web.domain.model.Project domain =
                ProjectDtoMapper.toDomain(dto, TestDataFactory.createSizeBounds());

        assertThrows(
                ValidationSizeException.class,
                () -> projectService.saveProject(domain, 1L)
        );

        verify(alsService).savePreparedALSBatch(anyList());
        verify(alsService).findByIds(List.of(10L));
        verify(projectRepository, never()).save(any(ProjectEntity.class));
    }

    @Test
    void deleteById_existing_shouldDelete() {
        ProjectEntity entity = new ProjectEntity();
        Employee admin = new Employee(1L, "Админ", "Админов", "admin@example.com",
                java.time.LocalDate.of(2026, 9, 18), Role.ROLE_ADMIN);

        when(employeeService.findById(1L))
                .thenReturn(admin);
        when(projectRepository.findById(10L)).thenReturn(Optional.of(entity));

        projectService.deleteById(10L, 1L);

        verify(projectRepository).delete(entity);
    }

    @Test
    void saveLBAtProject_missingProject_shouldRejectBeforeRestoringReplacement() {
        when(projectRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(
                NoSuchElementException.class,
                () -> projectService.saveLBAtProject(
                        1L,
                        10L,
                        100L,
                        TestDataFactory.validLB(100L),
                        1L
                )
        );

        verify(projectRepository, never()).save(any(ProjectEntity.class));
    }

    @Test
    void replaceALSAndSaveProject_missingProject_shouldRejectBeforeRestoringALS() {
        when(projectRepository.findById(1L)).thenReturn(Optional.empty());

        ALSDTO replacementDto = TestDataFactory.validALSDTO(10L);
        com.lb_calc_web.domain.model.ALS replacement = TestDataFactory.restoreALS(replacementDto);

        assertThrows(
                NoSuchElementException.class,
                () -> projectService.replaceALSAndSaveProject(1L, 10L, replacement, 1L)
        );

        verify(projectRepository, never()).save(any(ProjectEntity.class));
        verify(alsService, never()).prepareConfigurations(anyList(), anyList());
    }

    @Test
    void previewProject_shouldValidateWithoutPersisting() {
        Employee employee = new Employee(
                1L,
                "Иван",
                "Иванов",
                "preview@example.test",
                java.time.LocalDate.of(2026, 9, 18),
                Role.ROLE_MANAGER
        );
        com.lb_calc_web.domain.model.Project requested =
                new com.lb_calc_web.domain.model.Project(
                        "Проект",
                        "TEST_COMPANY",
                        java.time.LocalDate.of(2026, 9, 18),
                        employee
                );
        requested.addALS(TestDataFactory.validALS(10L));
        when(employeeService.findById(1L)).thenReturn(employee);

        com.lb_calc_web.domain.model.Project result =
                projectService.previewProject(requested, 1L);

        assertNotSame(requested, result);
        assertEquals(employee.getId(), result.getCreatedBy().getId());
        verify(projectRepository, never()).save(any(ProjectEntity.class));
        verify(alsService, never()).savePreparedALSBatch(anyList());
    }

    @Test
    void findAll_shouldReturnDomainProjects() {
        when(projectRepository.findAllWithUsers()).thenReturn(java.util.List.of());
        assertTrue(projectService.findAll().isEmpty());
    }

    @Test
    void findByIdAndDeleteById_shouldRejectInvalidIdsBeforeRepositoryAccess() {
        assertThrows(NoSuchElementException.class, () -> projectService.findById(null));
        assertThrows(NoSuchElementException.class, () -> projectService.findById(0L));
        assertThrows(NoSuchElementException.class, () -> projectService.findById(-1L));
        assertThrows(NoSuchElementException.class, () -> projectService.deleteById(null, 1L));
        assertThrows(NoSuchElementException.class, () -> projectService.deleteById(0L, 1L));
        assertThrows(NoSuchElementException.class, () -> projectService.deleteById(-1L, 1L));

        verifyNoInteractions(projectRepository);
    }

    @Test
    void findById_missingProject_shouldThrow() {
        when(projectRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> projectService.findById(1L));
    }

    @Test
    void findALSInProject_missingProject_shouldThrow() {
        when(projectRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> projectService.findALSInProject(1L, 10L));
    }

    @Test
    void saveProject_domain_managerNotOwner_shouldRejectBeforeSavingALS() {
        ProjectEntity existing = mock(ProjectEntity.class);
        EmployeeEntity owner = mock(EmployeeEntity.class);
        when(existing.getCreatedBy()).thenReturn(owner);
        when(owner.getId()).thenReturn(10L);
        when(projectRepository.findById(1L)).thenReturn(Optional.of(existing));

        Employee manager = new Employee(11L, "Иван", "Иванов", "ivan@example.com",
                java.time.LocalDate.of(2026, 9, 18), Role.ROLE_MANAGER);
        when(employeeService.findById(1L)).thenReturn(manager);

        ProjectDTO dto = TestDataFactory.validProject(1L);
        dto.setId(1L);
        Employee ownerDomain = new Employee(10L, "Владелец", "Проекта",
                "owner@example.com", java.time.LocalDate.of(2026, 9, 18), Role.ROLE_MANAGER);
        dto.setCreatedBy(EmployeeDtoMapper.toDto(ownerDomain));
        dto.setUpdatedBy(EmployeeDtoMapper.toDto(ownerDomain));
        dto.setCreatedAt(java.time.LocalDate.of(2026, 9, 18));
        dto.setUpdatedAt(java.time.LocalDate.of(2026, 9, 18));
        com.lb_calc_web.domain.model.Project project =
                ProjectDtoMapper.toDomain(dto, TestDataFactory.createSizeBounds());

        assertThrows(
                AccessDeniedException.class,
                () -> projectService.saveProject(project, 1L)
        );

        verify(alsService, never()).savePreparedALSBatch(anyList());
        verify(projectRepository, never()).save(any(ProjectEntity.class));
    }

    @Test
    void deleteById_managerNotOwner_shouldReject() {
        ProjectEntity existing = mock(ProjectEntity.class);
        EmployeeEntity owner = mock(EmployeeEntity.class);
        when(existing.getCreatedBy()).thenReturn(owner);
        when(owner.getId()).thenReturn(10L);
        when(projectRepository.findById(1L)).thenReturn(Optional.of(existing));

        Employee manager = new Employee(11L, "Иван", "Иванов", "ivan@example.com",
                java.time.LocalDate.of(2026, 9, 18), Role.ROLE_MANAGER);
        when(employeeService.findById(1L)).thenReturn(manager);

        assertThrows(
                AccessDeniedException.class,
                () -> projectService.deleteById(1L, 1L)
        );

        verify(projectRepository, never()).delete(any(ProjectEntity.class));
    }

}
