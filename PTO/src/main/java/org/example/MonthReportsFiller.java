package org.example;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

import static org.example.ExcelSplitter.findColumnIndex;
import static org.example.UpgradedDaysDataFiller.*;

public class MonthReportsFiller {
    private static final LocalDate today = LocalDate.now();
    private static final DateTimeFormatter DATE_FORMATTER_DDMMYYYY = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter DATE_FORMATTER_MM = DateTimeFormatter.ofPattern("MM");
    private static final DateTimeFormatter DATE_FORMATTER_YYYY = DateTimeFormatter.ofPattern("yyyy");
    private static final DateTimeFormatter DATE_FORMATTER_DDMMMYYYY = DateTimeFormatter.ofPattern("dd MMMM yyyy");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");
    private static final String DATE_COLUMN = "Дата регистрации";
    private static final String EEL = "Линейный отдел";
    private static final String ZHD_STATION = "Железнодорожная станция";
    private static final String SUBSTATION = "ТП/КТП";
    private static final String METERING_POINT = "Точка учёта";
    private static final String METERING_POINT_MOUNT_DATE = "Дата монтажа ТУ";
    private static final String FAULT_MANIFESTATION = "Проявление неисправности";
    private static final String FAULT_REASON = "Причина неисправности";
    private static final String INFORMER_FIO = "ФИО информатора";
    private static final String IMPLEMENTOR_COMMENTS = "Комментарии от бригады или НТЭЛ";
    private static final String MONTH_AD_AZ_TEMPLATE_XLSX = "d:\\Downloads\\пто\\month_reports\\templates\\month_ad_az_template.xlsx";

    public static final Map<String, String> PERSONAL = Map.of(
            "ЭЭЛ-1", "Баяскин Д.Н._ведущий инженер отдела АСКУЭ ООО \"Проект №7\"_Щербак В.Н._начальник НТЭЛ-1",
            "НЭЭЛ-1", "Сороковых А.Е._начальник отдела АСКУЭ ООО\"Проект №7\"_Щербак В.Н._начальник НТЭЛ-1",
            "НЭЭЛ-1.1", "Сороковых А.Е._начальник отдела АСКУЭ ООО \"Проект №7\"_Щербак В.Н._начальник НТЭЛ-1",
            "ЭЭЛ-2", "Брусенин В.В._ведущий инженер отдела АСКУЭ ООО \"Проект №7\"_Макаров А.Ю._начальник НТЭЛ-2",
            "ЭЭЛ-2.1", "Сороковых А.Е._начальник отдела АСКУЭ ООО\"Проект №7\"_Бадажкова Н.Ю._начальник НТЭЛ-2.1",
            "ЭЭЛ-3", "Грицына В.Г._ведущий инженер отдела АСКУЭ ООО \"Проект №7\"_Тараканов С.В._начальник НТЭЛ-3",
            "ЭЭЛ-3.1", "Стрекалов О.Ю._инженер-электрик отдела АСКУЭ ООО \"Проект №7\"_Пивненко Д.А._начальник НТЭЛ-3.1",
            "ЭЭЛ-3.2", "Сальников С.И._инженер-электрик отдела АСКУЭ ООО \"Проект №7\"_Монташева С.А._начальник НТЭЛ-3.2",
            "ЭЭЛ-3.3", "Попов А.В._ведущий инженер отдела АСКУЭ ООО \"Проект № 7\"_Иванова В.П._начальник НТЭЛ-3.3",
            "ЭЭЛ-4", "Козлов В.С._электромонтажник отдела АСКУЭ ООО \"Проект №7\"_Столяров С.В._начальник НТЭЛ-4"
    );
    public static final List<String> IIK_WORKS = List.of(
            "Осмотр и проверка целостности оборудования_Выполнено_-",
            "Осмотр вторичных кабелей цепей учета_Выполнено_-",
            "Осмотр питающих концентраторы цепей напряжения_Выполнено_-",
            "Проверка соединения заземлителей с заземляемыми элементами, в том числе с естественными заземлителями, протяжка болтовых соединений (при необходимости)_Выполнено_-",
            "Доставка специалистов и оборудования до места проведения работ_Выполнено_-",
            "Транспортировка до места производства плановых работ_Выполнено_-",
            "Оформление допуска к работе, получение инструктажа и подготовка рабочего места_Выполнено_-",
            "Проверка работоспособности счетчиков электроэнергии (наличие внешней индикации, проверка надежности и правильности соединений и подключений электросчетчика к измерительным цепям, определение правильности фазировки, корректность показаний в разных режимах)_Выполнено_-",
            "Контроль данных о потреблении электроэнергии на приборах учета: сравнение данных со счетчиков с данными из базы данных RDM АСКУЭ РРЭ ОАО «РЖД»_Выполнено_-",
            "Сверка параметров и характеристик установленного на ТП оборудования с НСИ АСКУЭ РРЭ на предмет соответствия (корректировка при необходимости)_Выполнено_-",
            "Замер сопротивления изоляции кабелей вторичных цепей_-_-",
            "Проверка целостности мастических печатей, голографических наклеек, пломб, бирок на оборудовании и кабелях с указанием маркировки и обозначений_Выполнено_-",
            "Оформление отчета о выполнении графика ПТО_Выполнено_-",
            "Транспортировка до места производства плановых работ_Выполнено_-",
            "Оформление допуска к работе, получение инструктажа и подготовка рабочего места_Выполнено_-",
            "Оформление отчета о выполнении графика ПТО_Выполнено_-"
    );

    public static final List<String> IVKE_WORKS = List.of(
            "Осмотр и проверка целостности оборудования_Выполнено_-",
            "Осмотр вторичных кабелей цепей учета_Выполнено_-",
            "Проверка условий технической эксплуатации оборудования ИВКЭ_Выполнено_-",
            "Сверка состава оборудования с эксплуатационной документации_Выполнено_-",
            "Проверка работоспособности концентраторов данных._Выполнено_-",
            "Проверка клемм концентраторов на предмет отсутствия на них нагара, следов оплавления и надежности крепления проводов, протяжка клемм_Выполнено_-",
            "Проверка уровня сигнала GSM/GPRS модема. Корректировка положения антенны, замена sim-карты (при необходимости или по требованию балансадержателя)_-_-",
            "Замер сопротивления изоляции питающих кабелей оборудования (при необходимости или согласно местным действующим нормативным документам) с составлением протоколов._-_-",
            "Замер уровня PLC сигнала, составление акта о выполнении работ_Выполнено_-",
            "Проверка системных параметров (конфигурации) концентраторов_Выполнено_-",
            "Осмотр питающих концентраторы цепей напряжения_Выполнено_-",
            "Проверка соединения заземлителей с заземляемыми элементами, в том числе с естественными заземлителями, протяжка болтовых соединений (при необходимости)_-_-",
            "Доставка специалистов и оборудования до места производства работ_Выполнено_-",
            "Транспортировка до места производства плановых работ_Выполнено_-",
            "Оформление допуска к работе, получение инструктажа и подготовка рабочего места_Выполнено_-",
            "Оформление отчета о выполнении графика ПТО_Выполнено_-"
    );

