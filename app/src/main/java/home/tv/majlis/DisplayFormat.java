package home.tv.majlis;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DecimalStyle;
import java.util.Locale;

/** Deliberate product conventions, independent of the TV's language and clock settings. */
final class DisplayFormat {
  static final Locale ARABIC = Locale.forLanguageTag("ar-SA-u-nu-latn");
  private static final DateTimeFormatter CLOCK =
      DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH).withDecimalStyle(DecimalStyle.STANDARD);

  private DisplayFormat() {}

  static String time(LocalTime time) { return time.format(CLOCK); }

  static DateTimeFormatter date(String pattern) {
    return DateTimeFormatter.ofPattern(pattern, ARABIC).withDecimalStyle(DecimalStyle.STANDARD);
  }

  static String text(String template, Object... args) {
    return String.format(Locale.ROOT, template, args);
  }
}
