-- Единые правила уникальности конфигураций.
-- LB состоит только из скалярных полей, поэтому для него достаточно UNIQUE.
-- Для LC/LBC/ALS идентичность включает дочерние наборы строк. Их равенство
-- проверяется триггерами при переводе конфигурации в состояние готовности.

ALTER TABLE lc
    ADD COLUMN configuration_ready BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE lbc
    ADD COLUMN configuration_ready BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE als
    ADD COLUMN configuration_ready BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE lb
    ADD CONSTRAINT uk_lb_configuration UNIQUE (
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

DELIMITER //

CREATE TRIGGER bi_lc_configuration_ready
BEFORE INSERT ON lc
FOR EACH ROW
BEGIN
    IF NEW.configuration_ready THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'LC должна быть сохранена до добавления оборудования и проверки уникальности';
    END IF;
END//

CREATE TRIGGER bu_lc_configuration_unique
BEFORE UPDATE ON lc
FOR EACH ROW
BEGIN
    DECLARE duplicate_id BIGINT DEFAULT NULL;

    IF NEW.configuration_ready THEN
        SELECT candidate.id
          INTO duplicate_id
          FROM lc candidate
         WHERE candidate.id <> NEW.id
           AND candidate.configuration_ready = TRUE
           AND candidate.height = NEW.height
           AND candidate.width = NEW.width
           AND candidate.depth = NEW.depth
           AND candidate.upper_frame = NEW.upper_frame
           AND candidate.bottom_frame = NEW.bottom_frame
           AND candidate.color_body = NEW.color_body
           AND candidate.color_door = NEW.color_door
           AND candidate.display_purpose = NEW.display_purpose
           AND candidate.access_pin = NEW.access_pin
           AND candidate.access_rfid = NEW.access_rfid
           AND candidate.access_bar_code = NEW.access_bar_code
           AND candidate.access_qr_code = NEW.access_qr_code
           AND candidate.payment_purpose = NEW.payment_purpose
           AND candidate.printer_purpose = NEW.printer_purpose
           AND NOT EXISTS (
               SELECT 1
                 FROM lc_equipment current_item
                WHERE current_item.lc_id = NEW.id
                  AND NOT EXISTS (
                      SELECT 1
                        FROM lc_equipment candidate_item
                       WHERE candidate_item.lc_id = candidate.id
                         AND candidate_item.equipment_id = current_item.equipment_id
                         AND candidate_item.quantity = current_item.quantity
                  )
           )
           AND NOT EXISTS (
               SELECT 1
                 FROM lc_equipment candidate_item
                WHERE candidate_item.lc_id = candidate.id
                  AND NOT EXISTS (
                      SELECT 1
                        FROM lc_equipment current_item
                       WHERE current_item.lc_id = NEW.id
                         AND current_item.equipment_id = candidate_item.equipment_id
                         AND current_item.quantity = candidate_item.quantity
                  )
           )
         LIMIT 1;

        IF duplicate_id IS NOT NULL THEN
            SIGNAL SQLSTATE '45000'
                SET MESSAGE_TEXT = 'Конфигурация LC с таким набором полей и оборудования уже существует';
        END IF;
    END IF;
END//

CREATE TRIGGER bi_lbc_configuration_ready
BEFORE INSERT ON lbc
FOR EACH ROW
BEGIN
    IF NEW.configuration_ready THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'LBC должна быть сохранена до добавления оборудования и проверки уникальности';
    END IF;
END//

CREATE TRIGGER bu_lbc_configuration_unique
BEFORE UPDATE ON lbc
FOR EACH ROW
BEGIN
    DECLARE duplicate_id BIGINT DEFAULT NULL;

    IF NEW.configuration_ready THEN
        SELECT candidate.id
          INTO duplicate_id
          FROM lbc candidate
         WHERE candidate.id <> NEW.id
           AND candidate.configuration_ready = TRUE
           AND candidate.height = NEW.height
           AND candidate.width = NEW.width
           AND candidate.depth = NEW.depth
           AND candidate.upper_frame = NEW.upper_frame
           AND candidate.bottom_frame = NEW.bottom_frame
           AND candidate.color_body = NEW.color_body
           AND candidate.color_door = NEW.color_door
           AND candidate.type = NEW.type
           AND candidate.door_thickness = NEW.door_thickness
           AND candidate.direction_door_opening = NEW.direction_door_opening
           AND candidate.count_cells = NEW.count_cells
           AND candidate.display_purpose = NEW.display_purpose
           AND candidate.access_pin = NEW.access_pin
           AND candidate.access_rfid = NEW.access_rfid
           AND candidate.access_bar_code = NEW.access_bar_code
           AND candidate.access_qr_code = NEW.access_qr_code
           AND candidate.payment_purpose = NEW.payment_purpose
           AND candidate.printer_purpose = NEW.printer_purpose
           AND NOT EXISTS (
               SELECT 1
                 FROM lbc_equipment current_item
                WHERE current_item.lbc_id = NEW.id
                  AND NOT EXISTS (
                      SELECT 1
                        FROM lbc_equipment candidate_item
                       WHERE candidate_item.lbc_id = candidate.id
                         AND candidate_item.equipment_id = current_item.equipment_id
                         AND candidate_item.quantity = current_item.quantity
                  )
           )
           AND NOT EXISTS (
               SELECT 1
                 FROM lbc_equipment candidate_item
                WHERE candidate_item.lbc_id = candidate.id
                  AND NOT EXISTS (
                      SELECT 1
                        FROM lbc_equipment current_item
                       WHERE current_item.lbc_id = NEW.id
                         AND current_item.equipment_id = candidate_item.equipment_id
                         AND current_item.quantity = candidate_item.quantity
                  )
           )
         LIMIT 1;

        IF duplicate_id IS NOT NULL THEN
            SIGNAL SQLSTATE '45000'
                SET MESSAGE_TEXT = 'Конфигурация LBC с таким набором полей и оборудования уже существует';
        END IF;
    END IF;
END//

CREATE TRIGGER bi_als_configuration_ready
BEFORE INSERT ON als
FOR EACH ROW
BEGIN
    IF NEW.configuration_ready THEN
        SIGNAL SQLSTATE '45000'
            SET MESSAGE_TEXT = 'ALS должна быть сохранена до добавления модулей и проверки уникальности';
    END IF;
END//

CREATE TRIGGER bu_als_configuration_unique
BEFORE UPDATE ON als
FOR EACH ROW
BEGIN
    DECLARE duplicate_id BIGINT DEFAULT NULL;

    IF NEW.configuration_ready THEN
        SELECT candidate.id
          INTO duplicate_id
          FROM als candidate
         WHERE candidate.id <> NEW.id
           AND candidate.configuration_ready = TRUE
           AND candidate.height = NEW.height
           AND candidate.width = NEW.width
           AND candidate.depth = NEW.depth
           AND candidate.upper_frame = NEW.upper_frame
           AND candidate.bottom_frame = NEW.bottom_frame
           AND candidate.color_body = NEW.color_body
           AND candidate.color_door = NEW.color_door
           AND candidate.display_purpose = NEW.display_purpose
           AND candidate.access_pin = NEW.access_pin
           AND candidate.access_rfid = NEW.access_rfid
           AND candidate.access_bar_code = NEW.access_bar_code
           AND candidate.access_qr_code = NEW.access_qr_code
           AND candidate.payment_purpose = NEW.payment_purpose
           AND candidate.printer_purpose = NEW.printer_purpose
           AND NOT EXISTS (
               SELECT 1
                 FROM als_module current_item
                WHERE current_item.als_id = NEW.id
                  AND NOT EXISTS (
                      SELECT 1
                        FROM als_module candidate_item
                       WHERE candidate_item.als_id = candidate.id
                         AND candidate_item.module_order = current_item.module_order
                         AND candidate_item.lb_id <=> current_item.lb_id
                         AND candidate_item.lc_id <=> current_item.lc_id
                         AND candidate_item.lbc_id <=> current_item.lbc_id
                  )
           )
           AND NOT EXISTS (
               SELECT 1
                 FROM als_module candidate_item
                WHERE candidate_item.als_id = candidate.id
                  AND NOT EXISTS (
                      SELECT 1
                        FROM als_module current_item
                       WHERE current_item.als_id = NEW.id
                         AND current_item.module_order = candidate_item.module_order
                         AND current_item.lb_id <=> candidate_item.lb_id
                         AND current_item.lc_id <=> candidate_item.lc_id
                         AND current_item.lbc_id <=> candidate_item.lbc_id
                  )
           )
         LIMIT 1;

        IF duplicate_id IS NOT NULL THEN
            SIGNAL SQLSTATE '45000'
                SET MESSAGE_TEXT = 'Конфигурация ALS с таким набором полей и порядком модулей уже существует';
        END IF;
    END IF;
END//

-- Запрещаем менять состав оборудования, пока родительская конфигурация считается готовой.
CREATE TRIGGER bi_lc_equipment_requires_unready
BEFORE INSERT ON lc_equipment
FOR EACH ROW
BEGIN
    DECLARE parent_ready BOOLEAN DEFAULT FALSE;
    SELECT configuration_ready INTO parent_ready FROM lc WHERE id = NEW.lc_id;
    IF parent_ready THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Перед изменением оборудования LC переведите конфигурацию в состояние неготовности';
    END IF;
END//

CREATE TRIGGER bu_lc_equipment_requires_unready
BEFORE UPDATE ON lc_equipment
FOR EACH ROW
BEGIN
    DECLARE parent_ready BOOLEAN DEFAULT FALSE;
    SELECT configuration_ready INTO parent_ready FROM lc WHERE id = OLD.lc_id;
    IF parent_ready THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Перед изменением оборудования LC переведите конфигурацию в состояние неготовности';
    END IF;
    SELECT configuration_ready INTO parent_ready FROM lc WHERE id = NEW.lc_id;
    IF parent_ready THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Перед изменением оборудования LC переведите конфигурацию в состояние неготовности';
    END IF;
END//

CREATE TRIGGER bd_lc_equipment_requires_unready
BEFORE DELETE ON lc_equipment
FOR EACH ROW
BEGIN
    DECLARE parent_ready BOOLEAN DEFAULT FALSE;
    SELECT configuration_ready INTO parent_ready FROM lc WHERE id = OLD.lc_id;
    IF parent_ready THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Перед изменением оборудования LC переведите конфигурацию в состояние неготовности';
    END IF;
END//

CREATE TRIGGER bi_lbc_equipment_requires_unready
BEFORE INSERT ON lbc_equipment
FOR EACH ROW
BEGIN
    DECLARE parent_ready BOOLEAN DEFAULT FALSE;
    SELECT configuration_ready INTO parent_ready FROM lbc WHERE id = NEW.lbc_id;
    IF parent_ready THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Перед изменением оборудования LBC переведите конфигурацию в состояние неготовности';
    END IF;
END//

CREATE TRIGGER bu_lbc_equipment_requires_unready
BEFORE UPDATE ON lbc_equipment
FOR EACH ROW
BEGIN
    DECLARE parent_ready BOOLEAN DEFAULT FALSE;
    SELECT configuration_ready INTO parent_ready FROM lbc WHERE id = OLD.lbc_id;
    IF parent_ready THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Перед изменением оборудования LBC переведите конфигурацию в состояние неготовности';
    END IF;
    SELECT configuration_ready INTO parent_ready FROM lbc WHERE id = NEW.lbc_id;
    IF parent_ready THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Перед изменением оборудования LBC переведите конфигурацию в состояние неготовности';
    END IF;
END//

CREATE TRIGGER bd_lbc_equipment_requires_unready
BEFORE DELETE ON lbc_equipment
FOR EACH ROW
BEGIN
    DECLARE parent_ready BOOLEAN DEFAULT FALSE;
    SELECT configuration_ready INTO parent_ready FROM lbc WHERE id = OLD.lbc_id;
    IF parent_ready THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Перед изменением оборудования LBC переведите конфигурацию в состояние неготовности';
    END IF;
END//

-- Запрещаем менять порядок/состав модулей, пока ALS считается готовой.
CREATE TRIGGER bi_als_module_requires_unready
BEFORE INSERT ON als_module
FOR EACH ROW
BEGIN
    DECLARE parent_ready BOOLEAN DEFAULT FALSE;
    SELECT configuration_ready INTO parent_ready FROM als WHERE id = NEW.als_id;
    IF parent_ready THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Перед изменением модулей ALS переведите конфигурацию в состояние неготовности';
    END IF;
END//

CREATE TRIGGER bu_als_module_requires_unready
BEFORE UPDATE ON als_module
FOR EACH ROW
BEGIN
    DECLARE parent_ready BOOLEAN DEFAULT FALSE;
    SELECT configuration_ready INTO parent_ready FROM als WHERE id = OLD.als_id;
    IF parent_ready THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Перед изменением модулей ALS переведите конфигурацию в состояние неготовности';
    END IF;
    SELECT configuration_ready INTO parent_ready FROM als WHERE id = NEW.als_id;
    IF parent_ready THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Перед изменением модулей ALS переведите конфигурацию в состояние неготовности';
    END IF;
END//

CREATE TRIGGER bd_als_module_requires_unready
BEFORE DELETE ON als_module
FOR EACH ROW
BEGIN
    DECLARE parent_ready BOOLEAN DEFAULT FALSE;
    SELECT configuration_ready INTO parent_ready FROM als WHERE id = OLD.als_id;
    IF parent_ready THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Перед изменением модулей ALS переведите конфигурацию в состояние неготовности';
    END IF;
END//

DELIMITER ;

-- Проверяем уже сохранённые данные теми же правилами до разрешения дальнейшей записи.
UPDATE lc SET configuration_ready = TRUE;
UPDATE lbc SET configuration_ready = TRUE;
UPDATE als SET configuration_ready = TRUE;
