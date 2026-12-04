package com.lb_calc_web.mapper.dto;

import com.lb_calc_web.domain.attributes.Colors;
import com.lb_calc_web.domain.configuration.SizeBounds;
import com.lb_calc_web.service.image.LCImageService;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.domain.model.ControlConfiguration;
import com.lb_calc_web.dto.LCDTO;

import java.util.List;
/** Преобразует LC между транспортной и доменной моделями. */
public final class LCDtoMapper {

    private LCDtoMapper() {
    }

    /** Преобразует доменную конфигурацию LC в DTO. */
    public static LCDTO toDto(LC domain) {
        if (domain == null) {
            return null;
        }

        LCDTO dto = new LCDTO();
        dto.setId(domain.getId());
        dto.setName(domain.getName());
        dto.setDescription(domain.getDescription());
        dto.setHeight(domain.getHeight());
        dto.setWidth(domain.getWidth());
        dto.setDepth(domain.getDepth());
        dto.setUpperFrame(domain.getUpperFrame());
        dto.setBottomFrame(domain.getBottomFrame());
        dto.setColorBody(domain.getColorBody().name());
        dto.setColorDoor(domain.getColorDoor().name());
        ControlConfiguration configuration = domain.getControlConfiguration();
        dto.setFunctionalConfiguration(ControlConfigurationDtoMapper.toFunctionalDto(
                configuration.getFunctionalConfiguration()));
        dto.setSelectedEquipment(ControlConfigurationDtoMapper.toEquipmentDetails(configuration));
        return dto;
    }

    /** Преобразует LC в DTO и при наличии геометрических настроек добавляет изображение. */
    public static LCDTO toDto(LC domain, SizeBounds bounds) {
        LCDTO dto = toDto(domain);
        if (dto != null && bounds != null) {
            dto.setStringLCImage(LCImageService.getStringLCImage(domain, bounds));
        }
        return dto;
    }

    /** Восстанавливает LC из DTO; разрешение идентификаторов оборудования выполняет сервис. */
    public static LC toDomain(LCDTO dto, SizeBounds bounds) {
        if (dto == null) {
            return null;
        }
        ControlConfiguration configuration = ControlConfigurationDtoMapper.toDomain(
                dto.getFunctionalConfiguration(),
                dto.getSelectedEquipment()
        );
        LC domain = new LC(
                dto.getHeight(),
                dto.getWidth(),
                dto.getDepth(),
                dto.getUpperFrame(),
                dto.getBottomFrame(),
                Colors.valueOf(dto.getColorBody()),
                Colors.valueOf(dto.getColorDoor()),
                configuration,
                bounds
        );
        domain.setId(dto.getId() == null || dto.getId() <= 0 ? null : dto.getId());
        return domain;
    }

    /** Преобразует список доменных конфигураций LC в список DTO. */
    public static List<LCDTO> toDtoList(List<LC> domains) {
        return domains == null ? List.of() : domains.stream().map(LCDtoMapper::toDto).toList();
    }
}
