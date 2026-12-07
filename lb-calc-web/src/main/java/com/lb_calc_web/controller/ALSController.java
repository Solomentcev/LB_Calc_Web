package com.lb_calc_web.controller;

import com.lb_calc_web.dto.ALSDTO;
import com.lb_calc_web.dto.LBCDTO;
import com.lb_calc_web.dto.LCDTO;
import com.lb_calc_web.dto.LBDTO;
import com.lb_calc_web.domain.model.ALS;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.service.EquipmentService;
import com.lb_calc_web.mapper.dto.ALSDtoMapper;
import com.lb_calc_web.mapper.dto.LBCDtoMapper;
import com.lb_calc_web.mapper.dto.LCDtoMapper;
import com.lb_calc_web.mapper.dto.LBDtoMapper;
import com.lb_calc_web.service.validation.ValidationSizeException;
import com.lb_calc_web.domain.configuration.SizeBounds;
import com.lb_calc_web.service.ALSService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.NoSuchElementException;

/** MVC-контроллер создания и редактирования конфигураций ALS и вложенных модулей. */
@Controller
@RequestMapping("/alss")
public class ALSController extends BaseCatalogController {

    private final ALSService alsService;
    private final EquipmentService equipmentService;
    private final SizeBounds sizeBounds;

    public ALSController(
            ALSService alsService,
            EquipmentService equipmentService,
            SizeBounds sizeBounds
    ) {
        this.alsService = alsService;
        this.equipmentService = equipmentService;
        this.sizeBounds = sizeBounds;
    }

    /** Открывает форму создания новой конфигурации ALS. */
    @GetMapping("/create")
    public String createALS(Model model) {
        model.addAttribute("pageContext", "CATALOG");
        ALSDTO als = ALSDtoMapper.toDto(alsService.createALS(), sizeBounds);
        model.addAttribute("als", als);
        return "alss/als";
    }

    /** Открывает форму редактирования сохранённой конфигурации ALS. */
    @GetMapping("/{id}")
    public String editALS(@PathVariable Long id, Model model) {
        model.addAttribute("pageContext", "CATALOG");
        ALSDTO als = ALSDtoMapper.toDto(alsService.findById(id), sizeBounds);
        model.addAttribute("als", als);
        return "alss/als";
    }

    /**
     * Пересчитывает ALS и обновляет форму без сохранения конфигурации.
     */
    @PostMapping("/refresh")
    public String refreshALS(@ModelAttribute("als") ALSDTO als, Model model) {
        model.addAttribute("pageContext", "CATALOG");
        try {
            ALS existing = als.getId() != null && als.getId() > 0
                    ? alsService.findById(als.getId()) : null;
            if (existing != null) {
                ALSDTO persisted = ALSDtoMapper.toDto(existing, sizeBounds);
                als.setLC(persisted.getLC());
                als.setLBC(persisted.getLBC());
            }
            ALS restored = ALSDtoMapper.toDomain(als, sizeBounds);
            restored = alsService.validateForSave(existing, restored);
            als = ALSDtoMapper.toDto(restored, sizeBounds);
        } catch (ValidationSizeException exception) {
            model.addAttribute("ALSErrors",
                    ValidationErrorFormatter.format(exception.getValidationResult()));
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException exception) {
            model.addAttribute("ALSErrors", List.of(exception.getMessage()));
        }
        model.addAttribute("als", als);
        return "alss/als";
    }

    /** Проверяет и сохраняет конфигурацию ALS. */
    @PostMapping("/save")
    public String saveALS(@ModelAttribute("als") ALSDTO als, Model model) {
        model.addAttribute("pageContext", "CATALOG");
        try {
            // Главная форма ALS редактирует параметры агрегата, но не состав LC/LBC.
            // Восстанавливаем управляющий модуль из БД, чтобы форма не теряла
            // каталожное оборудование, которое не редактируется на этой странице.
            ALS existing = als.getId() != null && als.getId() > 0
                    ? alsService.findById(als.getId()) : null;
            if (existing != null) {
                ALSDTO persisted = ALSDtoMapper.toDto(existing, sizeBounds);
                als.setLC(persisted.getLC());
                als.setLBC(persisted.getLBC());
            }

            ALS restored = ALSDtoMapper.toDomain(als, sizeBounds);
            ALS saved = alsService.saveALS(restored);
            return "redirect:/alss/" + saved.getId();
        } catch (ValidationSizeException e) {
            model.addAttribute("ALSErrors", ValidationErrorFormatter.format(e.getValidationResult()));
            model.addAttribute("als", als);
            return "alss/als";
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException e) {
            model.addAttribute("ALSErrors", List.of(e.getMessage()));
            model.addAttribute("als", als);
            return "alss/als";
        }
    }

