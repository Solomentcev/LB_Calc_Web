package com.lb_calc_web.controller;

import com.lb_calc_web.dto.ALSDTO;
import com.lb_calc_web.service.EquipmentService;
import com.lb_calc_web.domain.model.ALS;
import com.lb_calc_web.domain.model.Project;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.mapper.dto.ALSDtoMapper;
import com.lb_calc_web.mapper.dto.ProjectDtoMapper;
import com.lb_calc_web.mapper.dto.LCDtoMapper;
import com.lb_calc_web.mapper.dto.LBCDtoMapper;
import com.lb_calc_web.mapper.dto.LBDtoMapper;
import com.lb_calc_web.dto.LBCDTO;
import com.lb_calc_web.dto.LBDTO;
import com.lb_calc_web.dto.LCDTO;
import com.lb_calc_web.dto.ProjectDTO;
import com.lb_calc_web.service.validation.ValidationSizeException;
import com.lb_calc_web.domain.configuration.SizeBounds;
import com.lb_calc_web.service.ProjectService;
import com.lb_calc_web.security.EmployeePrincipal;
import com.lb_calc_web.service.ProjectCatalogFilter;
import com.lb_calc_web.service.ALSService;
import com.lb_calc_web.service.export.ProjectExcelExportService;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.data.domain.Pageable;

import java.util.Set;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

