package com.lb_calc_web;

import com.lb_calc_web.domain.attributes.Colors;
import com.lb_calc_web.domain.attributes.DirectionDoorOpening;
import com.lb_calc_web.domain.attributes.TypeLb;
import com.lb_calc_web.domain.configuration.SizeBounds;
import com.lb_calc_web.domain.equipment.AccessPurpose;
import com.lb_calc_web.domain.equipment.DisplayPurpose;
import com.lb_calc_web.domain.equipment.PaymentPurpose;
import com.lb_calc_web.domain.equipment.PrinterPurpose;
import com.lb_calc_web.domain.model.ALS;
import com.lb_calc_web.domain.model.LB;
import com.lb_calc_web.domain.model.LBC;
import com.lb_calc_web.domain.model.LC;
import com.lb_calc_web.dto.ALSDTO;
import com.lb_calc_web.dto.EquipmentDTO;
import com.lb_calc_web.dto.FunctionalConfigurationDTO;
import com.lb_calc_web.dto.LBCDTO;
import com.lb_calc_web.dto.LBDTO;
import com.lb_calc_web.dto.LCDTO;
import com.lb_calc_web.dto.ProjectDTO;
import com.lb_calc_web.mapper.dto.ALSDtoMapper;
import com.lb_calc_web.mapper.dto.LBCDtoMapper;
import com.lb_calc_web.mapper.dto.LBDtoMapper;
import com.lb_calc_web.mapper.dto.LCDtoMapper;
import com.lb_calc_web.service.configuration.SizeBoundsConfiguration;
import com.lb_calc_web.service.validation.size.ALSSizeValidator;
import com.lb_calc_web.service.validation.size.ModuleSizeValidator;
import com.lb_calc_web.service.validation.size.ProjectSizeValidator;
import com.lb_calc_web.service.validation.size.SizeValidator;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.PropertiesPropertySource;



/** Фабрика тестовых объектов и конфигураций для модульных и интеграционных тестов. */
public final class TestDataFactory {

  private TestDataFactory() {}

  /** Возвращает базовый тип LB, используемый в тестовых данных. */
  private static TypeLb type1() {
    return TypeLb.TYPE1;
  }

  /** Создаёт геометрические ограничения со значениями из тестовых properties. */
  public static SizeBounds createSizeBounds() {
    return createSizeBounds(Map.of());
  }

  /** Создаёт геометрические ограничения с переопределением указанных свойств.
   *
   * @param overrides свойства, значения которых нужно заменить
   * @return настроенные геометрические ограничения
   */
  public static SizeBounds createSizeBounds(Map<String, String> overrides) {
    Properties properties = loadSizeProperties();
    overrides.forEach(properties::setProperty);
    AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
    context
        .getEnvironment()
        .getPropertySources()
        .addFirst(new PropertiesPropertySource("testSizeBounds", properties));
    context.register(SizeBoundsConfiguration.class);
    context.refresh();
    SizeBounds sizeBounds = context.getBean(SizeBounds.class);
    context.close();
    return sizeBounds;
  }

  /** Создаёт валидатор размеров со стандартными тестовыми ограничениями. */
  public static SizeValidator createSizeValidator() {
    SizeBounds bounds = createSizeBounds();
    ModuleSizeValidator moduleValidator = new ModuleSizeValidator(bounds);
    ALSSizeValidator alsValidator = new ALSSizeValidator(bounds, moduleValidator);
    ProjectSizeValidator projectValidator = new ProjectSizeValidator(alsValidator);

    return new SizeValidator(moduleValidator, alsValidator, projectValidator);
  }

  /** Создаёт DTO выбранного оборудования.
   *
   * @param id идентификатор оборудования
   * @param quantity выбранное количество
   * @return DTO выбранного оборудования
   */
  public static EquipmentDTO selectedEquipment(Long id, int quantity) {
    EquipmentDTO dto = new EquipmentDTO();
    dto.setId(id);
    dto.setQuantity(quantity);
    return dto;
  }

  /** Создаёт DTO корректного управляющего модуля LC.
   *
   * @param id идентификатор модуля
   * @return заполненный DTO модуля LC
   */
  public static LCDTO validLCDTO(Long id) {
    LCDTO lc = new LCDTO();

    lc.setId(id);
    lc.setHeight(1940);
    lc.setWidth(500);
    lc.setDepth(500);
    lc.setUpperFrame(50);
    lc.setBottomFrame(50);
    lc.setColorBody(Colors.Blue.name());
    lc.setColorDoor(Colors.White.name());

    FunctionalConfigurationDTO functional = new FunctionalConfigurationDTO();
    functional.setDisplay(DisplayPurpose.INCH_10);
    functional.setAccess(Set.of(AccessPurpose.RFID));
    functional.setPayment(PaymentPurpose.NONE);
    functional.setPrinter(PrinterPurpose.ABSENT);
    lc.setFunctionalConfiguration(functional);

    return lc;
  }

  /** Создаёт доменную модель корректного модуля LC.
   *
   * @param id идентификатор модуля
   * @return доменная модель LC
   */
  public static LC validLC(Long id) {
    return LCDtoMapper.toDomain(validLCDTO(id), createSizeBounds());
  }

