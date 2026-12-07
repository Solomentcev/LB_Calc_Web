package com.lb_calc_web.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyBoolean;
import static org.mockito.Mockito.anyInt;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.lb_calc_web.TestDataFactory;
import com.lb_calc_web.domain.attributes.TypeLb;
import com.lb_calc_web.domain.equipment.AccessPurpose;
import com.lb_calc_web.domain.equipment.DisplayPurpose;
import com.lb_calc_web.domain.equipment.Equipment;
import com.lb_calc_web.domain.equipment.EquipmentFunctionalType;
import com.lb_calc_web.domain.model.ControlConfiguration;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.dto.LBCDTO;
import com.lb_calc_web.entity.EquipmentEntity;
import com.lb_calc_web.entity.LBCEntity;
import com.lb_calc_web.mapper.dto.LBCDtoMapper;
import com.lb_calc_web.mapper.entity.EquipmentEntityMapper;
import com.lb_calc_web.mapper.entity.LBCEntityMapper;
import com.lb_calc_web.repository.EquipmentRepository;
import com.lb_calc_web.repository.LBCRepository;
import com.lb_calc_web.service.validation.ValidationSizeException;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
    when(equipmentService.findAll()).thenReturn(List.of());
    when(equipmentRepository.findEntityById(anyLong()))
        .thenAnswer(
            invocation -> {
              Long id = invocation.getArgument(0);
              return equipmentRepository.findById(id).orElseThrow();
            });
    service =
        new LBCService(
            repository,
            lockService,
            TestDataFactory.createSizeValidator(),
            TestDataFactory.createSizeBounds(Map.of("lb.type.default", "TYPE2")),
            equipmentService,
            equipmentRepository);
  }

  @Test
  void createLBC_shouldBuildFunctionalConfigurationAndSelectDefaultEquipment() {
    var display =
        new com.lb_calc_web.domain.equipment.Equipment(
            7101L,
            com.lb_calc_web.domain.equipment.EquipmentFunctionalType.DISPLAY,
            DisplayPurpose.INCH_10,
            com.lb_calc_web.domain.equipment.EquipmentCategory.DISPLAY,
            "Дисплей 10",
            "",
            300,
            180,
            30,
            true);
    var rfid =
        new com.lb_calc_web.domain.equipment.Equipment(
            7102L,
            com.lb_calc_web.domain.equipment.EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            com.lb_calc_web.domain.equipment.EquipmentCategory.RFID_READER,
            "RFID",
            "",
            100,
            50,
            30,
            true);
    when(equipmentService.findAll()).thenReturn(List.of(display, rfid));

    LBC domain = service.createLBC();
    var functional = domain.getControlConfiguration().getFunctionalConfiguration();

    assertEquals(DisplayPurpose.INCH_10, functional.getDisplay());
    assertEquals(Set.of(AccessPurpose.RFID), functional.getAccess());
    assertEquals(Map.of(display, 1, rfid, 1), domain.getEquipment());
    assertEquals(500, domain.getWidth());
    assertEquals(TypeLb.TYPE2, domain.getTypeLb());

    assertEquals(3, domain.getCountCells());
  }

  @Test
  void restoreDomain_shouldResolveEquipmentByLongId() {
    Equipment equipment =
        new Equipment(
            72L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            com.lb_calc_web.domain.equipment.EquipmentCategory.RFID_READER,
            "RFID",
            "",
            100,
            50,
            30);
    when(equipmentService.findAll()).thenReturn(List.of(equipment));
    LBCDTO dto = TestDataFactory.validLBCDTO(null);
    com.lb_calc_web.dto.EquipmentDTO selected =
        com.lb_calc_web.mapper.dto.EquipmentDtoMapper.toDto(equipment);
    selected.setQuantity(3);
    dto.setSelectedEquipment(List.of(selected));
    LBC restored = LBCDtoMapper.toDomain(dto, TestDataFactory.createSizeBounds());

    assertEquals(3, restored.getControlConfiguration().getQuantity(equipment));
  }

  @Test
  void prepareFunctionalEquipment_shouldApplySelectedModelsToLbc() {
    LBC domain = TestDataFactory.validLBC(null);
    var functional = domain.getControlConfiguration().getFunctionalConfiguration();
    var display =
        new com.lb_calc_web.domain.equipment.Equipment(
            7991L,
            com.lb_calc_web.domain.equipment.EquipmentFunctionalType.DISPLAY,
            functional.getDisplay(),
            com.lb_calc_web.domain.equipment.EquipmentCategory.DISPLAY,
            "Дисплей",
            "",
            300,
            180,
            30);
    when(equipmentService.findAll()).thenReturn(List.of(display));

    var preparedConfiguration = domain.getControlConfiguration();
    preparedConfiguration.prepareFunctionalEquipment(null, equipmentService.findAll());
    domain.setControlConfiguration(preparedConfiguration);

    assertEquals(Map.of(display, 1), domain.getEquipment());
  }

  @Test
  void prepareFunctionalEquipment_shouldRestoreCompatibleFallbackWhenSelectionWasNotProvided() {
    LBC domain = TestDataFactory.validLBC(42L);
    Equipment scanner =
        new Equipment(
            7042L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            com.lb_calc_web.domain.equipment.EquipmentCategory.RFID_READER,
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
    LBC domain = TestDataFactory.validLBC(null);
    var functional = domain.getControlConfiguration().getFunctionalConfiguration();
    Equipment display =
        new Equipment(
            7301L,
            EquipmentFunctionalType.DISPLAY,
            functional.getDisplay(),
            com.lb_calc_web.domain.equipment.EquipmentCategory.DISPLAY,
            "Дисплей по умолчанию",
            "",
            300,
            180,
            30,
            true);
    Equipment rfid =
        new Equipment(
            7302L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            com.lb_calc_web.domain.equipment.EquipmentCategory.RFID_READER,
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
    LBC domain = TestDataFactory.validLBC(null);
    var fallback = domain.getControlConfiguration();
    var current = fallback.getFunctionalConfiguration();
    Equipment oldDisplay =
        new Equipment(
            7311L,
            EquipmentFunctionalType.DISPLAY,
            current.getDisplay(),
            com.lb_calc_web.domain.equipment.EquipmentCategory.DISPLAY,
            "Старый дисплей",
            "",
            300,
            180,
            30,
            true);
    Equipment rfid =
        new Equipment(
            7312L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            com.lb_calc_web.domain.equipment.EquipmentCategory.RFID_READER,
            "RFID",
            "",
            100,
            50,
            30,
            true);
    fallback.setEquipment(Map.of(oldDisplay, 1, rfid, 1));

    var updated = fallback.copy();
    updated.setFunctionalConfiguration(
        new com.lb_calc_web.domain.model.FunctionalConfiguration(
            DisplayPurpose.INCH_17,
            current.getAccess(),
            current.getPayment(),
            current.getPrinter()));
    Equipment newDisplay =
        new Equipment(
            7313L,
            EquipmentFunctionalType.DISPLAY,
            DisplayPurpose.INCH_17,
            com.lb_calc_web.domain.equipment.EquipmentCategory.DISPLAY,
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
  }

  @Test
  void findById_shouldReturnMappedDomain() {
    LBCEntity entity = spy(LBCEntityMapper.toEntity(TestDataFactory.validLBC(null), Map.of()));
    doReturn(26L).when(entity).getId();
    when(repository.findEntityById(26L)).thenReturn(entity);

    assertEquals(26L, service.findById(26L).getId());
  }

  private List<com.lb_calc_web.domain.equipment.Equipment> configureValidEquipment(LBC domain) {
    var display =
        new com.lb_calc_web.domain.equipment.Equipment(
            7201L,
            com.lb_calc_web.domain.equipment.EquipmentFunctionalType.DISPLAY,
            DisplayPurpose.INCH_10,
            com.lb_calc_web.domain.equipment.EquipmentCategory.DISPLAY,
            "Дисплей 10",
            "",
            300,
            180,
            30);
    var rfid =
        new com.lb_calc_web.domain.equipment.Equipment(
            7202L,
            com.lb_calc_web.domain.equipment.EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            com.lb_calc_web.domain.equipment.EquipmentCategory.RFID_READER,
            "RFID-считыватель",
            "",
            100,
            50,
            30);
    var configuration = domain.getControlConfiguration();
    configuration.setEquipment(Map.of(display, 1, rfid, 1));
    domain.setControlConfiguration(configuration);
    return List.of(display, rfid);
  }

  private Map<Long, EquipmentEntity> equipmentEntities(
      List<com.lb_calc_web.domain.equipment.Equipment> models) {
    return models.stream()
        .collect(
            java.util.stream.Collectors.toMap(
                com.lb_calc_web.domain.equipment.Equipment::getId,
                model -> equipmentRepository.findById(model.getId()).orElseThrow()));
  }

  private void stubEquipment(List<com.lb_calc_web.domain.equipment.Equipment> models)
      throws Exception {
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
  void saveLBC_shouldPersistNewConfiguration() throws Exception {
    LBC domain = TestDataFactory.validLBC(56L);
    List<com.lb_calc_web.domain.equipment.Equipment> equipment = configureValidEquipment(domain);
    stubEquipment(equipment);
    LBCEntity existing = spy(LBCEntityMapper.toEntity(domain, equipmentEntities(equipment)));
    doReturn(56L).when(existing).getId();
    when(repository.findById(56L)).thenReturn(Optional.of(existing));
    when(repository.findEntityById(56L)).thenReturn(existing);
    when(repository.findCandidates(
            anyInt(),
            anyInt(),
            anyInt(),
            anyInt(),
            anyInt(),
            any(),
            any(),
            any(TypeLb.class),
            anyInt(),
            any(),
            anyInt(),
            any(),
            anyBoolean(),
            anyBoolean(),
            anyBoolean(),
            anyBoolean(),
            any(),
            any()))
        .thenReturn(List.of());
    when(repository.save(any(LBCEntity.class))).thenReturn(existing);

    LBC result = service.saveLBC(domain);

    assertEquals(56L, result.getId());
    verify(repository).findById(56L);
    verify(lockService).acquire();
    verify(equipmentService, never()).findAll();
    verify(equipmentRepository, times(2)).getReferenceById(anyLong());
    verify(repository).save(any(LBCEntity.class));
  }

  @Test
  void saveLBC_shouldRejectInvalidGeometryBeforeSaving() {
    LBC source = TestDataFactory.validLBC(null);
    LBC domain =
        new LBC(
            10,
            source.getWidth(),
            source.getDepth(),
            source.getUpperFrame(),
            source.getBottomFrame(),
            source.getColorBody(),
            source.getColorDoor(),
            source.getTypeLb(),
            source.getCountCells(),
            source.getDirectionDoorOpening(),
            source.getDoorThickness(),
            source.getControlConfiguration(),
            TestDataFactory.createSizeBounds());
    List<com.lb_calc_web.domain.equipment.Equipment> equipment = configureValidEquipment(domain);
    when(equipmentService.findAll()).thenReturn(equipment);

    assertThrows(ValidationSizeException.class, () -> service.saveLBC(domain));
    verify(repository, never()).save(any());
  }

  @Test
  void deleteLBC_shouldRejectInvalidIdBeforeRepositoryAccess() {
    assertThrows(java.util.NoSuchElementException.class, () -> service.deleteLBC(null));
    assertThrows(java.util.NoSuchElementException.class, () -> service.deleteLBC(0L));
    assertThrows(java.util.NoSuchElementException.class, () -> service.deleteLBC(-1L));

    verifyNoInteractions(repository);
  }

  @Test
  void deleteLBC_whenUsedInALS_shouldNotLoadEntity() {
    when(repository.existsInALS(31L)).thenReturn(true);

    assertThrows(IllegalStateException.class, () -> service.deleteLBC(31L));

    verify(repository).existsInALS(31L);
    verify(repository, never()).findEntityById(31L);
    verify(repository, never()).delete(any(LBCEntity.class));
  }
}
