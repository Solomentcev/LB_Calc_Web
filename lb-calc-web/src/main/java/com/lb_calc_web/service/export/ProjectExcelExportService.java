package com.lb_calc_web.service.export;

import com.lb_calc_web.domain.model.ALS;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.domain.model.Module;
import com.lb_calc_web.domain.model.Project;
import com.lb_calc_web.service.image.ALSImageService;
import com.lb_calc_web.service.validation.size.SizeBounds;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/** Формирует Excel-представление проекта и его конфигурации. */
@Service
public class ProjectExcelExportService {

    private static final Logger logger =
            LoggerFactory.getLogger(ProjectExcelExportService.class);

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private static final int COLUMN_COUNT = 8;
    private static final int IMAGE_ROW_RESERVE = 32;

    private final SizeBounds sizeBounds;

    public ProjectExcelExportService(SizeBounds sizeBounds) {
        this.sizeBounds = sizeBounds;
    }

    /**
     * Формирует Excel-файл с той же информацией о проекте и составе АКХ,
     * которая отображается в HTML-представлении проекта.
     *
     * @param project доменная модель проекта
     * @return содержимое Excel-файла
     */
    public ByteArrayInputStream exportToExcel(Project project) {
        logger.info("Формирование Excel-файла проекта: id={}, name={}", project.getId(), project.getName());
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet(project.getName());
            initColumns(sheet);

            Styles styles = new Styles(workbook);
            XSSFDrawing drawing = (XSSFDrawing) sheet.createDrawingPatriarch();

            int row = 0;
            row = addProjectTitle(sheet, project, styles, row);
            row = addProjectInformation(sheet, project, styles, row);
            row += 1;

            int index = 1;
            for (Map.Entry<ALS, Integer> entry : project.getQuantityALS().entrySet()) {
                row = addAlsBlock(
                        sheet,
                        workbook,
                        drawing,
                        entry.getKey(),
                        entry.getValue(),
                        index++,
                        styles,
                        row
                );
            }

            workbook.write(output);
            return new ByteArrayInputStream(output.toByteArray());
        } catch (Exception exception) {
            logger.error("Не удалось создать Excel-файл проекта", exception);
            throw new RuntimeException("Ошибка создания Excel-файла проекта", exception);
        }
    }

    private int addProjectTitle(Sheet sheet, Project project, Styles styles, int rowIndex) {
        logger.debug("Выполнение addProjectTitle: projectId={}, rowIndex={}", project == null ? null : project.getId(), rowIndex);

        Row row = sheet.createRow(rowIndex++);
        createCell(row, 0, project.getName(), styles.title);
        merge(sheet, row.getRowNum(), 0, COLUMN_COUNT - 1);
        row.setHeightInPoints(30);
        return rowIndex + 1;
    }

    private int addProjectInformation(
            Sheet sheet,
            Project project,
            Styles styles,
            int rowIndex
    ) {
        logger.debug("Выполнение addProjectInformation: projectId={}, rowIndex={}", project == null ? null : project.getId(), rowIndex);

        rowIndex = addSection(sheet, "ОБЩАЯ ИНФОРМАЦИЯ", styles, rowIndex);
        rowIndex = addInfo(sheet, "ID проекта", value(project.getId()), styles, rowIndex);
        rowIndex = addInfo(sheet, "Компания", project.getCompany(), styles, rowIndex);
        rowIndex = addInfo(sheet, "Описание", project.getDescription(), styles, rowIndex);
        rowIndex = addInfo(sheet, "Создал",
                employeeName(project.getCreatedBy()), styles, rowIndex);
        rowIndex = addInfo(sheet, "Дата создания",
                formatDate(project.getCreatedAt()), styles, rowIndex);
        rowIndex = addInfo(sheet, "Изменил",
                employeeName(project.getUpdatedBy()), styles, rowIndex);
        rowIndex = addInfo(sheet, "Дата изменения",
                formatDate(project.getUpdatedAt()), styles, rowIndex);
        return rowIndex + 1;
    }

    private int addAlsBlock(
            Sheet sheet,
            Workbook workbook,
            XSSFDrawing drawing,
            ALS als,
            int quantity,
            int index,
            Styles styles,
            int rowIndex
    ) {
        logger.debug("Выполнение addAlsBlock: alsId={}, quantity={}, index={}, rowIndex={}", als == null ? null : als.getId(), quantity, index, rowIndex);

        rowIndex = addSection(
                sheet,
                "АКХ №" + index + " — " + als.getName(),
                styles,
                rowIndex
        );

        rowIndex = addAlsInformation(sheet, als, quantity, styles, rowIndex);
        rowIndex = addModuleTable(sheet, als, styles, rowIndex);
        rowIndex = addImage(sheet, workbook, drawing, als, rowIndex);

        return rowIndex + 2;
    }

    private int addAlsInformation(
            Sheet sheet,
            ALS als,
            int quantity,
            Styles styles,
            int rowIndex
    ) {
        logger.debug("Выполнение addAlsInformation: alsId={}, quantity={}, rowIndex={}", als == null ? null : als.getId(), quantity, rowIndex);

        List<Module> modules = als.getModules();

        Row identityRow = sheet.createRow(rowIndex++);
        createCell(identityRow, 0, "ID АКХ", styles.label);
        createCell(identityRow, 1, value(als.getId()), styles.cell);
        createCell(identityRow, 2, "Количество", styles.label);
        createCell(identityRow, 3, quantity + " шт.", styles.cell);
        createCell(identityRow, 4, "Ячеек", styles.label);
        createCell(identityRow, 5, value(als.getCountCells()), styles.cell);
        createCell(identityRow, 6, "Модулей", styles.label);
        createCell(identityRow, 7, value(modules.size()), styles.cell);

        Row dimensionsRow = sheet.createRow(rowIndex++);
        createCell(dimensionsRow, 0, "Габариты", styles.label);
        createCell(
                dimensionsRow,
                1,
                als.getHeight() + " × " + als.getWidth() + " × " + als.getDepth() + " мм",
                styles.cell
        );
        merge(sheet, dimensionsRow.getRowNum(), 1, 4);
        createCell(dimensionsRow, 5, "Модуль управления", styles.label);
        createCell(
                dimensionsRow,
                6,
                als.getPositionControlModule().name(),
                styles.cell
        );
        merge(sheet, dimensionsRow.getRowNum(), 6, 7);

        return rowIndex;
    }

    /**
     * Формирует перечень модулей в том же порядке и с теми же названиями,
     * что и HTML-шаблон: LC, LBC, затем LB.
     */
    /**
     * Формирует перечень модулей в том же порядке и с теми же названиями,
     * что и HTML-шаблон: LC, LBC, затем LB.
     */
    private int addModuleTable(
            Sheet sheet,
            ALS als,
            Styles styles,
            int rowIndex
    ) {
        logger.debug("Выполнение addModuleTable: alsId={}, rowIndex={}", als == null ? null : als.getId(), rowIndex);

        Row header = sheet.createRow(rowIndex++);
        createCell(header, 0, "Модуль", styles.tableHeader);
        merge(sheet, header.getRowNum(), 0, 1);
        createCell(header, 2, "Описание", styles.tableHeader);
        merge(sheet, header.getRowNum(), 2, COLUMN_COUNT - 1);

        List<Module> modules = als.getModules();

        for (Module module : modules) {
            if (module instanceof LC) {
                rowIndex = addModuleRow(
                        sheet, "Модуль управления (LC)",
                        module.getDescription(), styles, rowIndex
                );
            }
        }

        for (Module module : modules) {
            if (module instanceof LBC) {
                rowIndex = addModuleRow(
                        sheet, "Комбинированный модуль (LBC)",
                        module.getDescription(), styles, rowIndex
                );
            }
        }

        int storageIndex = 1;
        for (Module module : modules) {
            if (module instanceof LB) {
                rowIndex = addModuleRow(
                        sheet, "Модуль хранения (LB " + storageIndex++ + ")",
                        module.getDescription(), styles, rowIndex
                );
            }
        }

        return rowIndex + 1;
    }

    private int addModuleRow(
            Sheet sheet,
            String moduleName,
            String description,
            Styles styles,
            int rowIndex
    ) {
        logger.debug("Выполнение addModuleRow: moduleName={}, description={}, rowIndex={}", moduleName, description, rowIndex);

        Row row = sheet.createRow(rowIndex++);
        row.setHeightInPoints(42);
        createCell(row, 0, moduleName, styles.wrap);
        merge(sheet, row.getRowNum(), 0, 1);
        createCell(row, 2, description, styles.wrap);
        merge(sheet, row.getRowNum(), 2, COLUMN_COUNT - 1);
        return rowIndex;
    }

    private int addImage(
            Sheet sheet,
            Workbook workbook,
            XSSFDrawing drawing,
            ALS als,
            int rowIndex
    ) {
        logger.debug("Выполнение addImage: alsId={}, rowIndex={}", als == null ? null : als.getId(), rowIndex);

        byte[] image = ALSImageService.getBytesArrayALSImage(als, sizeBounds);
        int pictureIndex = workbook.addPicture(image, Workbook.PICTURE_TYPE_PNG);

        Row imageRow = sheet.createRow(rowIndex);
        imageRow.setHeightInPoints(20);

        XSSFClientAnchor anchor = new XSSFClientAnchor();
        anchor.setCol1(0);
        anchor.setRow1(rowIndex);
        anchor.setAnchorType(ClientAnchor.AnchorType.MOVE_AND_RESIZE);

        Picture picture = drawing.createPicture(anchor, pictureIndex);
        picture.resize();

        return rowIndex + IMAGE_ROW_RESERVE;
    }

    private int addSection(Sheet sheet, String title, Styles styles, int rowIndex) {
        logger.debug("Выполнение addSection: title={}, rowIndex={}", title, rowIndex);

        Row row = sheet.createRow(rowIndex++);
        createCell(row, 0, title, styles.section);
        merge(sheet, row.getRowNum(), 0, COLUMN_COUNT - 1);
        row.setHeightInPoints(22);
        return rowIndex;
    }

    private int addInfo(
            Sheet sheet,
            String label,
            String value,
            Styles styles,
            int rowIndex
    ) {
        logger.debug("Выполнение addInfo: label={}, value={}, rowIndex={}", label, value, rowIndex);

        Row row = sheet.createRow(rowIndex++);
        createCell(row, 0, label, styles.label);
        merge(sheet, row.getRowNum(), 0, 1);
        createCell(row, 2, value, styles.wrap);
        merge(sheet, row.getRowNum(), 2, COLUMN_COUNT - 1);
        row.setHeightInPoints(label.equals("Описание") ? 60 : 24);
        return rowIndex;
    }

    private static void createCell(Row row, int column, String value, CellStyle style) {
        logger.debug("Выполнение createCell: column={}, value={}", column, value);

        Cell cell = row.createCell(column);
        cell.setCellValue(value == null ? "" : value);
        cell.setCellStyle(style);
    }

    private static void merge(Sheet sheet, int row, int firstColumn, int lastColumn) {
        logger.debug("Выполнение merge: row={}, firstColumn={}, lastColumn={}", row, firstColumn, lastColumn);

        if (firstColumn < lastColumn) {
            sheet.addMergedRegion(new CellRangeAddress(
                    row, row, firstColumn, lastColumn
            ));
        }
    }

    private static void initColumns(Sheet sheet) {
        logger.debug("Выполнение метода initColumns");

        sheet.setColumnWidth(0, 5200);
        sheet.setColumnWidth(1, 8500);
        sheet.setColumnWidth(2, 5200);
        sheet.setColumnWidth(3, 4200);
        sheet.setColumnWidth(4, 4200);
        sheet.setColumnWidth(5, 5200);
        sheet.setColumnWidth(6, 5200);
        sheet.setColumnWidth(7, 5200);
        sheet.createFreezePane(0, 1);
    }

    private static String employeeName(com.lb_calc_web.domain.model.Employee employee) {
        logger.debug("Выполнение employeeName: employeeId={}", employee == null ? null : employee.getId());

        if (employee == null) {
            return "";
        }
        return employee.getFirstName() + " " + employee.getLastName();
    }

    private static String formatDate(java.time.LocalDate date) {
        logger.debug("Выполнение метода formatDate");

        return date == null ? "" : date.format(DATE_FORMAT);
    }

    private static String value(Object value) {
        logger.debug("Выполнение метода value");

        return value == null ? "" : String.valueOf(value);
    }

    private static class Styles {

        private final CellStyle title;
        private final CellStyle section;
        private final CellStyle label;
        private final CellStyle wrap;
        private final CellStyle tableHeader;
        private final CellStyle cell;

        private Styles(Workbook workbook) {
        logger.debug("Выполнение метода Styles");

            Font bold = workbook.createFont();
            bold.setBold(true);

            Font titleFont = workbook.createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 16);

            title = base(workbook);
            title.setFont(titleFont);
            title.setAlignment(HorizontalAlignment.CENTER);

            section = base(workbook);
            section.setFont(bold);
            section.setFillForegroundColor(IndexedColors.GREY_40_PERCENT.getIndex());
            section.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            label = base(workbook);
            label.setFont(bold);
            label.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            label.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            wrap = base(workbook);
            wrap.setWrapText(true);
            wrap.setAlignment(HorizontalAlignment.LEFT);
            wrap.setVerticalAlignment(VerticalAlignment.TOP);

            tableHeader = base(workbook);
            tableHeader.setFont(bold);
            tableHeader.setAlignment(HorizontalAlignment.CENTER);
            tableHeader.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            tableHeader.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            cell = base(workbook);
            cell.setAlignment(HorizontalAlignment.LEFT);
        }

        private CellStyle base(Workbook workbook) {
        logger.debug("Выполнение метода base");

            CellStyle style = workbook.createCellStyle();
            style.setBorderTop(BorderStyle.THIN);
            style.setBorderBottom(BorderStyle.THIN);
            style.setBorderLeft(BorderStyle.THIN);
            style.setBorderRight(BorderStyle.THIN);
            style.setVerticalAlignment(VerticalAlignment.CENTER);
            return style;
        }
    }
}