    public static final List<String> IVK_WORKS = List.of(
            "Ежедневно:",
            "Анализ журналов событий УСПД на предмет наличия критических событий_Выполнено_-",
            "Выполнение резервного копирования конфигураций_Выполнено_-",
            "Мониторинг состояния НСИ_Выполнено_-",
            "Мониторинг системы обеспечения единого времени_Выполнено_-",
            "Мониторинг и проверка полноты поступления и достоверности данных с приборов учета в ИВК АИИС КУЭ уровня ОАО «РЖД»_Выполнено_-",
            "Сверка состава оборудования с эксплуатационной документацией и НСИ_Выполнено_-",
            "Проверка параметров опроса приборов учета_Выполнено_-",
            "Еженедельно:",
            "Анализ журналов событий УСПД на предмет наличия критических событий_Выполнено_-",
            "Проверка глубины хранения профиля нагрузки_Выполнено_-",
            "Ежемесячно:",
            "Проверка индикации оборудования на предмет наличия сигнальных сообщений._Выполнено_-",
            "Анализ статистики отказов._Выполнено_-",
            "Оформление журнала учета работ по ПТО АИИС КУЭ (Приложение № 2 к техническому заданию)._Выполнено_-",
            "Оформление отчета по форме Приложения № 7 к техническому заданию_Выполнено_-",
            "Ежеквартально:",
            "Внешний осмотр и очистка серверного оборудования_-_-",
            "Анализ производительности._-_-",
            "Проверка состояния ИБП (проверка индикации, тестирования АКБ)_-_-",
            "Проверка состояния прошивки УСПД, обновление прошивки (при наличии обновлений)._-_-"
    );

    public static final List<String> RRE_FAILURE_STATISTICS_LIST = List.of(
            "ПТК ИВК АИИС КУЭ ОАО «РЖД», в том числе:",
            "   накопители HDD",
            "   оперативная память",
            "   вентилятор охлаждения",
            "   блок питания",
            "   источник бесперебойного питания",
            "ИВКЭ (УСПД трансформаторной подстанции):",
            "   счётчик 1ф",
            "   счётчик 3ф",
            "   счётчик 3фт",
            "   трансформатор тока",
            "   шлюз-концентратор",
            "   модем",
            "   антенна",
            "   блок питания",
            "   автоматические выключатели",
            "   реле"
    );

    public static final List<String> ORE_FAILURE_STATISTICS_LIST = List.of(
            "ПТК ИВК АИИС КУЭ ОАО «РЖД», в том числе:",
            "   накопители HDD",
            "   оперативная память",
            "   вентилятор охлаждения",
            "   блок питания",
            "   источник бесперебойного питания",
            "ИВКЭ (УСПД трансформаторной подстанции):",
            "   cчетчик EA",
            "   cчетчик A18xx",
            "   cчетчик типа СЭТ",
            "   шлюз-концентратор",
            "   модем",
            "   антенна",
            "   блок питания",
            "   автоматические выключатели",
            "   реле"
    );

    public static final List<String> IVK_LIST = List.of(
            "Новосибирск_1",
            "Новосибирск_2",
            "Новосибирск_3",
            "Алтай",
            "Кемерово",
            "Новокузнецк",
            "Томск-Тайга",
            "Омск_1",
            "Омск_2"
    );

    static Set<String> configurationChanges = Set.of("подана заявка на корректировку НСИ", "замен");

    private static final Logger logger = LoggerFactory.getLogger(MonthReportsFiller.class);

    private static int iReportRows;
    private static int actCounter;
    private static int reportCount;


    private static final Map<String, String> echelonProductionDateByNumber = new HashMap<>();
    private static boolean isReportsHeaderSet = false;
    private static boolean isIik = false;
    private static boolean isOre;

    private static final YearMonth REPORT_PERIOD = YearMonth.of(2026, 11);
    private static final String REPORT_MONTH_IN_RUSSIAN = REPORT_PERIOD.format(DateTimeFormatter.ofPattern("LLLL", Locale.forLanguageTag("ru-RU"))).toUpperCase();
    private static final String AD_AZ_PATH_PREFIX = "d:\\YandexDisk\\Отчеты ПТО АСКУЭ\\РРЭ\\" + PRESENT_YEAR + "\\" + REPORT_MONTH_IN_RUSSIAN + "\\АД-АЗ\\";

    static int reportRows = 0;
    private static CellStyle commonCellStyle;
    private static XSSFSheet ofLogSheet;
    private static XSSFSheet defectionDbSheet;
    private static XSSFSheet iReportSheet;

    private static XSSFSheet configChangesReport;
    private static int ofLogSheetInsertPosition;
    private static int iReportSheetInsertPosition;
    private static int configReportInsertPosition;
    private static int ptoReportInsertPosition;

