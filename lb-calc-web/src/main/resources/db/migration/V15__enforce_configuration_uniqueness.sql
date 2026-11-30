-- Уникальность LB обеспечивается ограничением по полям доменной идентичности.
-- Для LC/LBC/ALS вложенный состав сравнивается в сервисном слое.

ALTER TABLE lb ADD CONSTRAINT uk_lb_configuration UNIQUE (
    height, width, depth, upper_frame, bottom_frame, color_body, color_door,
    type, door_thickness, direction_door_opening, count_cells
);
