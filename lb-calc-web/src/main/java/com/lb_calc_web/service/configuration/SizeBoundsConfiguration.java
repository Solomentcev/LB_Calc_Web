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
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Set;
import java.util.Map;

/**
 * Создаёт доменную конфигурацию геометрических ограничений и параметров модулей
 * из свойств Spring-приложения.
 */
@Configuration
public class SizeBoundsConfiguration {

    @Bean
    public SizeBounds sizeBounds(Environment environment) {
        return new SizeBounds(
                new SizeBounds.GeneralBounds(
                        new SizeBounds.FrameBounds(
                                new SizeBounds.Range(integer(environment, "size.frame.upper.min"), integer(environment, "size.frame.upper.max")),
                                new SizeBounds.Range(integer(environment, "size.frame.bottom.min"), integer(environment, "size.frame.bottom.max")),
                                integer(environment, "size.frame.upper.default"),
                                integer(environment, "size.frame.bottom.default")
                        ),
                        new SizeBounds.HeightBounds(
                                integer(environment, "size.height.cell.min"), integer(environment, "size.height.min"), integer(environment, "size.height.max"),
                                integer(environment, "size.height.lc.min"), integer(environment, "size.height.lc.panel.min"), integer(environment, "size.height.default")
                        ),
                        new SizeBounds.CountBounds(
                                integer(environment, "size.count.cells.min"), integer(environment, "size.count.cells.max"), integer(environment, "size.count.cells.default")
                        ),
                        new SizeBounds.WidthBounds(
                                integer(environment, "size.width.cell.min"), integer(environment, "size.width.min"), integer(environment, "size.width.max"), integer(environment, "size.width.default")
                        ),
                        new SizeBounds.DepthBounds(
                                integer(environment, "size.depth.cell.min"), integer(environment, "size.depth.cell.max"), integer(environment, "size.depth.min"),
                                integer(environment, "size.depth.max"), integer(environment, "size.depth.default")
                        ),
                        new SizeBounds.DoorBounds(
                                integer(environment, "size.door.thickness.min"), integer(environment, "size.door.thickness.max"), integer(environment, "size.door.thickness.default")
                        )
                ),
                new SizeBounds.LcGeometry(
                        integer(environment, "lc.geometry.width.min"), integer(environment, "lc.geometry.display.side-clearance"),
                        integer(environment, "lc.geometry.width.rounding-step"), integer(environment, "lc.geometry.display.center-height"),
                        integer(environment, "lc.geometry.display.top-clearance")
                ),
                new SizeBounds.LbcGeometry(
                        integer(environment, "lbc.geometry.storage-cell.width.min"), integer(environment, "lbc.geometry.technical-cell.width.min"),
                        integer(environment, "lbc.geometry.technical-cell.height.min"), integer(environment, "lbc.geometry.equipment.clearance"),
                        integer(environment, "lbc.geometry.display.center-height")
                ),
                Map.of(
                        TypeLb.TYPE1, new SizeBounds.TypeGeometry(integer(environment, "lb.type.TYPE1.delta-width"), integer(environment, "lb.type.TYPE1.shelf-thickness"), integer(environment, "lb.type.TYPE1.service-zone-width")),
                        TypeLb.TYPE2, new SizeBounds.TypeGeometry(integer(environment, "lb.type.TYPE2.delta-width"), integer(environment, "lb.type.TYPE2.shelf-thickness"), integer(environment, "lb.type.TYPE2.service-zone-width")),
                        TypeLb.TYPE3, new SizeBounds.TypeGeometry(integer(environment, "lb.type.TYPE3.delta-width"), integer(environment, "lb.type.TYPE3.shelf-thickness"), integer(environment, "lb.type.TYPE3.service-zone-width")),
                        TypeLb.TYPE4, new SizeBounds.TypeGeometry(integer(environment, "lb.type.TYPE4.delta-width"), integer(environment, "lb.type.TYPE4.shelf-thickness"), integer(environment, "lb.type.TYPE4.service-zone-width"))
                ),
                new SizeBounds.Defaults(
                        enumValue(environment, "lb.color.body.default", Colors.class),
                        enumValue(environment, "lb.color.door.default", Colors.class),
                        enumValue(environment, "lb.direction.default", DirectionDoorOpening.class),
                        enumValue(environment, "lc.color.body.default", Colors.class),
                        enumValue(environment, "lc.color.door.default", Colors.class),
                        functionalConfiguration(environment, "lc"),
                        enumValue(environment, "lbc.color.body.default", Colors.class),
                        enumValue(environment, "lbc.color.door.default", Colors.class),
                        enumValue(environment, "lbc.direction.default", DirectionDoorOpening.class),
                        functionalConfiguration(environment, "lbc"),
                        enumValue(environment, "als.color.body.default", Colors.class),
                        enumValue(environment, "als.color.door.default", Colors.class),
                        enumValue(environment, "als.position.control-module.default", PositionControlModule.class)
                )
        );
    }

    private static int integer(Environment environment, String property) {
        return environment.getRequiredProperty(property, Integer.class);
    }

    private static FunctionalConfiguration functionalConfiguration(Environment environment, String prefix) {
        return new FunctionalConfiguration(
                enumValue(environment, prefix + ".display-purpose.default", DisplayPurpose.class),
                enumSet(environment.getProperty(prefix + ".access-purposes.default", ""), AccessPurpose.class),
                enumValue(environment, prefix + ".payment-purpose.default", PaymentPurpose.class),
                enumValue(environment, prefix + ".printer-purpose.default", PrinterPurpose.class)
        );
    }

    private static <E extends Enum<E>> E enumValue(
            Environment environment, String property, Class<E> type
    ) {
        return Enum.valueOf(type, environment.getRequiredProperty(property).trim());
    }

    private static <E extends Enum<E>> Set<E> enumSet(String values, Class<E> type) {
        EnumSet<E> result = EnumSet.noneOf(type);
        Arrays.stream(values.split(","))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .map(value -> Enum.valueOf(type, value))
                .forEach(result::add);
        return result;
    }
}
