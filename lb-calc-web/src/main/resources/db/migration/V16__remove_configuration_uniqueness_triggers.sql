-- Очистка временного механизма уникальности, использовавшегося в предыдущей версии V15.
-- Новые установки не создают триггеры; существующие БД очищаются безопасно.
DROP TRIGGER IF EXISTS bi_lc_configuration_ready;
DROP TRIGGER IF EXISTS bu_lc_configuration_unique;
DROP TRIGGER IF EXISTS bi_lbc_configuration_ready;
DROP TRIGGER IF EXISTS bu_lbc_configuration_unique;
DROP TRIGGER IF EXISTS bi_als_configuration_ready;
DROP TRIGGER IF EXISTS bu_als_configuration_unique;
DROP TRIGGER IF EXISTS bi_lc_equipment_unready;
DROP TRIGGER IF EXISTS bu_lc_equipment_unready;
DROP TRIGGER IF EXISTS bd_lc_equipment_unready;
DROP TRIGGER IF EXISTS bi_lbc_equipment_unready;
DROP TRIGGER IF EXISTS bu_lbc_equipment_unready;
DROP TRIGGER IF EXISTS bd_lbc_equipment_unready;
DROP TRIGGER IF EXISTS bi_als_module_unready;
DROP TRIGGER IF EXISTS bu_als_module_unready;
DROP TRIGGER IF EXISTS bd_als_module_unready;

DROP PROCEDURE IF EXISTS drop_configuration_ready_columns;
DELIMITER $$
CREATE PROCEDURE drop_configuration_ready_columns()
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = DATABASE() AND table_name = 'lc'
                 AND column_name = 'configuration_ready') THEN
        ALTER TABLE lc DROP COLUMN configuration_ready;
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = DATABASE() AND table_name = 'lbc'
                 AND column_name = 'configuration_ready') THEN
        ALTER TABLE lbc DROP COLUMN configuration_ready;
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = DATABASE() AND table_name = 'als'
                 AND column_name = 'configuration_ready') THEN
        ALTER TABLE als DROP COLUMN configuration_ready;
    END IF;
END$$
DELIMITER ;
CALL drop_configuration_ready_columns();
DROP PROCEDURE drop_configuration_ready_columns;
