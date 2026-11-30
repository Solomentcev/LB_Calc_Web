-- Переносим общие поля из JOINED-таблицы module в самостоятельные таблицы модулей.
-- Идентификаторы существующих модулей сохраняются.

ALTER TABLE lb
    ADD COLUMN name VARCHAR(255) NULL,
    ADD COLUMN description TEXT NULL,
    ADD COLUMN height INT NULL,
    ADD COLUMN width INT NULL,
    ADD COLUMN depth INT NULL,
    ADD COLUMN upper_frame INT NULL,
    ADD COLUMN bottom_frame INT NULL,
    ADD COLUMN color_body VARCHAR(50) NULL,
    ADD COLUMN color_door VARCHAR(50) NULL;

UPDATE lb
JOIN module ON module.id = lb.id
SET lb.name = module.name,
    lb.description = module.description,
    lb.height = module.height,
    lb.width = module.width,
    lb.depth = module.depth,
    lb.upper_frame = module.upper_frame,
    lb.bottom_frame = module.bottom_frame,
    lb.color_body = module.color_body,
    lb.color_door = module.color_door;

ALTER TABLE lc
    ADD COLUMN name VARCHAR(255) NULL,
    ADD COLUMN description TEXT NULL,
    ADD COLUMN height INT NULL,
    ADD COLUMN width INT NULL,
    ADD COLUMN depth INT NULL,
    ADD COLUMN upper_frame INT NULL,
    ADD COLUMN bottom_frame INT NULL,
    ADD COLUMN color_body VARCHAR(50) NULL,
    ADD COLUMN color_door VARCHAR(50) NULL;

UPDATE lc
JOIN module ON module.id = lc.id
SET lc.name = module.name,
    lc.description = module.description,
    lc.height = module.height,
    lc.width = module.width,
    lc.depth = module.depth,
    lc.upper_frame = module.upper_frame,
    lc.bottom_frame = module.bottom_frame,
    lc.color_body = module.color_body,
    lc.color_door = module.color_door;

ALTER TABLE lbc
    ADD COLUMN name VARCHAR(255) NULL,
    ADD COLUMN description TEXT NULL,
    ADD COLUMN height INT NULL,
    ADD COLUMN width INT NULL,
    ADD COLUMN depth INT NULL,
    ADD COLUMN upper_frame INT NULL,
    ADD COLUMN bottom_frame INT NULL,
    ADD COLUMN color_body VARCHAR(50) NULL,
    ADD COLUMN color_door VARCHAR(50) NULL;

UPDATE lbc
JOIN module ON module.id = lbc.id
SET lbc.name = module.name,
    lbc.description = module.description,
    lbc.height = module.height,
    lbc.width = module.width,
    lbc.depth = module.depth,
    lbc.upper_frame = module.upper_frame,
    lbc.bottom_frame = module.bottom_frame,
    lbc.color_body = module.color_body,
    lbc.color_door = module.color_door;

-- После переноса общие поля становятся обязательными.
ALTER TABLE lb
    MODIFY name VARCHAR(255) NOT NULL,
    MODIFY description TEXT NOT NULL,
    MODIFY height INT NOT NULL,
    MODIFY width INT NOT NULL,
    MODIFY depth INT NOT NULL,
    MODIFY upper_frame INT NOT NULL,
    MODIFY bottom_frame INT NOT NULL,
    MODIFY color_body VARCHAR(50) NOT NULL,
    MODIFY color_door VARCHAR(50) NOT NULL;

ALTER TABLE lc
    MODIFY name VARCHAR(255) NOT NULL,
    MODIFY description TEXT NOT NULL,
    MODIFY height INT NOT NULL,
    MODIFY width INT NOT NULL,
    MODIFY depth INT NOT NULL,
    MODIFY upper_frame INT NOT NULL,
    MODIFY bottom_frame INT NOT NULL,
    MODIFY color_body VARCHAR(50) NOT NULL,
    MODIFY color_door VARCHAR(50) NOT NULL;

