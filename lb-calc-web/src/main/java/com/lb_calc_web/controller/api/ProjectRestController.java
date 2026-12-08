package com.lb_calc_web.controller.api;

import com.lb_calc_web.controller.api.response.ApiResponse;
import com.lb_calc_web.domain.configuration.SizeBounds;
import com.lb_calc_web.domain.model.ALS;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.domain.model.Project;
import com.lb_calc_web.dto.ALSDTO;
import com.lb_calc_web.dto.LBCDTO;
import com.lb_calc_web.dto.LBDTO;
import com.lb_calc_web.dto.LCDTO;
import com.lb_calc_web.dto.ProjectDTO;
import com.lb_calc_web.mapper.dto.ALSDtoMapper;
import com.lb_calc_web.mapper.dto.LBCDtoMapper;
import com.lb_calc_web.mapper.dto.LBDtoMapper;
import com.lb_calc_web.mapper.dto.LCDtoMapper;
import com.lb_calc_web.mapper.dto.ProjectDtoMapper;
import com.lb_calc_web.security.EmployeePrincipal;
import com.lb_calc_web.service.ProjectService;
import com.lb_calc_web.service.export.ProjectExcelExportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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

/** REST-контроллер управления проектами и их конфигурациями ALS. */
@RestController
@Validated
@RequestMapping("/api/v1/projects")
@PreAuthorize("isAuthenticated()")
@Tag(name = "Проекты", description = "Управление проектами и вложенными конфигурациями ALS")
@SecurityRequirement(name = "bearerAuth")
public class ProjectRestController {

  private final ProjectService projectService;
  private final ProjectExcelExportService projectExcelExportService;
  private final SizeBounds sizeBounds;

  /** Создаёт REST-контроллер проектов и экспорта их состава.
   *
   * @param projectService сервис управления проектами
   * @param projectExcelExportService сервис экспорта проекта в Excel
   * @param sizeBounds геометрические ограничения модулей
   */
  public ProjectRestController(
      ProjectService projectService,
      ProjectExcelExportService projectExcelExportService,
      SizeBounds sizeBounds) {
    this.projectService = projectService;
    this.projectExcelExportService = projectExcelExportService;
    this.sizeBounds = sizeBounds;
  }

  /** Получить список проектов. */
  @GetMapping
  @Operation(summary = "Получить список проектов")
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
  public ResponseEntity<ApiResponse<List<ProjectDTO>>> getAllProjects() {

    List<ProjectDTO> projects = ProjectDtoMapper.toDtoList(projectService.findAll());

    return ResponseEntity.ok(ApiResponse.success("Список проектов получен", projects));
  }

  /** Получить проект по ID. */
  @GetMapping("/{id}")
  @Operation(summary = "Получить проект по ID")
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
  public ResponseEntity<ApiResponse<ProjectDTO>> getProjectById(@PathVariable @Positive Long id) {

    return ResponseEntity.ok(
        ApiResponse.success(ProjectDtoMapper.toDto(projectService.findById(id), null)));
  }

  /** Получить шаблон нового проекта. */
  @GetMapping("/create")
  @Operation(summary = "Получить шаблон нового проекта")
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
  public ResponseEntity<ApiResponse<ProjectDTO>> createProject(
      @AuthenticationPrincipal EmployeePrincipal principal) {

    ProjectDTO dto = ProjectDtoMapper.toDto(projectService.createProject(principal.getId()), null);
    dto.setId(0L);
    return ResponseEntity.ok(ApiResponse.success(dto));
  }

