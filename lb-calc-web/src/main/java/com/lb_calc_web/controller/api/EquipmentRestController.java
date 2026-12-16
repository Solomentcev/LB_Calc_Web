package com.lb_calc_web.controller.api;

import com.lb_calc_web.controller.api.response.ApiResult;
import com.lb_calc_web.domain.equipment.Equipment;
import com.lb_calc_web.dto.EquipmentDTO;
import com.lb_calc_web.mapper.dto.EquipmentDtoMapper;
import com.lb_calc_web.service.EquipmentService;
import io.swagger.v3.oas.annotations.Operation;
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

/** REST API административного управления каталогом оборудования. */
@RestController
@Validated
@RequestMapping("/api/v1/equipment")
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
@Tag(name = "Оборудование", description = "Управление каталогом физических моделей оборудования")
@SecurityRequirement(name = "bearerAuth")
public class EquipmentRestController {

  private final EquipmentService equipmentService;

  /** Создаёт REST-контроллер каталога оборудования.
   *
   * @param equipmentService сервис управления оборудованием
   */
  public EquipmentRestController(EquipmentService equipmentService) {
    this.equipmentService = equipmentService;
  }

  /** Возвращает список моделей оборудования. */
  @GetMapping
  @Operation(summary = "Получить каталог оборудования")
  @ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @ApiResponse(
      responseCode = "403", ref = "#/components/responses/Forbidden")
  @ApiResponse(
      responseCode = "405", ref = "#/components/responses/MethodNotAllowed")
  @ApiResponse(
      responseCode = "406", ref = "#/components/responses/NotAcceptable")
  @ApiResponse(
      responseCode = "500", ref = "#/components/responses/InternalServerError")
  public ResponseEntity<ApiResult<List<EquipmentDTO>>> findAll() {
    List<EquipmentDTO> result =
        equipmentService.findAll().stream().map(EquipmentDtoMapper::toDto).toList();
    return ResponseEntity.ok(ApiResult.success(result));
  }

  /** Возвращает модель оборудования по идентификатору. */
  @GetMapping("/{id}")
  @Operation(summary = "Получить модель оборудования по ID")
  @ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @ApiResponse(
      responseCode = "403", ref = "#/components/responses/Forbidden")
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
  public ResponseEntity<ApiResult<EquipmentDTO>> findById(@PathVariable @Positive Long id) {
    return ResponseEntity.ok(
        ApiResult.success(EquipmentDtoMapper.toDto(equipmentService.findById(id))));
  }

  /** Создаёт модель оборудования. */
  @PostMapping
  @ApiResponse(
      responseCode = "201",
      description = "Модель оборудования создана")
  @Operation(
      summary = "Добавить модель оборудования",
      description =
          "Для каталожной модели обязательны функциональный тип, назначение, категория и название.")
  
  @ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @ApiResponse(
      responseCode = "403", ref = "#/components/responses/Forbidden")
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
  public ResponseEntity<ApiResult<EquipmentDTO>> create(@Valid @RequestBody EquipmentDTO dto) {
    Equipment saved = equipmentService.save(EquipmentDtoMapper.toDomain(dto, null));
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(ApiResult.success("Модель оборудования создана", EquipmentDtoMapper.toDto(saved)));
  }

  /** Обновляет существующую модель оборудования. */
  @PutMapping("/{id}")
  @Operation(
      summary = "Изменить модель оборудования",
      description = "Категория и название обязательны для каталожной модели.")
  @ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @ApiResponse(
      responseCode = "403", ref = "#/components/responses/Forbidden")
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
  public ResponseEntity<ApiResult<EquipmentDTO>> update(
      @PathVariable @Positive Long id, @Valid @RequestBody EquipmentDTO dto) {
    Equipment saved = equipmentService.save(EquipmentDtoMapper.toDomain(dto, id));
    return ResponseEntity.ok(
        ApiResult.success("Модель оборудования обновлена", EquipmentDtoMapper.toDto(saved)));
  }

  /** Удаляет модель оборудования по идентификатору. */
  @DeleteMapping("/{id}")
  @Operation(summary = "Удалить модель оборудования")
  @ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @ApiResponse(
      responseCode = "403", ref = "#/components/responses/Forbidden")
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
  public ResponseEntity<ApiResult<Void>> delete(@PathVariable @Positive Long id) {
    equipmentService.delete(id);
    return ResponseEntity.ok(ApiResult.success("Модель оборудования удалена"));
  }
}
