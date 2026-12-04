package com.lb_calc_web.mapper.dto;

import com.lb_calc_web.domain.configuration.SizeBounds;
import com.lb_calc_web.service.image.ALSImageService;
import com.lb_calc_web.service.image.LBImageService;
import com.lb_calc_web.service.image.LBCImageService;
import com.lb_calc_web.service.image.LCImageService;

import com.lb_calc_web.domain.attributes.PositionControlModule;
import com.lb_calc_web.domain.model.ALS;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.domain.model.Module;
import com.lb_calc_web.dto.ALSDTO;
import com.lb_calc_web.dto.FunctionalConfigurationDTO;
import com.lb_calc_web.domain.model.FunctionalConfiguration;
import com.lb_calc_web.dto.ALSModuleOrderDTO;
import com.lb_calc_web.dto.LBDTO;
import com.lb_calc_web.dto.LBCDTO;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
/** Преобразует транспортную модель ALS в доменную конфигурацию и обратно. */
public final class ALSDtoMapper {

    private ALSDtoMapper() {
    }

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
        dto.setFunctionalConfiguration(ControlConfigurationDtoMapper.toFunctionalDto(domain.getFunctionalConfiguration()));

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
        List<Module> modules = dto.getModuleOrder() == null
                ? restoreLegacyOrder(dto, bounds)
                : restoreExplicitOrder(dto, bounds);

        ALS domain = new ALS(
                dto.getHeight(),
                dto.getDepth(),
                dto.getUpperFrame(),
                dto.getBottomFrame(),
                com.lb_calc_web.domain.attributes.Colors.valueOf(dto.getColorBody()),
                com.lb_calc_web.domain.attributes.Colors.valueOf(dto.getColorDoor()),
                modules
        );
        domain.setId(dto.getId() == null || dto.getId() <= 0 ? null : dto.getId());

        if (dto.getFunctionalConfiguration() != null) {
            FunctionalConfigurationDTO functional = dto.getFunctionalConfiguration();
            FunctionalConfiguration current = domain.getFunctionalConfiguration();
            domain.setFunctionalConfiguration(new FunctionalConfiguration(
                    functional.getDisplay() == null ? current.getDisplay() : functional.getDisplay(),
                    functional.getAccess() == null ? current.getAccess() : functional.getAccess(),
                    functional.getPayment() == null ? current.getPayment() : functional.getPayment(),
                    functional.getPrinter() == null ? current.getPrinter() : functional.getPrinter()
            ));
        }

        if (dto.getModuleOrder() != null
                && dto.getPositionControlModule() != null
                && !dto.getPositionControlModule().isBlank()
                && !domain.getPositionControlModule().name().equals(dto.getPositionControlModule())) {
            throw new IllegalStateException(
                    "positionControlModule не соответствует физическому порядку moduleOrder");
        }
        return domain;
    }

    private static List<Module> restoreLegacyOrder(ALSDTO dto, SizeBounds bounds) {
        List<LBDTO> lbDtos = dto.getLbList() == null ? List.of() : dto.getLbList();
        List<Module> modules = new ArrayList<>();
        for (LBDTO lbDto : lbDtos) {
            if (lbDto == null) {
                throw new IllegalStateException("Список LB содержит пустой элемент");
            }
            modules.add(LBDtoMapper.toDomain(lbDto, bounds));
        }

        Module control = dto.getLBC() != null
                ? LBCDtoMapper.toDomain(dto.getLBC(), bounds)
                : LCDtoMapper.toDomain(dto.getLC(), bounds);
        return insertControlModule(modules, control, dto.getPositionControlModule());
    }

    private static List<Module> restoreExplicitOrder(ALSDTO dto, SizeBounds bounds) {
        List<LBDTO> lbDtos = dto.getLbList() == null ? List.of() : dto.getLbList();
        boolean[] usedLbIndexes = new boolean[lbDtos.size()];
        boolean controlModuleUsed = false;
        List<Module> modules = new ArrayList<>();

        for (ALSModuleOrderDTO item : dto.getModuleOrder()) {
            if (item == null || item.getType() == null || item.getIndex() < 0) {
                throw new IllegalStateException("moduleOrder содержит некорректную ссылку на модуль");
            }
            switch (item.getType()) {
                case "LB" -> {
                    int index = item.getIndex();
                    if (index >= lbDtos.size() || usedLbIndexes[index]) {
                        throw new IllegalStateException(
                                "moduleOrder содержит недопустимый или повторный индекс LB");
                    }
                    LBDTO lbDto = lbDtos.get(index);
                    if (lbDto == null) {
                        throw new IllegalStateException("Список LB содержит пустой элемент");
                    }
                    usedLbIndexes[index] = true;
                    modules.add(LBDtoMapper.toDomain(lbDto, bounds));
                }
                case "LC" -> {
                    if (item.getIndex() != 0 || dto.getLC() == null || controlModuleUsed) {
                        throw new IllegalStateException("moduleOrder содержит недопустимую ссылку на LC");
                    }
                    controlModuleUsed = true;
                    modules.add(LCDtoMapper.toDomain(dto.getLC(), bounds));
                }
                case "LBC" -> {
                    if (item.getIndex() != 0 || dto.getLBC() == null || controlModuleUsed) {
                        throw new IllegalStateException("moduleOrder содержит недопустимую ссылку на LBC");
                    }
                    controlModuleUsed = true;
                    modules.add(LBCDtoMapper.toDomain(dto.getLBC(), bounds));
                }
                default -> throw new IllegalStateException(
                        "Неизвестный тип модуля в moduleOrder: " + item.getType());
            }
        }

        if (!controlModuleUsed) {
            throw new IllegalStateException("moduleOrder не содержит управляющий модуль");
        }
        for (boolean used : usedLbIndexes) {
            if (!used) {
                throw new IllegalStateException(
                        "moduleOrder не содержит ссылку на каждый LB из lbList");
            }
        }
        return modules;
    }

    private static List<Module> insertControlModule(
            List<Module> storageModules,
            Module controlModule,
            String position
    ) {
        List<Module> modules = new ArrayList<>(storageModules);
        PositionControlModule controlPosition = PositionControlModule.valueOf(
                position == null || position.isBlank()
                        ? PositionControlModule.CENTER.name()
                        : position
        );

        int index = switch (controlPosition) {
            case LEFT -> 0;
            case RIGHT -> modules.size();
            case CENTER -> {
                if (modules.size() == 1) {
                    throw new IllegalStateException(
                            "Положение CENTER недопустимо для ALS с одним LB");
                }
                yield modules.size() / 2;
            }
        };
        modules.add(index, controlModule);
        return modules;
    }
}
