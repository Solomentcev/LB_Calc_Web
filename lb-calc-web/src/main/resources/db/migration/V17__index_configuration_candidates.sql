-- Ускоряем поиск кандидатов по скалярным полям доменной идентичности.
-- Индексы намеренно не UNIQUE: полная идентичность LC/LBC включает состав
-- оборудования, а идентичность ALS — упорядоченный состав модулей.
-- Эти вложенные значения сравниваются доменными моделями после выборки кандидатов.

CREATE INDEX idx_lc_configuration_candidates
    ON lc (
        height,
        width,
        depth,
        upper_frame,
        bottom_frame,
        color_body,
        color_door,
        display_purpose,
        access_pin,
        access_rfid,
        access_bar_code,
        access_qr_code,
        payment_purpose,
        printer_purpose
    );

-- MySQL допускает не более 16 частей в одном индексе.
-- Разделяем конструктивные и функциональные поля на два индекса.
CREATE INDEX idx_lbc_configuration_dimensions
    ON lbc (
        height,
        width,
        depth,
        upper_frame,
        bottom_frame,
        color_body,
        color_door,
        type,
        door_thickness,
        direction_door_opening,
        count_cells
    );

CREATE INDEX idx_lbc_configuration_functions
    ON lbc (
        display_purpose,
        access_pin,
        access_rfid,
        access_bar_code,
        access_qr_code,
        payment_purpose,
        printer_purpose
    );

CREATE INDEX idx_als_configuration_candidates
    ON als (
        height,
        width,
        depth,
        upper_frame,
        bottom_frame,
        color_body,
        color_door,
        display_purpose,
        access_pin,
        access_rfid,
        access_bar_code,
        access_qr_code,
        payment_purpose,
        printer_purpose
    );
