package com.lb_calc_web.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyBoolean;
import static org.mockito.Mockito.anyInt;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.contains;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.same;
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
import com.lb_calc_web.domain.model.ALS;
import com.lb_calc_web.domain.model.ControlConfiguration;
import com.lb_calc_web.domain.model.FunctionalConfiguration;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.dto.ALSDTO;
import com.lb_calc_web.entity.ALSEntity;
import com.lb_calc_web.entity.ALSModuleEntity;
import com.lb_calc_web.entity.LBEntity;
import com.lb_calc_web.entity.LCEntity;
import com.lb_calc_web.entity.ModuleEntity;
import com.lb_calc_web.mapper.dto.ALSDtoMapper;
import com.lb_calc_web.mapper.entity.ALSEntityMapper;
import com.lb_calc_web.mapper.entity.ModuleEntityMapper;
import com.lb_calc_web.repository.ALSRepository;
import com.lb_calc_web.repository.LBCRepository;
import com.lb_calc_web.repository.LBRepository;
import com.lb_calc_web.repository.LCRepository;
import com.lb_calc_web.repository.ProjectALSRepository;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;




class ALSServiceTest {

  private static ALSEntity toEntity(ALS domain) {
    List<ModuleEntity> modules =
        domain.getModules().stream()
            .map(module -> ModuleEntityMapper.toEntity(module, Map.of()))
            .toList();
    return ALSEntityMapper.toEntity(domain, modules);
  }

  private ALSRepository alsRepository;
  private LBRepository lbRepository;
  private LCRepository lcRepository;
  private LBCRepository lbcRepository;
  private ProjectALSRepository projectALSRepository;
  private LBService lbService;
  private LCService lcService;
  private LBCService lbcService;
  private FindOrCreateLockService lockService;
  private EquipmentService equipmentService;
  private ALSService service;

  @BeforeEach
  void setUp() {
    alsRepository = mock(ALSRepository.class);
    lbRepository = mock(LBRepository.class);
    lcRepository = mock(LCRepository.class);
    lbcRepository = mock(LBCRepository.class);
    projectALSRepository = mock(ProjectALSRepository.class);
    lbService = mock(LBService.class);
    lcService = mock(LCService.class);
    lbcService = mock(LBCService.class);
    lockService = mock(FindOrCreateLockService.class);
    equipmentService = mock(EquipmentService.class);
    when(equipmentService.findAll()).thenReturn(List.of());

    service =
        new ALSService(
            alsRepository,
            lbRepository,
            lcRepository,
            lbcRepository,
            projectALSRepository,
            lbService,
            lcService,
            lbcService,
            lockService,
            TestDataFactory.createSizeValidator(),
            equipmentService,
            TestDataFactory.createSizeBounds());
  }

  @Test
  void prepareConfigurations_shouldLoadEquipmentCatalogOnlyOnceForBatch() {
    ALS first = TestDataFactory.validALS(901L);
    ALS second = TestDataFactory.validALS(902L);

    List<ALS> prepared =
        service.prepareConfigurations(Arrays.asList(null, null), List.of(first, second));

    assertEquals(2, prepared.size());
    verify(equipmentService, times(1)).findAll();
  }

  @Test
  void findByIds_shouldRejectInvalidIdsBeforeRepositoryAccess() {
    assertThrows(IllegalArgumentException.class, () -> service.findByIds(Arrays.asList(1L, null)));
    assertThrows(IllegalArgumentException.class, () -> service.findByIds(List.of(1L, 0L)));
    assertThrows(IllegalArgumentException.class, () -> service.findByIds(List.of(-1L)));

    verifyNoInteractions(alsRepository);
  }

  @Test
  void createALS_shouldCreateControlAndStorageModules() {
    when(lcService.createLC(anyInt(), anyInt(), anyInt(), anyInt(), any()))
        .thenReturn(TestDataFactory.validLC(10L));
    when(lbService.createLB(anyInt(), anyInt(), anyInt(), anyInt(), any(), any()))
        .thenReturn(TestDataFactory.validLB(20L));

    ALS result = service.createALS();

    assertNotNull(result.getControlModule());
    assertEquals(1, result.getStorageModules().size());
    assertEquals(2, result.getModules().size());
  }

