package com.lb_calc_web.controller;

import com.lb_calc_web.domain.configuration.SizeBounds;
import com.lb_calc_web.domain.equipment.Equipment;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.dto.LBCDTO;
import com.lb_calc_web.mapper.dto.LBCDtoMapper;
import com.lb_calc_web.service.EquipmentService;
import com.lb_calc_web.service.LBCService;
import com.lb_calc_web.service.ModuleCatalogFilter;
import com.lb_calc_web.service.validation.ValidationSizeException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** MVC-контроллер каталога и редактирования комбинированных модулей LBC. */
@Controller
@RequestMapping("/lbcs")
public class LBCController extends BaseCatalogController {

  private static final Logger logger = LoggerFactory.getLogger(LBCController.class);

  private final LBCService lbcService;
  private final EquipmentService equipmentService;
  private final SizeBounds sizeBounds;

  /** Создаёт контроллер каталога комбинированных модулей LBC.
   *
   * @param lbcService сервис управления модулями LBC
   * @param equipmentService сервис оборудования
   * @param sizeBounds геометрические ограничения модулей
   */
  public LBCController(
      LBCService lbcService, EquipmentService equipmentService, SizeBounds sizeBounds) {
    this.lbcService = lbcService;
    this.equipmentService = equipmentService;
    this.sizeBounds = sizeBounds;
  }

  /** Список всех LBC. */
  @GetMapping
  public String lbcs(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "id") String sort,
      @RequestParam(defaultValue = "asc") String direction,
      @ModelAttribute ModuleCatalogFilter filter,
      Model model) {
    Set<String> allowedSorts =
        Set.of(
            "id",
            "name",
            "type",
            "countCells",
            "height",
            "width",
            "depth",
            "displayPurpose",
            "accessSort",
            "paymentPurpose",
            "printerPurpose",
            "colorBody",
            "colorDoor");
    Pageable pageable =
        CatalogPageSupport.pageable(page, size, sort, direction, "id", allowedSorts);
    var result = lbcService.findPage(filter, pageable).map(lbc -> LBCDtoMapper.toDto(lbc, null));
    model.addAttribute("lbcs", result.getContent());
    model.addAttribute("filters", filter);
    CatalogPageSupport.addModelAttributes(model, result, pageable);
    return "lbcs/lbcs";
  }

  /** Создание нового LBC. */
  @GetMapping("/create")
  public String createLBC(Model model) {
    model.addAttribute("pageContext", "CATALOG");
    logger.debug("Открытие страницы создания LBC");

    List<Equipment> equipment = equipmentService.findAll();
    LBC domain = lbcService.createLBC(equipment);
    LBCDTO lbc = LBCDtoMapper.toDto(domain, sizeBounds);
    model.addAttribute("lbc", lbc);
    addEquipmentList(model, equipment);

    return "lbcs/lbc";
  }

  /** Редактирование существующего LBC. */
  @GetMapping("/{id}")
  public String editLBC(@PathVariable Long id, Model model) {
    model.addAttribute("pageContext", "CATALOG");
    logger.debug("Открытие страницы редактирования LBC id={}", id);

    LBCDTO lbc = LBCDtoMapper.toDto(lbcService.findById(id), sizeBounds);
    model.addAttribute("lbc", lbc);
    addEquipmentList(model, equipmentService);

    return "lbcs/lbc";
  }

  /** Обновляет комплектацию LBC без сохранения модуля. */
  @PostMapping("/refresh")
  public String refreshLBC(@ModelAttribute("lbc") LBCDTO lbc, Model model) {
    model.addAttribute("pageContext", "CATALOG");
    try {
      LBC domain = LBCDtoMapper.toDomain(lbc, sizeBounds);
      lbcService.validateForSave(domain);
      lbc = LBCDtoMapper.toDto(domain, sizeBounds);
    } catch (ValidationSizeException exception) {
      model.addAttribute(
          "errors", ValidationErrorFormatter.format(exception.getValidationResult()));
    } catch (IllegalArgumentException | NoSuchElementException exception) {
      model.addAttribute("errors", List.of("Проверьте введённые параметры модуля."));
    }
    model.addAttribute("lbc", lbc);
    addEquipmentList(model, equipmentService);
    return "lbcs/lbc";
  }

  /** Сохранение LBC. */
  @PostMapping("/save")
  public String saveLBC(@ModelAttribute("lbc") LBCDTO lbc, Model model) {
    model.addAttribute("pageContext", "CATALOG");
    try {
      LBC domain = LBCDtoMapper.toDomain(lbc, sizeBounds);
      LBC saved = lbcService.saveLBC(domain);

      return "redirect:/lbcs/" + saved.getId();

    } catch (ValidationSizeException e) {
      model.addAttribute("errors", ValidationErrorFormatter.format(e.getValidationResult()));
      model.addAttribute("lbc", lbc);
      addEquipmentList(model, equipmentService);

      return "lbcs/lbc";
    } catch (IllegalArgumentException | NoSuchElementException e) {
      model.addAttribute("errors", List.of(e.getMessage()));
      model.addAttribute("lbc", lbc);
      addEquipmentList(model, equipmentService);
      return "lbcs/lbc";
    }
  }

  /** Удаляет LBC из каталога, если он не используется в ALS. */
  @PostMapping("/{id}/delete")
  public String deleteLBC(@PathVariable Long id) {
    lbcService.deleteLBC(id);
    return "redirect:/lbcs";
  }
}
