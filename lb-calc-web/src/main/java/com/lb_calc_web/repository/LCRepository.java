package com.lb_calc_web.repository;

import com.lb_calc_web.domain.attributes.Colors;
import com.lb_calc_web.entity.LCEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.NoSuchElementException;

/** Репозиторий управляющих модулей LC с запросами поиска кандидатов на совпадение конфигурации. */
public interface LCRepository extends JpaRepository<LCEntity, Long>, JpaSpecificationExecutor<LCEntity> {

    /** Возвращает сохранённую JPA-сущность LC или выбрасывает исключение, если она не найдена. */
    default LCEntity findEntityById(Long id) {
        if (id == null || id <= 0) {
            throw new NoSuchElementException(
                    "Модуль управления LC с id=" + id + " не найден"
            );
        }
        return findById(id).orElseThrow(() -> new NoSuchElementException(
                "Модуль управления LC с id=" + id + " не найден"
        ));
    }


    /** Находит LC-кандидаты с совпадающими базовыми габаритами и цветами под блокирующей блокировкой. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select entity
            from LCEntity entity
            where entity.height = :height
              and entity.width = :width
              and entity.depth = :depth
              and entity.upperFrame = :upperFrame
              and entity.bottomFrame = :bottomFrame
              and entity.colorBody = :colorBody
              and entity.colorDoor = :colorDoor
              and entity.displayPurpose = :displayPurpose
              and entity.accessPin = :accessPin
              and entity.accessRfid = :accessRfid
              and entity.accessBarCode = :accessBarCode
              and entity.accessQrCode = :accessQrCode
              and entity.paymentPurpose = :paymentPurpose
              and entity.printerPurpose = :printerPurpose
            """)
    List<LCEntity> findCandidates(
            @Param("height") int height,
            @Param("width") int width,
            @Param("depth") int depth,
            @Param("upperFrame") int upperFrame,
            @Param("bottomFrame") int bottomFrame,
            @Param("colorBody") Colors colorBody,
            @Param("colorDoor") Colors colorDoor,
            @Param("displayPurpose") com.lb_calc_web.domain.equipment.DisplayPurpose displayPurpose,
            @Param("accessPin") boolean accessPin,
            @Param("accessRfid") boolean accessRfid,
            @Param("accessBarCode") boolean accessBarCode,
            @Param("accessQrCode") boolean accessQrCode,
            @Param("paymentPurpose") com.lb_calc_web.domain.equipment.PaymentPurpose paymentPurpose,
            @Param("printerPurpose") com.lb_calc_web.domain.equipment.PrinterPurpose printerPurpose
    );

    /** Проверяет, используется ли LC хотя бы в одной конфигурации ALS. */
    @Query("select case when count(association) > 0 then true else false end " +
            "from ALSModuleEntity association where association.lc.id = :id")
    boolean existsInALS(@Param("id") Long id);
}
