package com.lb_calc_web.domain.configuration;

import com.lb_calc_web.domain.attributes.Colors;
import com.lb_calc_web.domain.attributes.TypeLb;
import com.lb_calc_web.domain.attributes.DirectionDoorOpening;
import com.lb_calc_web.domain.attributes.PositionControlModule;
import com.lb_calc_web.domain.model.FunctionalConfiguration;

import java.util.Objects;
import java.util.Map;

/** Конфигурация размерных ограничений и значений по умолчанию модулей. */
public class SizeBounds {

    private final int upperFrameMin;
    private final int upperFrameMax;
    private final int bottomFrameMin;
    private final int bottomFrameMax;
    private final int heightCellMin;
    private final int heightMax;
    private final int heightMin;
    private final int heightLcMin;
    private final int heightLcPanelMin;
    private final int countCellsMin;
    private final int countCellsMax;
    private final int widthCellMin;
    private final int widthMin;
    private final int widthMax;
    private final int depthCellMin;
    private final int depthCellMax;
    private final int depthMin;
    private final int depthMax;
    private final int doorThicknessMin;
    private final int doorThicknessMax;
    private final int heightDefault;
    private final int widthDefault;
    private final int depthDefault;
    private final int upperFrameDefault;
    private final int bottomFrameDefault;
    private final int countCellsDefault;
    private final int doorThicknessDefault;
    private final int lcMinimumWidth;
    private final int lcDisplaySideClearance;
    private final int lcWidthRoundingStep;
    private final int lcDisplayCenterHeight;
    private final int lcDisplayTopClearance;
    private final int lbcStorageCellMinWidth;
    private final int lbcTechnicalCellMinWidth;
    private final int lbcTechnicalCellMinHeight;
    private final int lbcEquipmentClearance;
    private final int lbcDisplayCenterHeight;
    private final int type1DeltaWidth;
    private final int type1ShelfThickness;
    private final int type1ServiceZoneWidth;
    private final int type2DeltaWidth;
    private final int type2ShelfThickness;
    private final int type2ServiceZoneWidth;
    private final int type3DeltaWidth;
    private final int type3ShelfThickness;
    private final int type3ServiceZoneWidth;
    private final int type4DeltaWidth;
    private final int type4ShelfThickness;
    private final int type4ServiceZoneWidth;
    private final Defaults defaults;


    /** Типизированные значения конфигурации модулей по умолчанию. */
    public record Defaults(
            Colors lbDefaultBodyColor,
            Colors lbDefaultDoorColor,
            DirectionDoorOpening lbDefaultDoorDirection,
            Colors lcDefaultBodyColor,
            Colors lcDefaultDoorColor,
            FunctionalConfiguration lcDefaultFunctionalConfiguration,
            Colors lbcDefaultBodyColor,
            Colors lbcDefaultDoorColor,
            DirectionDoorOpening lbcDefaultDoorDirection,
            FunctionalConfiguration lbcDefaultFunctionalConfiguration,
            Colors alsDefaultBodyColor,
            Colors alsDefaultDoorColor,
            PositionControlModule alsDefaultControlPosition
    ) {
    }

    public record Range(int min, int max) { }
    public record FrameBounds(Range upper, Range bottom, int upperDefault, int bottomDefault) { }
    public record HeightBounds(
            int cellMin, int min, int max, int lcMin, int lcPanelMin, int defaultValue
    ) { }
    public record CountBounds(int min, int max, int defaultValue) { }
    public record WidthBounds(int cellMin, int min, int max, int defaultValue) { }
    public record DepthBounds(int cellMin, int cellMax, int min, int max, int defaultValue) { }
    public record DoorBounds(int min, int max, int defaultValue) { }
    public record GeneralBounds(
            FrameBounds frame, HeightBounds height, CountBounds count,
            WidthBounds width, DepthBounds depth, DoorBounds door
    ) { }
    public record LcGeometry(
            int minimumWidth, int displaySideClearance, int widthRoundingStep,
            int displayCenterHeight, int displayTopClearance
    ) { }
    public record LbcGeometry(
            int storageCellMinWidth, int technicalCellMinWidth, int technicalCellMinHeight,
            int equipmentClearance, int displayCenterHeight
    ) { }
    public record TypeGeometry(int deltaWidth, int shelfThickness, int serviceZoneWidth) { }

