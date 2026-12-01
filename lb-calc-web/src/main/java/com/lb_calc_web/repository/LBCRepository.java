package com.lb_calc_web.repository;

import com.lb_calc_web.domain.attributes.Colors;
import com.lb_calc_web.domain.attributes.DirectionDoorOpening;
import com.lb_calc_web.entity.LBCEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.NoSuchElementException;

/** Репозиторий комбинированных модулей LBC с запросами поиска кандидатов на совпадение конфигурации. */
public interface LBCRepository extends JpaRepository<LBCEntity, Long>, JpaSpecificationExecutor<LBCEntity> {

    /** Находит сохранённую сущность LBC или сообщает, что модуль не найден. */
    default LBCEntity findEntityById(Long id) {
        if (id == null || id <= 0) {
            throw new NoSuchElementException("Модуль LBC с id=" + id + " не найден");
        }
        return findById(id).orElseThrow(() ->
                new NoSuchElementException("Модуль LBC с id=" + id + " не найден"));
    }

    /** Находит LBC-кандидаты с совпадающими конструктивными параметрами под блокирующей блокировкой. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select entity
            from LBCEntity entity
            where entity.height = :height
              and entity.width = :width
              and entity.depth = :depth
              and entity.upperFrame = :upperFrame
              and entity.bottomFrame = :bottomFrame
              and entity.colorBody = :colorBody
              and entity.colorDoor = :colorDoor
              and entity.type = :type
              and entity.doorThickness = :doorThickness
              and entity.directionDoorOpening = :directionDoorOpening
              and entity.countCells = :countCells
              and entity.displayPurpose = :displayPurpose
              and entity.accessPin = :accessPin
              and entity.accessRfid = :accessRfid
              and entity.accessBarCode = :accessBarCode
              and entity.accessQrCode = :accessQrCode
              and entity.paymentPurpose = :paymentPurpose
              and entity.printerPurpose = :printerPurpose
            """)
    List<LBCEntity> findCandidates(
            @Param("height") int height,
            @Param("width") int width,
            @Param("depth") int depth,
            @Param("upperFrame") int upperFrame,
            @Param("bottomFrame") int bottomFrame,
            @Param("colorBody") Colors colorBody,
            @Param("colorDoor") Colors colorDoor,
            @Param("type") com.lb_calc_web.domain.attributes.TypeLb type,
            @Param("doorThickness") int doorThickness,
            @Param("directionDoorOpening") DirectionDoorOpening directionDoorOpening,
            @Param("countCells") int countCells,
            @Param("displayPurpose") com.lb_calc_web.domain.equipment.DisplayPurpose displayPurpose,
            @Param("accessPin") boolean accessPin,
            @Param("accessRfid") boolean accessRfid,
            @Param("accessBarCode") boolean accessBarCode,
            @Param("accessQrCode") boolean accessQrCode,
            @Param("paymentPurpose") com.lb_calc_web.domain.equipment.PaymentPurpose paymentPurpose,
            @Param("printerPurpose") com.lb_calc_web.domain.equipment.PrinterPurpose printerPurpose
    );

    /** Проверяет, используется ли LBC хотя бы в одной конфигурации ALS. */
    @Query("select case when count(association) > 0 then true else false end " +
            "from ALSModuleEntity association where association.lbc.id = :id")
    boolean existsInALS(@Param("id") Long id);
}