    public static void main(String[] args) throws IOException {

        String monthReportTemplatePath = "d:\\Downloads\\пто\\month_reports\\templates\\month_report_template.xlsx";
        String oZhDataPath = "d:\\YandexDisk\\ПТО РРЭ РЖД\\План ОТО\\ОЖ.xlsx";
        String dbDefectionPath = "d:\\YandexDisk\\ПТО РРЭ РЖД\\ДЕФЕКТАЦИЯ\\БД-Дефектация.xlsx";
        String outputDbDefectionPath = "d:\\YandexDisk\\ПТО РРЭ РЖД\\ДЕФЕКТАЦИЯ\\БД-Дефектация2.xlsx";
        String productRangePath = "d:\\YandexDisk\\ПТО РРЭ РЖД\\ДЕФЕКТАЦИЯ\\Номенклатура KNUM(EM).xlsx";
        String adAzPathPrefix = "d:\\YandexDisk\\Отчеты ПТО АСКУЭ\\РРЭ\\" + PRESENT_YEAR + "\\" + REPORT_MONTH_IN_RUSSIAN.toLowerCase() + "\\АД-АЗ\\";

        String outputFilePathRreReport = "d:\\Downloads\\пто\\month_reports\\" + REPORT_MONTH_IN_RUSSIAN + "\\filled_month_report_rre.xlsx";
        String outputFilePathOreReport = "d:\\Downloads\\пто\\month_reports\\" + REPORT_MONTH_IN_RUSSIAN + "\\filled_month_report_ore.xlsx";
//        String output FilePathOfogIr = "d:\\Downloads\\filled_inspection_report.xlsx";
        String outputFilePathAdAz = adAzPathPrefix + /*adAzFileName +*/ ".xlsx";
        String pdfFilePathOFlog = "d:\\Downloads\\пто\\month_reports\\templates\\ОФОЖ.pdf";       // Результирующий файл PDF
        String pdfFilePathIReport = "d:\\Downloads\\пто\\month_reports\\templates\\Акт осмотра.pdf";       // Результирующий файл PDF

        fillEchelonProductionDateByNumber(productRangePath);
//        int reportRows = 0;

        // Открываем файл-шаблон
        try (FileInputStream dataFis = new FileInputStream(oZhDataPath);
             FileInputStream dbDefectionFis = new FileInputStream(dbDefectionPath);
             FileInputStream monthReportFis = new FileInputStream(monthReportTemplatePath);
             FileInputStream monthReportFisRre = new FileInputStream(monthReportTemplatePath);
             FileInputStream monthReportConfChangesFis = new FileInputStream(monthReportTemplatePath);
             XSSFWorkbook dataWorkbook = new XSSFWorkbook(dataFis);
             XSSFWorkbook dbDefectionDataWorkbook = new XSSFWorkbook(dbDefectionFis);
             XSSFWorkbook monthReportWorkbookOre = new XSSFWorkbook(monthReportFis);
             XSSFWorkbook monthReportWorkbookRre = new XSSFWorkbook(monthReportFisRre);
             XSSFWorkbook monthReportConfigChangesWorkbook = new XSSFWorkbook(monthReportConfChangesFis);
        ) {


            // Получаем нужный лист книги
            defectionDbSheet = dbDefectionDataWorkbook.getSheet("БД");
            XSSFSheet dataSheetRre = dataWorkbook.getSheet("РРЭ");
            XSSFSheet dataSheetOre = dataWorkbook.getSheet("ОРЭ");

            setReportSources(monthReportWorkbookOre, dataSheetOre);
            setReportSources(monthReportWorkbookRre, dataSheetRre);

            // Сохраняем новый файл
            checkOrCreateDir(" d:\\Downloads\\пто\\month_reports\\" + REPORT_MONTH_IN_RUSSIAN);
            try (FileOutputStream fos = new FileOutputStream(outputFilePathOreReport)) {
                monthReportWorkbookOre.write(fos);
            }
            try (FileOutputStream fos = new FileOutputStream(outputFilePathRreReport)) {
                monthReportWorkbookRre.write(fos);
            }
            try (FileOutputStream fos = new FileOutputStream(outputDbDefectionPath)) {
                dbDefectionDataWorkbook.write(fos);
            }

            System.out.println("Данные успешно добавлены и сохранены в файл: " + outputFilePathOreReport);
            System.out.println("Данные успешно добавлены и сохранены в файл: " + outputFilePathRreReport);
            System.out.println("Данные успешно добавлены и сохранены в файл: " + outputDbDefectionPath);

//                PdfWriter pdfWriter1 = new PdfWriter(pdfFilePathOFlog);
//                PdfWriter pdfWriter2 = new PdfWriter(pdfFilePathIReport);
//
//                Document document = new Document(new com.itextpdf.kernel.pdf.PdfDocument(pdfWriter1));

//TODO: доделать преобразование в pdf
            // Создаем таблицу PDF
// Берем первый лист из Excel
//                  int numberOfColumns = ofLogSheet.getRow(0).getLastCellNum();

//                Table table = new Table(numberOfColumns);
//                XSSFTable table = new XSSFTable (numberOfColumns);
//
//                // Добавляем таблицу в PDF документ
//                document.add(table);

//                    System.out.println("Excel файл успешно преобразован в PDF: " + pdfFilePathOFlog);

//            monthReportWorkbook.close(); // Закрываем Workbook
        } catch (IOException e) {
            logger.error("Ошибка при работе с данными файла: {}", e.getMessage());
            e.printStackTrace();
        }
    }
//    }catch(
//    IOException e)
//
//    {
//        logger.error("Ошибка при работе с данными файла: {}", e.getMessage());
//        e.printStackTrace();
//    }
//} catch(
//FileNotFoundException e){
//        logger.
//
//error("Файл не найден: {}",e.getMessage());
//        }catch(
//IOException e){
//        logger.
//
//error("Ошибка чтения/записи файла: {}",e.getMessage());
//        e.
//
//printStackTrace();
//
//        }
//    }


    private static void setReportSources(
            XSSFWorkbook workbook,
            XSSFSheet dataSheet
    ) {
        isOre = "ОРЭ".equals(dataSheet.getSheetName());
        iReportSheet = workbook.getSheet("Акт осмотра ИИК-ИВКЭ");
        ofLogSheet = workbook.getSheet("ОФОЖ");
        configChangesReport = workbook.getSheet("ПТК");
        XSSFSheet ptoSheet = workbook.getSheet("ПТО");
        XSSFSheet failureStatisticsSheet = workbook.getSheet("Статистика отказов");

        if (iReportSheet == null || ofLogSheet == null) {
            throw new IllegalArgumentException(
                    "В шаблоне отсутствует необходимый лист отчета"
            );
        }

        commonCellStyle = createCommonCellStyle(ofLogSheet);
        ofLogSheetInsertPosition = 7;
        iReportSheetInsertPosition = 7;
        configReportInsertPosition = 7;
        ptoReportInsertPosition = 7;
        reportRows = 0;
        actCounter = 0;
//        isReportsHeaderSet = false;
        reportsFilling(dataSheet);
        otherReportsFilling(ptoSheet, failureStatisticsSheet);
    }

    private static void otherReportsFilling(XSSFSheet ptoSheet, XSSFSheet failureStatisticsSheet) {
        ptoReportFilling(ptoSheet);
        failureStatisticsReportFilling(failureStatisticsSheet);
    }

    private static void failureStatisticsReportFilling(XSSFSheet failureStatisticsSheet) {
        fillPtoReport(isOre ? ORE_FAILURE_STATISTICS_LIST : RRE_FAILURE_STATISTICS_LIST, failureStatisticsSheet, 11, true);
    }

    private static void ptoReportFilling(XSSFSheet ptoSheet) {
        Workbook wb = ptoSheet.getWorkbook();
        int templateIndex = wb.getSheetIndex("ПТО");
        if (isOre) {
            for (String ivk : IVK_LIST) {
                XSSFSheet reportSheet = ptoSheet.getWorkbook().cloneSheet(templateIndex, "ПТО " + ivk);
                fillPtoReport(IVK_WORKS, reportSheet, 7, false);
//                logger.info("Имя листа в методе ptoReportFilling(): {}", newPtoSheet.getSheetName());
            }
        } else {
            XSSFSheet iikSheet = ptoSheet.getWorkbook().cloneSheet(templateIndex, "ПТО ИИК");
            fillPtoReport(IIK_WORKS, iikSheet, 7, false);

            XSSFSheet ivkeSheet = ptoSheet.getWorkbook().cloneSheet(templateIndex, "ПТО ИВКЭ");
            fillPtoReport(IVKE_WORKS, ivkeSheet, 7, false);
//                logger.info("Имя листа в методе ptoReportFilling(): {}", iikSheet.getSheetName());
        }
        reportCount = 0;
        isIik = false;
        wb.removeSheetAt(wb.getSheetIndex("ПТО"));
    }

