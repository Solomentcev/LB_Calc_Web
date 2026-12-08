package com.lb_calc_web.controller.api;

import com.lb_calc_web.controller.api.response.ApiResponse;
import com.lb_calc_web.domain.configuration.SizeBounds;
import com.lb_calc_web.domain.model.ALS;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.dto.ALSDTO;
import com.lb_calc_web.dto.LBCDTO;
import com.lb_calc_web.dto.LBDTO;
import com.lb_calc_web.dto.LCDTO;
import com.lb_calc_web.mapper.dto.ALSDtoMapper;
import com.lb_calc_web.mapper.dto.LBCDtoMapper;
import com.lb_calc_web.mapper.dto.LBDtoMapper;
import com.lb_calc_web.mapper.dto.LCDtoMapper;
import com.lb_calc_web.service.ALSService;
import io.swagger.v3.oas.annotations.Operation;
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

/** REST-контроллер управления конфигурациями ALS и вложенными модулями. */
@RestController
@Validated
@RequestMapping("/api/v1/alss")
@PreAuthorize("isAuthenticated()")
@Tag(name = "ALS", description = "Управление конфигурациями автоматизированных камер хранения")
@SecurityRequirement(name = "bearerAuth")
public class ALSRestController {

  private final ALSService alsService;
  private final SizeBounds sizeBounds;

  /** Создаёт REST-контроллер автоматизированных камер хранения.
   *
   * @param alsService сервис управления АКХ
   * @param sizeBounds геометрические ограничения модулей
   */
  public ALSRestController(ALSService alsService, SizeBounds sizeBounds) {
    this.alsService = alsService;
    this.sizeBounds = sizeBounds;
  }

