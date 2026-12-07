package com.lb_calc_web.controller;

import com.lb_calc_web.domain.configuration.SizeBounds;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.dto.LBDTO;
import com.lb_calc_web.mapper.dto.LBDtoMapper;
import com.lb_calc_web.service.validation.ValidationSizeException;
import com.lb_calc_web.service.LBService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** MVC-контроллер каталога и редактирования модулей хранения LB. */
@Controller
@RequestMapping("/lbs")
public class LBController extends BaseCatalogController {

    private static final Logger logger =
            LoggerFactory.getLogger(LBController.class);

    private final LBService lbService;
    private final SizeBounds sizeBounds;

    public LBController(LBService lbService, SizeBounds sizeBounds) {
        this.lbService = lbService;
        this.sizeBounds = sizeBounds;
    }

    /**
     * Создание нового LB.
     */
    @GetMapping("/create")
    public String createLB(Model model) {
        model.addAttribute("pageContext", "CATALOG");

        logger.debug("Открытие страницы создания LB");

        LBDTO lb = LBDtoMapper.toDto(lbService.createLB(), sizeBounds);

        model.addAttribute("lb", lb);

        return "lbs/lb";
    }

    /**
     * Редактирование существующего LB.
     */
    @GetMapping("/{id}")
    public String editLB(
            @PathVariable Long id,
            Model model
    ) {
        model.addAttribute("pageContext", "CATALOG");

        logger.debug(
                "Открытие страницы редактирования LB id={}",
                id
        );

        LBDTO lb = LBDtoMapper.toDto(lbService.findById(id), sizeBounds);

        model.addAttribute("lb", lb);

        return "lbs/lb";
    }

    /**
     * Пересчитывает LB и обновляет форму без сохранения модуля.
     */
    @PostMapping("/refresh")
    public String refreshLB(@ModelAttribute("lb") LBDTO lb, Model model) {
        model.addAttribute("pageContext", "CATALOG");
        try {
            LB domain = LBDtoMapper.toDomain(lb, sizeBounds);
            lbService.validateForSave(domain);
            lb = LBDtoMapper.toDto(domain, sizeBounds);
        } catch (ValidationSizeException exception) {
            model.addAttribute("errors", ValidationErrorFormatter.format(exception.getValidationResult()));
        } catch (IllegalArgumentException exception) {
            model.addAttribute("errors", List.of("Проверьте введённые параметры модуля."));
        }
        model.addAttribute("lb", lb);
        return "lbs/lb";
    }

    /**
     * Сохранение LB.
     */
    @PostMapping("/save")
    public String saveLB(
            @ModelAttribute("lb") LBDTO lb,
            Model model
    ) {
        model.addAttribute("pageContext", "CATALOG");

        logger.debug(
                "Сохранение LB id={}, type={}",
                lb.getId(),
                lb.getType()
        );

        try {

            LB savedLB =
                    lbService.saveLB(LBDtoMapper.toDomain(lb, sizeBounds));

            return "redirect:/lbs/" + savedLB.getId();

        } catch (ValidationSizeException e) {

            logger.debug(
                    "LB не прошёл валидацию: {}",
                    ValidationErrorFormatter.format(e.getValidationResult())
            );

            model.addAttribute(
                    "errors",
                    ValidationErrorFormatter.format(e.getValidationResult())
            );

            model.addAttribute(
                    "lb",
                    lb
            );

            return "lbs/lb";
        }
    }


    /** Удаляет LB из каталога, если он не используется в ALS. */
    @PostMapping("/{id}/delete")
    public String deleteLB(@PathVariable Long id) {
        lbService.deleteLB(id);
        return "redirect:/lbs";
    }
}