    private static void fillPtoReport(List<String> workList, XSSFSheet reportSheet, int reportInsertPosition, boolean isStatisticsReport) {
//        logger.info("Имя листа в методе fillPtoReport(): {}", reportSheet.getSheetName());
        if (!isReportsHeaderSet) setReportsHeader(reportSheet);
        Workbook wb = reportSheet.getWorkbook();

        CellStyle leftStyle = wb.createCellStyle();
        leftStyle.cloneStyleFrom(commonCellStyle);
        leftStyle.setWrapText(true);

        CellStyle centerStyle = wb.createCellStyle();
        centerStyle.cloneStyleFrom(commonCellStyle);
        centerStyle.setAlignment(HorizontalAlignment.CENTER);
        centerStyle.setWrapText(true);

        CellStyle boldStyle = createBoldStyle(wb, commonCellStyle);
        boldStyle.setWrapText(true);
        int counter = 0;

        // Сдвигаем существующие строки один раз
        int rowsToInsert = workList.size();
        int lastRow = reportSheet.getLastRowNum();

        if (lastRow >= reportInsertPosition) {
            reportSheet.shiftRows(
                    reportInsertPosition,
                    lastRow,
                    rowsToInsert
            );
        }
        boolean isQuarterMonth = REPORT_PERIOD.getMonthValue() % 3 == 0;

        for (int i = 0; i < workList.size(); i++) {
            String[] strings = workList.get(i).split("_", -1);
            boolean isSectionHeader = isSectionHeader(strings);

            Row lastReportRow = reportSheet.createRow(reportInsertPosition + i);

            for (int j = 0; j < strings.length; j++) {

                int columnIndex = isStatisticsReport
                        ? j
                        : j + 1;

                Cell c = lastReportRow.createCell(columnIndex);
                if ((isQuarterMonth && j == 1 && !isSectionHeader)) {
                    c.setCellValue("Выполнено");
                } else {
                    c.setCellValue(strings[j]);
                }
                if (isSectionHeader) {
                    c.setCellStyle(boldStyle);
                    c.getCellStyle().setWrapText(true);
                } else {
                    c.setCellStyle(
                            j > 0 ? centerStyle : leftStyle);
                }
            }
            if (!isStatisticsReport) {
                Cell c = lastReportRow.createCell(0);
                if (isSectionHeader) {
                    counter = 0;
                } else {
                    c.setCellValue(++counter);
                    c.setCellStyle(leftStyle);
                }
            }
        }

        reportSheet.setFitToPage(true);
        isReportsHeaderSet = false;
    }


    private static void reportsFilling(XSSFSheet dataSheet) {
        if (!isReportsHeaderSet) {
            setReportsHeader(iReportSheet);
            setReportsHeader(configChangesReport);
        }
        for (Row row : dataSheet) {
            Cell faultReasonCell = row.getCell(findColumnIndex(dataSheet, FAULT_REASON, 0));


            // Проверяем, является ли ячейка датой
            LocalDate localDate = readDate(row.getCell(findColumnIndex(dataSheet, DATE_COLUMN, 0)));

            // Получаем значение даты
//                            Date cellDate = dateCell.getDateCellValue();
//                            LocalDate localDate = cellDate.toInstant()
//                                    .atZone(ZoneId.systemDefault())
//                                    .toLocalDate();

            if (!isReportDate(localDate))
                continue;
            // Копируем строку в целевой лист
            if (faultReasonCell != null && faultReasonCell.getCellType() == CellType.STRING && !faultReasonCell.getStringCellValue().trim().isEmpty()) {
                String faultReason = faultReasonCell.getStringCellValue().trim()
                        .replace("\u00A0", "")
                        .replaceAll("\\s+", " "); // Убираем неразрывные пробелы и лишние пробелы
                addReportsRow(faultReason, row, localDate);

                if (isConfigurationChanged(faultReason))
                    fillConfChangeReportRow(row, localDate, faultReason);

                if (isEquipmentReplacement(faultReason))
                    doChangingEquipmentProcedure(row, localDate, faultReason);
            }
        }
        isReportsHeaderSet = false;
        logger.info("Совпавших строк в отчете {}: {}.", dataSheet.getSheetName(), reportRows);
    }

    private static void fillConfChangeReportRow(Row row, LocalDate localDate, String faultReason) {
        Sheet sheet = row.getSheet();
        String changesDescription = getCellStringValue(row.getCell(findColumnIndex(row.getSheet(), IMPLEMENTOR_COMMENTS, 0)));

//        if (!isReportsHeaderSet) setReportsHeader(iReportSheet);

        configChangesReport.shiftRows(configReportInsertPosition, configChangesReport.getLastRowNum(), 1);

        Row lastReportRow = configChangesReport.createRow(configReportInsertPosition++);

        lastReportRow.createCell(0).setCellValue(isOre ? getCellStringValue(
                row.getCell(findColumnIndex(sheet, "ТП/КТП", 0))) + " " + concatRowsDataOre(row) : concatRowsDataRre(row));
        lastReportRow.createCell(1).setCellValue(localDate.format(DATE_FORMATTER_DDMMYYYY));
        lastReportRow.createCell(2).setCellValue(faultReason);
        lastReportRow.createCell(3).setCellValue(changesDescription.substring(changesDescription.indexOf("-") + 1).trim());
        for (Cell c : lastReportRow) {
            c.setCellStyle(commonCellStyle);
        }
//        isReportsHeaderSet = false;
    }

    private static boolean isSectionHeader(String[] values) {

        if (values.length == 0 || !values[0].endsWith(":")) {
            return false;
        }

        for (int i = 1; i < values.length; i++) {
            if (!values[i].isEmpty()) {
                return false;
            }
        }

        return true;
    }

    private static boolean isReportDate(LocalDate date) {
        return date != null
                && YearMonth.from(date).equals(REPORT_PERIOD);
    }


    private static LocalDate readDate(Cell cell) {
        if (cell == null
                || cell.getCellType() != CellType.NUMERIC
                || !DateUtil.isCellDateFormatted(cell)) {
            return null;
        }

        return cell.getLocalDateTimeCellValue().toLocalDate();
    }

    private static boolean isEquipmentReplacement(String faultReason) {
        return faultReason.toLowerCase(Locale.ROOT)
                .contains("замен");
    }

    private static boolean isConfigurationChanged(String faultReason) {
        return faultReason != null
                && configurationChanges.stream()
                .anyMatch(change -> faultReason.toLowerCase(Locale.ROOT)
                        .contains(change.toLowerCase(Locale.ROOT)));
    }

    private static void addReportsRow(String faultReason, Row row, LocalDate localDate) {

        reportRows++;
        if (row.getSheet().getSheetName().equals("РРЭ") && faultReason.contains("Уточнение реквизитов ТУ (подана заявка на корректировку НСИ)")) {
            copyRowData(row, iReportSheet, iReportSheetInsertPosition++, false);
        } else {
            copyRowData(row, ofLogSheet, ofLogSheetInsertPosition++, true);
        }
    }


    private static void doChangingEquipmentProcedure(Row row, LocalDate localDate, String faultReason) {
        String dbDefectionRowDataString = createDbDefectionRowDataStringRre(row, localDate, faultReason);
        addFaultStatisticsReportData(dbDefectionRowDataString);
        fillBdDefection(dbDefectionRowDataString, defectionDbSheet);        // заполнение БД дефектации
        createDefectionAct(dbDefectionRowDataString); // создание актов дефектации
    }


