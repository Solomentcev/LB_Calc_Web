package com.lb_calc_web.mapper.dto;

import com.lb_calc_web.domain.model.ALS;
import com.lb_calc_web.domain.model.Employee;
import com.lb_calc_web.domain.model.Project;
import com.lb_calc_web.service.validation.size.SizeBounds;
import com.lb_calc_web.dto.ALSDTO;
import com.lb_calc_web.dto.ProjectDTO;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * Преобразует Project между доменной моделью и DTO.
 *
 * <p>Маппер не содержит бизнес-логики и не работает
 * с репозиториями или сервисами.</p>
 */
public final class ProjectDtoMapper {

    private ProjectDtoMapper() {
    }

    /**
     * Пересчитывает количество одинаковых ALS по фактическому списку DTO.
     *
     * <p>Карта является производным представлением для пользовательского
     * интерфейса и должна восстанавливаться после связывания HTML-формы,
     * поскольку она не отправляется браузером.</p>
     *
     * @param project DTO проекта
     */
    public static void recalculateQuantityALS(ProjectDTO project) {
        if (project == null) {
            return;
        }

        Map<ALSDTO, Integer> quantityALS = new LinkedHashMap<>();
        if (project.getAlsList() != null) {
            for (ALSDTO als : project.getAlsList()) {
                if (als != null) {
                    quantityALS.merge(als, 1, Math::addExact);
                }
            }
        }
        project.setQuantityALS(quantityALS);
    }

    /** Преобразует доменный проект в DTO, включая состав и количество ALS. */
    public static ProjectDTO toDto(Project domain, SizeBounds bounds) {
        if (domain == null) {
            return null;
        }

        ProjectDTO dto = new ProjectDTO();
        dto.setId(domain.getId());

        dto.setName(
                domain.getName()
        );

        dto.setDescription(
                domain.getDescription()
        );

        dto.setCompany(
                domain.getCompany()
        );

        dto.setCreatedAt(
                domain.getCreatedAt()
        );

        dto.setUpdatedAt(
                domain.getUpdatedAt()
        );

        dto.setCreatedBy(
                EmployeeDtoMapper.toDto(
                        domain.getCreatedBy()
                )
        );

        dto.setUpdatedBy(
                EmployeeDtoMapper.toDto(
                        domain.getUpdatedBy()
                )
        );

        Map<ALS, Integer> domainQuantity =
                domain.getQuantityALS();

        List<ALSDTO> alsList =
                new ArrayList<>(
                        domainQuantity.size()
                );

        Map<ALSDTO, Integer> quantityALS =
                new LinkedHashMap<>();

        for (Map.Entry<ALS, Integer> entry :
                domainQuantity.entrySet()) {

            ALS als =
                    entry.getKey();

            int quantity =
                    entry.getValue();

            ALSDTO quantityDto =
                    ALSDtoMapper.toDto(als, bounds);

            quantityALS.put(
                    quantityDto,
                    quantity
            );

            /*
             * alsList представляет физический состав проекта.
             * Поэтому при quantity=2 должны присутствовать две записи.
             */
            for (int i = 0;
                 i < quantity;
                 i++) {

                alsList.add(
                        ALSDtoMapper.toDto(als, null)
                );
            }
        }

        dto.setAlsList(
                alsList
        );

        dto.setQuantityALS(
                quantityALS
        );

        return dto;
    }

    /**
     * Преобразует DTO проекта в доменную модель с заданным преобразованием ALS.
     *
     * <p>Application-слой может передать преобразователь, который разрешает
     * конструктивные параметры вложенных модулей из конфигурации приложения.</p>
     *
     * @param dto DTO проекта
     * @param alsMapper преобразователь DTO ALS в доменную модель
     * @return доменный проект или {@code null}
     */
    public static Project toDomain(
            ProjectDTO dto,
            Function<ALSDTO, ALS> alsMapper
    ) {
        return toDomain(dto, alsMapper, null);
    }

    /**
     * Преобразует редактируемые поля DTO, сохраняя серверные метаданные
     * и состав проекта из существующего доменного состояния.
     *
     * @param dto DTO с изменяемыми полями формы
     * @param serverState актуальное состояние проекта из хранилища
     * @return доменный проект
     */
    public static Project toDomain(ProjectDTO dto, Project serverState) {
        Objects.requireNonNull(serverState, "Серверное состояние проекта не должно быть null");
        return toDomain(dto, null, serverState);
    }

    private static Project toDomain(
            ProjectDTO dto,
            Function<ALSDTO, ALS> alsMapper,
            Project serverState
    ) {
        if (dto == null) {
            return null;
        }

        if (serverState == null) {
            Objects.requireNonNull(alsMapper, "alsMapper не должен быть null");
        }

        LocalDate createdAt;
        Employee createdBy;
        LocalDate updatedAt;
        Employee updatedBy;
        Map<ALS, Integer> quantityALS;

        if (serverState != null) {
            createdAt = serverState.getCreatedAt();
            createdBy = serverState.getCreatedBy();
            updatedAt = serverState.getUpdatedAt();
            updatedBy = serverState.getUpdatedBy();
            quantityALS = serverState.getQuantityALS();
        } else {
            if (dto.getCreatedBy() == null) {
                throw new IllegalArgumentException(
                        "Создатель проекта не должен быть null"
                );
            }

            if (dto.getUpdatedBy() == null) {
                throw new IllegalArgumentException(
                        "Автор последнего изменения проекта не должен быть null"
                );
            }

            createdAt = dto.getCreatedAt();
            createdBy = EmployeeDtoMapper.toDomain(dto.getCreatedBy());
            updatedAt = dto.getUpdatedAt();
            updatedBy = EmployeeDtoMapper.toDomain(dto.getUpdatedBy());
            quantityALS = toDomainQuantityALS(dto, alsMapper);
        }

        Project project = Project.restore(
                dto.getName(),
                dto.getCompany(),
                createdAt,
                createdBy,
                updatedAt,
                updatedBy,
                quantityALS
        );
        project.setId(dto.getId() == null || dto.getId() <= 0 ? null : dto.getId());
        return project;
    }

    /**
     * Преобразует список доменных проектов в DTO.
     *
     * @param domains список доменных проектов
     * @return список DTO
     */
    public static List<ProjectDTO> toDtoList(
            List<Project> domains
    ) {
        if (domains == null) {
            return List.of();
        }

        return domains.stream()
                .map(project -> toDto(project, null))
                .toList();
    }

    /**
     * Формирует количество ALS по фактическому списку DTO.
     *
     * <p>Например:
     * {@code [A, A, B]} → {@code A=2, B=1}.</p>
     *
     * @param dto DTO проекта
     * @return количество каждого типа ALS
     */
    private static Map<ALS, Integer> toDomainQuantityALS(
            ProjectDTO dto,
            Function<ALSDTO, ALS> alsMapper
    ) {
        Map<ALS, Integer> result =
                new LinkedHashMap<>();

        List<ALSDTO> alsList =
                dto.getAlsList();

        if (alsList == null) {
            return result;
        }

        for (ALSDTO alsDto : alsList) {

            if (alsDto == null) {
                throw new IllegalArgumentException(
                        "ALS проекта не должен быть null"
                );
            }

            ALS als =
                    Objects.requireNonNull(
                            alsMapper.apply(alsDto),
                            "ALS не должен быть null"
                    );

            result.merge(
                    als,
                    1,
                    Math::addExact
            );
        }

        return result;
    }

    }