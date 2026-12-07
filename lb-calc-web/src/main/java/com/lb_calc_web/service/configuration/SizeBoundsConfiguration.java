package com.lb_calc_web.service.configuration;

import com.lb_calc_web.domain.attributes.Colors;
import com.lb_calc_web.domain.attributes.DirectionDoorOpening;
import com.lb_calc_web.domain.attributes.PositionControlModule;
import com.lb_calc_web.domain.attributes.TypeLb;
import com.lb_calc_web.domain.configuration.SizeBounds;
import com.lb_calc_web.domain.equipment.AccessPurpose;
import com.lb_calc_web.domain.equipment.DisplayPurpose;
import com.lb_calc_web.domain.equipment.PaymentPurpose;
import com.lb_calc_web.domain.equipment.PrinterPurpose;
import com.lb_calc_web.domain.model.FunctionalConfiguration;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Создаёт доменную конфигурацию геометрических ограничений и параметров модулей
 * из свойств Spring-приложения.
 *
 * <p>Значения свойств внедряются через {@link Value}; конфигурация не обращается
 * напрямую к {@code Environment} и не содержит собственных значений по умолчанию.</p>
 */
@Configuration
public class SizeBoundsConfiguration {

    @Bean
    public SizeBounds.FrameBounds frameBounds(
            @Value("${size.frame.upper.min}") int upperMin,
            @Value("${size.frame.upper.max}") int upperMax,
            @Value("${size.frame.bottom.min}") int bottomMin,
            @Value("${size.frame.bottom.max}") int bottomMax,
            @Value("${size.frame.upper.default}") int upperDefault,
            @Value("${size.frame.bottom.default}") int bottomDefault
    ) {
        return new SizeBounds.FrameBounds(
                new SizeBounds.Range(upperMin, upperMax),
                new SizeBounds.Range(bottomMin, bottomMax),
                upperDefault,
                bottomDefault
        );
    }

    @Bean
    public SizeBounds.HeightBounds heightBounds(
            @Value("${size.height.cell.min}") int cellMin,
            @Value("${size.height.min}") int min,
            @Value("${size.height.max}") int max,
            @Value("${size.height.lc.min}") int lcMin,
            @Value("${size.height.lc.panel.min}") int lcPanelMin,
            @Value("${size.height.default}") int defaultValue
    ) {
        return new SizeBounds.HeightBounds(cellMin, min, max, lcMin, lcPanelMin, defaultValue);
    }

    @Bean
    public SizeBounds.CountBounds countBounds(
            @Value("${size.count.cells.min}") int min,
            @Value("${size.count.cells.max}") int max,
            @Value("${size.count.cells.default}") int defaultValue
    ) {
        return new SizeBounds.CountBounds(min, max, defaultValue);
    }

    @Bean
    public SizeBounds.WidthBounds widthBounds(
            @Value("${size.width.cell.min}") int cellMin,
            @Value("${size.width.min}") int min,
            @Value("${size.width.max}") int max,
            @Value("${size.width.default}") int defaultValue
    ) {
        return new SizeBounds.WidthBounds(cellMin, min, max, defaultValue);
    }

    @Bean
    public SizeBounds.DepthBounds depthBounds(
            @Value("${size.depth.cell.min}") int cellMin,
            @Value("${size.depth.cell.max}") int cellMax,
            @Value("${size.depth.min}") int min,
            @Value("${size.depth.max}") int max,
            @Value("${size.depth.default}") int defaultValue
    ) {
        return new SizeBounds.DepthBounds(cellMin, cellMax, min, max, defaultValue);
    }

    @Bean
    public SizeBounds.DoorBounds doorBounds(
            @Value("${size.door.thickness.min}") int min,
            @Value("${size.door.thickness.max}") int max,
            @Value("${size.door.thickness.default}") int defaultValue
    ) {
        return new SizeBounds.DoorBounds(min, max, defaultValue);
    }