    /** Добавляет новый модуль хранения LB в редактируемую ALS. */
    @PostMapping("/{alsId}/addLB")
    public String addLB(@PathVariable Long alsId) {
        ALS als = alsService.addNewLBAndSaveALS(alsId);
        return "redirect:/alss/" + als.getId();
    }

    /**
     * Форма редактирования LB внутри ALS.
     */
    @GetMapping("/{alsId}/lbs/{lbId}")
    public String editLB(
            @PathVariable Long alsId,
            @PathVariable Long lbId,
            Model model
    ) {
        model.addAttribute("pageContext", "ALS_CATALOG");
        ALS als = alsService.findById(alsId);
        LB lb = alsService.findModuleInALS(als, lbId, LB.class);

        model.addAttribute("als", ALSDtoMapper.toDto(als, sizeBounds));
        model.addAttribute("lb", LBDtoMapper.toDto(lb, sizeBounds));
        return "lbs/lb";
    }

    /**
     * Пересчитывает LB внутри ALS и обновляет форму без сохранения ALS.
     */
    @PostMapping("/{alsId}/lbs/{lbId}/refresh")
    public String refreshLB(@PathVariable Long alsId, @PathVariable Long lbId,
                            @ModelAttribute("lb") LBDTO lb, Model model) {
        model.addAttribute("pageContext", "ALS_CATALOG");
        ALS als = alsService.findById(alsId);
        lb.setInstanceId(lbId);
        try {
            LB replacement = LBDtoMapper.toDomain(lb, sizeBounds);
            ALS candidate = alsService.replaceLB(als.copy(), lbId, replacement);
            alsService.validatePreparedForSave(candidate);
            als = candidate;
            lb = LBDtoMapper.toDto(replacement, sizeBounds);
        } catch (ValidationSizeException exception) {
            model.addAttribute("errors", ValidationErrorFormatter.format(exception.getValidationResult()));
        } catch (IllegalArgumentException | NoSuchElementException exception) {
            model.addAttribute("errors", List.of("Проверьте введённые параметры модуля."));
        }
        model.addAttribute("als", ALSDtoMapper.toDto(als, sizeBounds));
        model.addAttribute("lb", lb);
        return "lbs/lb";
    }

    /**
     * Сохраняет изменения выбранного LB внутри ALS.
     */
    @PostMapping("/{alsId}/lbs/{lbId}/save")
    public String saveLB(
            @PathVariable Long alsId,
            @PathVariable Long lbId,
            @ModelAttribute("lb") LBDTO lb,
            Model model
    ) {
        model.addAttribute("pageContext", "ALS_CATALOG");
        try {
            lb.setInstanceId(lbId);
            LB replacement = LBDtoMapper.toDomain(lb, sizeBounds);
            ALS saved = alsService.replaceLBAndSaveALS(alsId, lbId, replacement);
            return "redirect:/alss/" + saved.getId();
        } catch (ValidationSizeException exception) {
            model.addAttribute("errors", ValidationErrorFormatter.format(exception.getValidationResult()));
            model.addAttribute("als", ALSDtoMapper.toDto(alsService.findById(alsId), sizeBounds));
            model.addAttribute("lb", lb);
            return "lbs/lb";
        } catch (IllegalArgumentException | NoSuchElementException exception) {
            model.addAttribute("errors", List.of(exception.getMessage()));
            model.addAttribute("als", ALSDtoMapper.toDto(alsService.findById(alsId), sizeBounds));
            model.addAttribute("lb", lb);
            return "lbs/lb";
        }
    }

