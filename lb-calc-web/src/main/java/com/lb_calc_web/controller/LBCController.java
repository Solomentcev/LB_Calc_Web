package com.lb_calc_web.controller;

import com.lb_calc_web.domain.attributes.TypeLb;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.mapper.dto.EquipmentDtoMapper;
import com.lb_calc_web.service.EquipmentService;
import com.lb_calc_web.dto.LBCDTO;
import com.lb_calc_web.mapper.dto.LBCDtoMapper;
import com.lb_calc_web.service.image.LBCImageService;
import com.lb_calc_web.service.validation.ValidationSizeException;
import com.lb_calc_web.service.LBCService;
import com.lb_calc_web.service.ModuleCatalogFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.lb_calc_web.service.validation.size.SizeBounds;
import org.springframework.stereotype.Controller;
import org.springframework.data.domain.Pageable;

import java.util.Set;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.NoSuchElementException;


/** MVC-контроллер каталога и редактирования комбинированных модулей LBC. */
@Controller
@RequestMapping("/lbcs")
public class LBCController extends BaseCatalogController {

    private static final Logger logger =
            LoggerFactory.getLogger(LBCController.class);

    private final LBCService lbcService;
    private final EquipmentService equipmentService;
    private final SizeBounds sizeBounds;

    public LBCController(
            LBCService lbcService,
            EquipmentService equipmentService,
            SizeBounds sizeBounds
    ) {
        this.lbcService = lbcService;
        this.equipmentService = equipmentService;
        this.sizeBounds = sizeBounds;
    }

    /**
     * Список всех LBC.
     */
    @GetMapping
    public String lbcs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "asc") String direction,
            @ModelAttribute ModuleCatalogFilter filter,
            Model model
    ) {
        Set<String> allowedSorts = Set.of("id", "name", "type", "countCells", "height", "width",
                "depth", "displayPurpose", "accessSort", "paymentPurpose", "printerPurpose",
                "colorBody", "colorDoor");
        Pageable pageable = CatalogPageSupport.pageable(page, size, sort, direction, "id", allowedSorts);
        var result = lbcService.findPage(filter, pageable).map(this::toDtoWithImage);
        model.addAttribute("lbcs", result.getContent());
        model.addAttribute("page", result);
        model.addAttribute("filters", filter);
        model.addAttribute("sort", allowedSorts.contains(sort) ? sort : "id");
        model.addAttribute("direction", pageable.getSort().stream().findFirst()
                .map(order -> order.getDirection().name().toLowerCase()).orElse("asc"));
        model.addAttribute("size", pageable.getPageSize());
        return "lbcs/lbcs";
    }

    /**
     * Создание нового LBC.
     */
    @GetMapping("/create")
    public String createLBC(Model model) {
        model.addAttribute("pageContext", "CATALOG");
        logger.debug("Открытие страницы создания LBC");

        LBC domain = lbcService.createLBC();
        LBCDTO lbc = toDtoWithImage(domain);
        model.addAttribute("lbc", lbc);
        model.addAttribute("equipmentList", equipmentService.findAll().stream()
                .map(EquipmentDtoMapper::toDto).toList());

        return "lbcs/lbc";
    }

    /**
     * Редактирование существующего LBC.
     */
    @GetMapping("/{id}")
    public String editLBC(
            @PathVariable Long id,
            Model model
    ) {
        model.addAttribute("pageContext", "CATALOG");
        logger.debug(
                "Открытие страницы редактирования LBC id={}",
                id
        );

        LBCDTO lbc = toDtoWithImage(lbcService.findById(id));
        model.addAttribute("lbc", lbc);
        model.addAttribute("equipmentList", equipmentService.findAll().stream()
                .map(EquipmentDtoMapper::toDto).toList());

        return "lbcs/lbc";
    }

    /** Обновляет комплектацию LBC без сохранения модуля. */
    @PostMapping("/refresh")
    public String refreshLBC(@ModelAttribute("lbc") LBCDTO lbc, Model model) {
        model.addAttribute("pageContext", "CATALOG");
        try {
            LBC domain = LBCDtoMapper.toDomain(
                    lbc, TypeLb.valueOf(lbc.getType()),
                    equipmentService::findById, sizeBounds);
            var fallback = domain.getId() == null ? null
                    : lbcService.findById(domain.getId()).getControlConfiguration();
            var preparedConfiguration = domain.getControlConfiguration();
            preparedConfiguration.prepareFunctionalEquipment(
                    fallback, lbc.isEquipmentProvided(),
                    equipmentService.findAll(), equipmentService.findDefaultModels());
            domain.setControlConfiguration(preparedConfiguration);
            lbcService.validateForSave(domain);
            lbc = toDtoWithImage(domain);
        } catch (ValidationSizeException exception) {
            model.addAttribute("errors", ValidationErrorFormatter.format(exception.getValidationResult()));
        } catch (IllegalArgumentException | NoSuchElementException exception) {
            model.addAttribute("errors", List.of("Проверьте введённые параметры модуля."));
        }
        model.addAttribute("lbc", lbc);
            model.addAttribute("equipmentList", equipmentService.findAll().stream()
                    .map(EquipmentDtoMapper::toDto).toList());
        return "lbcs/lbc";
    }

    /**
     * Сохранение LBC.
     */
    @PostMapping("/save")
    public String saveLBC(
            @ModelAttribute("lbc") LBCDTO lbc,
            Model model
    ) {
        model.addAttribute("pageContext", "CATALOG");
        try {
            LBC domain = LBCDtoMapper.toDomain(
                    lbc, TypeLb.valueOf(lbc.getType()),
                    equipmentService::findById, sizeBounds);
            var fallback = domain.getId() == null ? null
                    : lbcService.findById(domain.getId()).getControlConfiguration();
            var preparedConfiguration = domain.getControlConfiguration();
            preparedConfiguration.prepareFunctionalEquipment(
                    fallback, lbc.isEquipmentProvided(),
                    equipmentService.findAll(), equipmentService.findDefaultModels());
            domain.setControlConfiguration(preparedConfiguration);
            LBC saved = lbcService.saveLBC(domain);

            return "redirect:/lbcs/" + saved.getId();

        } catch (ValidationSizeException e) {
            model.addAttribute(
                    "errors",
                    ValidationErrorFormatter.format(e.getValidationResult())
            );
            model.addAttribute("lbc", lbc);
            model.addAttribute("equipmentList", equipmentService.findAll().stream()
                    .map(EquipmentDtoMapper::toDto).toList());

            return "lbcs/lbc";
        } catch (IllegalArgumentException | NoSuchElementException e) {
            model.addAttribute("errors", List.of(e.getMessage()));
            model.addAttribute("lbc", lbc);
            model.addAttribute("equipmentList", equipmentService.findAll().stream()
                    .map(EquipmentDtoMapper::toDto).toList());
            return "lbcs/lbc";
        }
    }

    private LBCDTO toDtoWithImage(LBC domain) {
        LBCDTO dto = LBCDtoMapper.toDto(domain);
        dto.setStringLBCImage(LBCImageService.getStringLBCImage(domain));
        return dto;
    }


    /** Удаляет LBC из каталога, если он не используется в ALS. */
    @PostMapping("/{id}/delete")
    public String deleteLBC(@PathVariable Long id) {
        lbcService.deleteLBC(id);
        return "redirect:/lbcs";
    }
}