    public SizeBounds(
            GeneralBounds general,
            LcGeometry lcGeometry,
            LbcGeometry lbcGeometry,
            Map<TypeLb, TypeGeometry> typeGeometry,
            Defaults defaults
    ) {
        Objects.requireNonNull(general, "Общие размерные ограничения не должны быть null");
        Objects.requireNonNull(lcGeometry, "Геометрия LC не должна быть null");
        Objects.requireNonNull(lbcGeometry, "Геометрия LBC не должна быть null");
        Objects.requireNonNull(typeGeometry, "Геометрия конструктивных типов не должна быть null");
        this.defaults = Objects.requireNonNull(defaults, "Значения по умолчанию не должны быть null");

        FrameBounds frame = general.frame();
        this.upperFrameMin = frame.upper().min();
        this.upperFrameMax = frame.upper().max();
        this.bottomFrameMin = frame.bottom().min();
        this.bottomFrameMax = frame.bottom().max();
        this.upperFrameDefault = frame.upperDefault();
        this.bottomFrameDefault = frame.bottomDefault();

        HeightBounds height = general.height();
        this.heightCellMin = height.cellMin();
        this.heightMin = height.min();
        this.heightMax = height.max();
        this.heightLcMin = height.lcMin();
        this.heightLcPanelMin = height.lcPanelMin();
        this.heightDefault = height.defaultValue();

        CountBounds count = general.count();
        this.countCellsMin = count.min();
        this.countCellsMax = count.max();
        this.countCellsDefault = count.defaultValue();

        WidthBounds width = general.width();
        this.widthCellMin = width.cellMin();
        this.widthMin = width.min();
        this.widthMax = width.max();
        this.widthDefault = width.defaultValue();

        DepthBounds depth = general.depth();
        this.depthCellMin = depth.cellMin();
        this.depthCellMax = depth.cellMax();
        this.depthMin = depth.min();
        this.depthMax = depth.max();
        this.depthDefault = depth.defaultValue();

        DoorBounds door = general.door();
        this.doorThicknessMin = door.min();
        this.doorThicknessMax = door.max();
        this.doorThicknessDefault = door.defaultValue();

        this.lcMinimumWidth = lcGeometry.minimumWidth();
        this.lcDisplaySideClearance = lcGeometry.displaySideClearance();
        this.lcWidthRoundingStep = lcGeometry.widthRoundingStep();
        this.lcDisplayCenterHeight = lcGeometry.displayCenterHeight();
        this.lcDisplayTopClearance = lcGeometry.displayTopClearance();

        this.lbcStorageCellMinWidth = lbcGeometry.storageCellMinWidth();
        this.lbcTechnicalCellMinWidth = lbcGeometry.technicalCellMinWidth();
        this.lbcTechnicalCellMinHeight = lbcGeometry.technicalCellMinHeight();
        this.lbcEquipmentClearance = lbcGeometry.equipmentClearance();
        this.lbcDisplayCenterHeight = lbcGeometry.displayCenterHeight();

        TypeGeometry type1 = requiredType(typeGeometry, TypeLb.TYPE1);
        this.type1DeltaWidth = type1.deltaWidth();
        this.type1ShelfThickness = type1.shelfThickness();
        this.type1ServiceZoneWidth = type1.serviceZoneWidth();
        TypeGeometry type2 = requiredType(typeGeometry, TypeLb.TYPE2);
        this.type2DeltaWidth = type2.deltaWidth();
        this.type2ShelfThickness = type2.shelfThickness();
        this.type2ServiceZoneWidth = type2.serviceZoneWidth();
        TypeGeometry type3 = requiredType(typeGeometry, TypeLb.TYPE3);
        this.type3DeltaWidth = type3.deltaWidth();
        this.type3ShelfThickness = type3.shelfThickness();
        this.type3ServiceZoneWidth = type3.serviceZoneWidth();
        TypeGeometry type4 = requiredType(typeGeometry, TypeLb.TYPE4);
        this.type4DeltaWidth = type4.deltaWidth();
        this.type4ShelfThickness = type4.shelfThickness();
        this.type4ServiceZoneWidth = type4.serviceZoneWidth();

        validateBounds();
    }

    private static TypeGeometry requiredType(Map<TypeLb, TypeGeometry> values, TypeLb type) {
        return Objects.requireNonNull(values.get(type), "Не заданы параметры геометрии для " + type);
    }

