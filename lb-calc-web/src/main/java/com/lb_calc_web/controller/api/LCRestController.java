package com.lb_calc_web.controller.api;

import com.lb_calc_web.controller.api.response.ApiResponse;
import com.lb_calc_web.domain.configuration.SizeBounds;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.dto.LCDTO;
import com.lb_calc_web.mapper.dto.LCDtoMapper;
import com.lb_calc_web.service.LCService;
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

/** REST-контроллер операций с управляющими модулями LC. */
@RestController
@Validated
@RequestMapping("/api/v1/lcs")
@PreAuthorize("isAuthenticated()")
@Tag(name = "LC", description = "Каталог управляющих модулей LC")
@SecurityRequirement(name = "bearerAuth")
public class LCRestController {

  private static final Logger logger = LoggerFactory.getLogger(LCRestController.class);

  private final LCService lcService;
  private final SizeBounds sizeBounds;

  /** Создаёт REST-контроллер модулей LC.
   *
   * @param lcService сервис управления модулями LC
   * @param sizeBounds геометрические ограничения модулей
   */
  public LCRestController(LCService lcService, SizeBounds sizeBounds) {
    this.lcService = lcService;
    this.sizeBounds = sizeBounds;
  }

  /** Получить список всех LC. */
  @GetMapping
  @Operation(
      summary = "Получить все LC",
      description = "Возвращает список всех модулей управления LC")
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
  public ResponseEntity<ApiResponse<List<LCDTO>>> getAllLC() {
    logger.debug("GET /api/v1/lcs");
    List<LCDTO> lcList = LCDtoMapper.toDtoList(lcService.findAll());
    return ResponseEntity.ok(ApiResponse.success(lcList));
  }

  /** Получить LC по ID. */
  @GetMapping("/{id}")
  @Operation(
      summary = "Получить LC по ID",
      description = "Возвращает модуль управления LC по идентификатору")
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
  public ResponseEntity<ApiResponse<LCDTO>> getLCById(
      @Parameter(description = "Идентификатор LC", example = "1") @PathVariable @Positive Long id) {
    logger.debug("GET /api/v1/lcs/{}", id);
    LCDTO lc = LCDtoMapper.toDto(lcService.findById(id));
    return ResponseEntity.ok(ApiResponse.success(lc));
  }

  /** Получить шаблон нового LC. */
  @GetMapping("/create")
  @Operation(
      summary = "Создать шаблон LC",
      description = "Возвращает LC с параметрами по умолчанию без сохранения в БД")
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
  public ResponseEntity<ApiResponse<LCDTO>> createLC() {
    logger.debug("GET /api/v1/lcs/create");
    LCDTO lc = LCDtoMapper.toDto(lcService.createLC());
    return ResponseEntity.ok(ApiResponse.success(lc));
  }

  /** Создать конфигурацию LC в каталоге. */
  @PostMapping
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "201",
      description = "Модуль LC создан")
  @Operation(
      summary = "Создать LC",
      description = "Проверяет и создаёт конфигурацию модуля управления LC")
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
  public ResponseEntity<ApiResponse<LCDTO>> saveLC(@RequestBody @Valid LCDTO dto) {
    if (dto == null) {
      throw new IllegalArgumentException("Тело запроса LC обязательно");
    }

    logger.debug(
        "POST /api/v1/lcs: display={}",
        dto.getFunctionalConfiguration() == null
            ? null
            : dto.getFunctionalConfiguration().getDisplay());
    dto.setId(0L);
    LC domain = LCDtoMapper.toDomain(dto, sizeBounds);
    LCDTO saved = LCDtoMapper.toDto(lcService.saveLC(domain));
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(ApiResponse.success("LC успешно создан", saved));
  }

  /** Обновляет существующую конфигурацию LC. */
  @PutMapping("/{id}")
  @Operation(summary = "Обновить LC")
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
  public ResponseEntity<ApiResponse<LCDTO>> updateLC(
      @PathVariable @Positive Long id, @RequestBody @Valid LCDTO dto) {
    if (dto == null) {
      throw new IllegalArgumentException("Тело запроса LC обязательно");
    }

    dto.setId(id);
    LCDTO saved = LCDtoMapper.toDto(lcService.saveLC(LCDtoMapper.toDomain(dto, sizeBounds)));
    return ResponseEntity.ok(ApiResponse.success("LC успешно обновлён", saved));
  }

  /** Удаляет LC из каталога, если он не используется в ALS. */
  @DeleteMapping("/{id}")
  @Operation(
      summary = "Удалить LC",
      description = "Удаляет LC, не связанный ни с одной конфигурацией ALS")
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
  public ResponseEntity<ApiResponse<Void>> deleteLC(@PathVariable @Positive Long id) {
    lcService.deleteLC(id);
    return ResponseEntity.ok(ApiResponse.success("LC удалён"));
  }
}
