package com.lb_calc_web.controller.api;

import com.lb_calc_web.controller.api.response.ApiResponse;
import com.lb_calc_web.domain.configuration.SizeBounds;
import com.lb_calc_web.dto.LBDTO;
import com.lb_calc_web.mapper.dto.LBDtoMapper;
import com.lb_calc_web.service.LBService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST-контроллер операций с модулями хранения LB. */
@RestController
@Validated
@RequestMapping("/api/v1/lbs")
@PreAuthorize("isAuthenticated()")
@Tag(name = "LB", description = "Каталог модулей хранения LB")
@SecurityRequirement(name = "bearerAuth")
public class LBRestController {

  private static final Logger logger = LoggerFactory.getLogger(LBRestController.class);

  private final LBService lbService;
  private final SizeBounds sizeBounds;

  /** Создаёт REST-контроллер модулей LB.
   *
   * @param lbService сервис управления модулями LB
   * @param sizeBounds геометрические ограничения модулей
   */
  public LBRestController(LBService lbService, SizeBounds sizeBounds) {
    this.lbService = lbService;
    this.sizeBounds = sizeBounds;
  }

  /** Получить список всех LB. */
  @GetMapping
  @Operation(
      summary = "Получить все LB",
      description = "Возвращает список всех модулей хранения LB")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "405", ref = "#/components/responses/MethodNotAllowed")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "406", ref = "#/components/responses/NotAcceptable")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "500", ref = "#/components/responses/InternalServerError")
  public ResponseEntity<ApiResponse<List<LBDTO>>> getAllLB() {

    logger.debug("GET /api/v1/lbs");

    List<LBDTO> lbList =
        lbService.findAll().stream().map(lb -> LBDtoMapper.toDto(lb, null)).toList();

    return ResponseEntity.ok(ApiResponse.success(lbList));
  }

  /** Получить LB по ID. */
  @GetMapping("/{id}")
  @Operation(
      summary = "Получить LB по ID",
      description = "Возвращает модуль хранения LB по идентификатору")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "400", ref = "#/components/responses/BadRequest")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "404", ref = "#/components/responses/NotFound")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "405", ref = "#/components/responses/MethodNotAllowed")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "406", ref = "#/components/responses/NotAcceptable")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "500", ref = "#/components/responses/InternalServerError")
  public ResponseEntity<ApiResponse<LBDTO>> getLBById(
      @Parameter(description = "Идентификатор LB", example = "1") @PathVariable @Positive Long id) {

    logger.debug("GET /api/v1/lbs/{}", id);

    LBDTO lb = LBDtoMapper.toDto(lbService.findById(id), null);

    return ResponseEntity.ok(ApiResponse.success(lb));
  }

  /** Получить шаблон нового LB. LB в БД не сохраняется. */
  @GetMapping("/create")
  @Operation(
      summary = "Создать шаблон LB",
      description = "Возвращает LB с параметрами по умолчанию без сохранения в БД")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "405", ref = "#/components/responses/MethodNotAllowed")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "406", ref = "#/components/responses/NotAcceptable")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "500", ref = "#/components/responses/InternalServerError")
  public ResponseEntity<ApiResponse<LBDTO>> createLB() {

    logger.debug("GET /api/v1/lbs/create");

    LBDTO lb = LBDtoMapper.toDto(lbService.createLB(), null);

    return ResponseEntity.ok(ApiResponse.success(lb));
  }

  /** Создать конфигурацию LB в каталоге. */
  @PostMapping
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "201",
      description = "Модуль LB создан")
  @Operation(
      summary = "Создать LB",
      description = "Проверяет и создаёт конфигурацию модуля хранения LB")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "201", description = "Ресурс успешно создан.")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "404", ref = "#/components/responses/NotFound")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "400", ref = "#/components/responses/BadRequest")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "409", ref = "#/components/responses/Conflict")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "415", ref = "#/components/responses/UnsupportedMediaType")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "405", ref = "#/components/responses/MethodNotAllowed")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "406", ref = "#/components/responses/NotAcceptable")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "500", ref = "#/components/responses/InternalServerError")
  public ResponseEntity<ApiResponse<LBDTO>> saveLB(@RequestBody @Valid LBDTO dto) {
    if (dto == null) {
      throw new IllegalArgumentException("Тело запроса LB обязательно");
    }

    logger.debug("POST /api/v1/lbs: type={}", dto.getType());

    dto.setId(0L);
    LBDTO saved = LBDtoMapper.toDto(lbService.saveLB(LBDtoMapper.toDomain(dto, sizeBounds)), null);

    return ResponseEntity.status(HttpStatus.CREATED)
        .body(ApiResponse.success("LB успешно создан", saved));
  }

  /** Обновляет существующую конфигурацию LB. */
  @PutMapping("/{id}")
  @Operation(summary = "Обновить LB")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "400", ref = "#/components/responses/BadRequest")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "404", ref = "#/components/responses/NotFound")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "409", ref = "#/components/responses/Conflict")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "415", ref = "#/components/responses/UnsupportedMediaType")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "405", ref = "#/components/responses/MethodNotAllowed")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "406", ref = "#/components/responses/NotAcceptable")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "500", ref = "#/components/responses/InternalServerError")
  public ResponseEntity<ApiResponse<LBDTO>> updateLB(
      @PathVariable @Positive Long id, @RequestBody @Valid LBDTO dto) {
    if (dto == null) {
      throw new IllegalArgumentException("Тело запроса LB обязательно");
    }

    dto.setId(id);
    LBDTO saved = LBDtoMapper.toDto(lbService.saveLB(LBDtoMapper.toDomain(dto, sizeBounds)), null);
    return ResponseEntity.ok(ApiResponse.success("LB успешно обновлён", saved));
  }

  /** Удаляет LB из каталога, если он не используется в ALS. */
  @DeleteMapping("/{id}")
  @Operation(
      summary = "Удалить LB",
      description = "Удаляет LB, не связанный ни с одной конфигурацией ALS")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "400", ref = "#/components/responses/BadRequest")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "404", ref = "#/components/responses/NotFound")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "409", ref = "#/components/responses/Conflict")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "405", ref = "#/components/responses/MethodNotAllowed")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "406", ref = "#/components/responses/NotAcceptable")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "500", ref = "#/components/responses/InternalServerError")
  public ResponseEntity<ApiResponse<Void>> deleteLB(@PathVariable @Positive Long id) {
    lbService.deleteLB(id);
    return ResponseEntity.ok(ApiResponse.success("LB удалён"));
  }
}