    private static void createDefectionAct(String defectionDbRowData) {

        try (FileInputStream templateFis = new FileInputStream(MONTH_AD_AZ_TEMPLATE_XLSX);
             XSSFWorkbook actsTemplateWorkbook = new XSSFWorkbook(templateFis)) {
            Sheet actSheet = actsTemplateWorkbook.getSheet("АД-АЗ");
            String[] data = defectionDbRowData.split("_");
            String[] personalData = PERSONAL.get(data[25]).split("_");
            String adAzPath = AD_AZ_PATH_PREFIX + data[21] + " " + personalData[0] + ".xlsx";
            actSheet.getRow(6).getCell(3).setCellValue(data[21]);
            actSheet.getRow(6).getCell(18).setCellValue(data[21]);
            actSheet.getRow(6).getCell(7).setCellValue(data[1]);
            actSheet.getRow(6).getCell(22).setCellValue(data[1]);
            actSheet.getRow(8).getCell(7).setCellValue("АИИС КУЭ " + data[0].substring(0, 3) + " ОАО «РЖД»");
            actSheet.getRow(7).getCell(19).setCellValue("АИИС КУЭ " + data[0].substring(0, 3) + " ОАО «РЖД»");
            actSheet.getRow(10).getCell(16).setCellValue(data[3]);
            actSheet.getRow(11).getCell(1).setCellValue(personalData[1] + " " + personalData[0]);
            actSheet.getRow(13).getCell(16).setCellValue(data[4]);
            actSheet.getRow(14).getCell(1).setCellValue(personalData[3] + " " + personalData[2]);
            actSheet.getRow(17).getCell(5).setCellValue(data[4]);
            actSheet.getRow(18).getCell(5).setCellValue(data[5]);
            actSheet.getRow(19).getCell(7).setCellValue(data[6]);
            actSheet.getRow(19).getCell(17).setCellValue(data[5] + " " + data[6]);
            actSheet.getRow(19).getCell(29).setCellValue(data[28]); // Количество
            if (data[32].trim().equals("кВтч") || data[32].trim().equals("-")) {
                actSheet.getRow(20).getCell(17).setCellValue("");
            } else {
                actSheet.getRow(20).getCell(17).setCellValue("Конечные показания: " + data[32]);
            }//Конечные показания:
            actSheet.getRow(20).getCell(7).setCellValue(data[7]);
            actSheet.getRow(21).getCell(7).setCellValue(data[9]);
            actSheet.getRow(22).getCell(7).setCellValue(data[10]);
            actSheet.getRow(23).getCell(7).setCellValue(data[8]);
            actSheet.getRow(24).getCell(9).setCellValue(data[14]); // Гарантийное/ Постгарантийное обслуживание
            actSheet.getRow(25).getCell(7).setCellValue(data[12]); // комплектность
            actSheet.getRow(26).getCell(7).setCellValue(data[3]); // Место установки (ТП, фидер, ИВК и т.д.):
            actSheet.getRow(27).getCell(9).setCellValue(data[11]); // В составе функционального узла
            actSheet.getRow(27).getCell(17).setCellValue(data[26] + " " + data[27]); // Наименование и серийный номер оборудования
            actSheet.getRow(27).getCell(29).setCellValue(data[28]); // Количество
            if (data[33].trim().equals("кВтч") || data[33].trim().equals("-")) {
                actSheet.getRow(28).getCell(17).setCellValue("");
            } else {
                actSheet.getRow(28).getCell(17).setCellValue("Начальные показания: " + data[33]); // Начальные показания:
            }
            actSheet.getRow(29).getCell(7).setCellValue(data[17]); // Основание для составления акта
            actSheet.getRow(30).getCell(7).setCellValue(data[13]); // Прилагаемые материалы
            actSheet.getRow(31).getCell(4).setCellValue(data[19]); // Выводы
            actSheet.getRow(31).getCell(16).setCellValue(personalData[3] + ", " + personalData[2]); // Заказчик
            actSheet.getRow(33).getCell(4).setCellValue(data[15]); // Случай отказа
            actSheet.getRow(37).getCell(1).setCellValue(personalData[3]); // Заказчик
            actSheet.getRow(37).getCell(16).setCellValue(personalData[3]); // Заказчик
            actSheet.getRow(37).getCell(10).setCellValue(personalData[1]); // Исполнитель
            actSheet.getRow(37).getCell(25).setCellValue(personalData[1]); // Исполнитель
            actSheet.getRow(39).getCell(13).setCellValue("/ " + personalData[0]); // Исполнитель ФИО
            actSheet.getRow(39).getCell(28).setCellValue("/ " + personalData[0]); // Исполнитель ФИО
            actSheet.getRow(39).getCell(4).setCellValue("/ " + personalData[2]); // Заказчик ФИО
            actSheet.getRow(39).getCell(19).setCellValue("/ " + personalData[2]); // Заказчик ФИО

            checkOrCreateDir(AD_AZ_PATH_PREFIX);

            try (FileOutputStream fos = new FileOutputStream(adAzPath)) {
                actsTemplateWorkbook.write(fos);
            }
        } catch (IOException e) {
            logger.error("Ошибка при работе с данными файла: {}", e.getMessage());
            e.printStackTrace();
        }
    }

    private static void checkOrCreateDir(String adAzPath) throws IOException {
        File directory = new File(adAzPath);
        if (!directory.exists()) {
            directory.mkdirs();
        }
    }

    private static void fillEchelonProductionDateByNumber(String productRangePath) {
        try (FileInputStream prodRangeFis = new FileInputStream(productRangePath);
             XSSFWorkbook prodRangeWorkbook = new XSSFWorkbook(prodRangeFis)) {
            XSSFSheet prodRangeSheet = prodRangeWorkbook.getSheet("Свод");
            for (Row currentRow : prodRangeSheet) {
                echelonProductionDateByNumber.put(getCellStringValue(currentRow.getCell(1)),
                        getCellStringValue(currentRow.getCell(3)) + "_" +
                                getCellStringValue(currentRow.getCell(0)) + "_" +
                                getCellStringValue(currentRow.getCell(2)));
            }
        } catch (
                FileNotFoundException e) {
            logger.error("Файл не найден: {}", e.getMessage());
        } catch (IOException e) {
            logger.error("Ошибка чтения/записи файла: {}", e.getMessage());
            e.printStackTrace();
        }
    }

    private static void addFaultStatisticsReportData(String dbDefectionRowDataString) {
        String[] data = dbDefectionRowDataString.split("_", -1);
        Map<String, Map<String, Integer>> faults = new HashMap<>();
//        faults.put(data[5] + " " + data[6], )
    }

