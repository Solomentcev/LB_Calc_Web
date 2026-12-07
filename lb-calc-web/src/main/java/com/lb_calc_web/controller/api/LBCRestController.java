package com.lb_calc_web.controller.api;

import com.lb_calc_web.controller.api.response.ApiResponse;
import com.lb_calc_web.domain.configuration.SizeBounds;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.dto.LBCDTO;
import com.lb_calc_web.mapper.dto.LBCDtoMapper;
import com.lb_calc_web.service.LBCService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
@Tag(name = "LBC", description = "REST API комбинированных модулей LBC")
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

  @GetMapping
  @Operation(summary = "Получить все LBC")
  /** Возвращает список всех модулей LBC.
   *
   * @return REST-ответ со списком модулей
   */
  public ResponseEntity<ApiResponse<List<LBCDTO>>> getAllLBC() {
    List<LBCDTO> modules = LBCDtoMapper.toDtoList(lbcService.findAll());
    return ResponseEntity.ok(ApiResponse.success(modules));
  }

  @GetMapping("/{id}")
  @Operation(summary = "Получить LBC по ID")
  /** Возвращает модуль LBC по идентификатору.
   *
   * @param id идентификатор модуля
   * @return REST-ответ с найденным модулем
   */
  public ResponseEntity<ApiResponse<LBCDTO>> getLBCById(
      @Parameter(description = "Идентификатор LBC") @PathVariable @Positive Long id) {
    return ResponseEntity.ok(
        ApiResponse.success(LBCDtoMapper.toDto(lbcService.findById(id), null)));
  }

  @GetMapping("/create")
  @Operation(summary = "Получить шаблон LBC")
  /** Возвращает шаблон нового модуля LBC.
   *
   * @return REST-ответ с заполненным шаблоном
   */
  public ResponseEntity<ApiResponse<LBCDTO>> createLBC() {
    return ResponseEntity.ok(ApiResponse.success(LBCDtoMapper.toDto(lbcService.createLBC(), null)));
  }

  @PostMapping
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "201",
      description = "Модуль LBC создан")
  @Operation(summary = "Сохранить LBC")
  /** Создаёт модуль LBC из переданных данных.
   *
   * @param dto данные создаваемого модуля
   * @return REST-ответ с сохранённым модулем
   */
  public ResponseEntity<ApiResponse<LBCDTO>> saveLBC(@RequestBody @Valid LBCDTO dto) {
    dto.setId(0L);
    LBC domain = LBCDtoMapper.toDomain(dto, sizeBounds);
    LBCDTO saved = LBCDtoMapper.toDto(lbcService.saveLBC(domain), null);
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(ApiResponse.success("LBC успешно сохранён", saved));
  }

  /** Обновляет существующую конфигурацию LBC. */
  @PutMapping("/{id}")
  @Operation(summary = "Обновить LBC")
  public ResponseEntity<ApiResponse<LBCDTO>> updateLBC(
      @PathVariable @Positive Long id, @RequestBody @Valid LBCDTO dto) {

    dto.setId(id);
    LBC domain = LBCDtoMapper.toDomain(dto, sizeBounds);
    LBCDTO saved = LBCDtoMapper.toDto(lbcService.saveLBC(domain), null);
    return ResponseEntity.ok(ApiResponse.success("LBC успешно обновлён", saved));
  }

  /** Удаляет LBC из каталога, если он не используется в ALS. */
  @DeleteMapping("/{id}")
  @Operation(
      summary = "Удалить LBC",
      description = "Удаляет LBC, не связанный ни с одной конфигурацией ALS")
  public ResponseEntity<ApiResponse<Void>> deleteLBC(@PathVariable @Positive Long id) {
    lbcService.deleteLBC(id);
    return ResponseEntity.ok(ApiResponse.success("LBC deleted successfully"));
  }
}