    /** Проверяет согласованность всех централизованных размерных ограничений. */
    private void validateBounds() {
        validateRange("верхняя рама", upperFrameMin, upperFrameMax);
        validateRange("нижняя рама", bottomFrameMin, bottomFrameMax);
        validateRange("высота корпуса", heightMin, heightMax);
        validateRange("глубина корпуса", depthMin, depthMax);
        validateRange("ширина корпуса", widthMin, widthMax);
        validateRange("глубина ячейки", depthCellMin, depthCellMax);
        validateRange("толщина двери", doorThicknessMin, doorThicknessMax);

        if (upperFrameMin <= 0 || bottomFrameMin <= 0
                || heightMin <= 0 || widthMin <= 0 || depthMin <= 0
                || heightCellMin <= 0 || widthCellMin <= 0 || depthCellMin <= 0
                || heightLcMin <= 0 || heightLcPanelMin <= 0
                || doorThicknessMin <= 0 || countCellsMin <= 0
                || countCellsMax < countCellsMin || lcMinimumWidth <= 0
                || lcMinimumWidth > widthMax
                || lcDisplaySideClearance < 0 || lcWidthRoundingStep <= 0
                || lcDisplayCenterHeight <= 0 || lcDisplayTopClearance < 0
                || lbcStorageCellMinWidth <= 0 || lbcTechnicalCellMinWidth <= 0
                || lbcTechnicalCellMinHeight <= 0 || lbcEquipmentClearance < 0
                || lbcDisplayCenterHeight <= 0
                || type1DeltaWidth < 0 || type1ShelfThickness < 0 || type1ServiceZoneWidth < 0
                || type2DeltaWidth < 0 || type2ShelfThickness < 0 || type2ServiceZoneWidth < 0
                || type3DeltaWidth < 0 || type3ShelfThickness < 0 || type3ServiceZoneWidth < 0
                || type4DeltaWidth < 0 || type4ShelfThickness < 0 || type4ServiceZoneWidth < 0) {
            throw new IllegalArgumentException("Размерные ограничения содержат недопустимые значения");
        }
        validateDefault("высота", heightDefault, heightMin, heightMax);
        validateDefault("ширина", widthDefault, widthMin, widthMax);
        validateDefault("глубина", depthDefault, depthMin, depthMax);
        validateDefault("верхняя рама", upperFrameDefault, upperFrameMin, upperFrameMax);
        validateDefault("нижняя рама", bottomFrameDefault, bottomFrameMin, bottomFrameMax);
        validateDefault("толщина двери", doorThicknessDefault, doorThicknessMin, doorThicknessMax);
        validateDefault("количество ячеек", countCellsDefault, countCellsMin, countCellsMax);
    }

    private static void validateRange(String name, int min, int max) {
        if (min < 0 || max < min) {
            throw new IllegalArgumentException("Некорректные границы параметра: " + name);
        }
    }

    private static void validateDefault(String name, int value, int min, int max) {
        if (value < min || value > max) {
            throw new IllegalArgumentException("Значение по умолчанию вне допустимого диапазона: " + name);
        }
    }


    /** Возвращает добавочную ширину корпуса для конструктивного типа LB/LBC, мм. */
    public int getTypeDeltaWidth(TypeLb type) {
        return switch (type) {
            case TYPE1 -> type1DeltaWidth;
            case TYPE2 -> type2DeltaWidth;
            case TYPE3 -> type3DeltaWidth;
            case TYPE4 -> type4DeltaWidth;
        };
    }

    /** Возвращает толщину полки для конструктивного типа LB/LBC, мм. */
    public int getTypeShelfThickness(TypeLb type) {
        return switch (type) {
            case TYPE1 -> type1ShelfThickness;
            case TYPE2 -> type2ShelfThickness;
            case TYPE3 -> type3ShelfThickness;
            case TYPE4 -> type4ShelfThickness;
        };
    }

    /** Возвращает ширину сервисной зоны для конструктивного типа LB/LBC, мм. */
    public int getTypeServiceZoneWidth(TypeLb type) {
        return switch (type) {
            case TYPE1 -> type1ServiceZoneWidth;
            case TYPE2 -> type2ServiceZoneWidth;
            case TYPE3 -> type3ServiceZoneWidth;
            case TYPE4 -> type4ServiceZoneWidth;
        };
    }

    public int getLcMinimumWidth() {
        return lcMinimumWidth;
    }

    public int getLcDisplaySideClearance() {
        return lcDisplaySideClearance;
    }

    public int getLcWidthRoundingStep() {
        return lcWidthRoundingStep;
    }

