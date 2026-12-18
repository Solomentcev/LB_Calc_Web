package com.lb_calc_web.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.lb_calc_web.TestDataFactory;
import com.lb_calc_web.domain.attributes.Role;
import com.lb_calc_web.domain.model.ALS;
import com.lb_calc_web.domain.model.Employee;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.domain.model.Project;
import com.lb_calc_web.dto.ALSDTO;
import com.lb_calc_web.dto.ProjectDTO;
import com.lb_calc_web.entity.EmployeeEntity;
import com.lb_calc_web.entity.ProjectEntity;
import com.lb_calc_web.mapper.dto.EmployeeDtoMapper;
import com.lb_calc_web.mapper.dto.ProjectDtoMapper;
import com.lb_calc_web.repository.ALSRepository;
import com.lb_calc_web.repository.EmployeeRepository;
import com.lb_calc_web.repository.ProjectALSRepository;
import com.lb_calc_web.repository.ProjectRepository;
import com.lb_calc_web.service.validation.ValidationResult;
import com.lb_calc_web.service.validation.ValidationSizeException;
import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;




class ProjectServiceTest {

  private ProjectRepository projectRepository;
  private ProjectALSRepository projectALSRepository;
  private ALSRepository alsRepository;
  private EmployeeRepository employeeRepository;
  private ALSService alsService;
  private EmployeeService employeeService;
  private ProjectService projectService;

  @BeforeEach
  void setUp() {
    projectRepository = mock(ProjectRepository.class);
    projectALSRepository = mock(ProjectALSRepository.class);
    alsRepository = mock(ALSRepository.class);
    employeeRepository = mock(EmployeeRepository.class);
    alsService = mock(ALSService.class);
    when(alsService.prepareConfiguration(
            nullable(ALS.class),
            any(ALS.class)))
        .thenAnswer(invocation -> invocation.getArgument(1));
    when(alsService.prepareConfigurations(anyList(), anyList()))
        .thenAnswer(invocation -> invocation.getArgument(1));
    employeeService = mock(EmployeeService.class);
    projectService =
        new ProjectService(
            projectRepository,
            projectALSRepository,
            alsRepository,
            employeeRepository,
            alsService,
            employeeService,
            TestDataFactory.createSizeValidator(),
            TestDataFactory.createSizeBounds(),
            "TEST_COMPANY");
  }

  @Test
  void initProject_shouldUseCurrentEmployee() {
    Employee employee =
        new Employee(
            1L,
            "Иван",
            "Иванов",
            "ivan@example.com",
            LocalDate.of(2026, 9, 18),
            Role.ROLE_MANAGER);

    when(employeeService.findById(1L)).thenReturn(employee);

    Project result = projectService.initProject("TEST_COMPANY", 1L);

    assertEquals("TEST_COMPANY", result.getCompany());
    assertNotNull(result.getCreatedAt());
    assertNotNull(result.getCreatedBy());
    assertTrue(result.getName().startsWith("TEST_COMPANY_"));
  }

  @Test
  void createProject_shouldAddInitialALS() {
    Employee employee =
        new Employee(
            1L,
            "Иван",
            "Иванов",
            "ivan@example.com",
            LocalDate.of(2026, 9, 18),
            Role.ROLE_MANAGER);

    when(employeeService.findById(1L)).thenReturn(employee);

    ALSDTO alsDto = TestDataFactory.validALSDTO(10L);
    ALS als = TestDataFactory.restoreALS(alsDto);

    when(alsService.createALS()).thenReturn(als);

    Project result = projectService.createProject(1L);

    assertEquals(1, result.getQuantity(als));
  }

  @Test
  void saveProject_domain_shouldDelegateALSValidationToALSService() {
    Employee employee =
        new Employee(
            1L,
            "Иван",
            "Иванов",
            "ivan@example.com",
            LocalDate.of(2026, 9, 18),
            Role.ROLE_MANAGER);
    when(employeeService.findById(1L)).thenReturn(employee);
    when(alsService.findByIds(anyList())).thenReturn(List.of(TestDataFactory.validALS(10L)));
    ValidationResult validation =
        new ValidationResult("ALS", 10L);
    validation.addError("height", "Некорректная высота", 10, 100, 3000);
    when(alsService.savePreparedALSBatch(anyList()))
        .thenThrow(new ValidationSizeException(validation));

    ProjectDTO dto = TestDataFactory.validProject(1L);
    dto.setId(null);
    dto.setCreatedBy(EmployeeDtoMapper.toDto(employee));
    dto.setUpdatedBy(EmployeeDtoMapper.toDto(employee));
    dto.setCreatedAt(LocalDate.of(2026, 9, 18));
    dto.setUpdatedAt(LocalDate.of(2026, 9, 18));
    ALSDTO invalidALS = TestDataFactory.validALSDTO(10L);
    invalidALS.setHeight(10);
    dto.setAlsList(List.of(invalidALS));

    Project domain =
        ProjectDtoMapper.toDomain(dto, TestDataFactory.createSizeBounds());

    assertThrows(ValidationSizeException.class, () -> projectService.saveProject(domain, 1L));

    verify(alsService).savePreparedALSBatch(anyList());
    verify(alsService).findByIds(List.of(10L));
    verify(projectRepository, never()).save(any(ProjectEntity.class));
  }

  @Test
  void deleteById_existing_shouldDelete() {
    ProjectEntity entity = new ProjectEntity();
    Employee admin =
        new Employee(
            1L,
            "Админ",
            "Админов",
            "admin@example.com",
            LocalDate.of(2026, 9, 18),
            Role.ROLE_ADMIN);

    when(employeeService.findById(1L)).thenReturn(admin);
    when(projectRepository.findById(10L)).thenReturn(Optional.of(entity));

    projectService.deleteById(10L, 1L);

    verify(projectRepository).delete(entity);
  }

