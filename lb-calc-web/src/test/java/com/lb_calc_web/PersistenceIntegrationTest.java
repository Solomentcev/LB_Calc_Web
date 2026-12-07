package com.lb_calc_web;

import com.lb_calc_web.TestDataFactory;
import com.lb_calc_web.domain.model.ALS;
import com.lb_calc_web.domain.model.ControlConfiguration;
import com.lb_calc_web.domain.model.FunctionalConfiguration;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.domain.attributes.TypeLb;
import com.lb_calc_web.domain.equipment.AccessPurpose;
import com.lb_calc_web.domain.equipment.DisplayPurpose;
import com.lb_calc_web.domain.equipment.Equipment;
import com.lb_calc_web.domain.equipment.EquipmentCategory;
import com.lb_calc_web.domain.equipment.EquipmentFunctionalType;
import com.lb_calc_web.domain.equipment.PaymentPurpose;
import com.lb_calc_web.domain.equipment.PrinterPurpose;
import com.lb_calc_web.domain.model.Employee;
import com.lb_calc_web.domain.model.Module;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.domain.model.Project;
import com.lb_calc_web.mapper.dto.LBCDtoMapper;
import com.lb_calc_web.mapper.dto.LBDtoMapper;
import com.lb_calc_web.mapper.dto.LCDtoMapper;
import com.lb_calc_web.mapper.dto.ProjectDtoMapper;
import com.lb_calc_web.dto.ALSDTO;
import com.lb_calc_web.dto.LCDTO;
import com.lb_calc_web.dto.FunctionalConfigurationDTO;
import com.lb_calc_web.dto.LBCDTO;
import com.lb_calc_web.dto.LBDTO;
import com.lb_calc_web.dto.ProjectDTO;
import com.lb_calc_web.service.ProjectService;
import com.lb_calc_web.service.ProjectCatalogFilter;
import com.lb_calc_web.service.ALSService;
import com.lb_calc_web.service.LBService;
import com.lb_calc_web.service.LCService;
import com.lb_calc_web.service.LBCService;
import com.lb_calc_web.service.EquipmentService;
import com.lb_calc_web.entity.ALSEntity;
import com.lb_calc_web.entity.EmployeeEntity;
import com.lb_calc_web.entity.LBEntity;
import com.lb_calc_web.entity.LCEntity;
import com.lb_calc_web.entity.LBCEntity;
import com.lb_calc_web.entity.EquipmentEntity;
import com.lb_calc_web.entity.ModuleEntity;
import com.lb_calc_web.entity.ProjectEntity;
import com.lb_calc_web.mapper.dto.ALSDtoMapper;
import com.lb_calc_web.mapper.entity.ALSEntityMapper;
import com.lb_calc_web.mapper.entity.EmployeeEntityMapper;
import com.lb_calc_web.mapper.entity.LBEntityMapper;
import com.lb_calc_web.mapper.entity.LBCEntityMapper;
import com.lb_calc_web.mapper.entity.LCEntityMapper;
import com.lb_calc_web.mapper.entity.EquipmentEntityMapper;
import com.lb_calc_web.mapper.entity.ProjectEntityMapper;
import com.lb_calc_web.repository.ALSRepository;
import com.lb_calc_web.repository.EmployeeRepository;
import com.lb_calc_web.repository.EquipmentRepository;
import com.lb_calc_web.repository.LBRepository;
import com.lb_calc_web.repository.LCRepository;
import com.lb_calc_web.repository.LBCRepository;
import com.lb_calc_web.repository.ProjectRepository;
import com.lb_calc_web.domain.attributes.Role;
import jakarta.persistence.EntityManager;
import org.springframework.test.context.TestPropertySource;
import org.hibernate.stat.Statistics;
import org.hibernate.SessionFactory;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import com.lb_calc_web.security.EmployeePrincipal;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Проверяет сквозное сохранение и восстановление Project → ALS → Module.
 */