    @Bean
    public SizeBounds.GeneralBounds generalBounds(
            SizeBounds.FrameBounds frame,
            SizeBounds.HeightBounds height,
            SizeBounds.CountBounds count,
            SizeBounds.WidthBounds width,
            SizeBounds.DepthBounds depth,
            SizeBounds.DoorBounds door
    ) {
        return new SizeBounds.GeneralBounds(frame, height, count, width, depth, door);
    }

    @Bean
    public SizeBounds.LcGeometry lcGeometry(
            @Value("${lc.geometry.width.min}") int minimumWidth,
            @Value("${lc.geometry.display.side-clearance}") int displaySideClearance,
            @Value("${lc.geometry.width.rounding-step}") int widthRoundingStep,
            @Value("${lc.geometry.display.center-height}") int displayCenterHeight,
            @Value("${lc.geometry.display.top-clearance}") int displayTopClearance
    ) {
        return new SizeBounds.LcGeometry(
                minimumWidth,
                displaySideClearance,
                widthRoundingStep,
                displayCenterHeight,
                displayTopClearance
        );
    }

    @Bean
    public SizeBounds.LbcGeometry lbcGeometry(
            @Value("${lbc.geometry.storage-cell.width.min}") int storageCellMinWidth,
            @Value("${lbc.geometry.technical-cell.width.min}") int technicalCellMinWidth,
            @Value("${lbc.geometry.technical-cell.height.min}") int technicalCellMinHeight,
            @Value("${lbc.geometry.equipment.clearance}") int equipmentClearance,
            @Value("${lbc.geometry.display.center-height}") int displayCenterHeight
    ) {
        return new SizeBounds.LbcGeometry(
                storageCellMinWidth,
                technicalCellMinWidth,
                technicalCellMinHeight,
                equipmentClearance,
                displayCenterHeight
        );
    }

    @Bean("typeGeometryByType")
    public Map<TypeLb, SizeBounds.TypeGeometry> typeGeometryByType(
            @Value("${lb.type.TYPE1.delta-width}") int type1DeltaWidth,
            @Value("${lb.type.TYPE1.shelf-thickness}") int type1ShelfThickness,
            @Value("${lb.type.TYPE1.service-zone-width}") int type1ServiceZoneWidth,
            @Value("${lb.type.TYPE2.delta-width}") int type2DeltaWidth,
            @Value("${lb.type.TYPE2.shelf-thickness}") int type2ShelfThickness,
            @Value("${lb.type.TYPE2.service-zone-width}") int type2ServiceZoneWidth,
            @Value("${lb.type.TYPE3.delta-width}") int type3DeltaWidth,
            @Value("${lb.type.TYPE3.shelf-thickness}") int type3ShelfThickness,
            @Value("${lb.type.TYPE3.service-zone-width}") int type3ServiceZoneWidth,
            @Value("${lb.type.TYPE4.delta-width}") int type4DeltaWidth,
            @Value("${lb.type.TYPE4.shelf-thickness}") int type4ShelfThickness,
            @Value("${lb.type.TYPE4.service-zone-width}") int type4ServiceZoneWidth
    ) {
        return Map.of(
                TypeLb.TYPE1, new SizeBounds.TypeGeometry(
                        type1DeltaWidth, type1ShelfThickness, type1ServiceZoneWidth),
                TypeLb.TYPE2, new SizeBounds.TypeGeometry(
                        type2DeltaWidth, type2ShelfThickness, type2ServiceZoneWidth),
                TypeLb.TYPE3, new SizeBounds.TypeGeometry(
                        type3DeltaWidth, type3ShelfThickness, type3ServiceZoneWidth),
                TypeLb.TYPE4, new SizeBounds.TypeGeometry(
                        type4DeltaWidth, type4ShelfThickness, type4ServiceZoneWidth)
        );
    }