  @Test
  void saveLBAtProject_missingProject_shouldRejectBeforeRestoringReplacement() {
    when(projectRepository.findById(1L)).thenReturn(Optional.empty());

    assertThrows(
        NoSuchElementException.class,
        () -> projectService.saveLBAtProject(1L, 10L, 100L, TestDataFactory.validLB(100L), 1L));

    verify(projectRepository, never()).save(any(ProjectEntity.class));
  }

  @Test
  void replaceALSAndSaveProject_missingProject_shouldRejectBeforeRestoringALS() {
    when(projectRepository.findById(1L)).thenReturn(Optional.empty());

    ALSDTO replacementDto = TestDataFactory.validALSDTO(10L);
    ALS replacement = TestDataFactory.restoreALS(replacementDto);

    assertThrows(
        NoSuchElementException.class,
        () -> projectService.replaceALSAndSaveProject(1L, 10L, replacement, 1L));

    verify(projectRepository, never()).save(any(ProjectEntity.class));
    verify(alsService, never()).prepareConfigurations(anyList(), anyList());
  }

  @Test
  void previewProject_shouldValidateWithoutPersisting() {
    Employee employee =
        new Employee(
            1L,
            "Иван",
            "Иванов",
            "preview@example.test",
            LocalDate.of(2026, 9, 18),
            Role.ROLE_MANAGER);
    Project requested =
        new Project(
            "Проект", "TEST_COMPANY", LocalDate.of(2026, 9, 18), employee);
    requested.addALS(TestDataFactory.validALS(10L));
    when(employeeService.findById(1L)).thenReturn(employee);

    Project result = projectService.previewProject(requested, 1L);

    assertNotSame(requested, result);
    assertEquals(employee.getId(), result.getCreatedBy().getId());
    verify(projectRepository, never()).save(any(ProjectEntity.class));
    verify(alsService, never()).savePreparedALSBatch(anyList());
  }

  @Test
  void findAll_shouldReturnDomainProjects() {
    when(projectRepository.findAll(any(org.springframework.data.domain.Sort.class)))
        .thenReturn(List.of());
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
  void findALSInProject_missingAssociation_shouldThrowWithoutLoadingProject() {
    when(projectALSRepository.findByProjectIdAndAlsId(1L, 10L)).thenReturn(Optional.empty());

    assertThrows(NoSuchElementException.class, () -> projectService.findALSInProject(1L, 10L));

    verify(projectALSRepository).findByProjectIdAndAlsId(1L, 10L);
    verifyNoInteractions(projectRepository);
  }

  @Test
  void findModuleInALS_shouldUseAlreadyLoadedALSWithoutRepositoryCalls() {
    ALSDTO dto = TestDataFactory.validALSDTO(10L);
    dto.getLbList().get(0).setInstanceId(501L);
    ALS als = TestDataFactory.restoreALS(dto);
    LC lc = als.getLC();
    LB lb = als.findModule(501L, LB.class);

    ALS alsWithLBC = TestDataFactory.restoreALS(TestDataFactory.validLBCALSDTO(20L));
    final LBC lbc = alsWithLBC.getLBC();

    assertEquals(lc.getId(), projectService.findModuleInALS(als, lc.getId(), LC.class).getId());
    assertEquals(lb.getId(), projectService.findModuleInALS(als, 501L, LB.class).getId());
    assertEquals(501L, projectService.findModuleInALS(als, 501L, LB.class).getInstanceId());
    assertEquals(
        lbc.getId(),
        projectService.findModuleInALS(alsWithLBC, lbc.getId(), LBC.class).getId());

    verifyNoInteractions(projectRepository, projectALSRepository, alsRepository);
  }

  @Test
  void saveProject_domain_managerNotOwner_shouldRejectBeforeSavingALS() {
    ProjectEntity existing = mock(ProjectEntity.class);
    EmployeeEntity owner = mock(EmployeeEntity.class);
    when(existing.getCreatedBy()).thenReturn(owner);
    when(owner.getId()).thenReturn(10L);
    when(projectRepository.findById(1L)).thenReturn(Optional.of(existing));

    Employee manager =
        new Employee(
            11L,
            "Иван",
            "Иванов",
            "ivan@example.com",
            LocalDate.of(2026, 9, 18),
            Role.ROLE_MANAGER);
    when(employeeService.findById(1L)).thenReturn(manager);

    ProjectDTO dto = TestDataFactory.validProject(1L);
    dto.setId(1L);
    Employee ownerDomain =
        new Employee(
            10L,
            "Владелец",
            "Проекта",
            "owner@example.com",
            LocalDate.of(2026, 9, 18),
            Role.ROLE_MANAGER);
    dto.setCreatedBy(EmployeeDtoMapper.toDto(ownerDomain));
    dto.setUpdatedBy(EmployeeDtoMapper.toDto(ownerDomain));
    dto.setCreatedAt(LocalDate.of(2026, 9, 18));
    dto.setUpdatedAt(LocalDate.of(2026, 9, 18));
    Project project =
        ProjectDtoMapper.toDomain(dto, TestDataFactory.createSizeBounds());

    assertThrows(AccessDeniedException.class, () -> projectService.saveProject(project, 1L));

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

    Employee manager =
        new Employee(
            11L,
            "Иван",
            "Иванов",
            "ivan@example.com",
            LocalDate.of(2026, 9, 18),
            Role.ROLE_MANAGER);
    when(employeeService.findById(1L)).thenReturn(manager);

    assertThrows(AccessDeniedException.class, () -> projectService.deleteById(1L, 1L));

    verify(projectRepository, never()).delete(any(ProjectEntity.class));
  }
}
