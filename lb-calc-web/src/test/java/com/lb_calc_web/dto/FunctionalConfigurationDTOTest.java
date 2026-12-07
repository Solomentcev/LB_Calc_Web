package com.lb_calc_web.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.lb_calc_web.domain.equipment.AccessPurpose;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Проверяет форматирование множества назначений доступа в DTO. */
class FunctionalConfigurationDTOTest {

  @Test
  void getAccessDisplay_shouldReturnAllValuesInStableOrder() {
    FunctionalConfigurationDTO dto = new FunctionalConfigurationDTO();
    dto.setAccess(Set.of(AccessPurpose.RFID, AccessPurpose.QR_CODE, AccessPurpose.PIN));

    assertEquals("PIN, QR_CODE, RFID", dto.getAccessDisplay());
  }
}
