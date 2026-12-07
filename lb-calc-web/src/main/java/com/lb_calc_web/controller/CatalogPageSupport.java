package com.lb_calc_web.controller;

import java.util.Set;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.ui.Model;

/** Общие правила серверной пагинации и сортировки каталогов. */
public final class CatalogPageSupport {

  private static final int DEFAULT_PAGE_SIZE = 20;
  private static final int MAX_PAGE_SIZE = 100;

  private CatalogPageSupport() {}

  /**
   * Создаёт Pageable, ограничивая размер страницы и разрешая сортировку только по явно заданному
   * набору скалярных полей.
   */
  public static Pageable pageable(
      int page,
      int size,
      String sort,
      String direction,
      String defaultSort,
      Set<String> allowedSorts) {
    int safePage = Math.max(0, page);
    int requestedSize = size <= 0 ? DEFAULT_PAGE_SIZE : size;
    int safeSize = Math.min(requestedSize, MAX_PAGE_SIZE);
    String safeSort = allowedSorts.contains(sort) ? sort : defaultSort;
    Sort.Direction safeDirection =
        Sort.Direction.fromOptionalString(direction).orElse(Sort.Direction.ASC);
    Sort ordering;
    if ("createdBy".equals(safeSort) || "updatedBy".equals(safeSort)) {
      ordering =
          Sort.by(safeDirection, safeSort + ".lastName")
              .and(Sort.by(safeDirection, safeSort + ".firstName"));
    } else {
      ordering = Sort.by(safeDirection, safeSort);
    }
    if (!"id".equals(safeSort)) {
      ordering = ordering.and(Sort.by(Sort.Direction.ASC, "id"));
    }
    return PageRequest.of(safePage, safeSize, ordering);
  }

  /** Добавляет в модель параметры страницы, необходимые шаблону списка. */
  public static void addModelAttributes(Model model, Page<?> page, Pageable pageable) {
    model.addAttribute("page", page);
    model.addAttribute(
        "sort",
        pageable.getSort().stream()
            .findFirst()
            .map(Sort.Order::getProperty)
            .map(
                property ->
                    property.contains(".")
                        ? property.substring(0, property.indexOf("."))
                        : property)
            .orElse("id"));
    model.addAttribute(
        "direction",
        pageable.getSort().stream()
            .findFirst()
            .map(order -> order.getDirection().name().toLowerCase(Locale.ROOT))
            .orElse("asc"));
    model.addAttribute("size", pageable.getPageSize());
  }
}
