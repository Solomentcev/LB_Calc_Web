package com.lb_calc_web.controller.api;

import com.lb_calc_web.controller.api.response.ApiResponse;
import com.lb_calc_web.dto.ChangePasswordDTO;
import com.lb_calc_web.dto.CreateEmployeeDTO;
import com.lb_calc_web.dto.EmployeeDTO;
import com.lb_calc_web.dto.ProfileDTO;
import com.lb_calc_web.mapper.dto.EmployeeDtoMapper;
import com.lb_calc_web.security.EmployeePrincipal;
import com.lb_calc_web.service.AuthService;
import com.lb_calc_web.service.EmployeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST-контроллер управления сотрудниками и их профилями. */
@RestController
@Validated
@RequestMapping("/api/v1/employees")
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
@Tag(name = "Сотрудники", description = "Управление учётными записями и профилями сотрудников")
@SecurityRequirement(name = "bearerAuth")
public class EmployeeRestController {

  private final EmployeeService employeeService;
  private final AuthService authService;

  /** Создаёт REST-контроллер управления сотрудниками.
   *
   * @param employeeService сервис сотрудников
   * @param authService сервис управления аутентификацией и паролями
   */
  public EmployeeRestController(EmployeeService employeeService, AuthService authService) {
    this.employeeService = employeeService;
    this.authService = authService;
  }

