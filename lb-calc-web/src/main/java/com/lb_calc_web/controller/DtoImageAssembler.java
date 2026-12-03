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
import com.lb_calc_web.service.validation.size.SizeBounds;

import java.util.LinkedHashMap;
import java.util.Map;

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
        ProjectDTO dto = ProjectDtoMapper.toDto(domain, null);
        if (domain == null || dto == null) {
            return dto;
        }

        Map<ALSDTO, Integer> quantityALS = new LinkedHashMap<>();
        int physicalIndex = 0;
        for (Map.Entry<ALS, Integer> entry : domain.getQuantityALS().entrySet()) {
            ALS als = entry.getKey();
            int quantity = entry.getValue();

            quantityALS.put(
                    addAlsImages(als, ALSDtoMapper.toDto(als), bounds),
                    quantity
            );

            for (int index = 0; index < quantity; index++) {
                if (physicalIndex < dto.getAlsList().size()) {
                    ALSDTO physicalALS = dto.getAlsList().get(physicalIndex);
                    addAlsImages(als, physicalALS, bounds);
                }
                physicalIndex++;
            }
        }
        dto.setQuantityALS(quantityALS);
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
