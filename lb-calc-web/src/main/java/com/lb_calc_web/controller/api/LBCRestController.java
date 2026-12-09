package com.lb_calc_web.controller.api;

import com.lb_calc_web.controller.api.response.ApiResult;
import com.lb_calc_web.domain.configuration.SizeBounds;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.dto.LBCDTO;
import com.lb_calc_web.mapper.dto.LBCDtoMapper;
import com.lb_calc_web.service.LBCService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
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



/** REST-контроллер операций с комбинированными модулями LBC. */
@RestController
@Validated
@RequestMapping("/api/v1/lbcs")
@PreAuthorize("isAuthenticated()")
@Tag(name = "LBC", description = "Каталог комбинированных модулей LBC")
@SecurityRequirement(name = "bearerAuth")
public class LBCRestController {

  private final LBCService lbcService;
  private final SizeBounds sizeBounds;

  /** Создаёт REST-контроллер комбинированных модулей LBC.
   *
   * @param lbcService сервис управления модулями LBC
   * @param sizeBounds геометрические ограничения модулей
   */
  public LBCRestController(LBCService lbcService, SizeBounds sizeBounds) {
    this.lbcService = lbcService;
    this.sizeBounds = sizeBounds;
  }

  /** Возвращает список всех модулей LBC.
   *
   * @return REST-ответ со списком модулей
   */
  @GetMapping
  @Operation(summary = "Получить все LBC")
  @ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @ApiResponse(
      responseCode = "405", ref = "#/components/responses/MethodNotAllowed")
  @ApiResponse(
      responseCode = "406", ref = "#/components/responses/NotAcceptable")
  @ApiResponse(
      responseCode = "500", ref = "#/components/responses/InternalServerError")
  public ResponseEntity<ApiResult<List<LBCDTO>>> getAllLBC() {
    List<LBCDTO> modules = LBCDtoMapper.toDtoList(lbcService.findAll());
    return ResponseEntity.ok(ApiResult.success(modules));
  }

  /** Возвращает модуль LBC по идентификатору.
   *
   * @param id идентификатор модуля
   * @return REST-ответ с найденным модулем
   */
  @GetMapping("/{id}")
  @Operation(summary = "Получить LBC по ID")
  @ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @ApiResponse(
      responseCode = "400", ref = "#/components/responses/BadRequest")
  @ApiResponse(
      responseCode = "404", ref = "#/components/responses/NotFound")
  @ApiResponse(
      responseCode = "405", ref = "#/components/responses/MethodNotAllowed")
  @ApiResponse(
      responseCode = "406", ref = "#/components/responses/NotAcceptable")
  @ApiResponse(
      responseCode = "500", ref = "#/components/responses/InternalServerError")
  public ResponseEntity<ApiResult<LBCDTO>> getLBCById(
      @Parameter(description = "Идентификатор LBC") @PathVariable @Positive Long id) {
    return ResponseEntity.ok(
        ApiResult.success(LBCDtoMapper.toDto(lbcService.findById(id), null)));
  }

  /** Возвращает шаблон нового модуля LBC.
   *
   * @return REST-ответ с заполненным шаблоном
   */
  @GetMapping("/create")
  @Operation(summary = "Получить шаблон LBC")
  @ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @ApiResponse(
      responseCode = "405", ref = "#/components/responses/MethodNotAllowed")
  @ApiResponse(
      responseCode = "406", ref = "#/components/responses/NotAcceptable")
  @ApiResponse(
      responseCode = "500", ref = "#/components/responses/InternalServerError")
  public ResponseEntity<ApiResult<LBCDTO>> createLBC() {
    return ResponseEntity.ok(ApiResult.success(LBCDtoMapper.toDto(lbcService.createLBC(), null)));
  }

  /** Создаёт модуль LBC из переданных данных.
   *
   * @param dto данные создаваемого модуля
   * @return REST-ответ с сохранённым модулем
   */
  @PostMapping
  @ApiResponse(
      responseCode = "201",
      description = "Модуль LBC создан")
  @Operation(summary = "Создать LBC")
  
  @ApiResponse(
      responseCode = "404", ref = "#/components/responses/NotFound")
  @ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @ApiResponse(
      responseCode = "400", ref = "#/components/responses/BadRequest")
  @ApiResponse(
      responseCode = "409", ref = "#/components/responses/Conflict")
  @ApiResponse(
      responseCode = "415", ref = "#/components/responses/UnsupportedMediaType")
  @ApiResponse(
      responseCode = "405", ref = "#/components/responses/MethodNotAllowed")
  @ApiResponse(
      responseCode = "406", ref = "#/components/responses/NotAcceptable")
  @ApiResponse(
      responseCode = "500", ref = "#/components/responses/InternalServerError")
  public ResponseEntity<ApiResult<LBCDTO>> saveLBC(@RequestBody @Valid LBCDTO dto) {
    dto.setId(0L);
    LBC domain = LBCDtoMapper.toDomain(dto, sizeBounds);
    LBCDTO saved = LBCDtoMapper.toDto(lbcService.saveLBC(domain), null);
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(ApiResult.success("LBC успешно создан", saved));
  }

  /** Обновляет существующую конфигурацию LBC. */
  @PutMapping("/{id}")
  @Operation(summary = "Обновить LBC")
  @ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @ApiResponse(
      responseCode = "400", ref = "#/components/responses/BadRequest")
  @ApiResponse(
      responseCode = "404", ref = "#/components/responses/NotFound")
  @ApiResponse(
      responseCode = "409", ref = "#/components/responses/Conflict")
  @ApiResponse(
      responseCode = "415", ref = "#/components/responses/UnsupportedMediaType")
  @ApiResponse(
      responseCode = "405", ref = "#/components/responses/MethodNotAllowed")
  @ApiResponse(
      responseCode = "406", ref = "#/components/responses/NotAcceptable")
  @ApiResponse(
      responseCode = "500", ref = "#/components/responses/InternalServerError")
  public ResponseEntity<ApiResult<LBCDTO>> updateLBC(
      @PathVariable @Positive Long id, @RequestBody @Valid LBCDTO dto) {

    dto.setId(id);
    LBC domain = LBCDtoMapper.toDomain(dto, sizeBounds);
    LBCDTO saved = LBCDtoMapper.toDto(lbcService.saveLBC(domain), null);
    return ResponseEntity.ok(ApiResult.success("LBC успешно обновлён", saved));
  }

  /** Удаляет LBC из каталога, если он не используется в ALS. */
  @DeleteMapping("/{id}")
  @Operation(
      summary = "Удалить LBC",
      description = "Удаляет LBC, не связанный ни с одной конфигурацией ALS")
  @ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @ApiResponse(
      responseCode = "400", ref = "#/components/responses/BadRequest")
  @ApiResponse(
      responseCode = "404", ref = "#/components/responses/NotFound")
  @ApiResponse(
      responseCode = "409", ref = "#/components/responses/Conflict")
  @ApiResponse(
      responseCode = "405", ref = "#/components/responses/MethodNotAllowed")
  @ApiResponse(
      responseCode = "406", ref = "#/components/responses/NotAcceptable")
  @ApiResponse(
      responseCode = "500", ref = "#/components/responses/InternalServerError")
  public ResponseEntity<ApiResult<Void>> deleteLBC(@PathVariable @Positive Long id) {
    lbcService.deleteLBC(id);
    return ResponseEntity.ok(ApiResult.success("LBC удалён"));
  }
}
