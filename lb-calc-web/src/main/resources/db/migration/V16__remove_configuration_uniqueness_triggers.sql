-- Удаление временного механизма проверки агрегатной уникальности.
-- Уникальность вложенного состава проверяется сравнением доменных значений в сервисах.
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
ALTER TABLE lc DROP COLUMN configuration_ready;
ALTER TABLE lbc DROP COLUMN configuration_ready;
ALTER TABLE als DROP COLUMN configuration_ready;