  /** Создаёт DTO корректного модуля LB.
   *
   * @param id идентификатор модуля
   * @return заполненный DTO модуля LB
   */
  public static LBDTO validLBDTO(Long id) {
    LBDTO lb = new LBDTO();

    lb.setId(id);
    lb.setHeight(1940);
    lb.setWidth(500);
    lb.setDepth(500);
    lb.setUpperFrame(50);
    lb.setBottomFrame(50);

    lb.setCountCells(3);
    TypeLb type = type1();
    lb.setType(type.getType());

    lb.setDoorThickness(20);
    lb.setDirectionDoorOpening(DirectionDoorOpening.LEFT.name());

    lb.setColorBody(Colors.Blue.name());
    lb.setColorDoor(Colors.White.name());

    return lb;
  }

  /** Создаёт доменную модель корректного модуля LB.
   *
   * @param id идентификатор модуля
   * @return доменная модель LB
   */
  public static LB validLB(Long id) {
    return restoreLB(validLBDTO(id));
  }

  /** Восстанавливает LB для теста с типом, заданным в тестовом DTO. */
  public static LB restoreLB(LBDTO dto) {
    return LBDtoMapper.toDomain(dto, createSizeBounds());
  }

  /** Создаёт DTO корректного комбинированного модуля LBC.
   *
   * @param id идентификатор модуля
   * @return заполненный DTO модуля LBC
   */
  public static LBCDTO validLBCDTO(Long id) {
    LBCDTO lbc = new LBCDTO();

    lbc.setId(id);
    lbc.setHeight(1940);
    lbc.setWidth(500);
    lbc.setDepth(500);
    lbc.setUpperFrame(50);
    lbc.setBottomFrame(50);

    lbc.setCountCells(3);
    TypeLb type = type1();
    lbc.setType(type.getType());

    lbc.setDoorThickness(20);
    lbc.setDirectionDoorOpening(DirectionDoorOpening.LEFT.name());

    lbc.setColorBody(Colors.Blue.name());
    lbc.setColorDoor(Colors.White.name());

    FunctionalConfigurationDTO functional = new FunctionalConfigurationDTO();
    functional.setDisplay(DisplayPurpose.INCH_10);
    functional.setAccess(Set.of(AccessPurpose.RFID));
    functional.setPayment(PaymentPurpose.NONE);
    functional.setPrinter(PrinterPurpose.ABSENT);
    lbc.setFunctionalConfiguration(functional);

    return lbc;
  }

  /** Создаёт доменную модель корректного модуля LBC.
   *
   * @param id идентификатор модуля
   * @return доменная модель LBC
   */
  public static LBC validLBC(Long id) {
    return LBCDtoMapper.toDomain(validLBCDTO(id), createSizeBounds());
  }

  /** Создаёт DTO корректной автоматизированной камеры хранения.
   *
   * @param id идентификатор АКХ
   * @return заполненный DTO АКХ с отдельными модулями LB и LC
   */
  public static ALSDTO validALSDTO(Long id) {
    ALSDTO als = new ALSDTO();

    als.setId(id);
    als.setHeight(1940);
    als.setDepth(500);
    als.setUpperFrame(50);
    als.setBottomFrame(50);
    als.setColorBody(Colors.Blue.name());
    als.setColorDoor(Colors.White.name());
    als.setPositionControlModule("CENTER");

    LCDTO lc = validLCDTO(offsetId(id, 100L));
    als.setLC(lc);

    List<LBDTO> lbList = new ArrayList<>();
    LBDTO lb1 = validLBDTO(offsetId(id, 200L));
    LBDTO lb2 = validLBDTO(offsetId(id, 201L));

    lbList.add(lb1);
    lbList.add(lb2);

    als.setLbList(lbList);

    als.setCountCells(lb1.getCountCells() + lb2.getCountCells());

    als.setWidth(lc.getWidth() + lb1.getWidth() + lb2.getWidth());

    als.setName("АКХ на " + als.getCountCells() + " ячеек");

    als.setDescription("АКХ на " + als.getCountCells() + " ячеек");

    return als;
  }

  /** Создаёт DTO корректной АКХ на основе комбинированного модуля LBC.
   *
   * @param id идентификатор АКХ
   * @return заполненный DTO АКХ с модулем LBC
   */
  public static ALSDTO validLBCALSDTO(Long id) {
    ALSDTO als = new ALSDTO();

    als.setId(id);
    als.setHeight(1940);
    als.setDepth(500);
    als.setUpperFrame(50);
    als.setBottomFrame(50);
    als.setColorBody(Colors.Blue.name());
    als.setColorDoor(Colors.White.name());
    als.setPositionControlModule("CENTER");
    als.setLBC(validLBCDTO(offsetId(id, 100L)));

    als.setCountCells(als.getLBC().getCountCells());
    als.setWidth(als.getLBC().getWidth());
    als.setDepthCell(als.getLBC().getDepthCell());
    als.setName("АКХ на " + als.getCountCells() + " ячеек");
    als.setDescription("АКХ на " + als.getCountCells() + " ячеек");
    return als;
  }

