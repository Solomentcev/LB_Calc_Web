package com.lb_calc_web.mapper.dto;

import com.lb_calc_web.domain.attributes.PositionControlModule;
import com.lb_calc_web.domain.configuration.SizeBounds;
import com.lb_calc_web.domain.model.ALS;
import com.lb_calc_web.domain.model.FunctionalConfiguration;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.domain.model.Module;
import com.lb_calc_web.dto.ALSDTO;
import com.lb_calc_web.dto.ALSModuleOrderDTO;
import com.lb_calc_web.dto.FunctionalConfigurationDTO;
import com.lb_calc_web.dto.LBDTO;
import com.lb_calc_web.service.image.ALSImageService;
import com.lb_calc_web.service.image.LBCImageService;
import com.lb_calc_web.service.image.LBImageService;
import com.lb_calc_web.service.image.LCImageService;
import java.util.ArrayList;
import java.util.List;

/** Преобразует транспортную модель ALS в доменную конфигурацию и обратно. */
public final class ALSDtoMapper {

  private ALSDtoMapper() {}

  /** Преобразует доменную конфигурацию ALS и вложенные модули в DTO. */
  public static ALSDTO toDto(ALS domain) {
    if (domain == null) {
      return null;
    }

    ALSDTO dto = new ALSDTO();
    dto.setId(domain.getId());
    dto.setName(domain.getName());
    dto.setDescription(domain.getDescription());
    dto.setHeight(domain.getHeight());
    dto.setWidth(domain.getWidth());
    dto.setDepth(domain.getDepth());
    dto.setUpperFrame(domain.getUpperFrame());
    dto.setBottomFrame(domain.getBottomFrame());
    dto.setDepthCell(domain.getDepthCell());
    dto.setCountCells(domain.getCountCells());
    dto.setColorBody(domain.getColorBody().name());
    dto.setColorDoor(domain.getColorDoor().name());
    dto.setPositionControlModule(domain.getPositionControlModule().name());
    dto.setFunctionalConfiguration(
        ControlConfigurationDtoMapper.toFunctionalDto(domain.getFunctionalConfiguration()));

    List<LBDTO> lbList = new ArrayList<>();
    List<ALSModuleOrderDTO> moduleOrder = new ArrayList<>();

    for (Module module : domain.getModules()) {
      if (module instanceof LC lc) {
        dto.setLC(LCDtoMapper.toDto(lc));
        moduleOrder.add(new ALSModuleOrderDTO("LC", 0));
      } else if (module instanceof LBC lbc) {
        dto.setLBC(LBCDtoMapper.toDto(lbc));
        moduleOrder.add(new ALSModuleOrderDTO("LBC", 0));
      } else if (module instanceof LB lb) {
        LBDTO lbDto = LBDtoMapper.toDto(lb);
        int index = lbList.size();
        lbList.add(lbDto);
        moduleOrder.add(new ALSModuleOrderDTO("LB", index));
      }
    }

    dto.setLbList(lbList);
    dto.setModuleOrder(moduleOrder);
    return dto;
  }

  /** Преобразует ALS в DTO и добавляет изображения агрегата и вложенных модулей. */
  public static ALSDTO toDto(ALS domain, SizeBounds bounds) {
    ALSDTO dto = toDto(domain);
    if (domain == null || dto == null || bounds == null) {
      return dto;
    }

    dto.setStringALSImage(ALSImageService.getStringALSImage(domain, bounds));
    int lbIndex = 0;
    for (Module module : domain.getModules()) {
      if (module instanceof LC lc && dto.getLC() != null) {
        dto.getLC().setStringLCImage(LCImageService.getStringLCImage(lc, bounds));
      } else if (module instanceof LBC lbc && dto.getLBC() != null) {
        dto.getLBC().setStringLBCImage(LBCImageService.getStringLBCImage(lbc));
      } else if (module instanceof LB lb) {
        if (dto.getLbList() != null && lbIndex < dto.getLbList().size()) {
          dto.getLbList().get(lbIndex).setStringLBImage(LBImageService.getStringLBImage(lb));
        }
        lbIndex++;
      }
    }
    return dto;
  }

  /** Восстанавливает доменную конфигурацию ALS из транспортной модели. */
  public static ALS toDomain(ALSDTO dto, SizeBounds bounds) {
    if (dto == null) {
      return null;
    }
    List<Module> modules =
        dto.getModuleOrder() == null
            ? restoreLegacyOrder(dto, bounds)
            : restoreExplicitOrder(dto, bounds);

    ALS domain =
        new ALS(
            dto.getHeight(),
            dto.getDepth(),
            dto.getUpperFrame(),
            dto.getBottomFrame(),
            com.lb_calc_web.domain.attributes.Colors.valueOf(dto.getColorBody()),
            com.lb_calc_web.domain.attributes.Colors.valueOf(dto.getColorDoor()),
            modules);
    domain.setId(dto.getId() == null || dto.getId() <= 0 ? null : dto.getId());

    if (dto.getFunctionalConfiguration() != null) {
      FunctionalConfigurationDTO functional = dto.getFunctionalConfiguration();
      FunctionalConfiguration current = domain.getFunctionalConfiguration();
      domain.setFunctionalConfiguration(
          new FunctionalConfiguration(
              functional.getDisplay() == null ? current.getDisplay() : functional.getDisplay(),
              functional.getAccess() == null ? current.getAccess() : functional.getAccess(),
              functional.getPayment() == null ? current.getPayment() : functional.getPayment(),
              functional.getPrinter() == null ? current.getPrinter() : functional.getPrinter()));
    }

    return domain;
  }

  private static List<Module> restoreLegacyOrder(ALSDTO dto, SizeBounds bounds) {
    List<LBDTO> lbDtos = dto.getLbList() == null ? List.of() : dto.getLbList();
    List<Module> modules = new ArrayList<>();
    for (LBDTO lbDto : lbDtos) {
      modules.add(LBDtoMapper.toDomain(lbDto, bounds));
    }

    Module control =
        dto.getLBC() != null
            ? LBCDtoMapper.toDomain(dto.getLBC(), bounds)
            : LCDtoMapper.toDomain(dto.getLC(), bounds);
    return insertControlModule(modules, control, dto.getPositionControlModule());
  }

  private static List<Module> restoreExplicitOrder(ALSDTO dto, SizeBounds bounds) {
    List<LBDTO> lbDtos = dto.getLbList();
    List<Module> modules = new ArrayList<>();

    for (ALSModuleOrderDTO item : dto.getModuleOrder()) {
      switch (item.getType()) {
        case "LB" -> modules.add(LBDtoMapper.toDomain(lbDtos.get(item.getIndex()), bounds));
        case "LC" -> modules.add(LCDtoMapper.toDomain(dto.getLC(), bounds));
        case "LBC" -> modules.add(LBCDtoMapper.toDomain(dto.getLBC(), bounds));
        default ->
            throw new IllegalStateException(
                "Тип модуля не поддерживается после валидации входного DTO");
      }
    }
    return modules;
  }

  private static List<Module> insertControlModule(
      List<Module> storageModules, Module controlModule, String position) {
    List<Module> modules = new ArrayList<>(storageModules);
    PositionControlModule controlPosition =
        PositionControlModule.valueOf(
            position == null
                ? (modules.size() == 1
                    ? PositionControlModule.LEFT.name()
                    : PositionControlModule.CENTER.name())
                : position);

    int index = switch (controlPosition) {
      case LEFT -> 0;
      case RIGHT -> modules.size();
      case CENTER -> modules.size() / 2;
    };
    modules.add(index, controlModule);
    return modules;
  }
}
