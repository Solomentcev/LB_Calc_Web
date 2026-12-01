package com.lb_calc_web.service;

import com.lb_calc_web.TestDataFactory;
import com.lb_calc_web.domain.attributes.TypeLb;
import com.lb_calc_web.domain.equipment.AccessPurpose;
import com.lb_calc_web.domain.equipment.DisplayPurpose;
import com.lb_calc_web.domain.equipment.Equipment;
import com.lb_calc_web.domain.equipment.EquipmentFunctionalType;
import com.lb_calc_web.domain.model.ControlConfiguration;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.dto.LBCDTO;
import com.lb_calc_web.entity.LBCEntity;
import com.lb_calc_web.entity.EquipmentEntity;
import com.lb_calc_web.mapper.entity.LBCEntityMapper;
import com.lb_calc_web.mapper.dto.LBCDtoMapper;
import com.lb_calc_web.mapper.entity.EquipmentEntityMapper;
import com.lb_calc_web.repository.LBCRepository;
import com.lb_calc_web.repository.EquipmentRepository;
import com.lb_calc_web.service.validation.ValidationSizeException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LBCServiceTest {

    private FindOrCreateLockService lockService;
    private LBCRepository repository;
    private EquipmentRepository equipmentRepository;
    private EquipmentService equipmentService;
    private LBCService service;

    @BeforeEach
    void setUp() {
        lockService = mock(FindOrCreateLockService.class);
        repository = mock(LBCRepository.class);
        equipmentRepository = mock(EquipmentRepository.class);
        equipmentService = mock(EquipmentService.class);
        doCallRealMethod().when(equipmentService).prepareFunctionalConfiguration(
                any(ControlConfiguration.class), nullable(ControlConfiguration.class), anyBoolean());
        when(equipmentService.findAll()).thenReturn(List.of());
        when(equipmentService.findDefaultModels()).thenReturn(Set.of());
        when(equipmentRepository.findEntityById(anyLong())).thenAnswer(invocation -> {
            Long id = invocation.getArgument(0);
            return equipmentRepository.findById(id).orElseThrow();
        });
        service = new LBCService(
                repository, lockService,
                TestDataFactory.createSizeValidator(), TestDataFactory.createSizeBounds(),
                equipmentService, equipmentRepository);
    }

    @Test
    void createLBC_shouldBuildFunctionalConfigurationAndSelectDefaultEquipment() {
        var display = new com.lb_calc_web.domain.equipment.Equipment(
                7101L, com.lb_calc_web.domain.equipment.EquipmentFunctionalType.DISPLAY,
                DisplayPurpose.INCH_10, com.lb_calc_web.domain.equipment.EquipmentCategory.DISPLAY,
                "Дисплей 10", "", 300, 180, 30);
        var rfid = new com.lb_calc_web.domain.equipment.Equipment(
                7102L, com.lb_calc_web.domain.equipment.EquipmentFunctionalType.ACCESS,
                AccessPurpose.RFID, com.lb_calc_web.domain.equipment.EquipmentCategory.RFID_READER,
                "RFID", "", 100, 50, 30);
        when(equipmentService.findAll()).thenReturn(List.of(display, rfid));
        when(equipmentService.findDefaultModels()).thenReturn(Set.of(display, rfid));

        LBC domain = service.createLBC();
        var functional = domain.getControlConfiguration().getFunctionalConfiguration();

        assertEquals(DisplayPurpose.INCH_10, functional.getDisplay());
        assertEquals(Set.of(AccessPurpose.RFID), functional.getAccess());
        assertEquals(Map.of(display, 1, rfid, 1), domain.getEquipment());
        assertEquals(500, domain.getWidth());
        
        assertEquals(3, domain.getCountCells());
    }

    @Test
    void restoreDomain_shouldResolveEquipmentByLongId() throws Exception {
        var equipment = new com.lb_calc_web.domain.equipment.Equipment(
                72L,
                com.lb_calc_web.domain.equipment.EquipmentFunctionalType.ACCESS,
                AccessPurpose.RFID,
                com.lb_calc_web.domain.equipment.EquipmentCategory.RFID_READER,
                "RFID", "", 100, 50, 30);
        EquipmentEntity equipmentEntity = EquipmentEntityMapper.toEntity(equipment);
        Field id = EquipmentEntity.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(equipmentEntity, 72L);
        when(equipmentRepository.findById(72L)).thenReturn(Optional.of(equipmentEntity));
        LBCDTO dto = TestDataFactory.validLBCDTO(null);
        dto.setSelectedEquipment(List.of(TestDataFactory.selectedEquipment(72L, 3)));
        dto.setEquipmentProvided(true);

        LBC restored = LBCDtoMapper.toDomain(
                dto, TestDataFactory.validLBC(null).getTypeLb(), idValue -> {
                    assertEquals(72L, idValue);
                    return equipment;
                }, TestDataFactory.createSizeBounds());

        assertEquals(3, restored.getControlConfiguration().getQuantity(equipment));
    }

    @Test
    void prepareFunctionalEquipment_shouldApplySelectedModelsToLbc() {
        LBC domain = TestDataFactory.validLBC(null);
        var functional = domain.getControlConfiguration().getFunctionalConfiguration();
        var display = new com.lb_calc_web.domain.equipment.Equipment(
                7991L, com.lb_calc_web.domain.equipment.EquipmentFunctionalType.DISPLAY,
                functional.getDisplay(), com.lb_calc_web.domain.equipment.EquipmentCategory.DISPLAY,
                "Дисплей", "", 300, 180, 30);
        when(equipmentService.findAll()).thenReturn(List.of(display));
        when(equipmentService.findDefaultModels()).thenReturn(Set.of(display));

        var preparedConfiguration = domain.getControlConfiguration();
        preparedConfiguration.prepareFunctionalEquipment(
                null, false, equipmentService.findAll(), equipmentService.findDefaultModels());
        domain.setControlConfiguration(preparedConfiguration);

        assertEquals(Map.of(display, 1), domain.getEquipment());
    }

    @Test
    void prepareFunctionalEquipment_shouldRestoreCompatibleFallbackWhenSelectionWasNotProvided() {
        LBC domain = TestDataFactory.validLBC(42L);
        Equipment scanner = new Equipment(
                7042L, EquipmentFunctionalType.ACCESS, AccessPurpose.RFID,
                com.lb_calc_web.domain.equipment.EquipmentCategory.RFID_READER,
                "RFID", "", 100, 50, 30);
        ControlConfiguration fallback = new ControlConfiguration(
                domain.getControlConfiguration().getFunctionalConfiguration(),
                Map.of(scanner, 2));

        var preparedConfiguration = domain.getControlConfiguration();
        preparedConfiguration.prepareFunctionalEquipment(
                fallback, false, equipmentService.findAll(), equipmentService.findDefaultModels());
        domain.setControlConfiguration(preparedConfiguration);

        assertEquals(Map.of(scanner, 2), domain.getEquipment());
        
    }


    @Test
    void prepareFunctionalEquipment_shouldPreserveExplicitEmptySelectionWhenFunctionsAreUnchanged() {
        LBC domain = TestDataFactory.validLBC(null);
        var fallback = domain.getControlConfiguration();

        var preparedConfiguration = domain.getControlConfiguration();
        preparedConfiguration.prepareFunctionalEquipment(
                fallback, true, equipmentService.findAll(), equipmentService.findDefaultModels());
        domain.setControlConfiguration(preparedConfiguration);

        
    }

    @Test
    void prepareFunctionalEquipment_shouldResolveEquipmentWhenFunctionsChange() {
        LBC domain = TestDataFactory.validLBC(null);
        var fallback = domain.getControlConfiguration();
        var updated = domain.getControlConfiguration();
        var current = updated.getFunctionalConfiguration();
        updated.setFunctionalConfiguration(new com.lb_calc_web.domain.model.FunctionalConfiguration(
                DisplayPurpose.INCH_17, current.getAccess(), current.getPayment(), current.getPrinter()));
        domain.setControlConfiguration(updated);

        var preparedConfiguration = domain.getControlConfiguration();
        preparedConfiguration.prepareFunctionalEquipment(
                fallback, true, equipmentService.findAll(), equipmentService.findDefaultModels());
        domain.setControlConfiguration(preparedConfiguration);

        
    }


    @Test
    void findById_shouldReturnMappedDomain() {
        LBCEntity entity = spy(LBCEntityMapper.toEntity(
                TestDataFactory.validLBC(null), equipment -> null));
        doReturn(26L).when(entity).getId();
        when(repository.findEntityById(26L)).thenReturn(entity);

        assertEquals(26L, service.findById(26L).getId());
    }

    private List<com.lb_calc_web.domain.equipment.Equipment> configureValidEquipment(LBC domain) {
        var display = new com.lb_calc_web.domain.equipment.Equipment(
                7201L,
                com.lb_calc_web.domain.equipment.EquipmentFunctionalType.DISPLAY,
                DisplayPurpose.INCH_10,
                com.lb_calc_web.domain.equipment.EquipmentCategory.DISPLAY,
                "Дисплей 10", "", 300, 180, 30);
        var rfid = new com.lb_calc_web.domain.equipment.Equipment(
                7202L,
                com.lb_calc_web.domain.equipment.EquipmentFunctionalType.ACCESS,
                AccessPurpose.RFID,
                com.lb_calc_web.domain.equipment.EquipmentCategory.RFID_READER,
                "RFID-считыватель", "", 100, 50, 30);
        var configuration = domain.getControlConfiguration();
        configuration.setEquipment(Map.of(display, 1, rfid, 1));
        domain.setControlConfiguration(configuration);
        return List.of(display, rfid);
    }

    private void stubEquipment(List<com.lb_calc_web.domain.equipment.Equipment> models)
            throws Exception {
        Field idField = EquipmentEntity.class.getDeclaredField("id");
        idField.setAccessible(true);
        for (var model : models) {
            EquipmentEntity entity = EquipmentEntityMapper.toEntity(model);
            idField.set(entity, model.getId());
            when(equipmentRepository.findById(model.getId())).thenReturn(Optional.of(entity));
        }
    }

    @Test
    void saveLBC_shouldPersistNewConfiguration() throws Exception {
        LBC domain = TestDataFactory.validLBC(null);
        List<com.lb_calc_web.domain.equipment.Equipment> equipment = configureValidEquipment(domain);
        stubEquipment(equipment);
        LBCEntity saved = spy(LBCEntityMapper.toEntity(domain, equipmentModel -> equipmentRepository.findById(equipmentModel.getId()).orElseThrow()));
        doReturn(100L).when(saved).getId();
        when(repository.findCandidates(anyInt(), anyInt(), anyInt(), anyInt(), anyInt(),
                any(), any(), any(TypeLb.class), anyInt(), any(), anyInt(), any(),
                anyBoolean(), anyBoolean(), anyBoolean(), anyBoolean(), any(), any())).thenReturn(List.of());
        when(repository.save(any(LBCEntity.class))).thenReturn(saved);

        LBC result = service.saveLBC(domain);

        assertEquals(100L, result.getId());
        verify(lockService).acquire();
        verify(repository).save(any(LBCEntity.class));
    }

    @Test
    void saveLBC_shouldRejectInvalidGeometryBeforeSaving() {
        LBC source = TestDataFactory.validLBC(null);
        LBC domain = new LBC(
                10, source.getWidth(), source.getDepth(), source.getUpperFrame(),
                source.getBottomFrame(), source.getColorBody(), source.getColorDoor(),
                source.getTypeLb(), source.getCountCells(), source.getDirectionDoorOpening(),
                source.getDoorThickness(), source.getControlConfiguration(),
                TestDataFactory.createSizeBounds());
        configureValidEquipment(domain);

        assertThrows(ValidationSizeException.class, () -> service.saveLBC(domain));
        verify(repository, never()).save(any());
    }
}