  /** Создаёт доменную модель корректной АКХ.
   *
   * @param id идентификатор АКХ
   * @return доменная модель АКХ
   */
  public static ALS validALS(Long id) {
    return restoreALS(validALSDTO(id));
  }

  /** Восстанавливает тестовую ALS с геометрическими настройками из properties. */
  public static ALS restoreALS(ALSDTO dto) {
    return ALSDtoMapper.toDomain(dto, createSizeBounds());
  }

  /** Вычисляет идентификатор тестового объекта со смещением.
   *
   * @param id исходный идентификатор
   * @param offset величина смещения
   * @return смещённый идентификатор или null, если исходный идентификатор не задан
   */
  private static Long offsetId(Long id, long offset) {
    return id == null ? null : id + offset;
  }

  /** Создаёт DTO корректного проекта с двумя тестовыми АКХ.
   *
   * @param id идентификатор проекта
   * @return заполненный DTO проекта
   */
  public static ProjectDTO validProject(Long id) {
    ProjectDTO project = new ProjectDTO();

    project.setId(id);
    project.setName("TEST_" + id);
    project.setCompany("TEST_COMPANY");
    project.setDescription("TEST_PROJECT");

    project.setAlsList(List.of(validALSDTO(offsetId(id, 1L)), validALSDTO(offsetId(id, 2L))));

    return project;
  }

  /** Возвращает минимальную ширину LC из тестовой конфигурации.
   *
   * @return минимальная ширина LC в миллиметрах
   */
  public static int lcMinimumWidth() {
    return createSizeBounds().getLcMinimumWidth();
  }

  /** Возвращает боковой зазор дисплея LC из тестовой конфигурации.
   *
   * @return боковой зазор в миллиметрах
   */
  public static int lcDisplaySideClearance() {
    return createSizeBounds().getLcDisplaySideClearance();
  }

  /** Возвращает шаг округления ширины LC из тестовой конфигурации.
   *
   * @return шаг округления в миллиметрах
   */
  public static int lcWidthRoundingStep() {
    return createSizeBounds().getLcWidthRoundingStep();
  }

  /** Возвращает высоту центра дисплея LC из тестовой конфигурации.
   *
   * @return высота центра дисплея в миллиметрах
   */
  public static int lcDisplayCenterHeight() {
    return createSizeBounds().getLcDisplayCenterHeight();
  }

  /** Возвращает верхний зазор дисплея LC из тестовой конфигурации.
   *
   * @return верхний зазор в миллиметрах
   */
  public static int lcDisplayTopClearance() {
    return createSizeBounds().getLcDisplayTopClearance();
  }

  /** Возвращает минимальную ширину технической ячейки LBC.
   *
   * @return минимальная ширина в миллиметрах
   */
  public static int lbcTechnicalCellMinWidth() {
    return createSizeBounds().getLbcTechnicalCellMinWidth();
  }

  /** Возвращает минимальную высоту технической ячейки LBC.
   *
   * @return минимальная высота в миллиметрах
   */
  public static int lbcTechnicalCellMinHeight() {
    return createSizeBounds().getLbcTechnicalCellMinHeight();
  }

  /** Возвращает зазор для оборудования в технической ячейке LBC.
   *
   * @return зазор в миллиметрах
   */
  public static int lbcEquipmentClearance() {
    return createSizeBounds().getLbcEquipmentClearance();
  }

  /** Возвращает высоту центра дисплея LBC.
   *
   * @return высота центра дисплея в миллиметрах
   */
  public static int lbcDisplayCenterHeight() {
    return createSizeBounds().getLbcDisplayCenterHeight();
  }

  /** Возвращает минимальную ширину ячейки хранения LBC.
   *
   * @return минимальная ширина в миллиметрах
   */
  public static int lbcStorageCellMinWidth() {
    return createSizeBounds().getLbcStorageCellMinWidth();
  }

  /** Возвращает минимальную высоту ячейки хранения из тестовой конфигурации.
   *
   * @return минимальная высота в миллиметрах
   */
  public static int storageCellMinHeight() {
    return createSizeBounds().getHeightCellMin();
  }

  /** Читает обязательное целочисленное свойство.
   *
   * @param properties источник свойств
   * @param key имя свойства
   * @return значение свойства
   */
  private static int intProperty(Properties properties, String key) {
    String value = properties.getProperty(key);
    if (value == null) {
      throw new IllegalStateException("Не задано свойство " + key);
    }
    return Integer.parseInt(value);
  }

  /** Загружает тестовые геометрические ограничения из classpath.
   *
   * @return загруженные свойства
   */
  private static Properties loadSizeProperties() {
    Properties properties = new Properties();
    try (InputStream input =
        TestDataFactory.class.getClassLoader().getResourceAsStream("size-bounds.properties")) {
      if (input == null) {
        throw new IllegalStateException("Не найден size-bounds.properties");
      }
      properties.load(input);
      return properties;
    } catch (IOException exception) {
      throw new IllegalStateException("Не удалось загрузить size-bounds.properties", exception);
    }
  }
}
