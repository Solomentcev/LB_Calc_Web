package com.lb_calc_web.service.image;

import com.lb_calc_web.domain.configuration.SizeBounds;
import com.lb_calc_web.domain.equipment.Equipment;
import com.lb_calc_web.domain.model.LC;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.AffineTransformOp;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.Objects;
import javax.imageio.ImageIO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Генерирует графическое представление управляющего модуля LC. */
public final class LCImageService {

  private static final Logger logger = LoggerFactory.getLogger(LCImageService.class);

  private static final int MILLIMETERS_PER_PIXEL = 10;
  private static final int IMAGE_SCALE = 3;

  private LCImageService() {}

  /** Создаёт масштабированное изображение LC. */
  static Image createLCImage(LC lc, SizeBounds bounds) {
    Objects.requireNonNull(lc, "LC для изображения не должен быть null");
    Objects.requireNonNull(bounds, "Границы размеров не должны быть null");
    logger.debug("Выполнение createLCImage: lcId={}", lc.getId());

    BufferedImage image =
        new BufferedImage(
            toPixels(lc.getWidth()) + 1, toPixels(lc.getHeight()) + 1, BufferedImage.TYPE_INT_ARGB);

    drawLC(image, lc, 0, bounds);

    AffineTransform transform = new AffineTransform();
    transform.scale(IMAGE_SCALE, IMAGE_SCALE);
    AffineTransformOp scaleOperation =
        new AffineTransformOp(transform, AffineTransformOp.TYPE_BILINEAR);

    BufferedImage scaledImage =
        new BufferedImage(
            image.getWidth() * IMAGE_SCALE,
            image.getHeight() * IMAGE_SCALE,
            BufferedImage.TYPE_INT_ARGB);
    BufferedImage scaled = scaleOperation.filter(image, scaledImage);
    int leftMargin = 48;
    int topMargin = 15;
    int bottomMargin = 65;
    BufferedImage result =
        ImageDimensionDrawer.addMargins(scaled, leftMargin, topMargin, 15, bottomMargin);
    int bodyRight = leftMargin + scaled.getWidth();
    int bodyBottom = topMargin + scaled.getHeight();

    ImageDimensionDrawer.drawVertical(
        result, leftMargin - 22, topMargin, bodyBottom, leftMargin, lc.getHeight());
    ImageDimensionDrawer.drawHorizontal(
        result, leftMargin, bodyRight, bodyBottom + 38, bodyBottom, lc.getWidth());
    return result;
  }

  /**
   * Рисует LC в переданном изображении.
   *
   * <p>Все геометрические размеры и координаты до преобразования выражены в миллиметрах. Сервис
   * отвечает только за перевод физических размеров в пиксели и графическое представление.
   */
  static void drawLC(Image image, LC lc, int x, SizeBounds bounds) {
    Objects.requireNonNull(image, "Изображение не должно быть null");
    Objects.requireNonNull(lc, "LC не должен быть null");
    Objects.requireNonNull(bounds, "Границы размеров не должны быть null");
    logger.debug("Выполнение drawLC: lcId={}, x={}", lc.getId(), x);

    Graphics2D graphics = (Graphics2D) image.getGraphics();
    try {
      graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

      int width = toPixels(lc.getWidth());
      int height = toPixels(lc.getHeight());
      int upperFrame = toPixels(lc.getUpperFrame());
      int bottomFrame = toPixels(lc.getBottomFrame());

      // Лицевая поверхность дверцы.
      graphics.setColor(new Color(lc.getColorDoor().getRgb()));
      graphics.fillRoundRect(x, 0, width, height, 1, 1);

      // Верхняя и нижняя рамы корпуса.
      graphics.setColor(new Color(lc.getColorBody().getRgb()));
      graphics.fillRoundRect(x, 0, width, upperFrame, 1, 1);
      graphics.fillRoundRect(x, height - bottomFrame, width, bottomFrame, 1, 1);

      // Контур рабочей панели ограничен рамами, а не фиксированной высотой.
      graphics.setColor(Color.BLACK);
      graphics.drawRoundRect(
          x, upperFrame, width, Math.max(0, height - upperFrame - bottomFrame), 1, 1);

      drawDisplay(graphics, lc, x, bounds);

      // Внешний контур корпуса.
      graphics.drawRoundRect(x, 0, width, height, 1, 1);
    } finally {
      graphics.dispose();
    }
  }

  /** Размещает дисплей по рассчитанной доменом физической координате. */
  private static void drawDisplay(Graphics2D graphics, LC lc, int x, SizeBounds bounds) {
    Objects.requireNonNull(graphics, "Графический контекст не должен быть null");
    Objects.requireNonNull(lc, "LC не должен быть null");
    Objects.requireNonNull(bounds, "Границы размеров не должны быть null");
    logger.debug("Выполнение drawDisplay: lcId={}, x={}", lc.getId(), x);

    Equipment display = lc.getDisplay();
    if (display == null || display.getWidth() <= 0 || display.getHeight() <= 0) {
      return;
    }

    int displayWidth = toPixels(display.getWidth());
    int displayHeight = toPixels(display.getHeight());
    if (displayWidth <= 0 || displayHeight <= 0) {
      return;
    }

    int displayX = x + toPixels((lc.getWidth() - display.getWidth()) / 2);
    int centeredTop =
        (int)
            Math.floor(
                lc.getHeight() - bounds.getLcDisplayCenterHeight() - display.getHeight() / 2.0);
    int displayTop = Math.max(centeredTop, lc.getUpperFrame() + bounds.getLcDisplayTopClearance());
    int displayY = toPixels(displayTop);

    graphics.setColor(Color.GRAY);
    graphics.fillRoundRect(displayX, displayY, displayWidth, displayHeight, 1, 1);

    graphics.setColor(Color.BLACK);
    graphics.drawRoundRect(displayX, displayY, displayWidth, displayHeight, 1, 1);
  }

  private static int toPixels(int millimeters) {
    logger.debug("Выполнение toPixels: millimeters={}", millimeters);

    return (int) Math.round((double) millimeters / MILLIMETERS_PER_PIXEL);
  }

  /** Создаёт PNG-файл изображения управляющего модуля LC. */
  public static byte[] getBytesArrayLCImage(LC lc, SizeBounds bounds) {
    Objects.requireNonNull(lc, "LC для изображения не должен быть null");
    Objects.requireNonNull(bounds, "Границы размеров не должны быть null");
    logger.debug("Выполнение getBytesArrayLCImage: lcId={}", lc.getId());

    BufferedImage image = (BufferedImage) createLCImage(lc, bounds);
    ByteArrayOutputStream output = new ByteArrayOutputStream();

    try {
      ImageIO.write(image, "png", output);
    } catch (IOException exception) {
      throw new RuntimeException("Не удалось сформировать изображение LC", exception);
    }
    return output.toByteArray();
  }

  /** Возвращает изображение LC в кодировке Base64. */
  public static String getStringLCImage(LC lc, SizeBounds bounds) {
    logger.debug("Выполнение getStringLCImage: lcId={}", lc.getId());

    return Base64.getEncoder().encodeToString(getBytesArrayLCImage(lc, bounds));
  }
}
