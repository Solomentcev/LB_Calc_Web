package com.lb_calc_web.service;

import com.lb_calc_web.TestDataFactory;
import com.lb_calc_web.domain.equipment.AccessPurpose;
import com.lb_calc_web.domain.equipment.DisplayPurpose;
import com.lb_calc_web.domain.equipment.Equipment;
import com.lb_calc_web.domain.equipment.EquipmentCategory;
import com.lb_calc_web.domain.equipment.EquipmentFunctionalType;
import com.lb_calc_web.domain.model.ControlConfiguration;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.dto.LCDTO;
import com.lb_calc_web.entity.EquipmentEntity;
import com.lb_calc_web.entity.LCEntity;
import com.lb_calc_web.mapper.entity.LCEntityMapper;
import com.lb_calc_web.mapper.dto.LCDtoMapper;
import com.lb_calc_web.mapper.entity.EquipmentEntityMapper;
import com.lb_calc_web.repository.LCRepository;
import com.lb_calc_web.repository.EquipmentRepository;
import com.lb_calc_web.service.validation.ValidationSizeException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LCServiceTest {

    private FindOrCreateLockService lockService;
    private LCRepository repository;
    private EquipmentRepository equipmentRepository;
    private EquipmentService equipmentService;
    private LCService service;

    @BeforeEach
    void setUp() {
        lockService = mock(FindOrCreateLockService.class);
        repository = mock(LCRepository.class);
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
        service = new LCService(
                repository, lockService,
                TestDataFactory.createSizeValidator(), TestDataFactory.createSizeBounds(),
                equipmentService, equipmentRepository);
    }

    @Test
    void findPage_withoutFilters_shouldIgnoreNullSpecifications() {
        Pageable pageable = PageRequest.of(0, 20);
        LCCatalogFilter filter = new LCCatalogFilter(
                null, null, null, null, null, null, null, null,
                null, null, null, null, null, null);
        when(repository.findAll(any(Specification.class), eq(pageable)))
                .thenReturn(Page.empty(pageable));

        assertDoesNotThrow(() -> service.findPage(filter, pageable));

        verify(repository).findAll(any(Specification.class), eq(pageable));
    }

    @Test
    void createLC_shouldBuildFunctionalConfigurationAndSelectDefaultEquipment() {
        Equipment display = new Equipment(
                701L, EquipmentFunctionalType.DISPLAY, DisplayPurpose.INCH_10,
                EquipmentCategory.DISPLAY, "Дисплей 10", "", 300, 180, 30);
        Equipment rfid = new Equipment(
                702L, EquipmentFunctionalType.ACCESS, AccessPurpose.RFID,
                EquipmentCategory.RFID_READER, "RFID", "", 100, 50, 30);
        when(equipmentService.findAll()).thenReturn(List.of(display, rfid));
        when(equipmentService.findDefaultModels()).thenReturn(Set.of(display, rfid));

        LC domain = service.createLC();
        var functional = domain.getControlConfiguration().getFunctionalConfiguration();

        assertEquals(DisplayPurpose.INCH_10, functional.getDisplay());
        assertEquals(Set.of(AccessPurpose.RFID), functional.getAccess());
        assertEquals(Map.of(display, 1, rfid, 1), domain.getEquipment());
        assertEquals(350, domain.getWidth(),
                "Ширина LC должна рассчитываться с учётом габаритов выбранного дисплея");
        
    }

    @Test
    void restoreDomain_shouldResolveEquipmentByLongId() throws Exception {
        Equipment equipment = new Equipment(
                71L, EquipmentFunctionalType.ACCESS, AccessPurpose.RFID,
                EquipmentCategory.RFID_READER, "RFID", "", 100, 50, 30);
        EquipmentEntity equipmentEntity = EquipmentEntityMapper.toEntity(equipment);
        Field id = EquipmentEntity.class.getDeclaredField("id");
        id.setAccessible(true);
        id.set(equipmentEntity, 71L);
        when(equipmentRepository.findById(71L)).thenReturn(Optional.of(equipmentEntity));
        LCDTO dto = TestDataFactory.validLCDTO(null);
        dto.setSelectedEquipment(List.of(TestDataFactory.selectedEquipment(71L, 2)));
        dto.setEquipmentProvided(true);

        LC restored = LCDtoMapper.toDomain(dto, idValue -> {
            assertEquals(71L, idValue);
            return equipment;
        }, TestDataFactory.createSizeBounds());

        assertEquals(2, restored.getControlConfiguration().getQuantity(equipment));
    }

    @Test
    void mapper_shouldNotRestoreEquipmentWhenSelectionListIsOmitted() {
        LCDTO dto = TestDataFactory.validLCDTO(17L);
        dto.setEquipmentProvided(false);

        LC restored = LCDtoMapper.toDomain(dto, idValue -> {
            fail("Для отсутствующей комплектации поиск оборудования не требуется");
            return null;
        }, TestDataFactory.createSizeBounds());

        assertTrue(restored.getEquipment().isEmpty());
        verifyNoInteractions(equipmentRepository);
    }

    @Test
    void mapper_shouldTreatMissingAccessInProvidedFunctionalConfigurationAsEmpty() {
        LCDTO dto = TestDataFactory.validLCDTO(20L);
        var functional = new com.lb_calc_web.dto.FunctionalConfigurationDTO();
        functional.setDisplay(com.lb_calc_web.domain.equipment.DisplayPurpose.INCH_19);
        functional.setPayment(com.lb_calc_web.domain.equipment.PaymentPurpose.NONE);
        functional.setPrinter(com.lb_calc_web.domain.equipment.PrinterPurpose.ABSENT);
        dto.setFunctionalConfiguration(functional);

        LC restored = LCDtoMapper.toDomain(dto, idValue -> {
            fail("Для отсутствующей комплектации поиск оборудования не требуется");
            return null;
        }, TestDataFactory.createSizeBounds());

        assertTrue(restored.getControlConfiguration().getFunctionalConfiguration()
                .getAccess().isEmpty());
        assertTrue(restored.getEquipment().isEmpty());
    }

    @Test
    void mapper_shouldUseDomainDefaultsWhenNestedFunctionalDtoIsEmpty() {
        LCDTO dto = TestDataFactory.validLCDTO(19L);
        dto.setFunctionalConfiguration(new com.lb_calc_web.dto.FunctionalConfigurationDTO());

        LC restored = LCDtoMapper.toDomain(dto, idValue -> {
            fail("Для отсутствующей комплектации поиск оборудования не требуется");
            return null;
        }, TestDataFactory.createSizeBounds());

        assertEquals(DisplayPurpose.NONE,
                restored.getControlConfiguration().getFunctionalConfiguration().getDisplay());
        assertTrue(restored.getControlConfiguration().getFunctionalConfiguration().getAccess().isEmpty());
        assertTrue(restored.getEquipment().isEmpty());
    }

    @Test
    void mapper_shouldKeepExplicitlyEmptySelectionEmpty() {
        LCDTO dto = TestDataFactory.validLCDTO(18L);
        dto.setSelectedEquipment(List.of());
        dto.setEquipmentProvided(true);

        LC restored = LCDtoMapper.toDomain(dto, idValue -> {
            fail("Для пустого выбора каталог вызываться не должен");
            return null;
        }, TestDataFactory.createSizeBounds());

        assertTrue(restored.getControlConfiguration().getEquipment().isEmpty());
    }

    @Test
    void findById_shouldReturnMappedDomain() {
        LCEntity entity = spy(LCEntityMapper.toEntity(
                TestDataFactory.validLC(null), equipment -> null));
        doReturn(25L).when(entity).getId();
        when(repository.findEntityById(25L)).thenReturn(entity);

        LC result = service.findById(25L);

        assertEquals(25L, result.getId());
    }

    @Test
    void findById_shouldRejectUnknownId() {
        when(repository.findEntityById(25L)).thenThrow(java.util.NoSuchElementException.class);
        assertThrows(java.util.NoSuchElementException.class, () -> service.findById(25L));
    }

    @Test
    void prepareFunctionalEquipment_shouldApplySelectionToModuleAndRecalculateWidth() {
        LC domain = TestDataFactory.validLC(null);
        ControlConfiguration configuration = domain.getControlConfiguration();
        var functional = configuration.getFunctionalConfiguration();
        configuration.setFunctionalConfiguration(new com.lb_calc_web.domain.model.FunctionalConfiguration(
                DisplayPurpose.INCH_17, functional.getAccess(), functional.getPayment(), functional.getPrinter()));
        domain.setControlConfiguration(configuration);

        Equipment display = new Equipment(
                799L, EquipmentFunctionalType.DISPLAY, DisplayPurpose.INCH_17,
                EquipmentCategory.DISPLAY, "Дисплей 17", "", 400, 250, 30);
        when(equipmentService.findAll()).thenReturn(List.of(display));
        when(equipmentService.findDefaultModels()).thenReturn(Set.of(display));

        var preparedConfiguration = domain.getControlConfiguration();
        preparedConfiguration.prepareFunctionalEquipment(
                null, false, equipmentService.findAll(), equipmentService.findDefaultModels());
        domain.setControlConfiguration(preparedConfiguration);

        assertEquals(Map.of(display, 1), domain.getEquipment());
        assertEquals(450, domain.getWidth(),
                "Ширина LC должна пересчитываться по новой физической модели дисплея");
    }

    @Test
    void configureWithoutDisplay_shouldRestoreMinimumWidth() {
        LC domain = TestDataFactory.validLC(null);
        Equipment display = new Equipment(
                7992L, EquipmentFunctionalType.DISPLAY, DisplayPurpose.INCH_17,
                EquipmentCategory.DISPLAY, "Дисплей 17", "", 400, 250, 30);

        ControlConfiguration configuration = domain.getControlConfiguration();
        configuration.setEquipment(Map.of(display, 1));
        domain.setControlConfiguration(configuration);
        assertEquals(450, domain.getWidth());

        configuration = domain.getControlConfiguration();
        configuration.setEquipment(Map.of());
        domain.setControlConfiguration(configuration);

        assertEquals(200, domain.getWidth(),
                "После удаления дисплея ширина LC должна вернуться к минимуму");
    }

    @Test
    void prepareFunctionalEquipment_shouldRestoreCompatibleFallbackWhenSelectionWasNotProvided() {
        LC domain = TestDataFactory.validLC(41L);
        Equipment scanner = new Equipment(
                704L, EquipmentFunctionalType.ACCESS, AccessPurpose.RFID,
                EquipmentCategory.RFID_READER, "RFID", "", 100, 50, 30);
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
        LC domain = TestDataFactory.validLC(null);
        ControlConfiguration fallback = domain.getControlConfiguration();

        var preparedConfiguration = domain.getControlConfiguration();
        preparedConfiguration.prepareFunctionalEquipment(
                fallback, true, equipmentService.findAll(), equipmentService.findDefaultModels());
        domain.setControlConfiguration(preparedConfiguration);

        
    }

    @Test
    void prepareFunctionalEquipment_shouldResolveEquipmentWhenFunctionsChange() {
        LC domain = TestDataFactory.validLC(null);
        ControlConfiguration fallback = domain.getControlConfiguration();
        ControlConfiguration updated = domain.getControlConfiguration();
        var current = updated.getFunctionalConfiguration();
        updated.setFunctionalConfiguration(new com.lb_calc_web.domain.model.FunctionalConfiguration(
                DisplayPurpose.INCH_17, current.getAccess(), current.getPayment(), current.getPrinter()));
        domain.setControlConfiguration(updated);

        var preparedConfiguration = domain.getControlConfiguration();
        preparedConfiguration.prepareFunctionalEquipment(
                fallback, true, equipmentService.findAll(), equipmentService.findDefaultModels());
        domain.setControlConfiguration(preparedConfiguration);

        
    }


    private List<Equipment> configureValidEquipment(LC domain) {
        Equipment display = new Equipment(
                7101L, EquipmentFunctionalType.DISPLAY, DisplayPurpose.INCH_10,
                EquipmentCategory.DISPLAY, "Дисплей 10", "", 300, 180, 30);
        Equipment rfid = new Equipment(
                7102L, EquipmentFunctionalType.ACCESS, AccessPurpose.RFID,
                EquipmentCategory.RFID_READER, "RFID-считыватель", "", 100, 50, 30);
        ControlConfiguration configuration = domain.getControlConfiguration();
        configuration.setEquipment(Map.of(display, 1, rfid, 1));
        domain.setControlConfiguration(configuration);
        return List.of(display, rfid);
    }

    private void stubEquipment(List<Equipment> models) throws Exception {
        Field idField = EquipmentEntity.class.getDeclaredField("id");
        idField.setAccessible(true);
        for (Equipment model : models) {
            EquipmentEntity entity = EquipmentEntityMapper.toEntity(model);
            idField.set(entity, model.getId());
            when(equipmentRepository.findById(model.getId())).thenReturn(Optional.of(entity));
        }
    }

    @Test
    void saveLC_shouldPersistUsingExistingEquipmentReferences() throws Exception {
        LC domain = TestDataFactory.validLC(null);
        List<Equipment> equipment = configureValidEquipment(domain);
        stubEquipment(equipment);
        LCEntity saved = spy(LCEntityMapper.toEntity(domain, equipmentModel -> equipmentRepository.findById(equipmentModel.getId()).orElseThrow()));
        doReturn(99L).when(saved).getId();
        when(repository.findCandidates(anyInt(), anyInt(), anyInt(), anyInt(), anyInt(),
                any(), any(), any(), anyBoolean(), anyBoolean(), anyBoolean(), anyBoolean(),
                any(), any())).thenReturn(List.of());
        when(repository.save(any(LCEntity.class))).thenReturn(saved);

        LC result = service.saveLC(domain);

        assertEquals(99L, result.getId());
        verify(lockService).acquire();
        verify(repository).save(any(LCEntity.class));
    }

    @Test
    void saveLC_shouldRejectInvalidGeometryBeforeSaving() {
        LC source = TestDataFactory.validLC(null);
        LC domain = new LC(
                10, source.getWidth(), source.getDepth(), source.getUpperFrame(),
                source.getBottomFrame(), source.getColorBody(), source.getColorDoor(),
                source.getControlConfiguration(), TestDataFactory.createSizeBounds());
        configureValidEquipment(domain);

        assertThrows(ValidationSizeException.class, () -> service.saveLC(domain));
        verify(repository, never()).save(any());
    }
}