ALTER TABLE lbc
    MODIFY name VARCHAR(255) NOT NULL,
    MODIFY description TEXT NOT NULL,
    MODIFY height INT NOT NULL,
    MODIFY width INT NOT NULL,
    MODIFY depth INT NOT NULL,
    MODIFY upper_frame INT NOT NULL,
    MODIFY bottom_frame INT NOT NULL,
    MODIFY color_body VARCHAR(50) NOT NULL,
    MODIFY color_door VARCHAR(50) NOT NULL;

-- Временно снимаем внешние ключи дочерних таблиц на LC/LBC.
-- MySQL не позволяет изменить определение родительского ID, пока на него ссылаются FK.
ALTER TABLE lc_equipment
    DROP FOREIGN KEY fk_lc_equipment_lc_v8;

ALTER TABLE lc_access_purpose
    DROP FOREIGN KEY fk_lc_access_purpose_lc;

ALTER TABLE lbc_equipment
    DROP FOREIGN KEY fk_lbc_equipment_lbc_v8;

ALTER TABLE lbc_access_purpose
    DROP FOREIGN KEY fk_lbc_access_purpose_lbc;

-- Каждый тип модуля получает собственный AUTO_INCREMENT ID.
ALTER TABLE lb
    DROP FOREIGN KEY fk_lb_module,
    MODIFY id BIGINT NOT NULL AUTO_INCREMENT;

ALTER TABLE lc
    DROP FOREIGN KEY fk_lc_module,
    MODIFY id BIGINT NOT NULL AUTO_INCREMENT;

ALTER TABLE lbc
    DROP FOREIGN KEY fk_lbc_module,
    MODIFY id BIGINT NOT NULL AUTO_INCREMENT;

-- Восстанавливаем внешние ключи после изменения родительских ID.
ALTER TABLE lc_equipment
    ADD CONSTRAINT fk_lc_equipment_lc_v8
        FOREIGN KEY (lc_id) REFERENCES lc (id) ON DELETE CASCADE;

ALTER TABLE lc_access_purpose
    ADD CONSTRAINT fk_lc_access_purpose_lc
        FOREIGN KEY (lc_id) REFERENCES lc (id) ON DELETE CASCADE;

ALTER TABLE lbc_equipment
    ADD CONSTRAINT fk_lbc_equipment_lbc_v8
        FOREIGN KEY (lbc_id) REFERENCES lbc (id) ON DELETE CASCADE;

ALTER TABLE lbc_access_purpose
    ADD CONSTRAINT fk_lbc_access_purpose_lbc
        FOREIGN KEY (lbc_id) REFERENCES lbc (id) ON DELETE CASCADE;

-- Переводим позиции ALS на типизированные ссылки, сохраняя ID связей и порядок.
ALTER TABLE als_module
    ADD COLUMN lb_id BIGINT NULL,
    ADD COLUMN lc_id BIGINT NULL,
    ADD COLUMN lbc_id BIGINT NULL;

UPDATE als_module
JOIN lb ON lb.id = als_module.module_id
SET als_module.lb_id = lb.id;

UPDATE als_module
JOIN lc ON lc.id = als_module.module_id
SET als_module.lc_id = lc.id;

UPDATE als_module
JOIN lbc ON lbc.id = als_module.module_id
SET als_module.lbc_id = lbc.id;

ALTER TABLE als_module
    DROP FOREIGN KEY fk_als_module_module,
    DROP COLUMN module_id,
    ADD INDEX idx_als_module_lb_id (lb_id),
    ADD INDEX idx_als_module_lc_id (lc_id),
    ADD INDEX idx_als_module_lbc_id (lbc_id),
    ADD CONSTRAINT fk_als_module_lb
        FOREIGN KEY (lb_id) REFERENCES lb (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_als_module_lc
        FOREIGN KEY (lc_id) REFERENCES lc (id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_als_module_lbc
        FOREIGN KEY (lbc_id) REFERENCES lbc (id) ON DELETE RESTRICT,
    ADD CONSTRAINT chk_als_module_exactly_one_type
        CHECK (
            (lb_id IS NOT NULL) +
            (lc_id IS NOT NULL) +
            (lbc_id IS NOT NULL) = 1
        );

-- Общая таблица больше не участвует в хранении модулей.
DROP TABLE module;