    public static final Map<String, List<String>> EQUIPMENT_TYPES = Map.ofEntries(
            Map.entry("счётчик 1ф", List.of("KNUM-1021", "EM-1021")),
            Map.entry("счётчик 3ф", List.of("KNUM-1023", "EM-1023")),
            Map.entry("счётчик 3фт", List.of("KNUM-2023", "EM-2023")),

            Map.entry("Концентратор", List.of("78704")),

            Map.entry("счётчик EA", List.of("EA02RAL-P1B-3",
                    "EA02RAL-P3B-4",
                    "EA02RALX-P3B-4",
                    "EA02RL-P1B-3",
                    "EA02RL-P2B-4",
                    "EA05RAL-B-3",
                    "EA05RAL-B-4",
                    "EA05RAL-P1B-3",
                    "EA05RAL-P1B-4",
                    "EA05RL-B-3",
                    "EA05RL-P1B-3",
                    "EA05RL-P1B-4",
                    "EA05RL-P2B-3")),

            Map.entry("cчетчик A18xx", List.of("A1802RАLQ-P4GB-DW-4",
                    "A1802RAL-P4G-DW-3",
                    "A1802RALXQ-P4GB-DW-4",
                    "A1802RAL-P4GB-DW-4",
                    "A1802RL-P4G-DW-3",
                    "A1805RAL-P4GB-DW-4",
                    "A1805RAL-P4GB-DW-3",
                    "A1805RALXQ-P4GB-DW-4",
                    "A1805RALQ-P4GB-DW-4",
                    "A1805RL-P4G-DW-4"
            )),
            Map.entry("cчетчик типа СЭТ", List.of("СЭТ-4ТМ.03",
                    "СЭТ-4ТМ.03.04",
                    "СЭТ-4ТМ.03.01",
                    "СЭТ-4ТМ.03М",
                    "СЭТ-4ТМ.03М.01",
                    "СЭТ-4ТМ.03М.03М"
            )),

            Map.entry("шлюз-концентратор", List.of("ШК-Горизонт")),
            Map.entry("модем", List.of("ETM9300-1", "ETM9350-1"))
    );
    private static final Map<String, String> EQUIPMENT_TYPE = Map.of(
            "концентратор", "Концентратор",
            "счетчик", "Электросчётчик",
            "РП", "Реле промежуточное",
            "промежуточное реле", "Реле промежуточное",
            "реле напряжения", "Реле контроля трехфазного напряжения",
            "блок питания", "Резервированный источник электропитания ШКИ",
            "ШКИ", "ШК-Горизонт",
            "шлюз-концентратор", "ШК-Горизонт",
            "РКН", "Реле контроля трехфазного напряжения",
            "трансформатор", "Трансформатор тока");

    private static String createDbDefectionRowDataStringRre(Row row, LocalDate localDate, String faultReason) {
        boolean isMeter = faultReason.toLowerCase().contains("счетчик");
//        boolean isOre = row.getSheet().getSheetName().equals("ОРЭ");

        String changedEquipmentType = EQUIPMENT_TYPE.entrySet().stream()
                .filter(entry -> faultReason.toLowerCase(Locale.ROOT).contains(entry.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Неизвестный тип оборудования: " + faultReason
                ));


        Sheet worksheet = row.getSheet();
        String date = localDate.format(DATE_FORMATTER_DDMMYYYY);
        String changedEquipmentModelAndNumber = getChangedEquipmentModelAndNumber(row, changedEquipmentType);
        String actNumber = getActNumber(localDate);
        String implementorComments = getCellStringValue(row.getCell(findColumnIndex(worksheet, IMPLEMENTOR_COMMENTS, 0)));
        String[] oreData = isOre ? getMeterModelAndNumber(row) : null;
        String string = new StringJoiner("_")

                /*1*/.add(isOre ? "ОРЭ РЖД" : "РРЭ РЖД")
                /*2*/.add(date)
                /*3*/.add(localDate.format(DATE_FORMATTER_YYYY))
                /*4*/.add(!isOre ? "ст. " + getCellStringValue(row.getCell(findColumnIndex(worksheet, ZHD_STATION, 0))) + " "
                        + getCellStringValue(row.getCell(findColumnIndex(worksheet, SUBSTATION, 0))) + " "
                        + getCellStringValue(row.getCell(findColumnIndex(worksheet, METERING_POINT, 0))) :

                        getCellStringValue(row.getCell(findColumnIndex(worksheet, SUBSTATION, 0))) + concatRowsDataOre(row)
                )
                .add(changedEquipmentType) /*5 тип оборудования*/
                .add(!isOre ? changedEquipmentModelAndNumber : oreData[0])/*6,7,8 модель, номер, дата изготовления оборудования*/
                .add(getCellStringValue(row.getCell(findColumnIndex(worksheet, METERING_POINT_MOUNT_DATE, 0))))/*9 дата установки*/
                .add(!isOre ? " \"Echelon Corporation\"" : "\"ООО \" Эльстер Метроника\"\"")/*10 завод изготовитель*/
                .add("12 месяцев")
                .add(changedEquipmentType.equals("Концентратор") ? "Концентратор" : "ИИК")
                .add("Изделие в сборе")
                .add("Не используются")
                .add("Постгарантийное обслуживание")
                .add("Не гарантийный")
                .add(getCellStringValue(row.getCell(findColumnIndex(worksheet, INFORMER_FIO, 0)))) /*17 ФИО исполнителя*/
                .add(getCellStringValue(row.getCell(findColumnIndex(worksheet, FAULT_MANIFESTATION, 0))))/*18 Описание проявления неисправности*/
                .add(faultReason)/* 19 Причины неисправности */
                .add("Выполнить замену")/* 20*/
                .add(date) /* 21 дата АД */
                .add(actNumber)/* 22 Причины неисправности */
                .add("")
                .add("")
                .add("")
                .add(getCellStringValue(row.getCell(findColumnIndex(worksheet, EEL, 0))))/* 26 ЭЭЛ */
                .add(!isOre ? getChangedEquipmentModelAndNumber(changedEquipmentType, implementorComments) : oreData[1])/* 27, 28 марка и номер устанавливаемого оборудования */
                .add("1") /* 29 количество установленного оборудования */
                .add("")
                .add(date)
                .add(actNumber)
                .add(isMeter ? getIndication(implementorComments, 1) : "-")
                .add(isMeter ? getIndication(implementorComments, 2) : "-")
                .add(implementorComments)
                .toString();
        return string;
    }

