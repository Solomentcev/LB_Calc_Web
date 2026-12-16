package com.lb_calc_web.controller;

import com.lb_calc_web.domain.equipment.Equipment;
import com.lb_calc_web.domain.equipment.EquipmentCategory;
import com.lb_calc_web.domain.equipment.EquipmentFunctionalType;
import com.lb_calc_web.dto.EquipmentDTO;
import com.lb_calc_web.mapper.dto.EquipmentDtoMapper;
import com.lb_calc_web.service.EquipmentCatalogFilter;
import com.lb_calc_web.service.EquipmentService;
import jakarta.validation.Valid;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** MVC-контроллер каталога физических моделей оборудования. */
@Controller
@RequestMapping("/equipment")
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
public class EquipmentController {

  private final EquipmentService equipmentService;

  /** Создаёт контроллер каталога оборудования.
   *
   * @param equipmentService сервис управления оборудованием
   */
  public EquipmentController(EquipmentService equipmentService) {
    this.equipmentService = equipmentService;
  }

  /** Отображает каталог моделей оборудования с фильтрацией, сортировкой и пагинацией. */
  @GetMapping
  public String list(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(defaultValue = "id") String sort,
      @RequestParam(defaultValue = "asc") String direction,
      @RequestParam(required = false) Long id,
      @RequestParam(required = false) String name,
      @RequestParam(required = false) EquipmentFunctionalType functionalType,
      @RequestParam(required = false) EquipmentCategory category,
      @RequestParam(required = false) String purpose,
      @RequestParam(required = false) Integer widthMin,
      @RequestParam(required = false) Integer widthMax,
      @RequestParam(required = false) Integer heightMin,
      @RequestParam(required = false) Integer heightMax,
      @RequestParam(required = false) Integer depthMin,
      @RequestParam(required = false) Integer depthMax,
      @RequestParam(required = false) String description,
      Model model) {
    Pageable pageable =
        CatalogPageSupport.pageable(
            page,
            size,
            sort,
            direction,
            "id",
            Set.of(
                "id",
                "name",
                "functionalType",
                "category",
                "purpose",
                "width",
                "height",
                "depth",
                "description"));
    EquipmentCatalogFilter filter =
        new EquipmentCatalogFilter(
            id,
            name,
            functionalType,
            category,
            purpose,
            widthMin,
            widthMax,
            heightMin,
            heightMax,
            depthMin,
            depthMax,
            description);
    var result = equipmentService.findPage(filter, pageable).map(EquipmentDtoMapper::toDto);
    model.addAttribute("equipmentList", result.getContent());
    model.addAttribute("filters", filter);
    CatalogPageSupport.addModelAttributes(model, result, pageable);
    return "equipment/equipments";
  }

  /** Открывает форму создания модели оборудования. */
  @GetMapping("/create")
  public String createForm(Model model) {
    model.addAttribute("equipment", new EquipmentDTO());
    return "equipment/equipment";
  }

  /** Открывает форму редактирования выбранной модели оборудования. */
  @GetMapping("/{id}")
  public String editForm(@PathVariable Long id, Model model) {
    model.addAttribute("equipment", EquipmentDtoMapper.toDto(equipmentService.findById(id)));
    return "equipment/equipment";
  }

  /** Проверяет и сохраняет модель оборудования. */
  @PostMapping("/save")
  public String save(
      @Valid @ModelAttribute("equipment") EquipmentDTO dto,
      BindingResult bindingResult,
      Model model,
      RedirectAttributes redirectAttributes) {
    if (bindingResult.hasErrors()) {
      model.addAttribute("equipment", dto);
      return "equipment/equipment";
    }

    try {
      Equipment saved = equipmentService.save(EquipmentDtoMapper.toDomain(dto, dto.getId()));
      redirectAttributes.addFlashAttribute("successMessage", "Модель оборудования сохранена");
      return "redirect:/equipment/" + saved.getId();
    } catch (IllegalArgumentException exception) {
      model.addAttribute("errorMessage", exception.getMessage());
      model.addAttribute("equipment", dto);
      return "equipment/equipment";
    }
  }

  /** Удаляет модель оборудования из каталога. */
  @PostMapping("/{id}/delete")
  public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
    try {
      equipmentService.delete(id);
      redirectAttributes.addFlashAttribute("successMessage", "Модель оборудования удалена");
    } catch (IllegalStateException exception) {
      redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
    }
    return "redirect:/equipment";
  }

  /** Передаёт справочники оборудования во все представления контроллера. */
  @ModelAttribute("functionalTypes")
  public List<EquipmentFunctionalType> functionalTypes() {
    return List.of(EquipmentFunctionalType.values());
  }

  /** Возвращает категории оборудования для формы каталога. */
  @ModelAttribute("categories")
  public List<EquipmentCategory> categories() {
    return List.of(EquipmentCategory.values());
  }

  /** Возвращает уникальные назначения, поддерживаемые каталогом оборудования. */
  @ModelAttribute("purposes")
  public List<String> purposes() {
    return Arrays.stream(EquipmentFunctionalType.values())
        .flatMap(type -> Arrays.stream(type.getPurposeType().getEnumConstants()))
        .map(purpose -> ((Enum<?>) purpose).name())
        .distinct()
        .toList();
  }
}