  @Test
  void replaceWithNewLBC_shouldPreserveConfigurationAndCreateNewModuleIdentity() {
    ALS als = TestDataFactory.validALS(9L);
    var current = TestDataFactory.validLBC(42L);
    als.replaceControlModule(current);

    var replacement = TestDataFactory.validLBC(null);
    when(lbcService.createLBC(anyInt(), anyInt(), anyInt(), anyInt(), any(), any()))
        .thenReturn(replacement);

    ALS result = service.replaceWithNewLBC(als);

    assertSame(als, result);
    assertNotSame(current, result.getControlModule());
    assertNull(result.getLBC().getId());
    assertEquals(current.getControlConfiguration(), result.getLBC().getControlConfiguration());
  }

  @Test
  void replaceControlModule_shouldReuseFallbackWhenEquipmentSelectionIsOmitted() {
    ALS als = TestDataFactory.validALS(19L);
    var functional =
        new FunctionalConfiguration(
            DisplayPurpose.INCH_10,
            Set.of(AccessPurpose.RFID),
            PaymentPurpose.NONE,
            PrinterPurpose.ABSENT);
    var display =
        new Equipment(
            981L,
            EquipmentFunctionalType.DISPLAY,
            DisplayPurpose.INCH_10,
            EquipmentCategory.DISPLAY,
            "Дисплей 10",
            "",
            300,
            180,
            30);
    var scanner =
        new Equipment(
            982L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            EquipmentCategory.RFID_READER,
            "RFID",
            "",
            100,
            50,
            30);
    als.setControlConfiguration(
        new ControlConfiguration(functional, Map.of(display, 1, scanner, 1)));

    LC replacement = als.getLC().copy();
    replacement.setControlConfiguration(new ControlConfiguration(functional, Map.of()));

    ALS result = service.replaceControlModule(als, replacement);

    assertEquals(Map.of(display, 1, scanner, 1), result.getLC().getEquipment());
    verifyNoInteractions(equipmentService);
  }

  @Test
  void deleteLBAndSaveALS_shouldLoadAggregateOnlyOnce() {
    ALSEntity entity = spy(toEntity(TestDataFactory.validALS(15L)));
    doReturn(15L).when(entity).getId();
    when(alsRepository.findById(15L)).thenReturn(Optional.of(entity));

    assertThrows(
        NoSuchElementException.class,
        () -> service.deleteLBAndSaveALS(15L, Long.MAX_VALUE));

    verify(lockService, times(1)).acquire();
    verify(alsRepository, times(1)).findById(15L);
    verify(alsRepository, never()).save(any(ALSEntity.class));
  }