    private static String[] getMeterModelAndNumber(Row row) {
        String implementorComments = getCellStringValue(row.getCell(findColumnIndex(row.getSheet(), IMPLEMENTOR_COMMENTS, 0)));
        String changedEquipmentType = EQUIPMENT_TYPE.keySet().stream()
                .filter(string -> implementorComments.toLowerCase(Locale.ROOT).contains(string))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Неизвестный тип оборудования: " + implementorComments
                ));

        String[] equipment = new String[2];
        String[] equipment1 = implementorComments.substring(implementorComments.indexOf((changedEquipmentType)) + changedEquipmentType.length() + 1, implementorComments.indexOf("на")).split(" ");
        equipment[0] = equipment1[0] + "_" + equipment1[1] + "_";
        String[] equipment2 = implementorComments.substring(implementorComments.indexOf("на") + 3).split(" ");
        equipment[1] = equipment2[0] + "_" + equipment2[1];
        return equipment;
    }

    private static CharSequence getIndication(String implementorComments, int i) {
        if (!implementorComments.contains("(")) return "";
        else
            return i == 1 ? implementorComments.substring(implementorComments.indexOf("(") + 1, implementorComments.indexOf(")")).trim() :
                    implementorComments.substring(implementorComments.lastIndexOf("(") + 1, implementorComments.lastIndexOf(")")).trim();
    }

    private static String getActNumber(LocalDate localDate) {
        return (isOre ? "ОРЭ-" : "РРЭ-") + localDate.format(DATE_FORMATTER_MM) + "-" + ++actCounter;
    }

    private static String getChangedEquipmentModelAndNumber(Row row, String changedEquipmentType) {
        Sheet worksheet = row.getSheet();

        return switch (changedEquipmentType) {
            case "Концентратор" ->
                    "DC-1000/SL DATA CONCENTRATOR, model: 78704_№" + getCellStringValue(row.getCell(findColumnIndex(worksheet, "Номер УСПД", 0)))
                            + "_" + LocalDate.of(Integer.parseInt("2011"), 1, 1);
            case "Электросчётчик" ->
                    echelonProductionDateByNumber.get(getCellStringValue(row.getCell(findColumnIndex(worksheet, "Номер счетчика", 0))));
            default -> "_-_";
        };

    }

    private static String getChangedEquipmentModelAndNumber(String equipmentType, String implementorComments) {
        int firstIndex = implementorComments.indexOf("на ");
        String secondDeviceNumber = implementorComments.substring(firstIndex + 3, firstIndex + 13);

        return switch (equipmentType) {
            case "Концентратор" -> "DC-1000/SL DATA CONCENTRATOR, model: 78704_№" +
                    secondDeviceNumber;
            case "Электросчётчик" ->
                    cutTheDate(echelonProductionDateByNumber.getOrDefault(secondDeviceNumber, "-_№" + secondDeviceNumber + "_"));
            case "Трансформатор тока" -> getTtModelAndNumber(firstIndex, implementorComments);
            default -> "-_-";
        };
    }

    private static String getTtModelAndNumber(int firstIndex, String implementorComments) {
        int lastIndex = implementorComments.indexOf(", ");
        String ttModel = implementorComments.substring(firstIndex + 3, lastIndex);
        int numberFirstIndex = implementorComments.indexOf("№");
        String ttNumber = implementorComments.substring(numberFirstIndex);
        return ttModel + "_" + ttNumber;
    }

    private static String cutTheDate(String data) {
        return data.substring(0, data.lastIndexOf("_"));
    }

    private static void fillBdDefection(String row, Sheet defectionDbSheet) {
        Row lastDbRow = defectionDbSheet.createRow(defectionDbSheet.getLastRowNum() + 1);
        String[] data = row.split("_", -1);
        for (int i = 0; i < data.length; i++) {
            lastDbRow.createCell(i).setCellValue(data[i]);
        }
    }

    private static void setReportsHeader(Sheet sheet) {
//        logger.info("Имя листа в методе setReportsHeader(): {}", sheet.getSheetName());
        String prefix = switch (sheet.getSheetName()) {
            case String sheetName when sheetName.contains("ПТО") -> "Отчет о выполнении ПТО АИИС КУЭ";
            case String sheetName when sheetName.contains("Статистика отказов") ->
                    "Статистика отказов оборудования, входящего в состав АИИС КУЭ";
            case "ПТК" -> "Отчет об изменении конфигурации ПТК АИИС КУЭ";
            case "ОФОЖ" -> "Оперативный журнал учета отказов АИИС КУЭ ОАО \"РЖД\"\n" +
                    "Западно-Сибирская железная дорога";
            case "Акт осмотра ИИК-ИВКЭ" -> "АКТ ОСМОТРА ИИК/ИВКЭ АИИС КУЭ";
            default -> throw new IllegalStateException("Unexpected value: " + sheet.getSheetName());
        };


        String suffix = switch (sheet.getSheetName()) {
            case String sheetName when sheetName.contains("ПТО") -> "уровня "
                    + (isOre ? "регионального ИВК " : isIik ? "ИИК" : "ИВКЭ")
                    + String.format(
                    " в границах ЗСЖД %s\nза %s %sг.",
                    isOre ? "(" + IVK_LIST.get(reportCount++) + ")" : "",
                    REPORT_MONTH_IN_RUSSIAN.toLowerCase(),
                    PRESENT_YEAR);
            case "ПТК" -> String.format(" за %s %sг.", REPORT_MONTH_IN_RUSSIAN.toLowerCase(),
                    PRESENT_YEAR);
            case "ОФОЖ" -> "";
            case String sheetName when sheetName.contains("Статистика отказов") -> {
                sheet.getRow(4).getCell(0)
                        .setCellValue(REPORT_MONTH_IN_RUSSIAN.toLowerCase() + " " + PRESENT_YEAR);

                yield " в рамках оперативно-технического обслуживания (ОТО)";
            }
            case "Акт осмотра ИИК-ИВКЭ" ->
                    String.format("№ %s от %sг.", REPORT_PERIOD.getMonthValue(), REPORT_PERIOD.atEndOfMonth().format(DATE_FORMATTER_DDMMMYYYY));
//                    "№ " + REPORT_PERIOD.getMonthValue() + " от " + REPORT_PERIOD.with(TemporalAdjusters.lastDayOfMonth())
//                            .format(DATE_FORMATTER_DDMMMYYYY);

            default -> throw new IllegalStateException("Unexpected value: " + sheet.getSheetName());
        };
        Cell c = sheet.getRow(4).getCell(0);
        c.setCellValue(String.format(
                "%s %s ОАО \"РЖД\" %s",
                prefix,
                isOre ? "ОРЭ" : "РРЭ",
                suffix
        ));
        c.getCellStyle().setWrapText(true);
        isReportsHeaderSet = true;
        if (!isOre) isIik = true;
    }


    private static void copyRowData(Row sourceRow, XSSFSheet sheet, int insertPosition, boolean isOfog) {
        String[] dates;
        if (isOfog) {
            dates = prepareOfogData(sourceRow);
        } else dates = prepareIRepData(sourceRow);

        if (insertPosition <= sheet.getLastRowNum()) {
            sheet.shiftRows(insertPosition, sheet.getLastRowNum(), 1);
        }

        Row targetRow = sheet.createRow(insertPosition);
        writeRowData(targetRow, dates);
    }

    private static String[] prepareIRepData(Row sourceRow) {

        String equipment;
        String equipmentNum;
        String equipmentType;
        String row = getCellStringValue(sourceRow.getCell(13));

        if (row.isEmpty()) {
            equipment = "ИВЭК";
            equipmentNum = getCellStringValue(sourceRow.getCell(14));
            equipmentType = "DC1000";
        } else {
            equipmentNum = getCellStringValue(sourceRow.getCell(13));
            equipmentType = getCellStringValue(sourceRow.getCell(12));
            equipment = "ИИК";
        }
        return new String[]{
                String.valueOf(++iReportRows),
                equipment,
                equipmentType,
                equipmentNum,
                getCellStringValue(sourceRow.getCell(7)),
                getCellStringValue(sourceRow.getCell(9)),
                getCellStringValue(sourceRow.getCell(4)),
                getCellStringValue(sourceRow.getCell(5)),
                getCellStringValue(sourceRow.getCell(21)),
        };
    }

    private static String[] prepareOfogData(Row sourceRow) {
        Sheet workSheet = sourceRow.getSheet();
        String person = PERSONAL.get(getCellStringValue(sourceRow.getCell(findColumnIndex(workSheet, EEL, 0)))).split("_")[1];
//        boolean isOre = workSheet.getSheetName().equals("ОРЭ");
        String informer = getCellStringValue(sourceRow.getCell(findColumnIndex(workSheet, INFORMER_FIO, 0)));
        Cell cell = sourceRow.getCell(findColumnIndex(workSheet, DATE_COLUMN, 0));
        if (cell.getRow().getRowNum() == 2) {
            LocalDate restorationDate = cell.getLocalDateTimeCellValue().toLocalDate();
        }
        LocalDate restorationDate = cell.getLocalDateTimeCellValue().toLocalDate();
//        logger.info("номер строоки: {}", cell.getRow().getRowNum());
        LocalDate failureDetectionDate = subtractRandomDays(restorationDate);

        return new String[]{
                failureDetectionDate.format(DATE_FORMATTER_DDMMYYYY),
                generateRandomTime(9, 17),
                failureDetectionDate.minusDays(1).format(DATE_FORMATTER_DDMMYYYY) + " " + generateRandomTime(0, 23),
                "ЗСЖД",
                getCellStringValue(sourceRow.getCell(findColumnIndex(workSheet, SUBSTATION, 0))),
                isOre ? concatRowsDataOre(sourceRow) : concatRowsDataRre(sourceRow),
                getCellStringValue(sourceRow.getCell(findColumnIndex(workSheet, FAULT_MANIFESTATION, 0))), //Проявление неисправности
                isOre ? "Ведущий системный администратор Русаков А.А." : "диспетчер ООО \"Проект №7\"",
                restorationDate.format(DATE_FORMATTER_DDMMYYYY),
                generateRandomTime(9, 17),
                getCellStringValue(sourceRow.getCell(findColumnIndex(workSheet, FAULT_REASON, 0))), //Причина неисправности (принятые меры по востановлению)
                informer.contains("ЭЛ") ? informer : informer + ", " + person
        };
    }

    private static void writeRowData(Row targetRow, String[] data) {

        for (int i = 0; i < data.length; i++) {
            Cell targetCell = targetRow.createCell(i);
            targetCell.setCellValue(data[i]);
            targetCell.setCellStyle(commonCellStyle);
            targetCell.getCellStyle().setWrapText(true);
        }
    }

    private static String concatRowsDataRre(Row sourceRow) {
        int[] columnsToConcat = {6, 7, 9}; // Колонки для объединения
        StringBuilder concatenatedData = new StringBuilder();

        for (int columnIndex : columnsToConcat) {
            Cell cell = sourceRow.getCell(columnIndex);
            if (cell != null) {
                String cellValue = getCellStringValue(cell);
                if (cellValue != null && !cellValue.isEmpty()) {
                    if (!concatenatedData.isEmpty()) {
                        concatenatedData.append("/");
                    }
                    concatenatedData.append(cellValue);
                }
            }
        }
        concatenatedData.append(" (").append(getCellStringValue(sourceRow.getCell(13))).append(")");
        return concatenatedData.toString().trim();
    }

    private static String concatRowsDataOre(Row sourceRow) {
        XSSFSheet sheet = (XSSFSheet) sourceRow.getSheet();

        String tuName = getCellStringValue(
                sourceRow.getCell(findColumnIndex(sheet, "Название ТУ", 0)));

        String bus = getCellStringValue(
                sourceRow.getCell(findColumnIndex(sheet, "Шина", 0)));

        String puModel = getCellStringValue(
                sourceRow.getCell(findColumnIndex(sheet, "Модель ПУ", 0)));

        String tuNumber = getCellStringValue(
                sourceRow.getCell(findColumnIndex(sheet, "Номер счетчика", 0)));

        int spaceIndex = bus.indexOf(" ");
        if (spaceIndex >= 0) {
            bus = bus.substring(spaceIndex + 1).trim();
        }

        String numberPrefix = puModel.contains("ЕвроАльфа") ? "0" : "";

        return String.format(
                " %s %s (№%s%s)",
                tuName,
                bus,
                numberPrefix,
                tuNumber);
    }

    public static String generateRandomTime(int mnTime, int mxTime) {
        // Задаем минимальное и максимальное время
        LocalTime minTime = LocalTime.of(mnTime, 0);
        LocalTime maxTime = LocalTime.of(mxTime, 0);

        // Преобразуем в наносекунды для диапазона
        long minNano = minTime.toNanoOfDay();
        long maxNano = maxTime.toNanoOfDay();

        // Генерируем случайное число в пределах диапазона
        long randomNano = ThreadLocalRandom.current().nextLong(minNano, maxNano);

        // Преобразуем случайное число обратно в LocalTime и возвращаем в виде строки
//        return LocalTime.ofNanoOfDay(randomNano).truncatedTo(ChronoUnit.MINUTES);
        return LocalTime.ofNanoOfDay(randomNano).format(TIME_FORMATTER);
    }


    private static String getCellStringValue(Cell cell) {
        if (cell == null) {
            return "";
        }

        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy");
                    return dateFormat.format(cell.getDateCellValue());
                } else {
                    return new DecimalFormat("0").format(cell.getNumericCellValue());
                }
            case FORMULA:
                try {
                    return String.valueOf(cell.getNumericCellValue());
                } catch (IllegalStateException e) {
                    return cell.getStringCellValue();
                }
            default:
                return "";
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

    static CellStyle createCommonCellStyle(Sheet resultSheet) {
        CellStyle simpleCellStyle = resultSheet.getWorkbook().createCellStyle();
        simpleCellStyle.setBorderBottom(BorderStyle.THIN);
        simpleCellStyle.setBorderLeft(BorderStyle.THIN);
        simpleCellStyle.setBorderRight(BorderStyle.THIN);
        simpleCellStyle.setBorderTop(BorderStyle.THIN);
        simpleCellStyle.setVerticalAlignment(VerticalAlignment.CENTER);
        return simpleCellStyle;
    }

    private static CellStyle createBoldStyle(
            Workbook wb,
            CellStyle baseStyle) {

        CellStyle boldStyle = wb.createCellStyle();
        boldStyle.cloneStyleFrom(baseStyle);

        Font sourceFont = wb.getFontAt(baseStyle.getFontIndex());

        Font boldFont = wb.createFont();

        boldFont.setFontName(sourceFont.getFontName());
        boldFont.setFontHeight(sourceFont.getFontHeight());
        boldFont.setItalic(sourceFont.getItalic());
        boldFont.setStrikeout(sourceFont.getStrikeout());
        boldFont.setColor(sourceFont.getColor());
        boldFont.setTypeOffset(sourceFont.getTypeOffset());
        boldFont.setUnderline(sourceFont.getUnderline());
        boldFont.setCharSet(sourceFont.getCharSet());
        boldFont.setBold(true);

        boldStyle.setFont(boldFont);

        return boldStyle;
    }

    public static LocalDate subtractRandomDays(LocalDate date) {
        // Генерируем случайное число: 2 или 3
//        int daysToSubtract = ThreadLocalRandom.current().nextInt(2, 4); // 4 не включается, т.е. диапазон [2, 3]
        int daysToSubtract = new Random().nextInt(2, 4);
        // Отнимаем случайное количество дней
        return date.minusDays(daysToSubtract);
    }
}