/** MVC-контроллер создания, редактирования, сохранения и экспорта проектов. */
@Controller
@RequestMapping("/projects")
public class ProjectController
        extends BaseCatalogController {

    /** Определяет контекст отображения страницы проекта. */
    @ModelAttribute("pageContext")
    public String pageContext() {
        return "PROJECT";
    }

    private final ProjectService projectService;
    private final ALSService alsService;
    private final ProjectExcelExportService projectExcelExportService;
    private final EquipmentService equipmentService;
    private final SizeBounds sizeBounds;

    public ProjectController(
            ProjectService projectService,
            ALSService alsService,
            ProjectExcelExportService projectExcelExportService,
            EquipmentService equipmentService,
            SizeBounds sizeBounds
    ) {
        this.projectService = projectService;
        this.alsService = alsService;
        this.projectExcelExportService = projectExcelExportService;
        this.equipmentService = equipmentService;
        this.sizeBounds = sizeBounds;
    }

    /** Удаляет проект с проверкой прав текущего сотрудника. */
    @PostMapping("/{id}/delete")
    public String deleteProject(@PathVariable Long id,
            @AuthenticationPrincipal EmployeePrincipal principal) {
        projectService.deleteById(id,
                    principal.getId());
        return "redirect:/projects";
    }

    /**
     * Список всех проектов.
     */
    @GetMapping
    public String projects(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "asc") String direction,
            @RequestParam(required = false) Long id,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String company,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String createdByFirstName,
            @RequestParam(required = false) String createdByLastName,
            @RequestParam(required = false) LocalDate createdAtFrom,
            @RequestParam(required = false) LocalDate createdAtTo,
            @RequestParam(required = false) String updatedByFirstName,
            @RequestParam(required = false) String updatedByLastName,
            @RequestParam(required = false) LocalDate updatedAtFrom,
            @RequestParam(required = false) LocalDate updatedAtTo,
            Model model
    ) {
        Pageable pageable = CatalogPageSupport.pageable(page, size, sort, direction, "id",
                Set.of("id", "name", "company", "description",
                        "createdBy", "createdAt", "updatedBy", "updatedAt"));
        ProjectCatalogFilter filter = new ProjectCatalogFilter(
                id, name, company, description,
                createdByFirstName, createdByLastName, createdAtFrom, createdAtTo,
                updatedByFirstName, updatedByLastName, updatedAtFrom, updatedAtTo);
        var result = projectService.findPage(filter, pageable).map(project -> ProjectDtoMapper.toDto(project, null));
        model.addAttribute("projects", result.getContent());
        model.addAttribute("filters", filter);
        CatalogPageSupport.addModelAttributes(model, result, pageable);
        return "projects/projects";
    }

    /**
     * Форма создания проекта.
     */
    @GetMapping("/create")
    public String createProject(
            Model model
    ,
            @AuthenticationPrincipal EmployeePrincipal principal) {
        ProjectDTO project = ProjectDtoMapper.toDto(projectService.createProject(principal.getId()), sizeBounds);
        project.setId(0L);
        model.addAttribute("project", project);

        return "projects/project";
    }

    /**
     * Форма редактирования проекта.
     */
    @GetMapping("/{id}")
    public String editProject(
            @PathVariable Long id,
            Model model
    ) {
        model.addAttribute(
                "project",
                ProjectDtoMapper.toDto(projectService.findById(id), sizeBounds)
        );

        return "projects/project";
    }

    /**
     * Пересчитывает вложенные ALS и обновляет форму проекта без сохранения.
     */
    @PostMapping("/{id}/refresh")
    public String refreshProject(@PathVariable Long id,
                                 @ModelAttribute("project") ProjectDTO project,
                                 Model model,
            @AuthenticationPrincipal EmployeePrincipal principal) {
        project.setId(id);
        try {
            com.lb_calc_web.domain.model.Project domain =
                    ProjectDtoMapper.toDomain(project, sizeBounds);
            project = ProjectDtoMapper.toDto(projectService.previewProject(domain,
                    principal.getId()), sizeBounds);
        } catch (ValidationSizeException exception) {
            model.addAttribute("projectErrors",
                    ValidationErrorFormatter.format(exception.getValidationResult()));
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException exception) {
            model.addAttribute("projectErrors", List.of(exception.getMessage()));
        }
        model.addAttribute("project", project);
        return "projects/project";
    }

    /**
     * Сохранение проекта.
     */
    @PostMapping("/{id}/save")
    public String saveProject(
            @PathVariable Long id,
            @ModelAttribute("project") ProjectDTO project,
            Model model
    ,
            @AuthenticationPrincipal EmployeePrincipal principal) {
        try {
            /*
             * ID из URL имеет приоритет над значением формы.
             */
            project.setId(id);
            com.lb_calc_web.domain.model.Project domain =
                    ProjectDtoMapper.toDomain(project, sizeBounds);
            com.lb_calc_web.domain.model.Project saved =
                    projectService.saveProject(domain,
                    principal.getId());

            return "redirect:/projects/"
                    + saved.getId();

        } catch (ValidationSizeException e) {

            model.addAttribute(
                    "projectErrors",
                    ValidationErrorFormatter.format(e.getValidationResult())
            );

            model.addAttribute("project", project);

            return "projects/project";
        }
    }

    /**
     * Добавление ALS в проект.
     */
    @PostMapping("/{id}/addALS")
    public String addALS(
            @PathVariable Long id,
            @ModelAttribute("project") ProjectDTO draft,
            Model model
    ,
            @AuthenticationPrincipal EmployeePrincipal principal) {
        /*
         * Проект с ID 0 ещё не сохранён. В этом сценарии добавляем
         * ALS в текущую форму и не пытаемся загружать проект из БД.
         */
        if (id == null || id <= 0) {
            draft.getAlsList().add(ALSDtoMapper.toDto(alsService.createALS(), sizeBounds));
            ProjectDtoMapper.recalculateQuantityALS(draft);
            model.addAttribute("project", draft);
            return "projects/project";
        }

        com.lb_calc_web.domain.model.Project project =
                projectService.addNewALSAndSaveProject(id,
                    principal.getId());

        return "redirect:/projects/"
                + project.getId();
    }

    /**
     * Удаление ALS из проекта.
     */
    @PostMapping("/{projectId}/alss/{alsId}/delete")
    public String deleteALS(
            @PathVariable Long projectId,
            @PathVariable Long alsId
    ,
            @AuthenticationPrincipal EmployeePrincipal principal) {
        com.lb_calc_web.domain.model.Project project =
                projectService.deleteALSAndSaveProject(
                        projectId,
                        alsId
                ,
                    principal.getId());

        return "redirect:/projects/"
                + project.getId();
    }

    /**
     * Форма редактирования ALS.
     */
    @GetMapping("/{projectId}/alss/{alsId}")
    public String editALS(
            @PathVariable Long projectId,
            @PathVariable Long alsId,
            Model model
    ) {
        Project domain = projectService.findById(projectId);
        ALS domainALS = domain.findALSById(alsId);
        ProjectDTO project = ProjectDtoMapper.toDto(domain, null);
        ALSDTO als = ALSDtoMapper.toDto(domainALS, sizeBounds);

        model.addAttribute(
                "project",
                project
        );

        model.addAttribute(
                "als",
                als
        );
        model.addAttribute("projectId", projectId);
        model.addAttribute("alsId", alsId);

        return "alss/als";
    }

    /**
     * Пересчитывает ALS проекта и обновляет форму без сохранения проекта.
     */
    @PostMapping("/{projectId}/alss/{alsId}/refresh")
    public String refreshALS(@PathVariable Long projectId, @PathVariable Long alsId,
                             @ModelAttribute("als") ALSDTO als, Model model) {
        als.setId(alsId);
        com.lb_calc_web.domain.model.Project preview;
        ALS replacement = null;
        try {
            ALS restored = ALSDtoMapper.toDomain(als, sizeBounds);
            replacement = restored;
            preview = projectService.previewALSReplacement(projectId, alsId, replacement);
            replacement = preview.getQuantityALS().keySet().stream()
                    .filter(configuration -> alsId.equals(configuration.getId()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException(
                            "Подготовленная ALS отсутствует в предварительном просмотре проекта"));
        } catch (ValidationSizeException exception) {
            model.addAttribute("ALSErrors",
                    ValidationErrorFormatter.format(exception.getValidationResult()));
            preview = projectService.findById(projectId);
        } catch (IllegalArgumentException exception) {
            model.addAttribute("ALSErrors", List.of(exception.getMessage()));
            preview = projectService.findById(projectId);
        }
        model.addAttribute("project", ProjectDtoMapper.toDto(preview, null));
        if (replacement != null) {
            als = ALSDtoMapper.toDto(replacement, sizeBounds);
        }
        model.addAttribute("als", als);
        model.addAttribute("projectId", projectId);
        model.addAttribute("alsId", alsId);
        return "alss/als";
    }

    /**
     * Сохранение ALS.
     */
    @PostMapping("/{projectId}/alss/{alsId}/save")
    public String saveALS(
            @PathVariable Long projectId,
            @PathVariable Long alsId,
            @ModelAttribute("als") ALSDTO als,
            Model model
    ,
            @AuthenticationPrincipal EmployeePrincipal principal) {
        ALS replacement = null;
        try {
            als.setId(alsId);
            ALS restored = ALSDtoMapper.toDomain(als, sizeBounds);
            replacement = restored;
            ALS savedALS = projectService.replaceALSAndSaveProject(
                    projectId,
                    alsId,
                    replacement
            ,
                    principal.getId());

            return "redirect:/projects/"
                    + projectId
                    + "/alss/"
                    + savedALS.getId();

        } catch (ValidationSizeException e) {

            model.addAttribute(
                    "ALSErrors",
                    ValidationErrorFormatter.format(e.getValidationResult())
            );

            if (replacement != null) {
                als = ALSDtoMapper.toDto(replacement, sizeBounds);
            }
            model.addAttribute("als", als);

            model.addAttribute(
                    "project",
                    ProjectDtoMapper.toDto(projectService.findById(projectId), null)
            );
            model.addAttribute("projectId", projectId);
            model.addAttribute("alsId", alsId);

            return "alss/als";
        } catch (IllegalArgumentException e) {
            model.addAttribute("ALSErrors", List.of(e.getMessage()));
            if (replacement != null) {
                als = ALSDtoMapper.toDto(replacement, sizeBounds);
            }
            model.addAttribute("als", als);
            model.addAttribute("project", ProjectDtoMapper.toDto(projectService.findById(projectId), null));
            model.addAttribute("projectId", projectId);
            model.addAttribute("alsId", alsId);
            return "alss/als";
        }
    }

    /**
     * Форма редактирования LC.
     */
    @GetMapping(
            "/{projectId}/alss/{alsId}/lcs/{lcId}"
    )
    public String editLC(
            @PathVariable Long projectId,
            @PathVariable Long alsId,
            @PathVariable Long lcId,
            Model model
    ) {
        Project domain = projectService.findById(projectId);
        ALS domainALS = domain.findALSById(alsId);
        ProjectDTO project = ProjectDtoMapper.toDto(domain, null);
        ALSDTO als = ALSDtoMapper.toDto(domainALS, null);
        LC lcDomain = domainALS.getLC();
        if (lcDomain == null || !lcId.equals(lcDomain.getId())) {
            throw new NoSuchElementException("LC с id " + lcId + " не найден в ALS " + alsId);
        }

        model.addAttribute("project", project);
        model.addAttribute("als", als);
        LCDTO lcForm = LCDtoMapper.toDto(lcDomain, sizeBounds);
        model.addAttribute("lc", lcForm);
        addEquipmentList(model, equipmentService);
        model.addAttribute("projectId", projectId);
        model.addAttribute("alsId", alsId);
        model.addAttribute("lcId", lcId);

        return "lcs/lc";
    }

    /** Обновляет комплектацию LC проекта без сохранения проекта или ALS. */
    @PostMapping("/{projectId}/alss/{alsId}/lcs/{lcId}/refresh")
    public String refreshLC(@PathVariable Long projectId, @PathVariable Long alsId,
                            @PathVariable Long lcId, @ModelAttribute("lc") LCDTO lc, Model model) {
        lc.setId(lcId);
        com.lb_calc_web.domain.model.Project preview;
        LCDTO lcForm = lc;
        boolean replacementPreviewed = false;
        try {
            com.lb_calc_web.domain.model.LC replacement = LCDtoMapper.toDomain(lc, sizeBounds);
            preview = projectService.previewModuleReplacement(projectId, alsId, lcId, replacement);
            replacementPreviewed = true;
        } catch (ValidationSizeException exception) {
            model.addAttribute("errors", ValidationErrorFormatter.format(exception.getValidationResult()));
            preview = projectService.findById(projectId);
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException exception) {
            model.addAttribute("errors", List.of(exception.getMessage()));
            preview = projectService.findById(projectId);
        }
        ALS updatedALS = preview.getQuantityALS().keySet().stream()
                .filter(configuration -> alsId.equals(configuration.getId()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "ALS отсутствует в предварительном просмотре проекта"));
        if (replacementPreviewed && updatedALS.getLC() != null) {
            lcForm = LCDtoMapper.toDto(updatedALS.getLC(), sizeBounds);
        }
        model.addAttribute("project", ProjectDtoMapper.toDto(preview, null));
        model.addAttribute("als", ALSDtoMapper.toDto(updatedALS, null));
        model.addAttribute("lc", lcForm);
        addEquipmentList(model, equipmentService);
        model.addAttribute("projectId", projectId);
        model.addAttribute("alsId", alsId);
        model.addAttribute("lcId", lcId);
        return "lcs/lc";
    }

    /**
     * Сохранение LC.
     */
    @PostMapping(
            "/{projectId}/alss/{alsId}/lcs/{lcId}/save"
    )
    public String saveLC(
            @PathVariable Long projectId,
            @PathVariable Long alsId,
            @PathVariable Long lcId,
            @ModelAttribute("lc") LCDTO lc,
            Model model
    ,
            @AuthenticationPrincipal EmployeePrincipal principal) {
        LC replacement = null;
        try {
            lc.setId(lcId);
            replacement = LCDtoMapper.toDomain(lc, sizeBounds);
            ALS savedALS = projectService.saveControlModuleAtProject(
                    projectId,
                    alsId,
                    lcId,
                    replacement,
                    principal.getId());

            return "redirect:/projects/"
                    + projectId
                    + "/alss/"
                    + savedALS.getId();

        } catch (ValidationSizeException e) {

            model.addAttribute(
                    "errors",
                    ValidationErrorFormatter.format(e.getValidationResult())
            );

            Project domain = projectService.findById(projectId);
            model.addAttribute("project", ProjectDtoMapper.toDto(domain, null));
            model.addAttribute("als", ALSDtoMapper.toDto(domain.findALSById(alsId), null));

            LCDTO lcForm = replacement == null ? lc : LCDtoMapper.toDto(replacement, sizeBounds);
            model.addAttribute("lc", lcForm);
        addEquipmentList(model, equipmentService);

            model.addAttribute(
                    "projectId",
                    projectId
            );

            model.addAttribute(
                    "alsId",
                    alsId
            );

            model.addAttribute(
                    "lcId",
                    lcId
            );

            return "lcs/lc";
        }
    }

    /**
     * Форма редактирования LBC.
     */
    @GetMapping(
            "/{projectId}/alss/{alsId}/lbcs/{lbcId}"
    )
    public String editLBC(
            @PathVariable Long projectId,
            @PathVariable Long alsId,
            @PathVariable Long lbcId,
            Model model
    ) {
        Project domain = projectService.findById(projectId);
        ALS domainALS = domain.findALSById(alsId);
        ProjectDTO project = ProjectDtoMapper.toDto(domain, null);
        ALSDTO als = ALSDtoMapper.toDto(domainALS, null);
        LBC lbcDomain = domainALS.getLBC();
        if (lbcDomain == null || !lbcId.equals(lbcDomain.getId())) {
            throw new NoSuchElementException("LBC с id " + lbcId + " не найден в ALS " + alsId);
        }

        model.addAttribute("project", project);
        model.addAttribute("als", als);
        LBCDTO lbcForm = LBCDtoMapper.toDto(lbcDomain, sizeBounds);
        model.addAttribute("lbc", lbcForm);
        addEquipmentList(model, equipmentService);
        model.addAttribute("projectId", projectId);
        model.addAttribute("alsId", alsId);
        model.addAttribute("lbcId", lbcId);

        return "lbcs/lbc";
    }

    /** Обновляет комплектацию LBC проекта без сохранения проекта или ALS. */
    @PostMapping("/{projectId}/alss/{alsId}/lbcs/{lbcId}/refresh")
    public String refreshLBC(@PathVariable Long projectId, @PathVariable Long alsId,
                             @PathVariable Long lbcId, @ModelAttribute("lbc") LBCDTO lbc, Model model) {
        lbc.setId(lbcId);
        com.lb_calc_web.domain.model.Project preview;
        LBCDTO lbcForm = lbc;
        boolean replacementPreviewed = false;
        try {
            com.lb_calc_web.domain.model.LBC replacement = LBCDtoMapper.toDomain(lbc, sizeBounds);
            preview = projectService.previewModuleReplacement(projectId, alsId, lbcId, replacement);
            replacementPreviewed = true;
        } catch (ValidationSizeException exception) {
            model.addAttribute("errors", ValidationErrorFormatter.format(exception.getValidationResult()));
            preview = projectService.findById(projectId);
        } catch (IllegalArgumentException | IllegalStateException | NoSuchElementException exception) {
            model.addAttribute("errors", List.of(exception.getMessage()));
            preview = projectService.findById(projectId);
        }
        ALS updatedALS = preview.getQuantityALS().keySet().stream()
                .filter(configuration -> alsId.equals(configuration.getId()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "ALS отсутствует в предварительном просмотре проекта"));
        if (replacementPreviewed && updatedALS.getLBC() != null) {
            lbcForm = LBCDtoMapper.toDto(updatedALS.getLBC(), sizeBounds);
        }
        model.addAttribute("project", ProjectDtoMapper.toDto(preview, null));
        model.addAttribute("als", ALSDtoMapper.toDto(updatedALS, null));
        model.addAttribute("lbc", lbcForm);
        addEquipmentList(model, equipmentService);
        model.addAttribute("projectId", projectId);
        model.addAttribute("alsId", alsId);
        model.addAttribute("lbcId", lbcId);
        return "lbcs/lbc";
    }

    /**
     * Сохранение LBC в ALS проекта.
     */
    @PostMapping(
            "/{projectId}/alss/{alsId}/lbcs/{lbcId}/save"
    )
    public String saveLBC(
            @PathVariable Long projectId,
            @PathVariable Long alsId,
            @PathVariable Long lbcId,
            @ModelAttribute("lbc") LBCDTO lbc,
            Model model
    ,
            @AuthenticationPrincipal EmployeePrincipal principal) {
        LBC replacement = null;
        try {
            lbc.setId(lbcId);
            replacement = LBCDtoMapper.toDomain(lbc, sizeBounds);
            ALS savedALS = projectService.saveControlModuleAtProject(
                    projectId,
                    alsId,
                    lbcId,
                    replacement,
                    principal.getId());

            return "redirect:/projects/"
                    + projectId
                    + "/alss/"
                    + savedALS.getId();

        } catch (ValidationSizeException e) {
            model.addAttribute(
                    "errors",
                    ValidationErrorFormatter.format(e.getValidationResult())
            );
            Project domain = projectService.findById(projectId);
            model.addAttribute("project", ProjectDtoMapper.toDto(domain, null));
            model.addAttribute("als", ALSDtoMapper.toDto(domain.findALSById(alsId), null));

            LBCDTO lbcForm = replacement == null ? lbc : LBCDtoMapper.toDto(replacement, sizeBounds);
            model.addAttribute("lbc", lbcForm);
        addEquipmentList(model, equipmentService);

            model.addAttribute("projectId", projectId);
            model.addAttribute("alsId", alsId);
            model.addAttribute("lbcId", lbcId);

            return "lbcs/lbc";
        }
    }

    /**
     * Форма редактирования LB.
     */
    @GetMapping(
            "/{projectId}/alss/{alsId}/lbs/{lbId}"
    )
    public String editLB(
            @PathVariable Long projectId,
            @PathVariable Long alsId,
            @PathVariable Long lbId,
            Model model
    ) {
        Project domain = projectService.findById(projectId);
        ALS domainALS = domain.findALSById(alsId);
        ProjectDTO project = ProjectDtoMapper.toDto(domain, null);
        ALSDTO als = ALSDtoMapper.toDto(domainALS, null);
        LB lbDomain = domainALS.getModules().stream()
                .filter(LB.class::isInstance)
                .map(LB.class::cast)
                .filter(module -> lbId.equals(module.getInstanceId()))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException(
                        "LB с id " + lbId + " не найден в ALS " + alsId));
        LBDTO lb = LBDtoMapper.toDto(lbDomain, sizeBounds);

        model.addAttribute("project", project);
        model.addAttribute("als", als);
        model.addAttribute("lb", lb);
        model.addAttribute("projectId", projectId);
        model.addAttribute("alsId", alsId);
        model.addAttribute("lbId", lbId);

        return "lbs/lb";
    }

    /**
     * Пересчитывает LB проекта и обновляет форму без сохранения ALS.
     */
    @PostMapping("/{projectId}/alss/{alsId}/lbs/{lbId}/refresh")
    public String refreshLB(@PathVariable Long projectId, @PathVariable Long alsId,
                            @PathVariable Long lbId, @ModelAttribute("lb") LBDTO lb,
                            Model model) {
        lb.setInstanceId(lbId);
        com.lb_calc_web.domain.model.Project preview;
        LB replacement = null;
        try {
            replacement = LBDtoMapper.toDomain(lb, sizeBounds);
            preview = projectService.previewModuleReplacement(projectId, alsId, lbId, replacement);
        } catch (IllegalArgumentException | NoSuchElementException exception) {
            model.addAttribute("errors", List.of("Проверьте введённые параметры модуля."));
            preview = projectService.findById(projectId);
        } catch (ValidationSizeException exception) {
            model.addAttribute("errors", ValidationErrorFormatter.format(exception.getValidationResult()));
            preview = projectService.findById(projectId);
        }
        ALS updatedALS = preview.getQuantityALS().keySet().stream()
                .filter(configuration -> alsId.equals(configuration.getId()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "ALS отсутствует в предварительном просмотре проекта"));
        if (replacement != null) {
            lb = LBDtoMapper.toDto(replacement, sizeBounds);
        }
        model.addAttribute("project", ProjectDtoMapper.toDto(preview, null));
        model.addAttribute("als", ALSDtoMapper.toDto(updatedALS, null));
        model.addAttribute("lb", lb);
        model.addAttribute("projectId", projectId);
        model.addAttribute("alsId", alsId);
        model.addAttribute("lbId", lbId);
        return "lbs/lb";
    }

    /**
     * Сохранение LB.
     */
    @PostMapping(
            "/{projectId}/alss/{alsId}/lbs/{lbId}/save"
    )
    public String saveLB(
            @PathVariable Long projectId,
            @PathVariable Long alsId,
            @PathVariable Long lbId,
            @ModelAttribute("lb") LBDTO lb,
            Model model
    ,
            @AuthenticationPrincipal EmployeePrincipal principal) {
        LB replacement = null;
        try {
            lb.setInstanceId(lbId);
            replacement = LBDtoMapper.toDomain(lb, sizeBounds);
            ALS savedALS = projectService.saveLBAtProject(
                    projectId,
                    alsId,
                    lbId,
                    replacement
            ,
                    principal.getId());

            return "redirect:/projects/"
                    + projectId
                    + "/alss/"
                    + savedALS.getId();

        } catch (ValidationSizeException e) {

            model.addAttribute(
                    "errors",
                    ValidationErrorFormatter.format(e.getValidationResult())
            );
            if (replacement != null) {
                lb = LBDtoMapper.toDto(replacement, sizeBounds);
            }

            Project domain = projectService.findById(projectId);
            model.addAttribute("project", ProjectDtoMapper.toDto(domain, null));
            model.addAttribute("als", ALSDtoMapper.toDto(domain.findALSById(alsId), null));

            model.addAttribute(
                    "lb",
                    lb
            );

            model.addAttribute(
                    "projectId",
                    projectId
            );

            model.addAttribute(
                    "alsId",
                    alsId
            );

            model.addAttribute(
                    "lbId",
                    lbId
            );

            return "lbs/lb";
        }
    }

    /**
     * Заменяет control-модуль ALS проекта на новый LBC.
     */
    @PostMapping(
            "/{projectId}/alss/{alsId}/replaceLBC"
    )
    public String replaceLBC(
            @PathVariable Long projectId,
            @PathVariable Long alsId
    ,
            @AuthenticationPrincipal EmployeePrincipal principal) {
        ALS als =
                projectService.replaceWithNewLBCAtProject(
                        projectId,
                        alsId
                ,
                    principal.getId());

        return "redirect:/projects/"
                + projectId
                + "/alss/"
                + als.getId();
    }

    /**
     * Преобразует LBC в LC и отдельный LB в выбранной ALS проекта.
     */
    @PostMapping("/{projectId}/alss/{alsId}/replaceLC")
    public String replaceLBCWithLC(
            @PathVariable Long projectId,
            @PathVariable Long alsId
    ,
            @AuthenticationPrincipal EmployeePrincipal principal) {
        ALS als = projectService.replaceWithNewLCAtProject(projectId, alsId,
                    principal.getId());
        return "redirect:/projects/" + projectId + "/alss/" + als.getId();
    }

    /**
     * Добавление LB в ALS.
     */
    @PostMapping(
            "/{projectId}/alss/{alsId}/addLB"
    )
    public String addLB(
            @PathVariable Long projectId,
            @PathVariable Long alsId
    ,
            @AuthenticationPrincipal EmployeePrincipal principal) {
        ALS als =
                projectService.addLBAtProject(
                        projectId,
                        alsId
                ,
                    principal.getId());

        return "redirect:/projects/"
                + projectId
                + "/alss/"
                + als.getId();
    }

    /**
     * Удаление LB из ALS проекта.
     */
    @PostMapping(
            "/{projectId}/alss/{alsId}/lbs/{lbId}/delete"
    )
    public String deleteLB(
            @PathVariable Long projectId,
            @PathVariable Long alsId,
            @PathVariable Long lbId
    ,
            @AuthenticationPrincipal EmployeePrincipal principal) {
        ALS als =
                projectService.deleteLBAtProject(
                        projectId,
                        alsId,
                        lbId
                ,
                    principal.getId());

        return "redirect:/projects/"
                + projectId
                + "/alss/"
                + als.getId();
    }

    /**
     * Экспорт проекта в Excel.
     */
    @GetMapping("/{id}/savetoexcel")
    public ResponseEntity<Resource> saveProjectToExcel(
            @PathVariable Long id
    ) {
        var project = projectService.findById(id);
        String filename = project.getName() + ".xlsx";

        InputStreamResource file =
                new InputStreamResource(
                        projectExcelExportService.exportToExcel(project)
                );

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=" + filename
                )
                .contentType(
                        MediaType.parseMediaType(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                        )
                )
                .body(file);
    }

}