    @Bean("lcDefaultFunctionalConfiguration")
    public FunctionalConfiguration lcDefaultFunctionalConfiguration(
            @Value("${lc.display-purpose.default}") DisplayPurpose display,
            @Value("${lc.access-purposes.default:}") String accessPurposes,
            @Value("${lc.payment-purpose.default}") PaymentPurpose payment,
            @Value("${lc.printer-purpose.default}") PrinterPurpose printer
    ) {
        return new FunctionalConfiguration(
                display,
                enumSet(accessPurposes, AccessPurpose.class),
                payment,
                printer
        );
    }

    @Bean("lbcDefaultFunctionalConfiguration")
    public FunctionalConfiguration lbcDefaultFunctionalConfiguration(
            @Value("${lbc.display-purpose.default}") DisplayPurpose display,
            @Value("${lbc.access-purposes.default:}") String accessPurposes,
            @Value("${lbc.payment-purpose.default}") PaymentPurpose payment,
            @Value("${lbc.printer-purpose.default}") PrinterPurpose printer
    ) {
        return new FunctionalConfiguration(
                display,
                enumSet(accessPurposes, AccessPurpose.class),
                payment,
                printer
        );
    }

    @Bean
    public SizeBounds.Defaults sizeBoundsDefaults(
            @Value("${lb.color.body.default}") Colors lbDefaultBodyColor,
            @Value("${lb.color.door.default}") Colors lbDefaultDoorColor,
            @Value("${lb.type.default}") TypeLb lbDefaultType,
            @Value("${lb.direction.default}") DirectionDoorOpening lbDefaultDoorDirection,
            @Value("${lc.color.body.default}") Colors lcDefaultBodyColor,
            @Value("${lc.color.door.default}") Colors lcDefaultDoorColor,
            @Qualifier("lcDefaultFunctionalConfiguration")
            FunctionalConfiguration lcDefaultFunctionalConfiguration,
            @Value("${lbc.color.body.default}") Colors lbcDefaultBodyColor,
            @Value("${lbc.color.door.default}") Colors lbcDefaultDoorColor,
            @Value("${lbc.direction.default}") DirectionDoorOpening lbcDefaultDoorDirection,
            @Qualifier("lbcDefaultFunctionalConfiguration")
            FunctionalConfiguration lbcDefaultFunctionalConfiguration,
            @Value("${als.color.body.default}") Colors alsDefaultBodyColor,
            @Value("${als.color.door.default}") Colors alsDefaultDoorColor,
            @Value("${als.position.control-module.default}") PositionControlModule alsDefaultControlPosition
    ) {
        return new SizeBounds.Defaults(
                lbDefaultBodyColor,
                lbDefaultDoorColor,
                lbDefaultType,
                lbDefaultDoorDirection,
                lcDefaultBodyColor,
                lcDefaultDoorColor,
                lcDefaultFunctionalConfiguration,
                lbcDefaultBodyColor,
                lbcDefaultDoorColor,
                lbcDefaultDoorDirection,
                lbcDefaultFunctionalConfiguration,
                alsDefaultBodyColor,
                alsDefaultDoorColor,
                alsDefaultControlPosition
        );
    }

    @Bean
    public SizeBounds sizeBounds(
            SizeBounds.GeneralBounds general,
            SizeBounds.LcGeometry lcGeometry,
            SizeBounds.LbcGeometry lbcGeometry,
            @Qualifier("typeGeometryByType") Map<TypeLb, SizeBounds.TypeGeometry> typeGeometry,
            SizeBounds.Defaults defaults
    ) {
        return new SizeBounds(general, lcGeometry, lbcGeometry, typeGeometry, defaults);
    }

    private static <E extends Enum<E>> Set<E> enumSet(String values, Class<E> type) {
        EnumSet<E> result = EnumSet.noneOf(type);
        Arrays.stream(values.split(","))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .map(value -> Enum.valueOf(type, value))
                .forEach(result::add);
        return Set.copyOf(result);
    }
}
