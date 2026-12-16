-- При текущем объёме конфигураций отдельные составные индексы поиска кандидатов не оправдывают затрат на запись и обслуживание.

DROP INDEX idx_lc_configuration_candidates ON lc;
DROP INDEX idx_lbc_configuration_dimensions ON lbc;
DROP INDEX idx_lbc_configuration_functions ON lbc;
DROP INDEX idx_als_configuration_candidates ON als;
