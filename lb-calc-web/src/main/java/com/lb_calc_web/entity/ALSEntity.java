package com.lb_calc_web.entity;

import com.lb_calc_web.domain.attributes.Colors;
import com.lb_calc_web.domain.equipment.AccessPurpose;
import com.lb_calc_web.domain.equipment.DisplayPurpose;
import com.lb_calc_web.domain.equipment.PaymentPurpose;
import com.lb_calc_web.domain.equipment.PrinterPurpose;
import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Objects;

/**
 * JPA-сущность автоматизированной системы хранения ALS.
 *
 * <p>ALS содержит модули в физическом порядке слева направо.
 * Положение каждого модуля хранится в {@link ALSModuleEntity},
 * поскольку один и тот же модуль может использоваться
 * в разных ALS с разным расположением.</p>
 */
@Entity
@org.hibernate.annotations.BatchSize(size = 50)
@Table(name = "als")
public class ALSEntity {

    /**
     * Идентификатор ALS.
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Наименование ALS.
     */
    @Column(nullable = false)
    private String name;

    /**
     * Описание ALS.
     */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    /**
     * Высота ALS, мм.
     */
    @Column(nullable = false)
    private int height;

    /**
     * Общая ширина ALS, мм.
     *
     * <p>Рассчитывается доменной моделью
     * как сумма ширин модулей.</p>
     */
    @Column(nullable = false)
    private int width;

    /**
     * Глубина ALS, мм.
     */
    @Column(nullable = false)
    private int depth;

    /**
     * Размер верхней рамы, мм.
     */
    @Column(nullable = false)
    private int upperFrame;

    /**
     * Размер нижней рамы, мм.
     */
    @Column(nullable = false)
    private int bottomFrame;

    /**
     * Цвет корпуса.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private Colors colorBody;

    /**
     * Цвет дверей.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private Colors colorDoor;

    /** Функциональное назначение дисплея ALS. */
    @Enumerated(EnumType.STRING)
    @Column(name = "display_purpose", nullable = false, length = 50)
    private DisplayPurpose displayPurpose = DisplayPurpose.NONE;

    @Column(name = "access_pin", nullable = false)
    private boolean accessPin;

    @Column(name = "access_rfid", nullable = false)
    private boolean accessRfid;

    @Column(name = "access_bar_code", nullable = false)
    private boolean accessBarCode;

    @Column(name = "access_qr_code", nullable = false)
    private boolean accessQrCode;

    /** Стабильное строковое представление набора Access для сортировки каталога. */
    @org.hibernate.annotations.Formula(
            "(concat_ws(', ', if(access_pin = 1, 'PIN', null), "
                    + "if(access_rfid = 1, 'RFID', null), "
                    + "if(access_bar_code = 1, 'BAR_CODE', null), "
                    + "if(access_qr_code = 1, 'QR_CODE', null)))"
    )
    private String accessSort;

    /** Общее количество ячеек во всех модулях хранения ALS. */
    @org.hibernate.annotations.Formula(
            "((select coalesce(sum(lb_module.count_cells), 0) "
                    + "from als_module am join lb lb_module on lb_module.id = am.lb_id "
                    + "where am.als_id = {alias}.id) "
                    + "+ (select coalesce(sum(lbc_module.count_cells), 0) "
                    + "from als_module am join lbc lbc_module on lbc_module.id = am.lbc_id "
                    + "where am.als_id = {alias}.id))"
    )
    private int countCells;

    /** Положение управляющего модуля, вычисляемое по физическому порядку модулей ALS. */
    @org.hibernate.annotations.Formula(
            "(case "
                    + "when (select count(*) from als_module am where am.als_id = {alias}.id) = 1 "
                    + "then 'CENTER' "
                    + "when (select min(am.module_order) from als_module am "
                    + "where am.als_id = {alias}.id "
                    + "and (am.lc_id is not null or am.lbc_id is not null)) = 0 "
                    + "then 'LEFT' "
                    + "when (select min(am.module_order) from als_module am "
                    + "where am.als_id = {alias}.id "
                    + "and (am.lc_id is not null or am.lbc_id is not null)) = "
                    + "(select count(*) - 1 from als_module am where am.als_id = {alias}.id) "
                    + "then 'RIGHT' else 'CENTER' end)"
    )
    private String positionControlModule;

    /** Функциональное назначение оплаты ALS. */
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_purpose", nullable = false, length = 50)
    private PaymentPurpose paymentPurpose = PaymentPurpose.NONE;

    /** Функциональное назначение принтера ALS. */
    @Enumerated(EnumType.STRING)
    @Column(name = "printer_purpose", nullable = false, length = 50)
    private PrinterPurpose printerPurpose = PrinterPurpose.ABSENT;