@SpringBootTest
@TestPropertySource(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@Transactional
class PersistenceIntegrationTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private LBRepository lbRepository;

    @Autowired
    private LCRepository lcRepository;

    @Autowired
    private LBCRepository lbcRepository;

    @Autowired
    private EquipmentRepository equipmentRepository;

    @Autowired
    private EquipmentService equipmentService;

    @Autowired
    private ALSRepository alsRepository;

    @Autowired
    private ProjectRepository projectRepository;

    @Autowired
    private ProjectService projectService;

    @Autowired
    private ALSService alsService;

    @Autowired
    private LBService lbService;

    @Autowired
    private LCService lcService;

    @Autowired
    private LBCService lbcService;


    private Map<Long, EquipmentEntity> resolveEquipmentEntities(
            com.lb_calc_web.domain.model.ControlModule module
    ) {
        Set<Long> ids = module.getControlConfiguration().getEquipment().keySet().stream()
                .map(Equipment::getId)
                .collect(java.util.stream.Collectors.toSet());
        if (ids.contains(null)) {
            throw new IllegalStateException("У выбранной модели оборудования отсутствует идентификатор");
        }
        return equipmentRepository.findAllById(ids).stream()
                .collect(java.util.stream.Collectors.toMap(EquipmentEntity::getId, entity -> entity));
    }

    private List<ModuleEntity> resolveModules(
            ALS als,
            Map<Module, ModuleEntity> cache
    ) {
        return als.getModules().stream()
                .map(module -> cache.computeIfAbsent(module, this::saveModule))
                .toList();
    }

    private ModuleEntity saveModule(Module module) {
        if (module instanceof LB lb) {
            return lbRepository.saveAndFlush(LBEntityMapper.toEntity(lb));
        }
        if (module instanceof com.lb_calc_web.domain.model.LC lc) {
            return lcRepository.saveAndFlush(
                    LCEntityMapper.toEntity(lc, resolveEquipmentEntities(lc)));
        }
        if (module instanceof com.lb_calc_web.domain.model.LBC lbc) {
            return lbcRepository.saveAndFlush(
                    LBCEntityMapper.toEntity(lbc, resolveEquipmentEntities(lbc)));
        }
        throw new IllegalArgumentException("Неподдерживаемый тип модуля: " + module.getClass().getName());
    }

    @Test
    void databaseShouldNotDuplicateConfiguredMaximumCellCount() {
        LBEntity entity = LBEntityMapper.toEntity(TestDataFactory.validLB(null));
        entity.setCountCells(21);

        LBEntity saved = lbRepository.saveAndFlush(entity);

        assertEquals(21, saved.getCountCells());
    }

    @Test
    void findByIds_shouldLoadModulesAndEquipmentInBatches() {
        List<Long> ids = new ArrayList<>();

        for (int index = 0; index < 5; index++) {
            ALS source = TestDataFactory.validALS(null);
            Equipment equipment = persistEquipment(
                    EquipmentFunctionalType.ACCESS,
                    AccessPurpose.RFID,
                    EquipmentCategory.RFID_READER,
                    "QUERY_TEST_RFID_" + index
            );
            source.setControlConfiguration(new ControlConfiguration(
                    source.getFunctionalConfiguration(),
                    Map.of(equipment, index + 1)
            ));
            for (int moduleIndex = 0; moduleIndex < index + 1; moduleIndex++) {
                source.addStorageModule(TestDataFactory.validLB(null));
            }
            ids.add(alsService.saveALS(source).getId());
        }

        entityManager.flush();
        entityManager.clear();

        Statistics statistics = entityManagerFactory
                .unwrap(SessionFactory.class)
                .getStatistics();
        statistics.clear();

        List<ALS> restored = alsService.findByIds(ids);

        long statementCount = statistics.getPrepareStatementCount();
        assertEquals(ids.size(), restored.size());
        assertTrue(statementCount <= 8,
                "Пакетное восстановление пяти ALS должно выполнять ограниченное число SQL-запросов; фактически: "
                        + statementCount);
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void saveAls_shouldRollbackWhenEquipmentIdCannotBeResolved() {
        long moduleCountBefore = lbRepository.count() + lcRepository.count() + lbcRepository.count();
        long alsCountBefore = alsRepository.count();

        ALS domainALS = restoreAlsDto(TestDataFactory.validLBCALSDTO(2L));
        domainALS.addStorageModule(TestDataFactory.validLB(null));

        Equipment missingEquipment = new Equipment(
                999999L,
                EquipmentFunctionalType.ACCESS,
                AccessPurpose.RFID,
                EquipmentCategory.RFID_READER,
                "Отсутствующая модель",
                "",
                120,
                50,
                30
        );
        domainALS.setControlConfiguration(new ControlConfiguration(
                domainALS.getFunctionalConfiguration(),
                Map.of(missingEquipment, 1)
        ));

        assertThrows(
                java.util.NoSuchElementException.class,
                () -> alsService.saveALS(domainALS)
        );

        assertEquals(moduleCountBefore, lbRepository.count() + lcRepository.count() + lbcRepository.count(),
                "Модули, сохранённые до ошибки, должны откатиться вместе с транзакцией");
        assertEquals(alsCountBefore, alsRepository.count(),
                "ALS не должна сохраняться при ошибке разрешения оборудования");
    }


    @Test
    void moduleDeletion_shouldRejectReferencedModulesAndDeleteOrphans() {
        ALS als = alsService.prepareConfiguration(
                null, TestDataFactory.validALS(null));
        ALS savedAls = alsService.saveALS(als);
        ALS persistedAls = alsService.findById(savedAls.getId());

        LB lb = persistedAls.getStorageModules().stream()
                .filter(LB.class::isInstance)
                .map(LB.class::cast)
                .findFirst()
                .orElseThrow();
        com.lb_calc_web.domain.model.LC lc = persistedAls.getLC();

        assertThrows(IllegalStateException.class, () -> lbService.deleteLB(lb.getId()));
        assertThrows(IllegalStateException.class, () -> lcService.deleteLC(lc.getId()));

        alsService.deleteALS(savedAls.getId());

        assertDoesNotThrow(() -> lbService.deleteLB(lb.getId()));
        assertDoesNotThrow(() -> lcService.deleteLC(lc.getId()));

        ALS lbcAls = alsService.prepareConfiguration(
                null,
                TestDataFactory.restoreALS(TestDataFactory.validLBCALSDTO(null)));
        ALS savedLbcAls = alsService.saveALS(lbcAls);
        ALS persistedLbcAls = alsService.findById(savedLbcAls.getId());
        var lbc = persistedLbcAls.getLBC();

        assertNotNull(lbc);
        assertThrows(IllegalStateException.class, () -> lbcService.deleteLBC(lbc.getId()));

        alsService.deleteALS(savedLbcAls.getId());
        assertDoesNotThrow(() -> lbcService.deleteLBC(lbc.getId()));
    }

    @Test
    void equipmentCatalog_shouldRoundTripAndRejectDeletionWhileInUse() {
        Equipment initial = persistEquipment(
                EquipmentFunctionalType.ACCESS,
                AccessPurpose.BAR_CODE,
                EquipmentCategory.BAR_READER,
                "Сканер до изменения"
        );

        Equipment updated = new Equipment(
                initial.getId(),
                initial.getFunctionalType(),
                initial.getPurpose(),
                initial.getCategory(),
                "Сканер после изменения",
                "Обновлённое описание",
                121,
                51,
                31
        );
        Equipment saved = equipmentService.save(updated);

        assertEquals(initial.getId(), saved.getId());
        assertEquals("Сканер после изменения", saved.getName());
        assertEquals("Обновлённое описание", saved.getDescription());
        assertEquals(121, saved.getWidth());

        ALSDTO dto = TestDataFactory.validLBCALSDTO(2L);
        FunctionalConfigurationDTO lbcFunctional = dto.getLBC().getFunctionalConfiguration();
        lbcFunctional.setDisplay(DisplayPurpose.INCH_10);
        lbcFunctional.setAccess(Set.of(AccessPurpose.BAR_CODE));
        lbcFunctional.setPayment(PaymentPurpose.NONE);
        lbcFunctional.setPrinter(PrinterPurpose.ABSENT);
        dto.getLBC().setSelectedEquipment(List.of(selectedEquipment(saved, 1)));

        ALS domainALS = restoreAlsDto(dto);
        Map<Module, ModuleEntity> resolvedModules = new HashMap<>();
        ALSEntity alsEntity = ALSEntityMapper.toEntity(domainALS, resolveModules(domainALS, resolvedModules));
        alsRepository.saveAndFlush(alsEntity);
        entityManager.clear();

        Equipment restored = equipmentService.findById(saved.getId());
        assertEquals("Сканер после изменения", restored.getName());
        assertEquals(AccessPurpose.BAR_CODE, restored.getPurpose());

        Equipment changedAfterUse = new Equipment(
                saved.getId(),
                saved.getFunctionalType(),
                saved.getPurpose(),
                saved.getCategory(),
                "Переименование после установки",
                saved.getDescription(),
                saved.getWidth(),
                saved.getHeight(),
                saved.getDepth()
        );
        assertThrows(
                IllegalStateException.class,
                () -> equipmentService.save(changedAfterUse)
        );

        assertThrows(
                IllegalStateException.class,
                () -> equipmentService.delete(saved.getId())
        );
        assertTrue(equipmentRepository.existsById(saved.getId()));
    }

    @Test
    void findPage_shouldLoadProjectAssociationsInBatches() {
        EmployeeEntity employeeEntity = new EmployeeEntity();
        employeeEntity.setFirstName("Тест");
        employeeEntity.setLastName("Каталог");
        employeeEntity.setEmail("project-page-statistics@example.test");
        employeeEntity.setEncryptedPassword("encoded-password");
        employeeEntity.setRegistrationDate(LocalDate.of(2026, 1, 10));
        employeeEntity.setRole(Role.ROLE_ADMIN);
        employeeEntity = employeeRepository.saveAndFlush(employeeEntity);

        Employee employee = EmployeeEntityMapper.toDomain(employeeEntity);
        for (int index = 0; index < 5; index++) {
            ALSDTO alsDTO = TestDataFactory.validALSDTO(null);
            alsDTO.setDepth(500 + index);
            ALS preparedALS = alsService.prepareConfiguration(
                    null,
                    ALSDtoMapper.toDomain(alsDTO, TestDataFactory.createSizeBounds())
            );
            ALS savedALS = alsService.saveALS(preparedALS);
            ALSEntity alsEntity = alsRepository.findById(savedALS.getId()).orElseThrow();

            Project project = new Project(
                    "Проект для проверки пакетной загрузки " + index,
                    "Тестовая компания",
                    LocalDate.of(2026, 1, 10),
                    employee
            );
            project.addALS(savedALS);

            ProjectEntity projectEntity = ProjectEntityMapper.toEntity(
                    project,
                    employeeEntity,
                    employeeEntity,
                    Map.of(savedALS, alsEntity)
            );
            projectRepository.saveAndFlush(projectEntity);
        }

        entityManager.flush();
        entityManager.clear();

        Statistics statistics = entityManagerFactory
                .unwrap(SessionFactory.class)
                .getStatistics();
        statistics.clear();

        var page = projectService.findPage(
                new ProjectCatalogFilter(
                        null, null, null, null,
                        null, null, null, null,
                        null, null, null, null
                ),
                PageRequest.of(0, 20)
        );

        long statementCount = statistics.getPrepareStatementCount();
        assertEquals(5, page.getTotalElements());
        assertTrue(page.getContent().stream()
                        .allMatch(project -> project.getQuantityALS().size() == 1),
                "Каждый проект должен восстановить свою конфигурацию ALS");
        assertTrue(statementCount <= 12,
                "Загрузка страницы пяти проектов должна использовать пакетную загрузку связей; SQL-запросов: "
                        + statementCount);
    }

    @Test
    void projectAggregate_shouldRoundTripThroughMySqlWithoutLosingAssociations() {
        EmployeeEntity employeeEntity = new EmployeeEntity();
        employeeEntity.setFirstName("Тест");
        employeeEntity.setLastName("Persistence");
        employeeEntity.setEmail("persistence@example.test");
        employeeEntity.setEncryptedPassword("encoded-password");
        employeeEntity.setRegistrationDate(LocalDate.of(2026, 1, 10));
        employeeEntity.setRole(Role.ROLE_ADMIN);
        employeeEntity = employeeRepository.saveAndFlush(employeeEntity);

        ALS domainALS = TestDataFactory.validALS(null);
        domainALS.addStorageModule(TestDataFactory.validLB(301L));
        domainALS.addStorageModule(TestDataFactory.validLB(302L));
        domainALS.addStorageModule(TestDataFactory.validLB(303L));
        Map<Module, ModuleEntity> resolvedModules = new HashMap<>();

        ALSEntity alsEntity = ALSEntityMapper.toEntity(domainALS, resolveModules(domainALS, resolvedModules));
        alsEntity = alsRepository.saveAndFlush(alsEntity);

        Employee createdBy = EmployeeEntityMapper.toDomain(employeeEntity);
        Project domainProject = new Project(
                "Persistence round-trip",
                "Test company",
                LocalDate.of(2026, 1, 10),
                createdBy
        );
        domainProject.addALS(domainALS);
        domainProject.addALS(domainALS);

        Long employeeId = employeeEntity.getId();
        Long alsId = alsEntity.getId();

        ProjectEntity projectEntity = ProjectEntityMapper.toEntity(
                domainProject,
                employeeEntity,
                employeeEntity,
                Map.of(domainALS, alsRepository.findById(alsId).orElseThrow())
        );
        ProjectEntity savedProject =
                projectRepository.saveAndFlush(projectEntity);

        employeeEntity.setActive(false);
        employeeRepository.saveAndFlush(employeeEntity);

        Long projectId = savedProject.getId();
        entityManager.clear();

        ProjectEntity restoredEntity =
                projectRepository.findById(projectId).orElseThrow();
        Project restoredProject =
                restoreProjectEntity(restoredEntity);

        assertEquals(2, restoredProject.getQuantity(domainALS));
        assertEquals(domainProject.getDescription(), restoredProject.getDescription());

        assertFalse(restoredEntity.getCreatedBy().isActive());
        assertEquals(employeeId, restoredEntity.getCreatedBy().getId());
        assertEquals(employeeId, restoredEntity.getUpdatedBy().getId());

        assertEquals(1, restoredEntity.getAlsEntries().size());
        assertEquals(2, restoredEntity.getAlsEntries().get(0).getQuantity());

        ALSEntity restoredALSEntity =
                restoredEntity.getAlsEntries().get(0).getAls();
        assertEquals(6, restoredALSEntity.getModules().size());
        for (int index = 0; index < restoredALSEntity.getModules().size(); index++) {
            assertEquals(
                    index,
                    restoredALSEntity.getModules().get(index).getModuleOrder()
            );
        }

        ALS restoredALS = restoreAlsEntity(restoredALSEntity);
        assertEquals(domainALS, restoredALS);
        assertEquals("CENTER", restoredALS.getPositionControlModule().name());

        LCEntity restoredLC = restoredALSEntity.getModules().stream()
                .map(association ->
                        association.getModule())
                .filter(LCEntity.class::isInstance)
                .map(LCEntity.class::cast)
                .findFirst()
                .orElseThrow();

        assertEquals(0, restoredLC.getEquipment().size());
        assertEquals(alsId, restoredALSEntity.getId());
    }

    @Test
    void lbcAggregate_shouldRoundTripEquipmentQuantitiesAndControlOptions() {
        var lbcALS = TestDataFactory.validLBCALSDTO(2L);
        Equipment display = persistEquipment(
                EquipmentFunctionalType.DISPLAY, DisplayPurpose.INCH_10,
                EquipmentCategory.DISPLAY, "Дисплей 10");
        Equipment barcode = persistEquipment(
                EquipmentFunctionalType.ACCESS, AccessPurpose.BAR_CODE,
                EquipmentCategory.BAR_READER, "Сканер штрихкода");
        Equipment rfid = persistEquipment(
                EquipmentFunctionalType.ACCESS, AccessPurpose.RFID,
                EquipmentCategory.RFID_READER, "RFID-считыватель");
        FunctionalConfigurationDTO lbcFunctional = lbcALS.getLBC().getFunctionalConfiguration();
        lbcFunctional.setDisplay(DisplayPurpose.INCH_10);
        lbcFunctional.setAccess(Set.of(AccessPurpose.RFID, AccessPurpose.BAR_CODE));
        lbcFunctional.setPayment(PaymentPurpose.NONE);
        lbcFunctional.setPrinter(PrinterPurpose.ABSENT);
        lbcALS.getLBC().setSelectedEquipment(List.of(
                selectedEquipment(display, 1),
                selectedEquipment(barcode, 2),
                selectedEquipment(rfid, 1)));

        ALS domainALS = restoreAlsDto(lbcALS);
        Map<Module, ModuleEntity> resolvedModules = new HashMap<>();

        ALSEntity alsEntity = ALSEntityMapper.toEntity(domainALS, resolveModules(domainALS, resolvedModules));
        Long alsId = alsRepository.saveAndFlush(alsEntity).getId();

        entityManager.clear();

        ALSEntity restoredEntity = alsRepository.findById(alsId).orElseThrow();
        ALS restoredALS = restoreAlsEntity(restoredEntity);
        LBCEntity restoredLBC = (LBCEntity) restoredEntity.getModules().get(0).getModule();

        assertEquals(domainALS, restoredALS);
        assertEquals(3, restoredLBC.getEquipment().size());
        assertEquals(
                2,
                restoredLBC.getEquipment().stream()
                        .filter(item -> item.getEquipment().getId().equals(barcode.getId()))
                        .findFirst()
                        .orElseThrow()
                        .getQuantity()
        );
        assertEquals(Set.of(AccessPurpose.RFID, AccessPurpose.BAR_CODE),
                restoredLBC.getAccessPurposes());
        assertEquals(PaymentPurpose.NONE,
                restoredLBC.getPaymentPurpose());
    }

    @Test
    void replacingOneAlsInProject_shouldPreserveOtherInstancesAndConfigurations() {
        EmployeeEntity employeeEntity = new EmployeeEntity();
        employeeEntity.setFirstName("Тест");
        employeeEntity.setLastName("ALS replacement");
        employeeEntity.setEmail("als-replacement@example.test");
        employeeEntity.setEncryptedPassword("encoded-password");
        employeeEntity.setRegistrationDate(LocalDate.of(2026, 1, 10));
        employeeEntity.setRole(Role.ROLE_ADMIN);
        employeeEntity = employeeRepository.saveAndFlush(employeeEntity);

        ALS originalALS = TestDataFactory.validALS(null);
        ALS otherALS = TestDataFactory.restoreALS(TestDataFactory.validLBCALSDTO(null));

        ALSDTO changedDTO = TestDataFactory.validALSDTO(null);
        changedDTO.getLbList().get(1).setCountCells(4);
        ALS changedALS = TestDataFactory.restoreALS(changedDTO);

        Map<Module, ModuleEntity> resolvedModules = new HashMap<>();
        ALSEntity originalEntity = alsRepository.saveAndFlush(
                ALSEntityMapper.toEntity(originalALS, resolveModules(originalALS, resolvedModules))
        );
        ALSEntity otherEntity = alsRepository.saveAndFlush(
                ALSEntityMapper.toEntity(otherALS, resolveModules(otherALS, resolvedModules))
        );

        Project domainProject = new Project(
                "ALS replacement",
                "Test company",
                LocalDate.of(2026, 1, 10),
                EmployeeEntityMapper.toDomain(employeeEntity)
        );
        domainProject.addALS(originalALS);
        domainProject.addALS(originalALS);
        domainProject.addALS(otherALS);

        ProjectEntity projectEntity = ProjectEntityMapper.toEntity(
                domainProject,
                employeeEntity,
                employeeEntity,
                Map.of(originalALS, originalEntity, otherALS, otherEntity)
        );
        Long projectId = projectRepository.saveAndFlush(projectEntity).getId();
        Long originalAlsId = originalEntity.getId();
        Long otherAlsId = otherEntity.getId();

        ALSEntity changedEntity = alsRepository.saveAndFlush(
                ALSEntityMapper.toEntity(changedALS, resolveModules(changedALS, resolvedModules))
        );
        Long changedAlsId = changedEntity.getId();

        entityManager.clear();

        ProjectEntity managedProjectEntity =
                projectRepository.findById(projectId).orElseThrow();
        Project restoredProject = restoreProjectEntity(managedProjectEntity);
        restoredProject.replaceALS(originalALS, changedALS);

        Map<Long, ALSEntity> persistedConfigurations = Map.of(
                originalAlsId, alsRepository.findById(originalAlsId).orElseThrow(),
                otherAlsId, alsRepository.findById(otherAlsId).orElseThrow(),
                changedAlsId, alsRepository.findById(changedAlsId).orElseThrow()
        );

        ProjectEntityMapper.updateEntity(
                restoredProject,
                managedProjectEntity,
                employeeEntity,
                employeeEntity,
                Map.of(
                        originalALS, persistedConfigurations.get(originalAlsId),
                        otherALS, persistedConfigurations.get(otherAlsId),
                        changedALS, persistedConfigurations.get(changedAlsId)
                )
        );
        projectRepository.saveAndFlush(managedProjectEntity);
        entityManager.clear();

        ProjectEntity restoredEntity =
                projectRepository.findById(projectId).orElseThrow();
        Project finalProject = restoreProjectEntity(restoredEntity);

        assertEquals(1, finalProject.getQuantity(originalALS));
        assertEquals(1, finalProject.getQuantity(changedALS));
        assertEquals(1, finalProject.getQuantity(otherALS));
        assertEquals(3, restoredEntity.getAlsEntries().size());
        assertTrue(restoredEntity.getAlsEntries().stream()
                .anyMatch(entry -> entry.getAls().getId().equals(originalAlsId)));
        assertTrue(restoredEntity.getAlsEntries().stream()
                .anyMatch(entry -> entry.getAls().getId().equals(changedAlsId)));
        assertTrue(restoredEntity.getAlsEntries().stream()
                .anyMatch(entry -> entry.getAls().getId().equals(otherAlsId)));

        ALSEntity restoredOriginalEntity =
                alsRepository.findById(originalAlsId).orElseThrow();
        ALSEntity restoredChangedEntity =
                alsRepository.findById(changedAlsId).orElseThrow();

        Set<Long> originalModuleIds = restoredOriginalEntity.getModules().stream()
                .map(association -> association.getModule().getId())
                .collect(java.util.stream.Collectors.toSet());
        Set<Long> changedModuleIds = restoredChangedEntity.getModules().stream()
                .map(association -> association.getModule().getId())
                .collect(java.util.stream.Collectors.toSet());

        assertEquals(
                2,
                originalModuleIds.stream()
                        .filter(changedModuleIds::contains)
                        .count()
        );

        ALS restoredChangedALS =
                restoreAlsEntity(restoredChangedEntity);
        assertEquals(
                List.of("LEFT", "RIGHT"),
                restoredChangedALS.getStorageModules().stream()
                        .map(storageModule ->
                                storageModule.getDirectionDoorOpening().name())
                        .toList()
        );
        assertEquals(
                List.of(3, 2, 1, 7, 6, 5, 4),
                restoredChangedALS.getStorageModules().stream()
                        .flatMap(storageModule ->
                                storageModule.getCells().stream())
                        .map(cell -> cell.getNumber())
                        .toList()
        );
    }


    @Test
    void projectService_shouldReplaceOnlySelectedAlsAndPreserveOtherConfigurations() {
        EmployeeEntity employeeEntity = new EmployeeEntity();
        employeeEntity.setFirstName("Тест");
        employeeEntity.setLastName("Project owner");
        employeeEntity.setEmail("project-owner@example.test");
        employeeEntity.setEncryptedPassword("encoded-password");
        employeeEntity.setRegistrationDate(LocalDate.of(2026, 1, 10));
        employeeEntity.setRole(Role.ROLE_ADMIN);
        employeeEntity = employeeRepository.saveAndFlush(employeeEntity);

        EmployeePrincipal principal = new EmployeePrincipal(
                employeeEntity.getId(),
                employeeEntity.getEmail(),
                employeeEntity.getEncryptedPassword(),
                employeeEntity.getRole(),
                employeeEntity.isActive()
        );
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        principal,
                        null,
                        principal.getAuthorities()
                )
        );

        try {
            Employee employee = EmployeeEntityMapper.toDomain(employeeEntity);
            ALS repeatedALS = alsService.prepareConfiguration(
                    null, restoreAlsDto(TestDataFactory.validALSDTO(null)));
            ALS independentALS = alsService.prepareConfiguration(
                    null, restoreAlsDto(TestDataFactory.validLBCALSDTO(null)));

            Project requested = new Project(
                    "ProjectService replacement",
                    "Test company",
                    LocalDate.of(2026, 1, 10),
                    employee
            );
            requested.addALS(repeatedALS);
            requested.addALS(repeatedALS);
            requested.addALS(independentALS);

            Project savedProject = projectService.saveProject(requested,
                    employeeEntity.getId());
            List<ALS> savedConfigurations =
                    new ArrayList<>(savedProject.getQuantityALS().keySet());
            ALS originalConfiguration = savedConfigurations.get(0).copy();
            ALS independentConfiguration = savedConfigurations.get(1).copy();
            Long projectId = savedProject.getId();
            Long selectedAlsId = originalConfiguration.getId();
            Long independentAlsId = independentConfiguration.getId();
            LocalDate originalCreatedAt = savedProject.getCreatedAt();

            EmployeeEntity editorEntity = new EmployeeEntity();
            editorEntity.setFirstName("Тест");
            editorEntity.setLastName("Project editor");
            editorEntity.setEmail("project-editor@example.test");
            editorEntity.setEncryptedPassword("encoded-password");
            editorEntity.setRegistrationDate(LocalDate.of(2026, 1, 10));
            editorEntity.setRole(Role.ROLE_ADMIN);
            editorEntity = employeeRepository.saveAndFlush(editorEntity);

            EmployeePrincipal editorPrincipal = new EmployeePrincipal(
                    editorEntity.getId(),
                    editorEntity.getEmail(),
                    editorEntity.getEncryptedPassword(),
                    editorEntity.getRole(),
                    editorEntity.isActive()
            );
            SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken(
                            editorPrincipal,
                            null,
                            editorPrincipal.getAuthorities()
                    )
            );

            Project tamperedProject = Project.restore(
                    savedProject.getName(),
                    savedProject.getCompany(),
                    LocalDate.of(2000, 1, 1),
                    EmployeeEntityMapper.toDomain(editorEntity),
                    LocalDate.of(2000, 1, 1),
                    employee,
                    Map.of()
            );
            tamperedProject.setId(projectId);
            Project updatedMetadata = projectService.saveProject(tamperedProject,
                    editorEntity.getId());

            assertEquals(
                    savedProject.getQuantityALS().entrySet().stream()
                            .collect(java.util.stream.Collectors.toMap(
                                    entry -> entry.getKey().getId(), Map.Entry::getValue)),
                    updatedMetadata.getQuantityALS().entrySet().stream()
                            .collect(java.util.stream.Collectors.toMap(
                                    entry -> entry.getKey().getId(), Map.Entry::getValue)),
                    "Пустой состав в запросе должен сохранять ранее сохранённые конфигурации ALS"
            );
            assertEquals(employeeEntity.getId(), updatedMetadata.getCreatedBy().getId());
            assertEquals(originalCreatedAt, updatedMetadata.getCreatedAt());
            assertEquals(editorEntity.getId(), updatedMetadata.getUpdatedBy().getId());
            assertEquals(LocalDate.now(), updatedMetadata.getUpdatedAt());

            ALS changedALS = projectService.addLBAtProject(projectId, selectedAlsId,
                    editorEntity.getId());
            LB changedLB = changedALS.getStorageModules().stream()
                    .filter(LB.class::isInstance)
                    .map(LB.class::cast)
                    .findFirst()
                    .orElseThrow();
            LB selectedLB = projectService.findLBInProject(
                    projectId, changedALS.getId(), changedLB.getInstanceId());
            assertEquals(changedLB.getId(), selectedLB.getId());
            assertEquals(changedLB.getInstanceId(), selectedLB.getInstanceId());
            LBDTO changedLBDTO = LBDtoMapper.toDto(changedLB, null);
            changedLBDTO.setCountCells(4);
            LB replacementLB = LBDtoMapper.toDomain(
                    changedLBDTO,
                    TestDataFactory.createSizeBounds()
            );
            changedALS = projectService.saveLBAtProject(
                    projectId,
                    changedALS.getId(),
                    changedLB.getInstanceId(),
                    replacementLB,
                    editorEntity.getId());
            changedLB = changedALS.getStorageModules().stream()
                    .filter(LB.class::isInstance)
                    .map(LB.class::cast)
                    .filter(lb -> replacementLB.getInstanceId().equals(lb.getInstanceId()))
                    .findFirst()
                    .orElseThrow();
            assertEquals(4, changedLB.getCountCells());
            assertEquals(replacementLB.getInstanceId(), changedLB.getInstanceId());

            Long removedLBId = changedALS.getStorageModules().stream()
                    .filter(LB.class::isInstance)
                    .map(LB.class::cast)
                    .skip(1)
                    .map(LB::getInstanceId)
                    .findFirst()
                    .orElseThrow();
            changedALS = projectService.deleteLBAtProject(
                    projectId,
                    changedALS.getId(),
                    removedLBId,
                    editorEntity.getId());
            assertEquals(2, changedALS.getStorageModules().size());

            LCDTO changedLCDTO = LCDtoMapper.toDto(changedALS.getLC());
            Equipment barcodeScanner = persistEquipment(
                    EquipmentFunctionalType.ACCESS, AccessPurpose.BAR_CODE,
                    EquipmentCategory.BAR_READER, "Сканер штрихкода для LC");
            changedLCDTO.getFunctionalConfiguration().setAccess(Set.of(AccessPurpose.BAR_CODE));
            com.lb_calc_web.dto.EquipmentDTO selectedBarcodeScannerInput =
                    com.lb_calc_web.mapper.dto.EquipmentDtoMapper.toDto(barcodeScanner);
            selectedBarcodeScannerInput.setQuantity(1);
            changedLCDTO.setSelectedEquipment(List.of(selectedBarcodeScannerInput));
            ALS changedWithLC = projectService.saveControlModuleAtProject(
                    projectId,
                    changedALS.getId(),
                    changedLCDTO.getId(),
                    LCDtoMapper.toDomain(changedLCDTO, TestDataFactory.createSizeBounds()),
                    editorEntity.getId());
            var selectedLCEquipment = LCDtoMapper.toDto(changedWithLC.getLC()).getSelectedEquipment();
            assertEquals(2, selectedLCEquipment.size());
            var selectedBarcodeScanner = selectedLCEquipment.stream()
                    .filter(item -> barcodeScanner.getId().equals(item.getId()))
                    .findFirst().orElseThrow();
            assertEquals(1, selectedBarcodeScanner.getQuantity());
            assertTrue(selectedLCEquipment.stream().anyMatch(item ->
                    item.getFunctionalType() == EquipmentFunctionalType.DISPLAY
                            && item.getId() != null));

            LBCDTO changedLBCDTO = LBCDtoMapper.toDto(independentConfiguration.getLBC(), null);
            changedLBCDTO.getFunctionalConfiguration().setAccess(Set.of(AccessPurpose.BAR_CODE));
            changedLBCDTO.setSelectedEquipment(List.of(selectedBarcodeScanner));
            ALS changedWithLBC = projectService.saveControlModuleAtProject(
                    projectId,
                    independentAlsId,
                    changedLBCDTO.getId(),
                    LBCDtoMapper.toDomain(changedLBCDTO, TestDataFactory.createSizeBounds()),
                    editorEntity.getId());
            assertEquals(
                    Set.of(AccessPurpose.BAR_CODE),
                    LBCDtoMapper.toDto(changedWithLBC.getLBC(), null)
                            .getFunctionalConfiguration().getAccess()
            );

            ALS regeneratedLBC = projectService.replaceWithNewLBCAtProject(
                    projectId,
                    changedWithLBC.getId(),
                    editorEntity.getId());
            // Идентичная конфигурация LBC переиспользуется глобальным Find-or-Create.
            assertEquals(changedWithLBC.getLBC().getId(), regeneratedLBC.getLBC().getId());
            assertNotEquals(independentAlsId, regeneratedLBC.getId());

            entityManager.flush();
            entityManager.clear();

            ProjectEntity restoredEntity =
                    projectRepository.findById(projectId).orElseThrow();
            assertEquals(employeeEntity.getId(), restoredEntity.getCreatedBy().getId());
            assertEquals(editorEntity.getId(), restoredEntity.getUpdatedBy().getId());
            assertEquals(originalCreatedAt, restoredEntity.getCreatedAt());
            assertEquals(LocalDate.now(), restoredEntity.getUpdatedAt());

            Project restoredProject = restoreProjectEntity(restoredEntity);

            assertEquals(1, restoredProject.getQuantity(originalConfiguration));
            assertEquals(0, restoredProject.getQuantity(independentConfiguration));
            assertEquals(1, restoredProject.getQuantity(changedWithLC));
            assertEquals(1, restoredProject.getQuantity(regeneratedLBC));
            assertEquals(3, restoredEntity.getAlsEntries().size());

            ALSEntity restoredChangedLCEntity =
                    alsRepository.findById(changedWithLC.getId()).orElseThrow();
            ALS restoredChangedLC =
                    restoreAlsEntity(restoredChangedLCEntity);
            assertEquals(2, restoredChangedLC.getStorageModules().size());
            assertEquals(
                    List.of(4, 3, 2, 1, 7, 6, 5),
                    restoredChangedLC.getStorageModules().stream()
                            .flatMap(storageModule -> storageModule.getCells().stream())
                            .map(cell -> cell.getNumber())
                            .toList()
            );

            ProjectDTO restoredDTO =
                    ProjectDtoMapper.toDto(projectService.findById(projectId), null);
            ALSDTO persistedLCConfiguration = restoredDTO.getAlsList().stream()
                    .filter(value -> value.getId().equals(changedWithLC.getId()))
                    .findFirst()
                    .orElseThrow();
            assertEquals(2, persistedLCConfiguration.getLC().getSelectedEquipment().size());
            var persistedBarcodeScanner = persistedLCConfiguration.getLC().getSelectedEquipment().stream()
                    .filter(item -> barcodeScanner.getId().equals(item.getId()))
                    .findFirst().orElseThrow();
            assertEquals(1, persistedBarcodeScanner.getQuantity());
            assertTrue(persistedLCConfiguration.getLC().getSelectedEquipment().stream().anyMatch(item ->
                    item.getFunctionalType() == EquipmentFunctionalType.DISPLAY
                            && item.getId() != null));

            ALSDTO persistedLBCConfiguration = restoredDTO.getAlsList().stream()
                    .filter(value -> value.getId().equals(regeneratedLBC.getId()))
                    .findFirst()
                    .orElseThrow();
            assertEquals(
                    LBCDtoMapper.toDto(regeneratedLBC.getLBC(), null)
                            .getFunctionalConfiguration().getAccess(),
                    persistedLBCConfiguration.getLBC()
                            .getFunctionalConfiguration().getAccess()
            );
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
    private com.lb_calc_web.dto.EquipmentDTO selectedEquipment(Equipment equipment, int quantity) {
        com.lb_calc_web.dto.EquipmentDTO dto =
                com.lb_calc_web.mapper.dto.EquipmentDtoMapper.toDto(equipment);
        dto.setQuantity(quantity);
        return dto;
    }

    private Equipment persistEquipment(
            EquipmentFunctionalType functionalType,
            com.lb_calc_web.domain.equipment.EquipmentPurpose purpose,
            EquipmentCategory category,
            String name
    ) {
        Equipment domain = new Equipment(
                null, functionalType, purpose, category, name, "",
                120, 50, 30
        );
        EquipmentEntity saved = equipmentRepository.saveAndFlush(
                EquipmentEntityMapper.toEntity(domain));
        return EquipmentEntityMapper.toDomain(saved);
    }



    @Test
    void replaceControlModuleAndSaveALS_shouldLoadAndPersistByAggregateId() {
        ALS source = alsService.prepareConfiguration(null, TestDataFactory.validALS(null));
        ALS saved = alsService.saveALS(source);
        Long alsId = saved.getId();
        Long controlInstanceId = ((Module) saved.getControlModule()).getInstanceId();
        com.lb_calc_web.domain.model.LC replacement = saved.getLC();

        ALS updated = alsService.replaceControlModuleAndSaveALS(alsId, replacement);
        ALS restored = alsService.findById(alsId);

        assertEquals(alsId, updated.getId());
        assertEquals(controlInstanceId,
                ((Module) updated.getControlModule()).getInstanceId());
        assertEquals(controlInstanceId,
                ((Module) restored.getControlModule()).getInstanceId());
    }


    @Test
    void repeatedLbConfigurations_shouldKeepIndependentOccurrenceIdentityAcrossReplaceAndDelete() {
        ALS source = alsService.prepareConfiguration(null, TestDataFactory.validALS(null));
        LB first = source.getStorageModules().stream()
                .filter(LB.class::isInstance).map(LB.class::cast).findFirst().orElseThrow();
        source.addStorageModule(first);

        ALS saved = alsService.saveALS(source);
        ALS restored = alsService.findById(saved.getId());
        List<LB> modules = restored.getStorageModules().stream()
                .filter(LB.class::isInstance).map(LB.class::cast).toList();
        assertEquals(3, modules.size());

        LB firstOccurrence = null;
        LB secondOccurrence = null;
        for (int firstIndex = 0; firstIndex < modules.size() && firstOccurrence == null; firstIndex++) {
            for (int secondIndex = firstIndex + 1; secondIndex < modules.size(); secondIndex++) {
                if (modules.get(firstIndex).getId().equals(modules.get(secondIndex).getId())) {
                    firstOccurrence = modules.get(firstIndex);
                    secondOccurrence = modules.get(secondIndex);
                    break;
                }
            }
        }

        assertNotNull(firstOccurrence, "В ALS должны присутствовать повторные ссылки на одну конфигурацию LB");
        assertNotNull(secondOccurrence);
        assertNotNull(firstOccurrence.getInstanceId());
        assertNotNull(secondOccurrence.getInstanceId());
        assertNotEquals(firstOccurrence.getInstanceId(), secondOccurrence.getInstanceId());

        Long firstInstanceId = firstOccurrence.getInstanceId();
        Long secondInstanceId = secondOccurrence.getInstanceId();
        List<Long> originalModuleOrder = restored.getModules().stream()
                .map(Module::getInstanceId).toList();
        LB changedConfiguration = secondOccurrence.copy();
        changedConfiguration.setCountCells(changedConfiguration.getCountCells() + 1);
        int expectedCellCount = secondOccurrence.getCountCells() + 1;
        assertEquals(expectedCellCount, changedConfiguration.getCountCells());
        ALS replaced = alsService.replaceLBAndSaveALS(
                restored.getId(), secondInstanceId, changedConfiguration);
        List<LB> afterReplacement = replaced.getStorageModules().stream()
                .filter(LB.class::isInstance).map(LB.class::cast).toList();
        assertEquals(3, afterReplacement.size());
        assertEquals(originalModuleOrder, replaced.getModules().stream()
                .map(Module::getInstanceId).toList(), "Замена должна сохранять физический порядок ALS");
        LB replacedOccurrence = afterReplacement.stream()
                .filter(lb -> secondInstanceId.equals(lb.getInstanceId()))
                .findFirst().orElseThrow();
        assertEquals(firstInstanceId, afterReplacement.stream()
                .filter(lb -> firstInstanceId.equals(lb.getInstanceId()))
                .findFirst().orElseThrow().getInstanceId());
        assertEquals(secondInstanceId, replacedOccurrence.getInstanceId());
        assertEquals(expectedCellCount, replacedOccurrence.getCountCells());
        assertNotEquals(secondOccurrence.getId(), replacedOccurrence.getId(),
                "Изменённая конфигурация должна получить новый каталожный ID");

        ALS deleted = alsService.deleteLBAndSaveALS(replaced.getId(), secondInstanceId);
        List<LB> afterDeletion = deleted.getStorageModules().stream()
                .filter(LB.class::isInstance).map(LB.class::cast).toList();
        assertEquals(2, afterDeletion.size());
        List<Long> expectedOrderAfterDeletion = new ArrayList<>(originalModuleOrder);
        expectedOrderAfterDeletion.remove(secondInstanceId);
        assertEquals(expectedOrderAfterDeletion, deleted.getModules().stream()
                .map(Module::getInstanceId).toList(), "Удаление должно сохранить порядок оставшихся модулей");
        assertTrue(afterDeletion.stream().anyMatch(lb -> firstInstanceId.equals(lb.getInstanceId())));
        assertFalse(afterDeletion.stream().anyMatch(lb -> secondInstanceId.equals(lb.getInstanceId())));
    }


    @Test
    void saveLC_shouldUpdateEquipmentConfigurationWithoutPreliminaryFlush() {
        LC initial = alsService.prepareConfiguration(
                null, TestDataFactory.validALS(null)).getLC();
        LC saved = lcService.saveLC(initial);

        LC changed = saved.copy();
        FunctionalConfiguration current = changed.getControlConfiguration().getFunctionalConfiguration();
        Set<AccessPurpose> updatedAccess = new java.util.HashSet<>(current.getAccess());
        if (!updatedAccess.add(AccessPurpose.PIN)) {
            updatedAccess.remove(AccessPurpose.PIN);
        }
        changed.setFunctionalConfiguration(new FunctionalConfiguration(
                current.getDisplay(), updatedAccess, current.getPayment(), current.getPrinter()));

        LC updated = lcService.saveLC(changed);
        assertEquals(saved.getId(), updated.getId());

        entityManager.flush();
        entityManager.clear();
        LC restored = lcService.findById(saved.getId());
        assertEquals(updatedAccess, restored.getControlConfiguration()
                .getFunctionalConfiguration().getAccess());

        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
        lcService.saveLC(restored);
        entityManager.flush();
        assertEquals(0, statistics.getCollectionRemoveCount());
        assertEquals(0, statistics.getCollectionRecreateCount());
    }

    @Test
    void saveLBC_shouldUpdateEquipmentConfigurationWithoutPreliminaryFlush() {
        ALS initial = restoreAlsDto(TestDataFactory.validLBCALSDTO(null));
        LBC saved = lbcService.saveLBC(initial.getLBC());

        LBC changed = saved.copy();
        FunctionalConfiguration current = changed.getControlConfiguration().getFunctionalConfiguration();
        Set<AccessPurpose> updatedAccess = new java.util.HashSet<>(current.getAccess());
        if (!updatedAccess.add(AccessPurpose.PIN)) {
            updatedAccess.remove(AccessPurpose.PIN);
        }
        changed.setFunctionalConfiguration(new FunctionalConfiguration(
                current.getDisplay(), updatedAccess, current.getPayment(), current.getPrinter()));

        LBC updated = lbcService.saveLBC(changed);
        assertEquals(saved.getId(), updated.getId());

        entityManager.flush();
        entityManager.clear();
        LBC restored = lbcService.findById(saved.getId());
        assertEquals(updatedAccess, restored.getControlConfiguration()
                .getFunctionalConfiguration().getAccess());

        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
        lbcService.saveLBC(restored);
        entityManager.flush();
        assertEquals(0, statistics.getCollectionRemoveCount());
        assertEquals(0, statistics.getCollectionRecreateCount());
    }


    private ALS restoreAlsEntity(ALSEntity entity) {
        return ALSEntityMapper.toDomain(entity, TestDataFactory.createSizeBounds());
    }

    private Project restoreProjectEntity(ProjectEntity entity) {
        return ProjectEntityMapper.toDomain(entity, TestDataFactory.createSizeBounds());
    }

    private ALS restoreAlsDto(ALSDTO dto) {
        ALS restored = ALSDtoMapper.toDomain(dto, TestDataFactory.createSizeBounds());
        return alsService.prepareConfiguration(null, restored);
    }

}