  @Test
  void replaceWithNewLCAndSaveALS_shouldLoadAggregateOnlyOnce() {
    ALS original = TestDataFactory.validALS(15L);
    var lbc = TestDataFactory.validLBC(42L);
    lbc.setControlConfiguration(
        new ControlConfiguration(
            lbc.getControlConfiguration().getFunctionalConfiguration(), Map.of()));
    original.replaceControlModule(lbc);

    ALSEntity existing = spy(toEntity(original));
    doReturn(15L).when(existing).getId();
    when(alsRepository.findById(15L)).thenReturn(Optional.of(existing));

    ALS expected = service.replaceWithNewLC(original.copy());
    ALSEntity duplicate = spy(toEntity(expected));
    doReturn(77L).when(duplicate).getId();
    when(alsRepository.findCandidates(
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
        .thenReturn(List.of(duplicate));

    ALS result = service.replaceWithNewLCAndSaveALS(15L);

    assertEquals(77L, result.getId());
    verify(lockService, times(1)).acquire();
    verify(alsRepository, times(1)).findById(15L);
    verify(alsRepository, never()).save(any(ALSEntity.class));
  }

  @Test
  void deleteALS_shouldRejectInvalidIdBeforeRepositoryAccess() {
    assertThrows(NoSuchElementException.class, () -> service.deleteALS(null));
    assertThrows(NoSuchElementException.class, () -> service.deleteALS(0L));
    assertThrows(NoSuchElementException.class, () -> service.deleteALS(-1L));

    verifyNoInteractions(alsRepository, projectALSRepository);
  }

  @Test
  void updateExistingALS_shouldRejectInvalidIdBeforeLockOrRepositoryAccess() {
    assertThrows(NoSuchElementException.class, () -> service.replaceWithNewLCAndSaveALS(null));
    assertThrows(NoSuchElementException.class, () -> service.replaceWithNewLCAndSaveALS(0L));
    assertThrows(NoSuchElementException.class, () -> service.replaceWithNewLCAndSaveALS(-1L));

    verifyNoInteractions(lockService, alsRepository);
  }

  @Test
  void deleteALS_shouldRejectConfigurationUsedByProject() {
    ALSEntity entity = mock(ALSEntity.class);
    when(alsRepository.findById(15L)).thenReturn(Optional.of(entity));
    when(projectALSRepository.existsByAls_Id(15L)).thenReturn(true);

    IllegalStateException exception =
        assertThrows(IllegalStateException.class, () -> service.deleteALS(15L));

    assertTrue(exception.getMessage().contains("используется в проектах"));
    verify(alsRepository, never()).delete(any(ALSEntity.class));
  }

  @Test
  void findById_shouldRestoreDomainFromEntity() {
    ALSEntity entity = spy(toEntity(TestDataFactory.validALS(15L)));
    doReturn(15L).when(entity).getId();
    when(alsRepository.findById(15L)).thenReturn(Optional.of(entity));

    ALS result = service.findById(15L);

    assertEquals(TestDataFactory.validALS(15L), result);
  }

  @Test
  void findById_shouldRejectInvalidIdBeforeRepositoryAccess() {
    assertThrows(NoSuchElementException.class, () -> service.findById(null));
    assertThrows(NoSuchElementException.class, () -> service.findById(0L));
    assertThrows(NoSuchElementException.class, () -> service.findById(-1L));

    verifyNoInteractions(alsRepository);
  }

  @Test
  void saveALS_shouldReuseExistingIdenticalConfiguration() {
    ALS domain = TestDataFactory.validALS(null);
    ALSEntity existing = spy(toEntity(TestDataFactory.validALS(77L)));
    doReturn(77L).when(existing).getId();
    when(alsRepository.findCandidates(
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
        .thenReturn(List.of(existing));

    ALS result = service.saveALS(domain);

    assertSame(domain, result);
    assertEquals(existing.getId(), result.getId());
    verify(alsRepository, never()).save(any());
  }

  @Test
  void saveALS_shouldUpdateExistingEntityInsteadOfCreatingAnotherOne() {
    ALS domain = TestDataFactory.validALS(77L);
    ALSEntity existing = spy(toEntity(TestDataFactory.validALS(77L)));
    doReturn(77L).when(existing).getId();
    List<ModuleEntity> modules =
        existing.getModules().stream()
            .map(ALSModuleEntity::getModule)
            .toList();

    when(alsRepository.findById(77L)).thenReturn(Optional.of(existing));
    when(alsRepository.findCandidates(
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
    LBEntity lbEntity =
        modules.stream()
            .filter(LBEntity.class::isInstance)
            .map(LBEntity.class::cast)
            .findFirst()
            .orElseThrow();
    LCEntity lcEntity =
        modules.stream()
            .filter(LCEntity.class::isInstance)
            .map(LCEntity.class::cast)
            .findFirst()
            .orElseThrow();
    when(lbService.saveLBWithinLockedTransaction(any()))
        .thenAnswer(
            invocation -> {
              LB saved = invocation.getArgument(0);
              saved.setId(901L);
              return saved;
            });
    when(lbRepository.getReferenceById(901L)).thenReturn(lbEntity);
    when(lcService.saveLCWithinLockedTransaction(any(), any()))
        .thenAnswer(
            invocation -> {
              LC saved = invocation.getArgument(0);
              saved.setId(902L);
              return saved;
            });
    when(lcRepository.getReferenceById(902L)).thenReturn(lcEntity);
    when(alsRepository.save(any(ALSEntity.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    ALS saved = service.saveALS(domain);

    assertEquals(domain, saved);
    assertEquals(77L, saved.getId());
    verify(alsRepository).save(same(existing));
    verify(alsRepository).findById(77L);
    verify(lbRepository, never()).findById(anyLong());
    verify(lcRepository, never()).findById(anyLong());
    verify(alsRepository, never()).flush();
    verify(lockService, times(1)).acquire();
  }

  @Test
  void savePreparedALSBatch_shouldReuseSharedStorageModuleAcrossConfigurations() {
    ALS first = TestDataFactory.validALS(null);
    first.removeModule(first.getStorageModules().get(1));
    ALS second = first.copy();
    LC changedControlModule = second.getLC();
    changedControlModule.setFunctionalConfiguration(
        new FunctionalConfiguration(
            DisplayPurpose.INCH_10,
            Set.of(AccessPurpose.BAR_CODE),
            PaymentPurpose.NONE,
            PrinterPurpose.ABSENT));
    second.replaceControlModule(changedControlModule);

    assertEquals(1, first.getStorageModules().size());
    assertEquals(first.getStorageModules().get(0), second.getStorageModules().get(0));
    assertNotEquals(first.getLC(), second.getLC());

    when(alsRepository.findCandidates(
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

    when(lbService.saveLBWithinLockedTransaction(any()))
        .thenAnswer(
            invocation -> {
              LB saved = invocation.getArgument(0);
              saved.setId(901L);
              return saved;
            });
    when(lbRepository.getReferenceById(901L)).thenReturn(mock(LBEntity.class));

    long[] nextLcId = {902L};
    when(lcService.saveLCWithinLockedTransaction(any(), any()))
        .thenAnswer(
            invocation -> {
              LC saved = invocation.getArgument(0);
              saved.setId(nextLcId[0]++);
              return saved;
            });
    when(lcRepository.getReferenceById(anyLong())).thenReturn(mock(LCEntity.class));
    when(alsRepository.save(any(ALSEntity.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    List<ALS> saved = service.savePreparedALSBatch(List.of(first, second));

    assertEquals(2, saved.size());
    verify(lbService, times(1)).saveLBWithinLockedTransaction(any(LB.class));
    verify(lcService, times(2)).saveLCWithinLockedTransaction(any(LC.class), any());
    verifyNoInteractions(equipmentService);
    verify(lockService, times(1)).acquire();
  }

  @Test
  void validateForSave_shouldRestoreConfigurationFromPersistedALS() {
    ALS existing = TestDataFactory.validALS(17L);
    ALS requested = TestDataFactory.validALS(17L);

    ALS restored = service.validateForSave(existing, requested);

    assertNotNull(restored);
    assertEquals(17L, restored.getId());
    verifyNoInteractions(equipmentService);
  }

  @Test
  void restoreDomain_shouldPreserveStoredTextsWhenConfigurationIsUnchanged() {
    ALS source = TestDataFactory.validALS(15L);
    ALSEntity entity = spy(toEntity(source));
    doReturn(15L).when(entity).getId();
    entity.setName("Сохранённое название АКХ");
    entity.setDescription("Сохранённое описание АКХ");
    entity
        .getModules()
        .forEach(
            module -> {
              module.getModule().setName("Сохранённое название модуля");
              module.getModule().setDescription("Сохранённое описание модуля");
            });
    when(alsRepository.findById(15L)).thenReturn(Optional.of(entity));

    ALS existing = service.findById(15L);
    var dto = ALSDtoMapper.toDto(existing);
    ALS restored = service.prepareConfiguration(existing, restoreAlsDto(dto));

    assertEquals(
        existing.getControlModule().getControlConfiguration(),
        restored.getControlModule().getControlConfiguration());
    assertEquals("Сохранённое название АКХ", restored.getName());
    assertEquals("Сохранённое описание АКХ", restored.getDescription());
    assertTrue(
        restored.getModules().stream()
            .allMatch(
                module ->
                    "Сохранённое название модуля".equals(module.getName())
                        && "Сохранённое описание модуля".equals(module.getDescription())));
    verifyNoInteractions(equipmentService);
  }

  @Test
  void prepareConfiguration_shouldReuseFallbackWhenEquipmentSelectionIsOmitted() {
    ALS existing = TestDataFactory.validALS(18L);
    var functional =
        new FunctionalConfiguration(
            DisplayPurpose.NONE,
            Set.of(AccessPurpose.RFID),
            PaymentPurpose.NONE,
            PrinterPurpose.ABSENT);
    var scanner =
        new Equipment(
            980L,
            EquipmentFunctionalType.ACCESS,
            AccessPurpose.RFID,
            EquipmentCategory.RFID_READER,
            "RFID",
            "",
            100,
            50,
            30);
    existing.setControlConfiguration(new ControlConfiguration(functional, Map.of(scanner, 2)));

    ALS restored = existing.copy();
    restored.setControlConfiguration(new ControlConfiguration(functional, Map.of()));

    ALS prepared = service.prepareConfiguration(existing, restored);

    assertEquals(
        Map.of(scanner, 2), prepared.getControlModule().getControlConfiguration().getEquipment());
    verifyNoInteractions(equipmentService);
  }

  @Test
  void restoreDomain_shouldUpdateOnlyTextsOfChangedModules() {
    ALS source = TestDataFactory.validALS(16L);
    ALSEntity entity = spy(toEntity(source));
    doReturn(16L).when(entity).getId();
    entity.setName("Сохранённое название АКХ");
    entity.setDescription("Сохранённое описание АКХ");
    entity
        .getModules()
        .forEach(
            module -> {
              module.getModule().setName("Сохранённое название модуля");
              module.getModule().setDescription("Сохранённое описание модуля");
            });
    when(alsRepository.findById(16L)).thenReturn(Optional.of(entity));

    ALS existing = service.findById(16L);
    var dto = ALSDtoMapper.toDto(existing);
    dto.getFunctionalConfiguration()
        .setDisplay(DisplayPurpose.INCH_19);

    ALS restored = service.prepareConfiguration(existing, restoreAlsDto(dto));

    assertEquals("Сохранённое название модуля", restored.getStorageModules().get(0).getName());
    assertEquals(
        "Сохранённое описание модуля", restored.getStorageModules().get(0).getDescription());
    assertTrue(restored.getLC().getName().contains("дисплей 19″"));
    assertNotEquals("Сохранённое название АКХ", restored.getName());
  }

  @Test
  void restoreDomain_shouldConvertDtoWithoutLegacyCatalogDependencies() {
    var dto = TestDataFactory.validALSDTO(3L);
    dto.setId(null);
    ALS result = restoreAlsDto(dto);

    assertNotNull(result);
    assertEquals(3, result.getModules().size());
  }

  private ALS restoreAlsDto(ALSDTO dto) {
    return ALSDtoMapper.toDomain(dto, TestDataFactory.createSizeBounds());
  }

  @Test
  void deleteALS_whenUsedInProject_shouldNotLoadEntity() {
    when(projectALSRepository.existsByAls_Id(31L)).thenReturn(true);

    assertThrows(IllegalStateException.class, () -> service.deleteALS(31L));

    verify(projectALSRepository).existsByAls_Id(31L);
    verify(alsRepository, never()).findById(31L);
    verify(alsRepository, never()).delete(any(ALSEntity.class));
  }
}