  /** Возвращает список учётных записей сотрудников. */
  @Operation(summary = "Получить список сотрудников")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "403", ref = "#/components/responses/Forbidden")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "405", ref = "#/components/responses/MethodNotAllowed")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "406", ref = "#/components/responses/NotAcceptable")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "500", ref = "#/components/responses/InternalServerError")
  @GetMapping
  public ResponseEntity<ApiResponse<List<EmployeeDTO>>> getAllEmployees() {

    List<EmployeeDTO> employees = EmployeeDtoMapper.toDtoList(employeeService.findAll());

    return ResponseEntity.ok(ApiResponse.success(employees));
  }

  /** Получить состояние активности учётных записей сотрудников. */
  @Operation(summary = "Получить статусы сотрудников")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "403", ref = "#/components/responses/Forbidden")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "405", ref = "#/components/responses/MethodNotAllowed")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "406", ref = "#/components/responses/NotAcceptable")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "500", ref = "#/components/responses/InternalServerError")
  @GetMapping("/statuses")
  public ResponseEntity<ApiResponse<java.util.Map<Long, Boolean>>> getEmployeeStatuses() {
    return ResponseEntity.ok(ApiResponse.success(employeeService.getActiveStatuses()));
  }

  /** Возвращает сотрудника по идентификатору. */
  @Operation(summary = "Получить сотрудника по идентификатору")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "403", ref = "#/components/responses/Forbidden")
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
  @GetMapping("/{id}")
  public ResponseEntity<ApiResponse<EmployeeDTO>> getEmployeeById(@PathVariable @Positive Long id) {

    EmployeeDTO employee = EmployeeDtoMapper.toDto(employeeService.findById(id));

    return ResponseEntity.ok(ApiResponse.success(employee));
  }

  /** Создаёт учётную запись сотрудника. */
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "201",
      description = "Сотрудник создан")
  @Operation(summary = "Создать сотрудника")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "201", description = "Ресурс успешно создан.")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "403", ref = "#/components/responses/Forbidden")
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
  @PostMapping
  public ResponseEntity<ApiResponse<EmployeeDTO>> createEmployee(
      @RequestBody @Valid CreateEmployeeDTO createEmployeeDTO) {

    EmployeeDTO employee =
        EmployeeDtoMapper.toDto(
            authService.createEmployee(
                createEmployeeDTO.getFirstName(),
                createEmployeeDTO.getLastName(),
                createEmployeeDTO.getEmail(),
                createEmployeeDTO.getRole(),
                createEmployeeDTO.getPassword(),
                createEmployeeDTO.getConfirmPassword()));

    return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(employee));
  }

  /** Обновляет данные учётной записи сотрудника. */
  @Operation(summary = "Обновить данные сотрудника")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "403", ref = "#/components/responses/Forbidden")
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
  @PutMapping("/{id}")
  public ResponseEntity<ApiResponse<EmployeeDTO>> updateEmployee(
      @PathVariable @Positive Long id, @RequestBody @Valid ProfileDTO employeeUpd) {

    EmployeeDTO saved =
        EmployeeDtoMapper.toDto(
            employeeService.updateProfile(
                id,
                employeeUpd.getFirstName(),
                employeeUpd.getLastName(),
                employeeUpd.getEmail(),
                employeeUpd.getRole()));

    return ResponseEntity.ok(ApiResponse.success(saved));
  }

  /** Активирует учётную запись сотрудника. */
  @Operation(summary = "Активировать сотрудника")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "403", ref = "#/components/responses/Forbidden")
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
  @PostMapping("/{id}/activate")
  public ResponseEntity<ApiResponse<Void>> activateEmployee(@PathVariable @Positive Long id) {

    employeeService.activateById(id);
    return ResponseEntity.ok(ApiResponse.success("Учётная запись сотрудника активирована"));
  }

  /** Деактивирует или удаляет учётную запись сотрудника согласно правилам сервиса. */
  @Operation(summary = "Деактивировать сотрудника")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "403", ref = "#/components/responses/Forbidden")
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
  @DeleteMapping("/{id}")
  public ResponseEntity<ApiResponse<Void>> deleteEmployee(@PathVariable @Positive Long id) {

    employeeService.deactivateById(id);

    return ResponseEntity.ok(ApiResponse.success("Учётная запись сотрудника деактивирована"));
  }

  /** Получить профиль текущего сотрудника. */
  @Operation(summary = "Получить свой профиль")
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
  @GetMapping("/me")
  @PreAuthorize("isAuthenticated()")
  public ResponseEntity<ApiResponse<EmployeeDTO>> getCurrentProfile(
      @AuthenticationPrincipal EmployeePrincipal principal) {

    return ResponseEntity.ok(
        ApiResponse.success(EmployeeDtoMapper.toDto(employeeService.findById(principal.getId()))));
  }

  /** Получить список профилей сотрудников. */
  @Operation(summary = "Получить список профилей")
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
  @GetMapping("/profiles")
  @PreAuthorize("isAuthenticated()")
  public ResponseEntity<ApiResponse<List<ProfileDTO>>> getAllProfiles() {
    return ResponseEntity.ok(
        ApiResponse.success(EmployeeDtoMapper.toProfileDtoList(employeeService.findAllProfiles())));
  }

  /** Получить профиль сотрудника по ID. */
  @Operation(summary = "Получить профиль по идентификатору")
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
  @GetMapping("/profiles/{id}")
  @PreAuthorize("isAuthenticated()")
  public ResponseEntity<ApiResponse<ProfileDTO>> getProfileById(@PathVariable @Positive Long id) {

    return ResponseEntity.ok(
        ApiResponse.success(EmployeeDtoMapper.toProfileDto(employeeService.findById(id))));
  }

  /** Изменить пароль текущего сотрудника. */
  @Operation(summary = "Изменить свой пароль")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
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
  @PutMapping("/me/password")
  @PreAuthorize("isAuthenticated()")
  public ResponseEntity<ApiResponse<Void>> changeCurrentPassword(
      @RequestBody @Valid ChangePasswordDTO passwordDTO,
      @AuthenticationPrincipal EmployeePrincipal principal) {
    authService.changePassword(principal.getId(), passwordDTO.getPassword());
    return ResponseEntity.ok(ApiResponse.success("Пароль успешно изменён"));
  }

  /** Изменить пароль сотрудника от имени администратора. */
  @Operation(summary = "Изменить пароль сотрудника")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "200", description = "Операция успешно выполнена.")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "401", ref = "#/components/responses/Unauthorized")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "403", ref = "#/components/responses/Forbidden")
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
  @PutMapping("/{id}/password")
  public ResponseEntity<ApiResponse<Void>> changeEmployeePassword(
      @PathVariable @Positive Long id, @RequestBody @Valid ChangePasswordDTO passwordDTO) {
    authService.changePassword(id, passwordDTO.getPassword());
    return ResponseEntity.ok(ApiResponse.success("Пароль успешно изменён"));
  }
}
