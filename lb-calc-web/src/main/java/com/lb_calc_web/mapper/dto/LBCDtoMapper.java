package com.lb_calc_web.mapper.dto;

import com.lb_calc_web.domain.attributes.Colors;
import com.lb_calc_web.domain.configuration.SizeBounds;
import com.lb_calc_web.service.image.LBCImageService;
import com.lb_calc_web.domain.attributes.DirectionDoorOpening;
import com.lb_calc_web.domain.attributes.TypeLb;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.domain.model.ControlConfiguration;
import com.lb_calc_web.dto.LBCDTO;

import java.util.List;
/** Преобразует LBC между транспортной и доменной моделями. */
public final class LBCDtoMapper {

    private LBCDtoMapper() {
    }

    /** Преобразует доменную конфигурацию LBC в DTO. */
    public static LBCDTO toDto(LBC domain) {
        if (domain == null) {
            return null;
        }

        LBCDTO dto = new LBCDTO();
        dto.setId(domain.getId());
        dto.setName(domain.getName());
        dto.setDescription(domain.getDescription());
        dto.setType(domain.getTypeLb().getType());
        dto.setHeight(domain.getHeight());
        dto.setWidth(domain.getWidth());
        dto.setDepth(domain.getDepth());
        dto.setUpperFrame(domain.getUpperFrame());
        dto.setBottomFrame(domain.getBottomFrame());
        dto.setCountCells(domain.getCountCells());
        dto.setHeightCell(domain.getCellHeight());
        dto.setWidthCell(domain.getCellWidth());
        dto.setDepthCell(domain.getCellDepth());
        dto.setDoorThickness(domain.getDoorThickness());
        dto.setDirectionDoorOpening(domain.getDirectionDoorOpening().name());
        dto.setColorBody(domain.getColorBody().name());
        dto.setColorDoor(domain.getColorDoor().name());
        ControlConfiguration configuration = domain.getControlConfiguration();
        dto.setFunctionalConfiguration(ControlConfigurationDtoMapper.toFunctionalDto(
                configuration.getFunctionalConfiguration()));
        dto.setSelectedEquipment(ControlConfigurationDtoMapper.toEquipmentDetails(configuration));
        return dto;
    }

    /** Преобразует LBC в DTO и при наличии геометрических настроек добавляет изображение. */
    public static LBCDTO toDto(LBC domain, SizeBounds bounds) {
        LBCDTO dto = toDto(domain);
        if (dto != null && bounds != null) {
            dto.setStringLBCImage(LBCImageService.getStringLBCImage(domain));
        }
        return dto;
    }

    /** Восстанавливает LBC из DTO; разрешение идентификаторов оборудования выполняет сервис. */
    public static LBC toDomain(LBCDTO dto, SizeBounds bounds) {
        if (dto == null) {
            return null;
        }
        TypeLb typeLb = TypeLb.valueOf(dto.getType());
        ControlConfiguration configuration = ControlConfigurationDtoMapper.toDomain(
                dto.getFunctionalConfiguration(),
                dto.getSelectedEquipment()
        );
        LBC domain = new LBC(
                dto.getHeight(),
                dto.getWidth(),
                dto.getDepth(),
                dto.getUpperFrame(),
                dto.getBottomFrame(),
                Colors.valueOf(dto.getColorBody()),
                Colors.valueOf(dto.getColorDoor()),
                typeLb,
                dto.getCountCells(),
                DirectionDoorOpening.valueOf(dto.getDirectionDoorOpening()),
                dto.getDoorThickness(),
                configuration,
                bounds
        );
        domain.setId(dto.getId() == null || dto.getId() <= 0 ? null : dto.getId());
        return domain;
    }

    /** Преобразует список доменных конфигураций LBC в список DTO. */
    public static List<LBCDTO> toDtoList(List<LBC> domains) {
        return domains == null ? List.of() : domains.stream().map(domain -> LBCDtoMapper.toDto(domain, null)).toList();
    }
}