    public int getLcDisplayCenterHeight() {
        return lcDisplayCenterHeight;
    }

    public int getLcDisplayTopClearance() {
        return lcDisplayTopClearance;
    }

    public int getLbcStorageCellMinWidth() { return lbcStorageCellMinWidth; }

    public int getLbcTechnicalCellMinWidth() { return lbcTechnicalCellMinWidth; }

    public int getLbcTechnicalCellMinHeight() { return lbcTechnicalCellMinHeight; }

    public int getLbcEquipmentClearance() { return lbcEquipmentClearance; }

    public int getLbcDisplayCenterHeight() { return lbcDisplayCenterHeight; }

    public int getUpperFrameMin() {
        return upperFrameMin;
    }

    public int getUpperFrameMax() {
        return upperFrameMax;
    }

    public int getBottomFrameMin() {
        return bottomFrameMin;
    }

    public int getBottomFrameMax() {
        return bottomFrameMax;
    }

    public int getHeightCellMin() {
        return heightCellMin;
    }

    public int getHeightMax() {
        return heightMax;
    }

    public int getHeightMin() {
        return heightMin;
    }

    public int getHeightLcMin() {
        return heightLcMin;
    }

    public int getHeightLcPanelMin() {
        return heightLcPanelMin;
    }

    public int getCountCellsMin() {
        return countCellsMin;
    }

    public int getCountCellsMax() {
        return countCellsMax;
    }

    public int getWidthCellMin() {
        return widthCellMin;
    }

    public int getWidthMin() {
        return widthMin;
    }

    public int getWidthMax() {
        return widthMax;
    }

    public int getDepthCellMin() {
        return depthCellMin;
    }

    public int getDepthCellMax() {
        return depthCellMax;
    }

    public int getDepthMin() {
        return depthMin;
    }

    public int getDepthMax() {
        return depthMax;
    }

    public int getDoorThicknessMin() {
        return doorThicknessMin;
    }

    public int getDoorThicknessMax() {
        return doorThicknessMax;
    }

    /** Возвращает значение по умолчанию: heightDefault. */
    public int getHeightDefault() {
        return heightDefault;
    }

    /** Возвращает значение по умолчанию: widthDefault. */
    public int getWidthDefault() {
        return widthDefault;
    }

    /** Возвращает значение по умолчанию: depthDefault. */
    public int getDepthDefault() {
        return depthDefault;
    }

    /** Возвращает значение по умолчанию: upperFrameDefault. */
    public int getUpperFrameDefault() {
        return upperFrameDefault;
    }

    /** Возвращает значение по умолчанию: bottomFrameDefault. */
    public int getBottomFrameDefault() {
        return bottomFrameDefault;
    }

    /** Возвращает значение по умолчанию: countCellsDefault. */
    public int getCountCellsDefault() {
        return countCellsDefault;
    }

    /** Возвращает значение по умолчанию: doorThicknessDefault. */
    public int getDoorThicknessDefault() {
        return doorThicknessDefault;
    }



    public Colors getLbDefaultBodyColor() { return defaults.lbDefaultBodyColor(); }
    public Colors getLbDefaultDoorColor() { return defaults.lbDefaultDoorColor(); }
    public DirectionDoorOpening getLbDefaultDoorDirection() { return defaults.lbDefaultDoorDirection(); }
    public Colors getLcDefaultBodyColor() { return defaults.lcDefaultBodyColor(); }
    public Colors getLcDefaultDoorColor() { return defaults.lcDefaultDoorColor(); }
    public FunctionalConfiguration getLcDefaultFunctionalConfiguration() {
        return defaults.lcDefaultFunctionalConfiguration();
    }
    public Colors getLbcDefaultBodyColor() { return defaults.lbcDefaultBodyColor(); }
    public Colors getLbcDefaultDoorColor() { return defaults.lbcDefaultDoorColor(); }
    public DirectionDoorOpening getLbcDefaultDoorDirection() { return defaults.lbcDefaultDoorDirection(); }
    public FunctionalConfiguration getLbcDefaultFunctionalConfiguration() {
        return defaults.lbcDefaultFunctionalConfiguration();
    }
    public Colors getAlsDefaultBodyColor() { return defaults.alsDefaultBodyColor(); }
    public Colors getAlsDefaultDoorColor() { return defaults.alsDefaultDoorColor(); }
    public PositionControlModule getAlsDefaultControlPosition() { return defaults.alsDefaultControlPosition(); }

}