    /**
     * Форма редактирования LC внутри ALS.
     */
    @GetMapping("/{alsId}/lcs/{lcId}")
    public String editLC(
            @PathVariable Long alsId,
            @PathVariable Long lcId,
            Model model
    ) {
        model.addAttribute("pageContext", "ALS_CATALOG");
        com.lb_calc_web.domain.model.ALS domain = alsService.findById(alsId);
        LC lc = alsService.findModuleInALS(domain, lcId, LC.class);

        model.addAttribute("als", ALSDtoMapper.toDto(domain, sizeBounds));
        model.addAttribute("lc", LCDtoMapper.toDto(lc, sizeBounds));
        addEquipmentList(model, equipmentService);
        return "lcs/lc";
    }

    /**
     * Сохраняет изменения LC в составе ALS.
     */
    @PostMapping("/{alsId}/lcs/{lcId}/save")
    public String saveLC(
            @PathVariable Long alsId,
            @PathVariable Long lcId,
            @ModelAttribute("lc") LCDTO lc,
            Model model
    ) {
        model.addAttribute("pageContext", "ALS_CATALOG");
        try {
            lc.setId(lcId);
            LC replacement = LCDtoMapper.toDomain(lc, sizeBounds);
            com.lb_calc_web.domain.model.ALS saved =
                    alsService.replaceControlModuleAndSaveALS(alsId, replacement);
            return "redirect:/alss/" + saved.getId();
        } catch (ValidationSizeException exception) {
            com.lb_calc_web.domain.model.ALS original = alsService.findById(alsId);
            model.addAttribute("errors", ValidationErrorFormatter.format(exception.getValidationResult()));
            model.addAttribute("als", ALSDtoMapper.toDto(original, sizeBounds));
            model.addAttribute("lc", lc);
            addEquipmentList(model, equipmentService);
            return "lcs/lc";
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException exception) {
            com.lb_calc_web.domain.model.ALS original = alsService.findById(alsId);
            model.addAttribute("errors", List.of(exception.getMessage()));
            model.addAttribute("als", ALSDtoMapper.toDto(original, sizeBounds));
            model.addAttribute("lc", lc);
            addEquipmentList(model, equipmentService);
            return "lcs/lc";
        }
    }

    /** Обновляет комплектацию LC внутри ALS без сохранения ALS. */
    @PostMapping("/{alsId}/lcs/{lcId}/refresh")
    public String refreshLC(@PathVariable Long alsId, @PathVariable Long lcId,
                            @ModelAttribute("lc") LCDTO lc, Model model) {
        model.addAttribute("pageContext", "ALS_CATALOG");
        com.lb_calc_web.domain.model.ALS source = alsService.findById(alsId);
        lc.setId(lcId);
        try {
            LC replacement = LCDtoMapper.toDomain(lc, sizeBounds);
            com.lb_calc_web.domain.model.ALS candidate =
                    alsService.replaceControlModule(source.copy(), replacement);
            alsService.validatePreparedForSave(candidate);
            source = candidate;
            lc = LCDtoMapper.toDto(replacement, sizeBounds);
        } catch (ValidationSizeException exception) {
            model.addAttribute("errors", ValidationErrorFormatter.format(exception.getValidationResult()));
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException exception) {
            model.addAttribute("errors", List.of(exception.getMessage()));
        }
        model.addAttribute("als", ALSDtoMapper.toDto(source, sizeBounds));
        model.addAttribute("lc", lc);
            addEquipmentList(model, equipmentService);
        return "lcs/lc";
    }

    /**
     * Форма редактирования LBC внутри ALS.
     */
    @GetMapping("/{alsId}/lbcs/{lbcId}")
    public String editLBC(
            @PathVariable Long alsId,
            @PathVariable Long lbcId,
            Model model
    ) {
        model.addAttribute("pageContext", "ALS_CATALOG");
        com.lb_calc_web.domain.model.ALS domain = alsService.findById(alsId);
        ALSDTO als = ALSDtoMapper.toDto(domain, sizeBounds);

        model.addAttribute("als", als);
        model.addAttribute("lbc", LBCDtoMapper.toDto(alsService.findModuleInALS(domain, lbcId, LBC.class), sizeBounds));
        addEquipmentList(model, equipmentService);
        return "lbcs/lbc";
    }

