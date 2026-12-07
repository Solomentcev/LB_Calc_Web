package com.lb_calc_web.repository;

import com.lb_calc_web.entity.EmployeeEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.NoSuchElementException;

/**
 * Репозиторий для работы с сотрудниками.
 */
public interface EmployeeRepository extends JpaRepository<EmployeeEntity, Long>, JpaSpecificationExecutor<EmployeeEntity> {

    /** Находит сохранённую сущность сотрудника или сообщает, что сотрудник не найден. */
    default EmployeeEntity findEntityById(Long id) {
        if (id == null || id <= 0) {
            throw new NoSuchElementException("Сотрудник с id=" + id + " не найден");
        }
        return findById(id).orElseThrow(() ->
                new NoSuchElementException("Сотрудник с id=" + id + " не найден"));
    }

    /**
     * Находит сотрудника по email.
     *
     * @param email email сотрудника
     * @return найденный сотрудник или {@link Optional#empty()}
     */
    Optional<EmployeeEntity> findByEmail(String email);

    /**
     * Проверяет существование сотрудника с указанным email.
     *
     * @param email email сотрудника
     * @return {@code true}, если сотрудник существует
     */
    boolean existsByEmail(String email);
}
