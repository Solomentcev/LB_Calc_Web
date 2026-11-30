-- Переносим назначения доступа из отдельных коллекционных таблиц в типизированные поля модулей.
-- Существующие назначения сохраняются без изменения.

ALTER TABLE lc
    ADD COLUMN access_pin BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN access_rfid BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN access_bar_code BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN access_qr_code BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE lc
SET access_pin = EXISTS (
        SELECT 1 FROM lc_access_purpose ap
        WHERE ap.lc_id = lc.id AND ap.access_purpose = 'PIN'
    ),
    access_rfid = EXISTS (
        SELECT 1 FROM lc_access_purpose ap
        WHERE ap.lc_id = lc.id AND ap.access_purpose = 'RFID'
    ),
    access_bar_code = EXISTS (
        SELECT 1 FROM lc_access_purpose ap
        WHERE ap.lc_id = lc.id AND ap.access_purpose = 'BAR_CODE'
    ),
    access_qr_code = EXISTS (
        SELECT 1 FROM lc_access_purpose ap
        WHERE ap.lc_id = lc.id AND ap.access_purpose = 'QR_CODE'
    );

ALTER TABLE lbc
    ADD COLUMN access_pin BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN access_rfid BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN access_bar_code BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN access_qr_code BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE lbc
SET access_pin = EXISTS (
        SELECT 1 FROM lbc_access_purpose ap
        WHERE ap.lbc_id = lbc.id AND ap.access_purpose = 'PIN'
    ),
    access_rfid = EXISTS (
        SELECT 1 FROM lbc_access_purpose ap
        WHERE ap.lbc_id = lbc.id AND ap.access_purpose = 'RFID'
    ),
    access_bar_code = EXISTS (
        SELECT 1 FROM lbc_access_purpose ap
        WHERE ap.lbc_id = lbc.id AND ap.access_purpose = 'BAR_CODE'
    ),
    access_qr_code = EXISTS (
        SELECT 1 FROM lbc_access_purpose ap
        WHERE ap.lbc_id = lbc.id AND ap.access_purpose = 'QR_CODE'
    );

ALTER TABLE als
    ADD COLUMN access_pin BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN access_rfid BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN access_bar_code BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN access_qr_code BOOLEAN NOT NULL DEFAULT FALSE;

UPDATE als
SET access_pin = EXISTS (
        SELECT 1 FROM als_access_purpose ap
        WHERE ap.als_id = als.id AND ap.access_purpose = 'PIN'
    ),
    access_rfid = EXISTS (
        SELECT 1 FROM als_access_purpose ap
        WHERE ap.als_id = als.id AND ap.access_purpose = 'RFID'
    ),
    access_bar_code = EXISTS (
        SELECT 1 FROM als_access_purpose ap
        WHERE ap.als_id = als.id AND ap.access_purpose = 'BAR_CODE'
    ),
    access_qr_code = EXISTS (
        SELECT 1 FROM als_access_purpose ap
        WHERE ap.als_id = als.id AND ap.access_purpose = 'QR_CODE'
    );

DROP TABLE lc_access_purpose;
DROP TABLE lbc_access_purpose;
DROP TABLE als_access_purpose;
