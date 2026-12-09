package com.lb_calc_web.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyBoolean;
import static org.mockito.Mockito.anyInt;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.lb_calc_web.TestDataFactory;
import com.lb_calc_web.domain.equipment.AccessPurpose;
import com.lb_calc_web.domain.equipment.DisplayPurpose;
import com.lb_calc_web.domain.equipment.Equipment;
import com.lb_calc_web.domain.equipment.EquipmentCategory;
import com.lb_calc_web.domain.equipment.EquipmentFunctionalType;
import com.lb_calc_web.domain.equipment.PaymentPurpose;
import com.lb_calc_web.domain.equipment.PrinterPurpose;
import com.lb_calc_web.domain.model.ControlConfiguration;
import com.lb_calc_web.domain.model.FunctionalConfiguration;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.dto.EquipmentDTO;
import com.lb_calc_web.dto.FunctionalConfigurationDTO;
import com.lb_calc_web.dto.LCDTO;
import com.lb_calc_web.entity.EquipmentEntity;
import com.lb_calc_web.entity.LCEntity;
import com.lb_calc_web.mapper.dto.EquipmentDtoMapper;
import com.lb_calc_web.mapper.dto.LCDtoMapper;
import com.lb_calc_web.mapper.entity.EquipmentEntityMapper;
import com.lb_calc_web.mapper.entity.LCEntityMapper;
import com.lb_calc_web.repository.EquipmentRepository;
import com.lb_calc_web.repository.LCRepository;
import com.lb_calc_web.service.validation.ValidationSizeException;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;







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
    when(equipmentService.findAll()).thenReturn(List.of());
    when(equipmentRepository.findEntityById(anyLong()))
        .thenAnswer(
            invocation -> {
              Long id = invocation.getArgument(0);
              return equipmentRepository.findById(id).orElseThrow();
            });
    service =
        new LCService(
            repository,
            lockService,
            TestDataFactory.createSizeValidator(),
            TestDataFactory.createSizeBounds(),
            equipmentService,
            equipmentRepository);
  }

  @Test
  void findPage_withoutFilters_shouldIgnoreNullSpecifications() {
    Pageable pageable = PageRequest.of(0, 20);
    LCCatalogFilter filter =
        new LCCatalogFilter(
            null, null, null, null, null, null, null, null, null, null, null, null, null, null);
    when(repository.findAll(any(Specification.class), eq(pageable)))
        .thenReturn(Page.empty(pageable));

    assertDoesNotThrow(() -> service.findPage(filter, pageable));

    verify(repository).findAll(any(Specification.class), eq(pageable));
  }

  @Test
  void createLC_shouldBuildFunctionalConfigurationAndSelectDefaultEquipment() {
    Equipment display =
        new Equipment(
            701L,
            EquipmentFunctionalType.DISPLAY,
            DisplayPurpose.INCH_10,
            EquipmentCategory.DISPLAY,
            "Дисплей 10",
            "",
            300,
            180,
            30,
            true);
    Equipment rfid =
        new Equipment(
            702L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            EquipmentCategory.RFID_READER,
            "RFID",
            "",
            100,
            50,
            30,
            true);
    when(equipmentService.findAll()).thenReturn(List.of(display, rfid));

    LC domain = service.createLC();
    var functional = domain.getControlConfiguration().getFunctionalConfiguration();

    assertEquals(DisplayPurpose.INCH_10, functional.getDisplay());
    assertEquals(Set.of(AccessPurpose.RFID), functional.getAccess());
    assertEquals(Map.of(display, 1, rfid, 1), domain.getEquipment());
    assertEquals(
        350,
        domain.getWidth(),
        "Ширина LC должна рассчитываться с учётом габаритов выбранного дисплея");
  }

  @Test
  void restoreDomain_shouldResolveEquipmentByLongId() {
    Equipment equipment =
        new Equipment(
            71L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            EquipmentCategory.RFID_READER,
            "RFID",
            "",
            100,
            50,
            30);
    when(equipmentService.findAll()).thenReturn(List.of(equipment));
    LCDTO dto = TestDataFactory.validLCDTO(null);
    EquipmentDTO selected =
        EquipmentDtoMapper.toDto(equipment);
    selected.setQuantity(2);
    dto.setSelectedEquipment(List.of(selected));
    LC restored = LCDtoMapper.toDomain(dto, TestDataFactory.createSizeBounds());

    assertEquals(2, restored.getControlConfiguration().getQuantity(equipment));
  }

  @Test
  void mapper_shouldNotRestoreEquipmentWhenSelectionListIsOmitted() {
    LCDTO dto = TestDataFactory.validLCDTO(17L);
    LC restored = LCDtoMapper.toDomain(dto, TestDataFactory.createSizeBounds());

    assertTrue(restored.getEquipment().isEmpty());
    verifyNoInteractions(equipmentRepository);
  }

  @Test
  void mapper_shouldTreatMissingAccessInProvidedFunctionalConfigurationAsEmpty() {
    final LCDTO dto = TestDataFactory.validLCDTO(20L);
    var functional = new FunctionalConfigurationDTO();
    functional.setDisplay(DisplayPurpose.INCH_19);
    functional.setPayment(PaymentPurpose.NONE);
    functional.setPrinter(PrinterPurpose.ABSENT);
    dto.setFunctionalConfiguration(functional);

    LC restored = LCDtoMapper.toDomain(dto, TestDataFactory.createSizeBounds());

    assertTrue(
        restored.getControlConfiguration().getFunctionalConfiguration().getAccess().isEmpty());
    assertTrue(restored.getEquipment().isEmpty());
  }

  @Test
  void mapper_shouldUseDomainDefaultsWhenNestedFunctionalDtoIsEmpty() {
    LCDTO dto = TestDataFactory.validLCDTO(19L);
    dto.setFunctionalConfiguration(new FunctionalConfigurationDTO());

    LC restored = LCDtoMapper.toDomain(dto, TestDataFactory.createSizeBounds());

    assertEquals(
        DisplayPurpose.NONE,
        restored.getControlConfiguration().getFunctionalConfiguration().getDisplay());
    assertTrue(
        restored.getControlConfiguration().getFunctionalConfiguration().getAccess().isEmpty());
    assertTrue(restored.getEquipment().isEmpty());
  }

  @Test
  void mapper_shouldKeepExplicitlyEmptySelectionEmpty() {
    LCDTO dto = TestDataFactory.validLCDTO(18L);
    dto.setSelectedEquipment(List.of());
    LC restored = LCDtoMapper.toDomain(dto, TestDataFactory.createSizeBounds());

    assertTrue(restored.getControlConfiguration().getEquipment().isEmpty());
  }

  @Test
  void findById_shouldReturnMappedDomain() {
    LCEntity entity = spy(LCEntityMapper.toEntity(TestDataFactory.validLC(null), Map.of()));
    doReturn(25L).when(entity).getId();
    when(repository.findEntityById(25L)).thenReturn(entity);

    LC result = service.findById(25L);

    assertEquals(25L, result.getId());
  }

  @Test
  void findById_shouldRejectUnknownId() {
    when(repository.findEntityById(25L)).thenThrow(NoSuchElementException.class);
    assertThrows(NoSuchElementException.class, () -> service.findById(25L));
  }

  @Test
  void findById_shouldRejectInvalidIdBeforeRepositoryAccess() {
    assertThrows(NoSuchElementException.class, () -> service.findById(null));
    assertThrows(NoSuchElementException.class, () -> service.findById(0L));
    assertThrows(NoSuchElementException.class, () -> service.findById(-1L));

    verifyNoInteractions(repository);
  }

  @Test
  void prepareFunctionalEquipment_shouldApplySelectionToModuleAndRecalculateWidth() {
    LC domain = TestDataFactory.validLC(null);
    ControlConfiguration configuration = domain.getControlConfiguration();
    var functional = configuration.getFunctionalConfiguration();
    configuration.setFunctionalConfiguration(
        new FunctionalConfiguration(
            DisplayPurpose.INCH_17,
            functional.getAccess(),
            functional.getPayment(),
            functional.getPrinter()));
    domain.setControlConfiguration(configuration);

    Equipment display =
        new Equipment(
            799L,
            EquipmentFunctionalType.DISPLAY,
            DisplayPurpose.INCH_17,
            EquipmentCategory.DISPLAY,
            "Дисплей 17",
            "",
            400,
            250,
            30);
    when(equipmentService.findAll()).thenReturn(List.of(display));

    var preparedConfiguration = domain.getControlConfiguration();
    preparedConfiguration.prepareFunctionalEquipment(null, equipmentService.findAll());
    domain.setControlConfiguration(preparedConfiguration);

    assertEquals(Map.of(display, 1), domain.getEquipment());
    assertEquals(
        450,
        domain.getWidth(),
        "Ширина LC должна пересчитываться по новой физической модели дисплея");
  }

  @Test
  void configureWithoutDisplay_shouldRestoreMinimumWidth() {
    LC domain = TestDataFactory.validLC(null);
    Equipment display =
        new Equipment(
            7992L,
            EquipmentFunctionalType.DISPLAY,
            DisplayPurpose.INCH_17,
            EquipmentCategory.DISPLAY,
            "Дисплей 17",
            "",
            400,
            250,
            30);

    ControlConfiguration configuration = domain.getControlConfiguration();
    configuration.setEquipment(Map.of(display, 1));
    domain.setControlConfiguration(configuration);
    assertEquals(450, domain.getWidth());

    configuration = domain.getControlConfiguration();
    configuration.setEquipment(Map.of());
    domain.setControlConfiguration(configuration);

    assertEquals(
        200, domain.getWidth(), "После удаления дисплея ширина LC должна вернуться к минимуму");
  }

  @Test
  void prepareFunctionalEquipment_shouldRestoreCompatibleFallbackWhenSelectionWasNotProvided() {
    LC domain = TestDataFactory.validLC(41L);
    Equipment scanner =
        new Equipment(
            704L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            EquipmentCategory.RFID_READER,
            "RFID",
            "",
            100,
            50,
            30);
    ControlConfiguration fallback =
        new ControlConfiguration(
            domain.getControlConfiguration().getFunctionalConfiguration(), Map.of(scanner, 2));

    var preparedConfiguration = domain.getControlConfiguration();
    preparedConfiguration.prepareFunctionalEquipment(fallback, equipmentService.findAll());
    domain.setControlConfiguration(preparedConfiguration);

    assertEquals(Map.of(scanner, 2), domain.getEquipment());
  }

  @Test
  void prepareFunctionalEquipment_shouldSelectDefaultModelsWhenNoEquipmentIsSelected() {
    LC domain = TestDataFactory.validLC(null);
    var functional = domain.getControlConfiguration().getFunctionalConfiguration();
    Equipment display =
        new Equipment(
            7401L,
            EquipmentFunctionalType.DISPLAY,
            functional.getDisplay(),
            EquipmentCategory.DISPLAY,
            "Дисплей по умолчанию",
            "",
            300,
            180,
            30,
            true);
    Equipment rfid =
        new Equipment(
            7402L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            EquipmentCategory.RFID_READER,
            "RFID по умолчанию",
            "",
            100,
            50,
            30,
            true);
    when(equipmentService.findAll()).thenReturn(List.of(display, rfid));

    var preparedConfiguration = domain.getControlConfiguration();
    preparedConfiguration.prepareFunctionalEquipment(null, equipmentService.findAll());
    domain.setControlConfiguration(preparedConfiguration);

    assertEquals(Map.of(display, 1, rfid, 1), domain.getEquipment());
  }

  @Test
  void prepareFunctionalEquipment_shouldSelectNewDefaultWhenFunctionalPurposeChanges() {
    LC domain = TestDataFactory.validLC(null);
    ControlConfiguration fallback = domain.getControlConfiguration();
    var current = fallback.getFunctionalConfiguration();
    Equipment oldDisplay =
        new Equipment(
            7411L,
            EquipmentFunctionalType.DISPLAY,
            current.getDisplay(),
            EquipmentCategory.DISPLAY,
            "Старый дисплей",
            "",
            300,
            180,
            30,
            true);
    Equipment rfid =
        new Equipment(
            7412L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            EquipmentCategory.RFID_READER,
            "RFID",
            "",
            100,
            50,
            30,
            true);
    fallback.setEquipment(Map.of(oldDisplay, 1, rfid, 1));

    ControlConfiguration updated = fallback.copy();
    updated.setFunctionalConfiguration(
        new FunctionalConfiguration(
            DisplayPurpose.INCH_17,
            current.getAccess(),
            current.getPayment(),
            current.getPrinter()));
    Equipment newDisplay =
        new Equipment(
            7413L,
            EquipmentFunctionalType.DISPLAY,
            DisplayPurpose.INCH_17,
            EquipmentCategory.DISPLAY,
            "Новый дисплей",
            "",
            400,
            250,
            30,
            true);
    when(equipmentService.findAll()).thenReturn(List.of(newDisplay, rfid));

    domain.setControlConfiguration(updated);
    var preparedConfiguration = domain.getControlConfiguration();
    preparedConfiguration.prepareFunctionalEquipment(fallback, equipmentService.findAll());
    domain.setControlConfiguration(preparedConfiguration);

    assertEquals(Map.of(newDisplay, 1, rfid, 1), domain.getEquipment());
    assertEquals(450, domain.getWidth());
  }

  private List<Equipment> configureValidEquipment(LC domain) {
    Equipment display =
        new Equipment(
            7101L,
            EquipmentFunctionalType.DISPLAY,
            DisplayPurpose.INCH_10,
            EquipmentCategory.DISPLAY,
            "Дисплей 10",
            "",
            300,
            180,
            30);
    Equipment rfid =
        new Equipment(
            7102L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            EquipmentCategory.RFID_READER,
            "RFID-считыватель",
            "",
            100,
            50,
            30);
    ControlConfiguration configuration = domain.getControlConfiguration();
    configuration.setEquipment(Map.of(display, 1, rfid, 1));
    domain.setControlConfiguration(configuration);
    return List.of(display, rfid);
  }

  private Map<Long, EquipmentEntity> equipmentEntities(List<Equipment> models) {
    return models.stream()
        .collect(
            Collectors.toMap(
                Equipment::getId,
                model -> equipmentRepository.findById(model.getId()).orElseThrow()));
  }

  private void stubEquipment(List<Equipment> models) throws Exception {
    Field idField = EquipmentEntity.class.getDeclaredField("id");
    idField.setAccessible(true);
    for (var model : models) {
      EquipmentEntity entity = EquipmentEntityMapper.toEntity(model);
      idField.set(entity, model.getId());
      when(equipmentRepository.findById(model.getId())).thenReturn(Optional.of(entity));
      when(equipmentRepository.getReferenceById(model.getId())).thenReturn(entity);
    }
    when(equipmentService.findAll()).thenReturn(models);
  }

  @Test
  void saveLC_shouldPersistUsingExistingEquipmentReferences() throws Exception {
    LC domain = TestDataFactory.validLC(55L);
    List<Equipment> equipment = configureValidEquipment(domain);
    stubEquipment(equipment);
    LCEntity existing = spy(LCEntityMapper.toEntity(domain, equipmentEntities(equipment)));
    doReturn(55L).when(existing).getId();
    when(repository.findById(55L)).thenReturn(Optional.of(existing));
    when(repository.findEntityById(55L)).thenReturn(existing);
    when(repository.findCandidates(
            anyInt(),
            anyInt(),
            anyInt(),
            anyInt(),
            anyInt(),
            any(),
            any(),
            any(),
            anyBoolean(),
            anyBoolean(),
            anyBoolean(),
            anyBoolean(),
            any(),
            any()))
        .thenReturn(List.of());
    when(repository.save(any(LCEntity.class))).thenReturn(existing);

    LC result = service.saveLC(domain);

    assertEquals(55L, result.getId());
    verify(repository).findById(55L);
    verify(lockService).acquire();
    verify(equipmentService, never()).findAll();
    verify(equipmentRepository, times(2)).getReferenceById(anyLong());
    verify(repository).save(any(LCEntity.class));
  }

  @Test
  void saveLC_shouldRejectInvalidGeometryBeforeSaving() {
    LC source = TestDataFactory.validLC(null);
    LC domain =
        new LC(
            10,
            source.getWidth(),
            source.getDepth(),
            source.getUpperFrame(),
            source.getBottomFrame(),
            source.getColorBody(),
            source.getColorDoor(),
            source.getControlConfiguration(),
            TestDataFactory.createSizeBounds());
    List<Equipment> equipment = configureValidEquipment(domain);
    when(equipmentService.findAll()).thenReturn(equipment);

    assertThrows(ValidationSizeException.class, () -> service.saveLC(domain));
    verify(repository, never()).save(any());
  }

  @Test
  void deleteLC_shouldRejectInvalidIdBeforeRepositoryAccess() {
    assertThrows(NoSuchElementException.class, () -> service.deleteLC(null));
    assertThrows(NoSuchElementException.class, () -> service.deleteLC(0L));
    assertThrows(NoSuchElementException.class, () -> service.deleteLC(-1L));

    verifyNoInteractions(repository);
  }

  @Test
  void deleteLC_whenUsedInALS_shouldNotLoadEntity() {
    when(repository.existsInALS(31L)).thenReturn(true);

    assertThrows(IllegalStateException.class, () -> service.deleteLC(31L));

    verify(repository).existsInALS(31L);
    verify(repository, never()).findEntityById(31L);
    verify(repository, never()).delete(any(LCEntity.class));
  }
}
