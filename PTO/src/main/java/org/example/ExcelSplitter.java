package org.example;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ExcelSplitter { //разбиение сводных файлов на несколько в зависимости от наименования ЭЭЛ

    private static final Logger logger = LoggerFactory.getLogger(ExcelSplitter.class);

    public static void main(String[] args) throws IOException {

        // Путь к папке "свод"
        String inputFilePath = "d:\\YandexDisk\\ПТО РРЭ РЖД\\План ПТО\\";
        File inputFolder = new File(inputFilePath);

        if (!inputFolder.exists() || !inputFolder.isDirectory()) {
            System.err.println("Указанная папка не существует или не является директорией: " + inputFilePath);
            return;
        }

        // Получаем только файлы, содержащие "СВОД" в названии, из рабочей папки
        File[] fileNames = inputFolder.listFiles(file -> file.isFile() && file.getName().contains("СВОД"));

        if (fileNames == null || fileNames.length == 0) {
            System.err.println("Нет файлов для обработки в папке: " + inputFilePath);
            return;
        }
        logger.info("Файлов для обработки {}", fileNames.length);

        String outputFolderPath = "d:\\YandexDisk\\ПТО РРЭ РЖД\\План ПТО\\";
        File outputFolder = new File(outputFolderPath);
        if (!outputFolder.exists()) {
            outputFolder.mkdirs();
        }


        // Параллельная обработка файлов
        ExecutorService executorService = Executors.newFixedThreadPool(4); // 4 потока
        for (File file : fileNames) {
            executorService.submit(() -> {
                try {
                    logger.info("Обработка файла: {}", file.getAbsolutePath());
                    splitExcelFile(file, outputFolderPath);
                } catch (IOException e) {
                    logger.error("Ошибка при обработке файла: {}", file.getName(), e);
                }
            });
        }
        executorService.shutdown();
        try {
            executorService.awaitTermination(1, TimeUnit.MINUTES);
        } catch (InterruptedException e) {
            logger.error("Data processing interrupted", e);
        }
    }


    private static void splitExcelFile(File inputFilePath, String outputFolderPath) throws IOException {

        String month = extractMonthFromFileName(inputFilePath.toString());
        String year = extractYearFromFileName(inputFilePath.getName());

        try (FileInputStream fis = new FileInputStream(inputFilePath);
             XSSFWorkbook workbook = new XSSFWorkbook(fis)) {

            XSSFSheet sheet = workbook.getSheetAt(0);
            Map<String, List<Row>> groupedRows = new HashMap<>();

            // Найти индекс столбца "ЭЭЛ"
            int eelColumnIndex = findColumnIndex(sheet, "ЭЭЛ", null);
            int regionColumnIndex = findColumnIndex(sheet, "Регион", null);

            if (regionColumnIndex == -1) {
                regionColumnIndex = findColumnIndex(sheet, "Субъект РФ", null);
            }

            if (eelColumnIndex == -1) {
                logger.error("Столбец 'ЭЭЛ' не найден в файле: {}", inputFilePath.getName());
                return;
            }

//             Группируем строки по значениям в столбце "НТЭЛ"
            for (int i = 1; i <= sheet.getLastRowNum(); i++) { // Пропускаем заголовок
                Row row = sheet.getRow(i);
                if (row == null || isCellEmpty(row.getCell(1))) continue;

                Cell cell = row.getCell(eelColumnIndex);
                String eelValue = Optional.ofNullable(row.getCell(eelColumnIndex))
                        .map(Cell::toString)
                        .orElse(null);
                if (eelValue == null || !eelValue.contains("ЭЭЛ-")) continue;


                // Логика объединения и разделения
//                if (eelValue.equals("ЭЭЛ-2") || eelValue.equals("ЭЭЛ-2.1")) {
//                    // Объединяем строки с ЭЭЛ-2 и ЭЭЛ-2.1 в одну группу
//                    groupedRows.computeIfAbsent("ЭЭЛ-2_ЭЭЛ-2.1", k -> new ArrayList<>()).add(row);
//                } else
                if (eelValue.equals("ЭЭЛ-3.1") && regionColumnIndex != -1) {
                    // Разделяем строки с ЭЭЛ-3.1 по столбцу "Регион"
                    Cell regionCell = row.getCell(regionColumnIndex);
                    String region = regionCell.toString(); // Учитываем, что регион есть всегда
                    groupedRows.computeIfAbsent("ЭЭЛ-3.1_" + region, k -> new ArrayList<>()).add(row);
                } else {
                    if (!eelValue.contains("ЭЭЛ-")) {
                        continue;
                    }
                    // Группируем остальные строки по значению ЭЭЛ
                    groupedRows.computeIfAbsent(eelValue, k -> new ArrayList<>()).add(row);
                }
            }

            // Создаем файлы для каждой группы
            for (Map.Entry<String, List<Row>> entry : groupedRows.entrySet()) {
                String groupName = entry.getKey();
//                if (!groupName.contains("ЭЭЛ-")) continue;
                List<Row> rows = entry.getValue();

                // Генерируем имя файла с использованием StringBuilder
                String outputFileName = generateOutputFileName(inputFilePath, groupName, month, year);
                String outputFilePath = outputFolderPath + File.separator + outputFileName;

                createExcelFile(outputFilePath, sheet.getRow(0), rows);
                logger.info("Создан файл для группы '{}': {}", groupName, outputFilePath);
            }
        }
    }

    private static String generateOutputFileName(File inputFile, String groupValue, String month, String year) {
        StringBuilder fileNameBuilder = new StringBuilder();

        // Добавляем название группы, заменяя недопустимые символы
        fileNameBuilder.append(groupValue.replaceAll("[^a-zA-Zа-яА-Я0-9]", "_"));

        // Добавляем суффикс в зависимости от файла
        if (inputFile.getName().contains("ИИК")) {
            fileNameBuilder.append("_ИИК");
        } else if (inputFile.getName().contains("ИВКЭ")) {
            fileNameBuilder.append("_ИВКЭ");
        }

        // Добавляем год и месяц
        fileNameBuilder.append("_ПТО РРЭ ")
                .append(year)
                .append("_")
                .append(month.toUpperCase())
                .append(".xlsx");

        return fileNameBuilder.toString();
    }


    static int findColumnIndex(Sheet sheet, String columnNameStartWith, Integer headerRowIndex) {
        int rowIndex = headerRowIndex == null ? 0 : headerRowIndex;
        Row headerRow = sheet.getRow(rowIndex);

        if (headerRow == null) {
            throw new IllegalArgumentException(
                    String.format(
                            "Строка заголовков %d отсутствует на листе '%s'",
                            rowIndex,
                            sheet.getSheetName()
                    )
            );
        }

        for (Cell cell : headerRow) {
            if (cell == null) {
                continue;
            }

            String cellValue = cell.getStringCellValue();

            if (cellValue != null
                    && cellValue.trim().startsWith(columnNameStartWith)) {
                int colIndx = cell.getColumnIndex();
                return colIndx;
            }
        }
        return -1;
//        throw new IllegalArgumentException(
//                String.format(
//                        "Колонка, начинающаяся с '%s', не найдена на листе '%s' (строка заголовков: %d)",
//                        columnNameStartWith,
//                        sheet.getSheetName(),
//                        rowIndex
//                )
//        );

    }

    private static boolean isRowEmpty(Row row) {
        for (int i = row.getFirstCellNum(); i < row.getLastCellNum(); i++) {
            Cell cell = row.getCell(i);
            if (cell != null && cell.getCellType() != CellType.BLANK) {
                return false;
            }
        }
        return true;
    }

    private static boolean isCellEmpty(Cell cell) {  //проверяем строку на пустоту по второй ячейке, которая всегда заполнена
        return (cell == null || cell.getCellType() == CellType.BLANK || (cell.getCellType() == CellType.STRING
                && cell.getStringCellValue().trim().isEmpty()));
    }

    private static void createExcelFile(String outputFilePath, Row headerRow, List<Row> rows) throws IOException {
        boolean isHeader = true;
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             FileOutputStream fos = new FileOutputStream(outputFilePath)) {

            XSSFSheet sheet = workbook.createSheet("Разделенный");
            int rowCount = 0;

            // Копируем заголовок
            Row targetHeaderRow = sheet.createRow(rowCount++);
            copyRow(headerRow, targetHeaderRow, isHeader, null, null);
            isHeader = false;


            CellStyle simpleCellStyle = workbook.createCellStyle();
            Row sampleRow = rows.get(1);
            if (sampleRow != null && sampleRow.getCell(0) != null) {
                simpleCellStyle.cloneStyleFrom(sampleRow.getCell(0).getCellStyle());
            }
            CellStyle dateCellStyle = createDateCellStyle(workbook);


            // Копируем строки
            for (Row row : rows) {
                Row targetRow = sheet.createRow(rowCount++);
                copyRow(row, targetRow, isHeader, simpleCellStyle, dateCellStyle);
            }

            // Настройка ширины столбцов
            for (int i = 0; i < headerRow.getLastCellNum(); i++) {
                sheet.setColumnWidth(i, sheet.getColumnWidth(i));
            }

            adjustColumnWidths(sheet, sampleRow.getSheet());
            applyAutoFilterAndFreezeHeader(sheet);
            workbook.write(fos);
        }
    }

    private static void adjustColumnWidths(Sheet resultSheet, Sheet sourceSheet) {
        for (int i = 0; i < resultSheet.getRow(0).getLastCellNum(); i++) {
            resultSheet.setColumnWidth(i, sourceSheet.getColumnWidth(i));
        }
    }

    private static void applyAutoFilterAndFreezeHeader(Sheet workSheet) {
        int lastRowNum = workSheet.getLastRowNum();
        int lastColNum = workSheet.getRow(0).getLastCellNum();
        int firstColNum = 0;
        int firstRowNum = 0;
        CellRangeAddress cellRangeAddress = new CellRangeAddress(firstRowNum, lastRowNum - 1, firstColNum, lastColNum - 1);
        workSheet.setAutoFilter(cellRangeAddress);
        workSheet.createFreezePane(firstRowNum, firstRowNum + 1);
    }

    private static void copyRow(Row sourceRow, Row targetRow, boolean isHeader, CellStyle simpleCellStyle, CellStyle dateCellStyle) {
        Sheet resultSheet = targetRow.getSheet();
        Sheet sourceSheet = sourceRow.getSheet();

        for (int i = 0; i < sourceRow.getLastCellNum(); i++) {
            Cell sourceCell = sourceRow.getCell(i);
            Cell targetCell = targetRow.createCell(i);

            if (sourceCell != null) {
                switch (sourceCell.getCellType()) {
                    case STRING:
                        targetCell.setCellValue(sourceCell.getStringCellValue());
                        targetCell.setCellStyle(simpleCellStyle);
                        break;
                    case NUMERIC:
                        if (DateUtil.isCellDateFormatted(sourceCell)) {
                            targetCell.setCellValue(sourceCell.getDateCellValue()); // Копируем дату
                            targetCell.setCellStyle(dateCellStyle); // Применяем стиль для даты
                        } else {
                            targetCell.setCellValue(sourceCell.getNumericCellValue()); // Копируем число
                            targetCell.setCellStyle(simpleCellStyle);
                        }
                        break;
                    case BOOLEAN:
                        targetCell.setCellValue(sourceCell.getBooleanCellValue());
                        targetCell.setCellStyle(simpleCellStyle);
                        break;
                    case FORMULA:
                        targetCell.setCellFormula(sourceCell.getCellFormula());
                        targetCell.setCellStyle(simpleCellStyle);
                        break;
                    default:
                        break;
                }
                if (isHeader) {
                    CellStyle targetCellStyle = targetCell.getSheet().getWorkbook().createCellStyle();
                    targetCellStyle.cloneStyleFrom(sourceCell.getCellStyle());
                    targetCell.setCellStyle(targetCellStyle);
                    resultSheet.setColumnWidth(i, sourceSheet.getColumnWidth(i));
                }
            }
        }
    }

    private static CellStyle createDateCellStyle(Workbook resultWorkbook) {
        CellStyle dateCellStyle = resultWorkbook.createCellStyle();
        DataFormat dateFormat = resultWorkbook.createDataFormat(); // Формат даты
        dateCellStyle.setDataFormat(dateFormat.getFormat("dd.MM.YYYY"));
        dateCellStyle.setAlignment(HorizontalAlignment.LEFT);
        dateCellStyle.setBorderBottom(BorderStyle.THIN);
        return dateCellStyle;
    }

    private static String extractMonthFromFileName(String fileName) {
        logger.debug("Извлечение месяца из имени файла '{}'", fileName);
        Pattern pattern = Pattern.compile("(январ[ья]|феврал[ья]|март[а]?|апрел[ья]|ма[йя]|июн[ья]?|июл[ья]?|август[а]?|сентябр[ья]|октябр[ья]|ноябр[ья]|декабр[ья])", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(fileName.toLowerCase());
        return matcher.find() ? matcher.group(1) : ""; // Возвращаем найденный месяц
    }


    private static String extractYearFromFileName(String fileName) {
        logger.debug("Извлечение года из имени файла '{}'", fileName);
        Pattern pattern = Pattern.compile("(?<=\\b|_|\\s)\\d{4}(?=\\b|_|\\s)"); // Ищем 4-значное число с гибкими границами
        Matcher matcher = pattern.matcher(fileName);
        // Находим первое совпадение
        return matcher.find() ? matcher.group() : ""; // Возвращаем найденный месяц
    }
}
