package com.lb_calc_web.controller;

import com.lb_calc_web.domain.model.ALS;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.domain.model.Module;
import com.lb_calc_web.domain.model.Project;
import com.lb_calc_web.dto.ALSDTO;
import com.lb_calc_web.dto.LBDTO;
import com.lb_calc_web.dto.LBCDTO;
import com.lb_calc_web.dto.LCDTO;
import com.lb_calc_web.dto.ProjectDTO;
import com.lb_calc_web.mapper.dto.ALSDtoMapper;
import com.lb_calc_web.mapper.dto.LBDtoMapper;
import com.lb_calc_web.mapper.dto.LBCDtoMapper;
import com.lb_calc_web.mapper.dto.LCDtoMapper;
import com.lb_calc_web.mapper.dto.ProjectDtoMapper;
import com.lb_calc_web.service.image.ALSImageService;
import com.lb_calc_web.service.image.LBImageService;
import com.lb_calc_web.service.image.LBCImageService;
import com.lb_calc_web.service.image.LCImageService;
import com.lb_calc_web.domain.configuration.SizeBounds;


/**
 * Формирует графические поля DTO на границе представления.
 *
 * <p>DTO-мапперы остаются чистыми преобразователями доменных данных.
 * Генерация изображений выполняется отдельно и только для тех представлений,
 * которым действительно требуется графическое представление конфигурации.</p>
 */
public final class DtoImageAssembler {

    private DtoImageAssembler() {
    }

    /** Преобразует ALS в DTO и добавляет изображения агрегата и вложенных модулей. */
    public static ALSDTO toAlsDto(ALS domain, SizeBounds bounds) {
        return addAlsImages(domain, ALSDtoMapper.toDto(domain), bounds);
    }

    /** Преобразует проект в DTO и добавляет изображения всех конфигураций ALS. */
    public static ProjectDTO toProjectDto(Project domain, SizeBounds bounds) {
        ProjectDTO dto = ProjectDtoMapper.toDto(domain);
        if (domain == null || dto == null) {
            return dto;
        }

        /*
         * DTO-маппер уже сформировал карту в том же порядке, что и доменный проект.
         * Поля изображений не участвуют в equals/hashCode DTO, поэтому ключи можно
         * дополнить изображениями без пересоздания DTO и повторного обхода модулей.
         */
        var alsDtos = dto.getQuantityALS().keySet().iterator();
        for (ALS als : domain.getQuantityALS().keySet()) {
            addAlsImages(als, alsDtos.next(), bounds);
        }
        return dto;
    }

    /** Преобразует LC в DTO и добавляет его изображение. */
    public static LCDTO toLCDto(LC domain, SizeBounds bounds) {
        LCDTO dto = LCDtoMapper.toDto(domain);
        if (dto != null) {
            dto.setStringLCImage(LCImageService.getStringLCImage(domain, bounds));
        }
        return dto;
    }

    /** Преобразует LBC в DTO и добавляет его изображение. */
    public static LBCDTO toLBCDto(LBC domain) {
        LBCDTO dto = LBCDtoMapper.toDto(domain);
        if (dto != null) {
            dto.setStringLBCImage(LBCImageService.getStringLBCImage(domain));
        }
        return dto;
    }

    /** Преобразует LB в DTO и добавляет его изображение. */
    public static LBDTO toLBDto(LB domain) {
        LBDTO dto = LBDtoMapper.toDto(domain);
        if (dto != null) {
            dto.setStringLBImage(LBImageService.getStringLBImage(domain));
        }
        return dto;
    }

    private static ALSDTO addAlsImages(ALS domain, ALSDTO dto, SizeBounds bounds) {
        if (domain == null || dto == null) {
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
}
