package com.lb_calc_web.repository.specification;

import com.lb_calc_web.domain.equipment.AccessPurpose;
import jakarta.persistence.criteria.Expression;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import org.springframework.data.jpa.domain.Specification;



/** Общие предикаты для фильтрации строковых, числовых и коллекционных полей каталогов. */
public final class CatalogSpecifications {
  private CatalogSpecifications() {}

  /** Создаёт спецификацию точного совпадения идентификатора записи. */
  public static <T> Specification<T> id(Long value) {
    return value == null ? null : (root, query, builder) -> builder.equal(root.get("id"), value);
  }

  /** Создаёт спецификацию поиска подстроки без учёта регистра. */
  public static <T> Specification<T> containsIgnoreCase(String field, String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    String pattern = "%" + value.trim().toLowerCase(Locale.ROOT) + "%";
    return (root, query, builder) -> {
      int separator = field.indexOf('.');
      Expression<String> path =
          separator < 0
              ? root.<String>get(field)
              : root.join(field.substring(0, separator))
                  .<String>get(field.substring(separator + 1));
      return builder.like(builder.lower(path), pattern);
    };
  }

  /** Создаёт спецификацию точного совпадения значения поля; пустые строки игнорируются. */
  public static <T, V> Specification<T> equal(String field, V value) {
    if (value == null) {
      return null;
    }
    if (value instanceof String string) {
      String normalized = string.trim();
      if (normalized.isEmpty()) {
        return null;
      }
      return (root, query, builder) -> builder.equal(root.get(field), normalized);
    }
    return (root, query, builder) -> builder.equal(root.get(field), value);
  }

  /** Создаёт спецификацию проверки числового значения по одной или двум границам. */
  public static <T, V extends Comparable<? super V>> Specification<T> range(
      String field, V minimum, V maximum) {
    if (minimum == null && maximum == null) {
      return null;
    }
    return (root, query, builder) -> {
      var path = root.<V>get(field);
      if (minimum != null && maximum != null) {
        return builder.between(path, minimum, maximum);
      }
      return minimum != null
          ? builder.greaterThanOrEqualTo(path, minimum)
          : builder.lessThanOrEqualTo(path, maximum);
    };
  }

  /** Создаёт спецификацию проверки выбранного назначения доступа по булевому полю сущности. */
  public static <T> Specification<T> accessPurpose(AccessPurpose value) {
    if (value == null) {
      return null;
    }
    String field;
    switch (value) {
      case PIN:
        field = "accessPin";
        break;
      case RFID:
        field = "accessRfid";
        break;
      case BAR_CODE:
        field = "accessBarCode";
        break;
      case QR_CODE:
        field = "accessQrCode";
        break;
      default:
        throw new IllegalArgumentException("Неизвестное назначение доступа: " + value);
    }
    return (root, query, builder) -> builder.isTrue(root.<Boolean>get(field));
  }

  /** Объединяет непустые спецификации логическим AND. */
  public static <T> Specification<T> all(List<Specification<T>> specifications) {
    return specifications.stream()
        .filter(Objects::nonNull)
        .reduce(Specification::and)
        .orElse((root, query, builder) -> builder.conjunction());
  }
}
