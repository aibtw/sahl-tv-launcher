package home.tv.majlis;

import static org.junit.Assert.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Locale;
import org.junit.Test;

public class DisplayFormatTest {
  @Test
  public void midnightNoonAndEveningUseTwelveHourAmPm() {
    assertEquals("12:00 AM", DisplayFormat.time(LocalTime.MIDNIGHT));
    assertEquals("12:00 PM", DisplayFormat.time(LocalTime.NOON));
    assertEquals("1:05 PM", DisplayFormat.time(LocalTime.of(13, 5)));
    assertEquals("11:59 PM", DisplayFormat.time(LocalTime.of(23, 59)));
  }

  @Test
  public void arabicDatesAndCountersUseDigitsOneTwoThree() {
    LocalDate date = LocalDate.of(2026, 11, 3);
    assertEquals("3/11/2026", date.format(DisplayFormat.date("d/M/yyyy")));
    assertEquals("مربع 123", DisplayFormat.text("مربع %d", 123));
    assertEquals("الثلاثاء", date.format(DisplayFormat.date("EEEE")));
  }

  @Test
  public void systemLocaleDoesNotChangeTheDisplayConvention() {
    Locale original = Locale.getDefault();
    try {
      for (Locale locale : new Locale[]{Locale.US, Locale.forLanguageTag("ar-SA"), Locale.JAPAN}) {
        Locale.setDefault(locale);
        assertEquals("7:05 PM", DisplayFormat.time(LocalTime.of(19, 5)));
        assertEquals("123", DisplayFormat.text("%d", 123));
      }
    } finally { Locale.setDefault(original); }
  }
}