  /** Создать проект. */
  @PostMapping
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "201",
      description = "Проект создан")
  @Operation(summary = "Создать проект")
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
  public ResponseEntity<ApiResponse<ProjectDTO>> createProject(
      @RequestBody @Valid ProjectDTO project,
      @AuthenticationPrincipal EmployeePrincipal principal) {

    /*
     * Новый проект всегда создаётся как новый объект.
     */
    project.setId(0L);

    Project domain = ProjectDtoMapper.toDomain(project, sizeBounds);
    Project saved = projectService.saveProject(domain, principal.getId());

    return ResponseEntity.status(HttpStatus.CREATED)
        .body(ApiResponse.success(ProjectDtoMapper.toDto(saved, null)));
  }

  /** Обновить проект. */
  @PutMapping("/{id}")
  @Operation(summary = "Обновить проект")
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
  public ResponseEntity<ApiResponse<ProjectDTO>> updateProject(
      @PathVariable @Positive Long id,
      @RequestBody @Valid ProjectDTO project,
      @AuthenticationPrincipal EmployeePrincipal principal) {

    /*
     * ID из URL является источником истины.
     */
    project.setId(id);

    Project domain = ProjectDtoMapper.toDomain(project, sizeBounds);
    Project saved = projectService.saveProject(domain, principal.getId());

    return ResponseEntity.ok(ApiResponse.success(ProjectDtoMapper.toDto(saved, null)));
  }

  /** Удалить проект. */
  @DeleteMapping("/{id}")
  @Operation(summary = "Удалить проект")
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
  public ResponseEntity<ApiResponse<Void>> deleteProject(
      @PathVariable @Positive Long id, @AuthenticationPrincipal EmployeePrincipal principal) {

    projectService.deleteById(id, principal.getId());

    return ResponseEntity.ok(ApiResponse.success("Проект удалён"));
  }

  /** Получить ALS проекта. */
  @GetMapping("/{projectId}/als/{alsId}")
  @Operation(summary = "Получить ALS проекта")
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
  public ResponseEntity<ApiResponse<ALSDTO>> getALS(
      @PathVariable @Positive Long projectId, @PathVariable @Positive Long alsId) {

    return ResponseEntity.ok(
        ApiResponse.success(ALSDtoMapper.toDto(projectService.findALSInProject(projectId, alsId))));
  }

  /** Добавить ALS в проект. */
  @PostMapping("/{projectId}/als")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "201",
      description = "Конфигурация ALS добавлена в проект")
  @Operation(summary = "Добавить ALS в проект")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "201", description = "Ресурс успешно создан.")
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
  public ResponseEntity<ApiResponse<ProjectDTO>> addALS(
      @PathVariable @Positive Long projectId,
      @AuthenticationPrincipal EmployeePrincipal principal) {

    Project project = projectService.addNewALSAndSaveProject(projectId, principal.getId());

    return ResponseEntity.status(HttpStatus.CREATED)
        .body(
            ApiResponse.success(
                "ALS добавлена в проект", ProjectDtoMapper.toDto(project, null)));
  }

  /** Обновить ALS внутри проекта. */
  @PutMapping("/{projectId}/als/{alsId}")
  @Operation(summary = "Обновить ALS в проекте")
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
  public ResponseEntity<ApiResponse<ALSDTO>> updateALS(
      @PathVariable @Positive Long projectId,
      @PathVariable @Positive Long alsId,
      @RequestBody @Valid ALSDTO als,
      @AuthenticationPrincipal EmployeePrincipal principal) {

    als.setId(alsId);
    ALS restored = ALSDtoMapper.toDomain(als, sizeBounds);
    ALS saved =
        projectService.replaceALSAndSaveProject(projectId, alsId, restored, principal.getId());

    return ResponseEntity.ok(
        ApiResponse.success("ALS обновлена", ALSDtoMapper.toDto(saved)));
  }

  /** Удалить ALS из проекта. */
  @DeleteMapping("/{projectId}/als/{alsId}")
  @Operation(summary = "Удалить ALS из проекта")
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
  public ResponseEntity<ApiResponse<ProjectDTO>> deleteALS(
      @PathVariable @Positive Long projectId,
      @PathVariable @Positive Long alsId,
      @AuthenticationPrincipal EmployeePrincipal principal) {

    Project project = projectService.deleteALSAndSaveProject(projectId, alsId, principal.getId());

    return ResponseEntity.ok(
        ApiResponse.success(
            "ALS удалена из проекта", ProjectDtoMapper.toDto(project, null)));
  }

  /** Получить LC проекта. */
  @GetMapping("/{projectId}/als/{alsId}/lc/{lcId}")
  @Operation(summary = "Получить LC ALS проекта")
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
  public ResponseEntity<ApiResponse<LCDTO>> getLC(
      @PathVariable @Positive Long projectId,
      @PathVariable @Positive Long alsId,
      @PathVariable @Positive Long lcId) {

    LCDTO lc = LCDtoMapper.toDto(projectService.findLCInProject(projectId, alsId, lcId));

    return ResponseEntity.ok(ApiResponse.success(lc));
  }

  /** Обновить LC проекта. */
  @PutMapping("/{projectId}/als/{alsId}/lc/{lcId}")
  @Operation(summary = "Обновить LC ALS проекта")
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
  public ResponseEntity<ApiResponse<LCDTO>> updateLC(
      @PathVariable @Positive Long projectId,
      @PathVariable @Positive Long alsId,
      @PathVariable @Positive Long lcId,
      @RequestBody @Valid LCDTO lc,
      @AuthenticationPrincipal EmployeePrincipal principal) {

    lc.setId(lcId);
    LC replacement = LCDtoMapper.toDomain(lc, sizeBounds);
    ALS savedALS =
        projectService.saveControlModuleAtProject(
            projectId, alsId, lcId, replacement, principal.getId());
    LCDTO saved = LCDtoMapper.toDto(savedALS.getLC());

    return ResponseEntity.ok(ApiResponse.success("LC обновлён", saved));
  }

  /** Заменить control-модуль ALS проекта новым LBC. */
  @PostMapping("/{projectId}/als/{alsId}/replace-lbc")
  @Operation(summary = "Заменить control-модуль ALS на LBC")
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
  public ResponseEntity<ApiResponse<ALSDTO>> replaceLBC(
      @PathVariable @Positive Long projectId,
      @PathVariable @Positive Long alsId,
      @AuthenticationPrincipal EmployeePrincipal principal) {

    ALS saved = projectService.replaceWithNewLBCAtProject(projectId, alsId, principal.getId());

    return ResponseEntity.ok(
        ApiResponse.success("LBC добавлен в ALS", ALSDtoMapper.toDto(saved)));
  }

  /** Преобразовать LBC в LC в выбранной конфигурации ALS проекта. */
  @PostMapping("/{projectId}/als/{alsId}/replace-lc")
  @Operation(
      summary = "Преобразовать LBC в LC в ALS проекта",
      description = "Тело запроса не передаётся. Укажите положительные projectId и alsId. Преобразование выполняется только для выбранного экземпляра ALS проекта. В ALS должен быть установлен LBC; он заменяется на LC, встроенная часть хранения удаляется. Если проект, ALS или LBC не найдены, возвращается 404.")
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
  public ResponseEntity<ApiResponse<ALSDTO>> replaceLC(
      @PathVariable @Positive Long projectId,
      @PathVariable @Positive Long alsId,
      @AuthenticationPrincipal EmployeePrincipal principal) {

    ALS saved = projectService.replaceWithNewLCAtProject(projectId, alsId, principal.getId());

    return ResponseEntity.ok(
        ApiResponse.success("LBC преобразован в LC", ALSDtoMapper.toDto(saved)));
  }

  /** Получить LBC проекта. */
  @GetMapping("/{projectId}/als/{alsId}/lbc/{lbcId}")
  @Operation(summary = "Получить LBC ALS проекта")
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
  public ResponseEntity<ApiResponse<LBCDTO>> getLBC(
      @PathVariable @Positive Long projectId,
      @PathVariable @Positive Long alsId,
      @PathVariable @Positive Long lbcId) {

    LBCDTO lbc = LBCDtoMapper.toDto(projectService.findLBCInProject(projectId, alsId, lbcId), null);

    return ResponseEntity.ok(ApiResponse.success(lbc));
  }

  /** Обновить LBC проекта. */
  @PutMapping("/{projectId}/als/{alsId}/lbc/{lbcId}")
  @Operation(summary = "Обновить LBC ALS проекта")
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
  public ResponseEntity<ApiResponse<LBCDTO>> updateLBC(
      @PathVariable @Positive Long projectId,
      @PathVariable @Positive Long alsId,
      @PathVariable @Positive Long lbcId,
      @RequestBody @Valid LBCDTO lbc,
      @AuthenticationPrincipal EmployeePrincipal principal) {

    lbc.setId(lbcId);
    LBC replacement = LBCDtoMapper.toDomain(lbc, sizeBounds);
    ALS savedALS =
        projectService.saveControlModuleAtProject(
            projectId, alsId, lbcId, replacement, principal.getId());
    LBCDTO saved = LBCDtoMapper.toDto(savedALS.getLBC(), null);

    return ResponseEntity.ok(ApiResponse.success("LBC обновлён", saved));
  }

  /** Получить LB проекта. */
  @GetMapping("/{projectId}/als/{alsId}/lb/{lbId}")
  @Operation(summary = "Получить LB ALS проекта")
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
  public ResponseEntity<ApiResponse<LBDTO>> getLB(
      @PathVariable @Positive Long projectId,
      @PathVariable @Positive Long alsId,
      @PathVariable @Positive Long lbId) {

    LBDTO lb = LBDtoMapper.toDto(projectService.findLBInProject(projectId, alsId, lbId), null);

    return ResponseEntity.ok(ApiResponse.success(lb));
  }

  /** Обновить LB проекта. */
  @PutMapping("/{projectId}/als/{alsId}/lb/{lbId}")
  @Operation(summary = "Обновить LB ALS проекта")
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
  public ResponseEntity<ApiResponse<LBDTO>> updateLB(
      @PathVariable @Positive Long projectId,
      @PathVariable @Positive Long alsId,
      @PathVariable @Positive Long lbId,
      @RequestBody @Valid LBDTO lb,
      @AuthenticationPrincipal EmployeePrincipal principal) {

    lb.setInstanceId(lbId);

    LB replacement = LBDtoMapper.toDomain(lb, sizeBounds);
    ALS savedALS =
        projectService.saveLBAtProject(projectId, alsId, lbId, replacement, principal.getId());
    LBDTO saved = LBDtoMapper.toDto(replacement, null);

    return ResponseEntity.ok()
        .header(
            HttpHeaders.LOCATION,
            "/api/v1/projects/"
                + projectId
                + "/als/"
                + savedALS.getId()
                + "/lb/"
                + replacement.getInstanceId())
        .body(ApiResponse.success("LB обновлён", saved));
  }

  /** Добавить LB в ALS проекта. */
  @PostMapping("/{projectId}/als/{alsId}/lb")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "201",
      description = "Модуль LB добавлен в ALS")
  @Operation(summary = "Добавить LB в ALS проекта")
  @io.swagger.v3.oas.annotations.responses.ApiResponse(
      responseCode = "201", description = "Ресурс успешно создан.")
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
  public ResponseEntity<ApiResponse<ALSDTO>> addLB(
      @PathVariable @Positive Long projectId,
      @PathVariable @Positive Long alsId,
      @AuthenticationPrincipal EmployeePrincipal principal) {

    ALS als = projectService.addLBAtProject(projectId, alsId, principal.getId());

    return ResponseEntity.status(HttpStatus.CREATED)
        .body(ApiResponse.success("LB добавлен в ALS", ALSDtoMapper.toDto(als)));
  }

  /** Удалить LB из ALS проекта. */
  @DeleteMapping("/{projectId}/als/{alsId}/lb/{lbId}")
  @Operation(summary = "Удалить LB из ALS проекта")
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
  public ResponseEntity<ApiResponse<ALSDTO>> deleteLB(
      @PathVariable @Positive Long projectId,
      @PathVariable @Positive Long alsId,
      @PathVariable @Positive Long lbId,
      @AuthenticationPrincipal EmployeePrincipal principal) {

    ALS als = projectService.deleteLBAtProject(projectId, alsId, lbId, principal.getId());

    return ResponseEntity.ok(
        ApiResponse.success("LB удалён из ALS", ALSDtoMapper.toDto(als)));
  }

  /** Экспортировать проект в Excel. */
  @PostMapping("/{id}/export")
  @Operation(
      summary = "Экспортировать проект в Excel",
      description = "Формирует и возвращает Excel-файл проекта в формате XLSX.")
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
      responseCode = "200",
      description = "Excel-файл проекта",
      content =
          @io.swagger.v3.oas.annotations.media.Content(
              mediaType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
              schema =
                  @io.swagger.v3.oas.annotations.media.Schema(type = "string", format = "binary")),
      headers =
          @io.swagger.v3.oas.annotations.headers.Header(
              name = "Content-Disposition",
              description = "Имя XLSX-файла для скачивания.",
              schema = @io.swagger.v3.oas.annotations.media.Schema(type = "string")))
  public ResponseEntity<InputStreamResource> exportProjectToExcel(
      @PathVariable @Positive Long id) {

    InputStreamResource file =
        new InputStreamResource(
            projectExcelExportService.exportToExcel(projectService.findById(id)));

    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=project_" + id + ".xlsx")
        .contentType(
            MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
        .body(file);
  }
}
