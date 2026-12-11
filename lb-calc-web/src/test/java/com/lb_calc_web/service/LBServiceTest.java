package com.lb_calc_web.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyInt;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.same;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lb_calc_web.TestDataFactory;
import com.lb_calc_web.domain.attributes.DirectionDoorOpening;
import com.lb_calc_web.domain.attributes.TypeLb;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.dto.LBDTO;
import com.lb_calc_web.entity.LBEntity;
import com.lb_calc_web.mapper.entity.LBEntityMapper;
import com.lb_calc_web.repository.LBRepository;
import com.lb_calc_web.repository.ALSModuleRepository;
import com.lb_calc_web.service.validation.ValidationSizeException;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;




class LBServiceTest {

  private FindOrCreateLockService findOrCreateLockService;
  private LBRepository lbRepository;
  private ALSModuleRepository lbModuleRepository;
  private LBService lbService;

  @BeforeEach
  void setUp() {
    lbRepository = mock(LBRepository.class);
    lbModuleRepository = mock(ALSModuleRepository.class);
    findOrCreateLockService = mock(FindOrCreateLockService.class);
    lbService =
        new LBService(
            lbRepository,
            lbModuleRepository,
            findOrCreateLockService,
            TestDataFactory.createSizeValidator(),
            TestDataFactory.createSizeBounds(
                Map.of(
                    "lb.direction.default", "RIGHT",
                    "lb.type.default", "TYPE2")));
  }

  @Test
  void createLB_shouldCreateValidDefault() {
    LB result = lbService.createLB();
    assertNotNull(result);
    assertNull(result.getId());
    assertEquals(1940, result.getHeight());
    assertEquals(500, result.getWidth());
    assertEquals("TYPE2", result.getTypeLb().getType());
    assertEquals(
        DirectionDoorOpening.RIGHT,
        result.getDirectionDoorOpening());
    assertTrue(result.getCellHeight() > 0);
    assertTrue(result.getCellDepth() > 0);
    assertNotNull(result.getDescription());
  }

  @Test
  void saveLB_shouldReturnExistingByConfiguration() {
    LB domain = TestDataFactory.validLB(null);
    LBEntity existing = LBEntityMapper.toEntity(domain);
    LBEntity existingWithId = spy(existing);
    doReturn(7L).when(existingWithId).getId();
    when(lbRepository.findCandidates(
            anyInt(),
            anyInt(),
            anyInt(),
            anyInt(),
            anyInt(),
            any(TypeLb.class),
            anyInt(),
            any(),
            anyInt(),
            any(),
            any()))
        .thenReturn(List.of(existingWithId));

    LB result = lbService.saveLB(domain);

    assertEquals(7L, result.getId());
    verify(lbRepository, never()).save(any());
  }

  @Test
  void saveLB_shouldUpdateExistingEntityWhenIdIsProvided() {
    LB original = TestDataFactory.validLB(7L);
    LBEntity existing = spy(LBEntityMapper.toEntity(original));
    doReturn(7L).when(existing).getId();

    LB changed = original.copy();
    changed.setId(7L);
    changed.setCountCells(original.getCountCells() + 1);

    when(lbRepository.findById(7L)).thenReturn(Optional.of(existing));
    when(lbRepository.findCandidates(
            anyInt(),
            anyInt(),
            anyInt(),
            anyInt(),
            anyInt(),
            any(TypeLb.class),
            anyInt(),
            any(),
            anyInt(),
            any(),
            any()))
        .thenReturn(List.of(existing));
    when(lbRepository.save(any(LBEntity.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    LB saved = lbService.saveLB(changed);

    assertEquals(7L, saved.getId());
    verify(lbRepository).save(same(existing));
    assertEquals(changed.getCountCells(), existing.getCountCells());
  }

  @Test
  void saveLB_shouldPersistNewConfiguration() {
    LB domain = TestDataFactory.validLB(null);
    LBEntity saved = spy(LBEntityMapper.toEntity(domain));
    doReturn(9L).when(saved).getId();
    when(lbRepository.findCandidates(
            anyInt(),
            anyInt(),
            anyInt(),
            anyInt(),
            anyInt(),
            any(TypeLb.class),
            anyInt(),
            any(),
            anyInt(),
            any(),
            any()))
        .thenReturn(List.of());
    when(lbRepository.save(any(LBEntity.class))).thenReturn(saved);

    LB result = lbService.saveLB(domain);

    assertEquals(9L, result.getId());
    assertEquals(9L, domain.getId());
    verify(lbRepository).save(any(LBEntity.class));
  }

  @Test
  void saveLB_invalid_shouldThrowValidationException() {
    LBDTO dto = TestDataFactory.validLBDTO(null);
    dto.setHeight(10);
    LB domain = TestDataFactory.restoreLB(dto);

    assertThrows(ValidationSizeException.class, () -> lbService.saveLB(domain));
    verify(findOrCreateLockService, never()).acquire();
    verify(lbRepository, never()).save(any());
  }

  @Test
  void saveLB_widthBelowMinimum_shouldThrowValidationException() {
    LBDTO dto = TestDataFactory.validLBDTO(null);
    dto.setWidth(159);
    LB domain = TestDataFactory.restoreLB(dto);

    assertThrows(ValidationSizeException.class, () -> lbService.saveLB(domain));
    verify(lbRepository, never()).save(any());
  }

  @Test
  void findById_existing_shouldReturnDomain() {
    LB domain = TestDataFactory.validLB(null);
    LBEntity entity = spy(LBEntityMapper.toEntity(domain));
    doReturn(1L).when(entity).getId();
    when(lbRepository.findById(1L)).thenReturn(Optional.of(entity));

    LB result = lbService.findById(1L);

    assertEquals(1L, result.getId());
  }

  @Test
  void findById_missing_shouldThrow() {
    when(lbRepository.findById(1L)).thenReturn(Optional.empty());
    assertThrows(NoSuchElementException.class, () -> lbService.findById(1L));
  }

  @Test
  void findAll_shouldReturnSortedById() {
    LB first = TestDataFactory.validLB(1L);
    LB second = TestDataFactory.validLB(2L);
    LBEntity firstEntity = spy(LBEntityMapper.toEntity(first));
    LBEntity secondEntity = spy(LBEntityMapper.toEntity(second));
    doReturn(1L).when(firstEntity).getId();
    doReturn(2L).when(secondEntity).getId();
    when(lbRepository.findAll()).thenReturn(List.of(secondEntity, firstEntity));

    List<LB> result = lbService.findAll();

    assertEquals(2, result.size());
    assertEquals(1L, result.get(0).getId());
    assertEquals(2L, result.get(1).getId());
  }

  @Test
  void deleteLB_whenUsedInALS_shouldNotLoadEntity() {
    when(lbModuleRepository.existsByLbId(31L)).thenReturn(true);

    assertThrows(IllegalStateException.class, () -> lbService.deleteLB(31L));

    verify(lbModuleRepository).existsByLbId(31L);
    verify(lbRepository, never()).findById(31L);
    verify(lbRepository, never()).delete(any(LBEntity.class));
  }
}