    /**
     * Модули, входящие в ALS.
     *
     * <p>Список отсортирован по физическому расположению
     * модулей слева направо.</p>
     */
    @org.hibernate.annotations.BatchSize(size = 50)
    @OneToMany(
            mappedBy = "als",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @OrderBy("moduleOrder ASC")
    private List<ALSModuleEntity> modules = new ArrayList<>();

    /**
     * Конструктор для JPA.
     */
    public ALSEntity() {
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = Objects.requireNonNull(
                name,
                "Название ALS не должно быть null"
        );
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = Objects.requireNonNull(
                description,
                "Описание ALS не должно быть null"
        );
    }

    public int getHeight() {
        return height;
    }

    public void setHeight(int height) {
        this.height = height;
    }

    public int getWidth() {
        return width;
    }

    public void setWidth(int width) {
        this.width = width;
    }

    public int getDepth() {
        return depth;
    }

    public void setDepth(int depth) {
        this.depth = depth;
    }

    public int getUpperFrame() {
        return upperFrame;
    }

    public void setUpperFrame(int upperFrame) {
        this.upperFrame = upperFrame;
    }

    public int getBottomFrame() {
        return bottomFrame;
    }

    public void setBottomFrame(int bottomFrame) {
        this.bottomFrame = bottomFrame;
    }

    public Colors getColorBody() {
        return colorBody;
    }

    public void setColorBody(Colors colorBody) {
        this.colorBody = Objects.requireNonNull(
                colorBody,
                "Цвет корпуса не должен быть null"
        );
    }

    public Colors getColorDoor() {
        return colorDoor;
    }

    public void setColorDoor(Colors colorDoor) {
        this.colorDoor = Objects.requireNonNull(
                colorDoor,
                "Цвет дверей не должен быть null"
        );
    }

    /** Возвращает независимую функциональную конфигурацию ALS. */
    public String getAccessSort() {
        return accessSort;
    }

    public String getPositionControlModule() {
        return positionControlModule;
    }

    public int getCountCells() {
        return countCells;
    }

    public DisplayPurpose getDisplayPurpose() {
        return displayPurpose;
    }

    public void setDisplayPurpose(DisplayPurpose displayPurpose) {
        this.displayPurpose = Objects.requireNonNull(displayPurpose,
                "Назначение дисплея не должно быть null");
    }

    public Set<AccessPurpose> getAccessPurposes() {
        Set<AccessPurpose> purposes = EnumSet.noneOf(AccessPurpose.class);
        if (accessPin) purposes.add(AccessPurpose.PIN);
        if (accessRfid) purposes.add(AccessPurpose.RFID);
        if (accessBarCode) purposes.add(AccessPurpose.BAR_CODE);
        if (accessQrCode) purposes.add(AccessPurpose.QR_CODE);
        return Set.copyOf(purposes);
    }

    public void setAccessPurposes(Set<AccessPurpose> accessPurposes) {
        Objects.requireNonNull(accessPurposes, "Назначения доступа не должны быть null");
        this.accessPin = accessPurposes.contains(AccessPurpose.PIN);
        this.accessRfid = accessPurposes.contains(AccessPurpose.RFID);
        this.accessBarCode = accessPurposes.contains(AccessPurpose.BAR_CODE);
        this.accessQrCode = accessPurposes.contains(AccessPurpose.QR_CODE);
    }
    public PaymentPurpose getPaymentPurpose() {
        return paymentPurpose;
    }

    public void setPaymentPurpose(PaymentPurpose paymentPurpose) {
        this.paymentPurpose = Objects.requireNonNull(paymentPurpose,
                "Назначение оплаты не должно быть null");
    }

    public PrinterPurpose getPrinterPurpose() {
        return printerPurpose;
    }

    public void setPrinterPurpose(PrinterPurpose printerPurpose) {
        this.printerPurpose = Objects.requireNonNull(printerPurpose,
                "Назначение принтера не должно быть null");
    }

    public List<ALSModuleEntity> getModules() {
        return Collections.unmodifiableList(modules);
    }

    /**
     * Добавляет модуль в указанную физическую позицию ALS.
     *
     * @param module модуль
     * @param moduleOrder позиция слева направо, начиная с нуля
     */
    public void addModule(ModuleEntity module, int moduleOrder) {
        if (moduleOrder != modules.size()) {
            throw new IllegalArgumentException(
                    "Порядок добавляемого модуля должен соответствовать его позиции в ALS"
            );
        }

        ALSModuleEntity association = new ALSModuleEntity();
        association.setAls(this);
        association.setModule(Objects.requireNonNull(
                module,
                "Модуль не должен быть null"
        ));
        association.setModuleOrder(moduleOrder);
        modules.add(association);
    }

    /**
     * Перемещает существующие связи на временные позиции перед вставкой новых связей.
     * Вызвавший сервис должен выполнить flush до синхронизации итогового порядка.
     */
    public void moveModuleOrdersToTemporary() {
        int temporaryOrder = modules.size() * 2 + 1;
        for (int index = 0; index < modules.size(); index++) {
            modules.get(index).setModuleOrder(temporaryOrder + index);
        }
    }

    /**
     * Синхронизирует связи с модулями, сохраняя неизменившиеся позиции.
     *
     * <p>Связи, у которых изменился модуль или его физическая позиция,
     * заменяются. Это исключает промежуточные конфликты уникального
     * ограничения {@code (als_id, module_order)} при перестановке.</p>
     *
     * @param desiredModules модули в физическом порядке слева направо
     */
    public void synchronizeModules(List<ModuleEntity> desiredModules) {
        Objects.requireNonNull(desiredModules, "Список модулей не должен быть null");
        synchronizeModules(desiredModules, java.util.Collections.nCopies(desiredModules.size(), null));
    }

    /** Синхронизирует связи по идентификаторам физических вхождений. */
    public void synchronizeModules(List<ModuleEntity> desiredModules, List<Long> desiredInstanceIds) {
        Objects.requireNonNull(desiredModules, "Список модулей не должен быть null");
        Objects.requireNonNull(desiredInstanceIds, "Список ID вхождений не должен быть null");
        if (desiredModules.size() != desiredInstanceIds.size()) {
            throw new IllegalArgumentException("Списки модулей и ID вхождений должны иметь одинаковый размер");
        }

        /*
         * Сначала переносим существующие связи на временные уникальные позиции.
         * Это исключает конфликт ограничения (als_id, module_order) при перестановке.
         */
        int temporaryOrder = modules.size() + desiredModules.size() + 1;
        for (int index = 0; index < modules.size(); index++) {
            modules.get(index).setModuleOrder(temporaryOrder + index);
        }

        List<ALSModuleEntity> unmatched = new ArrayList<>(modules);
        List<ALSModuleEntity> synchronizedModules = new ArrayList<>();

        for (int index = 0; index < desiredModules.size(); index++) {
            ModuleEntity module = Objects.requireNonNull(desiredModules.get(index), "Модуль не должен быть null");
            Long desiredInstanceId = desiredInstanceIds.get(index);
            ALSModuleEntity association = unmatched.stream()
                    .filter(candidate -> desiredInstanceId != null
                            ? desiredInstanceId.equals(candidate.getId())
                            : isSameModuleIdentity(candidate.getModule(), module))
                    .findFirst().orElse(null);
            if (desiredInstanceId != null && association == null) {
                throw new IllegalArgumentException("Вхождение модуля с id " + desiredInstanceId
                        + " не принадлежит данной ALS");
            }
            if (association != null) {
                unmatched.remove(association);
                association.setModule(module);
            } else {
                association = new ALSModuleEntity();
                association.setAls(this);
                association.setModule(module);
                modules.add(association);
            }
            synchronizedModules.add(association);
        }

        // Удаляем только связи с модулями, которых больше нет в ALS.
        modules.removeAll(unmatched);

        // Все оставшиеся связи уже находятся на временных позициях.
        // Теперь можно безопасно назначить итоговый физический порядок.
        for (int order = 0; order < synchronizedModules.size(); order++) {
            synchronizedModules.get(order).setModuleOrder(order);
        }

        modules.sort(Comparator.comparingInt(ALSModuleEntity::getModuleOrder));
    }

    /**
     * Сравнивает идентичность модулей с учётом того, что ID теперь уникален
     * только внутри таблицы конкретного типа.
     */
    private boolean isSameModuleIdentity(ModuleEntity current, ModuleEntity desired) {
        if (current == desired) {
            return true;
        }
        if (current == null || desired == null || current.getId() == null) {
            return false;
        }
        boolean sameType = (current instanceof LBEntity && desired instanceof LBEntity)
                || (current instanceof LCEntity && desired instanceof LCEntity)
                || (current instanceof LBCEntity && desired instanceof LBCEntity);
        return sameType && current.getId().equals(desired.getId());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }

        if (o == null || getClass() != o.getClass()) {
            return false;
        }

        ALSEntity that = (ALSEntity) o;

        if (id == null || that.id == null) {
            return false;
        }

        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "ALSEntity{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", description='" + description + '\'' +
                ", height=" + height +
                ", width=" + width +
                ", depth=" + depth +
                ", upperFrame=" + upperFrame +
                ", bottomFrame=" + bottomFrame +
                ", colorBody=" + colorBody +
                ", colorDoor=" + colorDoor +
                '}';
    }
}