    /**
     * Сохранение LBC внутри ALS.
     */
    @PostMapping("/{alsId}/lbcs/{lbcId}/save")
    public String saveLBC(
            @PathVariable Long alsId,
            @PathVariable Long lbcId,
            @ModelAttribute("lbc") LBCDTO lbc,
            Model model
    ) {
        model.addAttribute("pageContext", "ALS_CATALOG");
        try {
            lbc.setId(lbcId);
            LBC replacement = LBCDtoMapper.toDomain(lbc, sizeBounds);
            com.lb_calc_web.domain.model.ALS saved =
                    alsService.replaceControlModuleAndSaveALS(alsId, replacement);
            return "redirect:/alss/" + saved.getId();
        } catch (ValidationSizeException exception) {
            com.lb_calc_web.domain.model.ALS original = alsService.findById(alsId);
            model.addAttribute("errors", ValidationErrorFormatter.format(exception.getValidationResult()));
            model.addAttribute("als", ALSDtoMapper.toDto(original, sizeBounds));
            model.addAttribute("lbc", lbc);
            addEquipmentList(model, equipmentService);
            return "lbcs/lbc";
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException exception) {
            com.lb_calc_web.domain.model.ALS original = alsService.findById(alsId);
            model.addAttribute("errors", List.of(exception.getMessage()));
            model.addAttribute("als", ALSDtoMapper.toDto(original, sizeBounds));
            model.addAttribute("lbc", lbc);
            addEquipmentList(model, equipmentService);
            return "lbcs/lbc";
        }
    }

    /** Обновляет комплектацию LBC внутри ALS без сохранения ALS. */
    @PostMapping("/{alsId}/lbcs/{lbcId}/refresh")
    public String refreshLBC(@PathVariable Long alsId, @PathVariable Long lbcId,
                             @ModelAttribute("lbc") LBCDTO lbc, Model model) {
        model.addAttribute("pageContext", "ALS_CATALOG");
        com.lb_calc_web.domain.model.ALS source = alsService.findById(alsId);
        lbc.setId(lbcId);
        try {
            LBC replacement = LBCDtoMapper.toDomain(lbc, sizeBounds);
            com.lb_calc_web.domain.model.ALS candidate =
                    alsService.replaceControlModule(source.copy(), replacement);
            alsService.validatePreparedForSave(candidate);
            source = candidate;
            lbc = LBCDtoMapper.toDto(replacement, sizeBounds);
        } catch (ValidationSizeException exception) {
            model.addAttribute("errors", ValidationErrorFormatter.format(exception.getValidationResult()));
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException exception) {
            model.addAttribute("errors", List.of(exception.getMessage()));
        }
        model.addAttribute("als", ALSDtoMapper.toDto(source, sizeBounds));
        model.addAttribute("lbc", lbc);
            addEquipmentList(model, equipmentService);
        return "lbcs/lbc";
    }

    /**
     * Заменяет текущий control-модуль на новый LBC.
     */
    /** Преобразует LBC в LC и отдельный LB в каталожной конфигурации ALS. */
    @PostMapping("/{alsId}/replaceLC")
    public String replaceLBCWithLC(@PathVariable Long alsId) {
        ALS saved = alsService.replaceWithNewLCAndSaveALS(alsId);
        return "redirect:/alss/" + saved.getId();
    }

    @PostMapping("/{alsId}/replaceLBC")
    public String replaceLBC(@PathVariable Long alsId) {
        com.lb_calc_web.domain.model.ALS saved = alsService.replaceWithNewLBCAndSaveALS(alsId);
        return "redirect:/alss/" + saved.getId();
    }

    /** Удаляет выбранный экземпляр LB из редактируемой конфигурации ALS. */
    @PostMapping("/{alsId}/lbs/{lbId}/delete")
    public String deleteLB(
            @PathVariable Long alsId,
            @PathVariable Long lbId
    ) {
        ALS als = alsService.deleteLBAndSaveALS(alsId, lbId);
        return "redirect:/alss/" + als.getId();
    }

    /** Удаляет ALS из каталога, если она не включена ни в один проект. */
    @PostMapping("/{id}/delete")
    public String deleteALS(@PathVariable Long id) {
        alsService.deleteALS(id);
        return "redirect:/alss";
    }
}
