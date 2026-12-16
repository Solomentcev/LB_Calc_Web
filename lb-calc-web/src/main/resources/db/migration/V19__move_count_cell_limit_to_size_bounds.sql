-- Верхняя граница количества ячеек задаётся приложением через SizeBounds.
-- База данных сохраняет только универсальный инвариант: количество неотрицательно.

ALTER TABLE lb
    DROP CHECK chk_lb_count_cells,
    ADD CONSTRAINT chk_lb_count_cells CHECK (count_cells >= 0);

ALTER TABLE lbc
    DROP CHECK chk_lbc_count_cells,
    ADD CONSTRAINT chk_lbc_count_cells CHECK (count_cells >= 0);