  /** Возвращает список конфигураций ALS. */
  @GetMapping
  @Operation(summary = "Получить список ALS")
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
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "405", ref = "#/components/responses/MethodNotAllowed")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "406", ref = "#/components/responses/NotAcceptable")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "500", ref = "#/components/responses/InternalServerError")
  public ResponseEntity<ApiResponse<List<ALSDTO>>> getAllALS() {

    List<ALSDTO> alsList =
        alsService.findAll().stream()
            .map(domain -> ALSDtoMapper.toDto(domain, sizeBounds))
            .toList();

    return ResponseEntity.ok(ApiResponse.success("Список ALS получен", alsList));
  }

  /** Возвращает конфигурацию ALS по идентификатору. */
  @GetMapping("/{id}")
  @Operation(summary = "Получить ALS по ID")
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
  public ResponseEntity<ApiResponse<ALSDTO>> getALSById(@PathVariable @Positive Long id) {

    ALSDTO als = ALSDtoMapper.toDto(alsService.findById(id), sizeBounds);

    return ResponseEntity.ok(ApiResponse.success(als));
  }

  /** Возвращает шаблон новой конфигурации ALS. */
  @GetMapping("/create")
  @Operation(summary = "Получить шаблон ALS")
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
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "405", ref = "#/components/responses/MethodNotAllowed")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "406", ref = "#/components/responses/NotAcceptable")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "500", ref = "#/components/responses/InternalServerError")
  public ResponseEntity<ApiResponse<ALSDTO>> createALS() {

    return ResponseEntity.ok(
        ApiResponse.success(ALSDtoMapper.toDto(alsService.createALS(), sizeBounds)));
  }

  /** Создаёт конфигурацию ALS из переданных данных. */
  @PostMapping
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "201",
      description = "ALS создана")
  @Operation(summary = "Создать ALS")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "201", description = "Ресурс успешно создан.")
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
  public ResponseEntity<ApiResponse<ALSDTO>> createALS(@RequestBody @Valid ALSDTO dto) {

    dto.setId(0L);

    ALS restored = ALSDtoMapper.toDomain(dto, sizeBounds);
    ALS savedDomain = alsService.saveALS(restored);
    ALSDTO saved = ALSDtoMapper.toDto(savedDomain, sizeBounds);

    return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(saved));
  }

  /** Обновляет сохранённую конфигурацию ALS. */
  @PutMapping("/{id}")
  @Operation(summary = "Обновить ALS")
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
  public ResponseEntity<ApiResponse<ALSDTO>> updateALS(
      @PathVariable @Positive Long id, @RequestBody @Valid ALSDTO dto) {

    dto.setId(id);

    ALS restored = ALSDtoMapper.toDomain(dto, sizeBounds);
    ALS savedDomain = alsService.saveALS(restored);
    ALSDTO saved = ALSDtoMapper.toDto(savedDomain, sizeBounds);

    return ResponseEntity.ok(ApiResponse.success(saved));
  }

  /** Удаляет конфигурацию ALS по идентификатору. */
  @DeleteMapping("/{id}")
  @Operation(summary = "Удалить ALS")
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
  public ResponseEntity<ApiResponse<Void>> deleteALS(@PathVariable @Positive Long id) {

    alsService.deleteALS(id);

    return ResponseEntity.ok(ApiResponse.success("ALS удалена"));
  }

  /** Получить LB, входящий в ALS. */
  @GetMapping("/{alsId}/lb/{lbId}")
  @Operation(summary = "Получить LB ALS")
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
  public ResponseEntity<ApiResponse<LBDTO>> getLB(
      @PathVariable @Positive Long alsId, @PathVariable @Positive Long lbId) {

    ALS als = alsService.findById(alsId);
    LB lb = alsService.findModuleInALS(als, lbId, LB.class);
    return ResponseEntity.ok(ApiResponse.success(LBDtoMapper.toDto(lb)));
  }

  /** Обновить LB внутри ALS. */
  @PutMapping("/{alsId}/lb/{lbId}")
  @Operation(summary = "Обновить LB ALS")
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
      @PathVariable @Positive Long alsId,
      @PathVariable @Positive Long lbId,
      @RequestBody @Valid LBDTO lb) {

    lb.setInstanceId(lbId);
    LB replacement = LBDtoMapper.toDomain(lb, sizeBounds);
    ALS saved = alsService.replaceLBAndSaveALS(alsId, lbId, replacement);
    LB savedLB = alsService.findModuleInALS(saved, lbId, LB.class);
    return ResponseEntity.ok(ApiResponse.success(LBDtoMapper.toDto(savedLB)));
  }

  /** Получить LC, входящий в ALS. */
  @GetMapping("/{alsId}/lc/{lcId}")
  @Operation(summary = "Получить LC ALS")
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
  public ResponseEntity<ApiResponse<LCDTO>> getLC(
      @PathVariable @Positive Long alsId, @PathVariable @Positive Long lcId) {

    ALS als = alsService.findById(alsId);
    LC lc = alsService.findModuleInALS(als, lcId, LC.class);
    return ResponseEntity.ok(ApiResponse.success(LCDtoMapper.toDto(lc)));
  }

  /** Обновить LC внутри ALS. */
  @PutMapping("/{alsId}/lc/{lcId}")
  @Operation(summary = "Обновить LC ALS")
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
      @PathVariable @Positive Long alsId,
      @PathVariable @Positive Long lcId,
      @RequestBody @Valid LCDTO lc) {

    lc.setId(lcId);
    LC replacement = LCDtoMapper.toDomain(lc, sizeBounds);
    ALS saved = alsService.replaceControlModuleAndSaveALS(alsId, replacement);
    LC savedLC = (LC) saved.getControlModule();
    return ResponseEntity.ok(ApiResponse.success(LCDtoMapper.toDto(savedLC)));
  }

  /** Получить LBC, входящий в ALS. */
  @GetMapping("/{alsId}/lbc/{lbcId}")
  @Operation(summary = "Получить LBC ALS")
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
  public ResponseEntity<ApiResponse<LBCDTO>> getLBC(
      @PathVariable @Positive Long alsId, @PathVariable @Positive Long lbcId) {

    ALS als = alsService.findById(alsId);
    return ResponseEntity.ok(
        ApiResponse.success(
            LBCDtoMapper.toDto(
                alsService.findModuleInALS(als, lbcId, LBC.class),
                null)));
  }

  /** Обновить LBC внутри ALS. */
  @PutMapping("/{alsId}/lbc/{lbcId}")
  @Operation(summary = "Обновить LBC ALS")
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
  public ResponseEntity<ApiResponse<LBCDTO>> updateLBC(
      @PathVariable @Positive Long alsId,
      @PathVariable @Positive Long lbcId,
      @RequestBody @Valid LBCDTO lbc) {

    lbc.setId(lbcId);

    LBC replacement = LBCDtoMapper.toDomain(lbc, sizeBounds);
    ALS saved = alsService.replaceControlModuleAndSaveALS(alsId, replacement);
    LBC savedLBC =
        (LBC) saved.getControlModule();
    return ResponseEntity.ok(
        ApiResponse.success(LBCDtoMapper.toDto(savedLBC, null)));
  }

  /** Заменить управляющий модуль ALS новым LBC. */
  @PostMapping("/{alsId}/replace-lbc")
  @Operation(summary = "Заменить управляющий модуль ALS на новый LBC")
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
  public ResponseEntity<ApiResponse<ALSDTO>> replaceWithNewLBC(@PathVariable @Positive Long alsId) {

    ALS saved = alsService.replaceWithNewLBCAndSaveALS(alsId);
    return ResponseEntity.ok(ApiResponse.success(ALSDtoMapper.toDto(saved, sizeBounds)));
  }

  /** Преобразовать LBC в LC и отдельный LB в конфигурации ALS. */
  @PostMapping("/{alsId}/replace-lc")
  @Operation(
      summary = "Преобразовать LBC в LC в ALS",
      description = "Тело запроса не передаётся. Укажите положительный alsId. Операция требует, чтобы в ALS уже был установлен модуль LBC; он заменяется модулем LC с сохранением его управляющей конфигурации и удалением встроенной части хранения. Если LBC отсутствует, возвращается 404.")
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
  public ResponseEntity<ApiResponse<ALSDTO>> replaceWithNewLC(@PathVariable @Positive Long alsId) {

    ALS saved = alsService.replaceWithNewLCAndSaveALS(alsId);
    return ResponseEntity.ok(ApiResponse.success(ALSDtoMapper.toDto(saved, sizeBounds)));
  }

  /** Добавить LB в ALS. */
  @PostMapping("/{alsId}/lb")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "201",
      description = "Модуль LB добавлен")
  @Operation(summary = "Добавить LB в ALS")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "201", description = "Ресурс успешно создан.")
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
  public ResponseEntity<ApiResponse<ALSDTO>> addLB(@PathVariable @Positive Long alsId) {

    ALSDTO saved = ALSDtoMapper.toDto(alsService.addNewLBAndSaveALS(alsId), sizeBounds);
    return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(saved));
  }

  /** Удалить LB из ALS. */
  @DeleteMapping("/{alsId}/lb/{lbId}")
  @Operation(summary = "Удалить LB из ALS")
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
  public ResponseEntity<ApiResponse<ALSDTO>> deleteLB(
      @PathVariable @Positive Long alsId, @PathVariable @Positive Long lbId) {

    ALS saved = alsService.deleteLBAndSaveALS(alsId, lbId);
    return ResponseEntity.ok(ApiResponse.success(ALSDtoMapper.toDto(saved, sizeBounds)));
  }
}
