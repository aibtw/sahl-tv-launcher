package home.tv.majlis;

import static org.junit.Assert.*;

import java.time.LocalDate;
import org.junit.Test;

public class PrayerScheduleTest {
  private final LocalDate day = LocalDate.of(2026, 11, 3);
  private String[] times() { return new String[] {"05:10", "12:07", "15:22", "17:47", "19:17"}; }

  @Test
  public void acceptsRequestedDateAndTwentyFourHourSchedule() {
    String[] values = times();
    PrayerSchedule schedule = new PrayerSchedule(day, "2026-11-03T00:00:00", values);
    values[0] = "00:00";
    assertEquals(day, schedule.date);
    assertEquals("05:10", schedule.times[0]);
  }

  @Test
  public void rejectsWrongDayInsteadOfShowingAnOldSchedule() {
    assertThrows(IllegalArgumentException.class,
        () -> new PrayerSchedule(day, "2026-11-02T00:00:00", times()));
  }

  @Test
  public void rejectsIncompleteOrTwelveHourOrInvalidTimes() {
    assertThrows(IllegalArgumentException.class,
        () -> new PrayerSchedule(day, "2026-11-03T00:00:00", new String[]{"05:10"}));
    for (String invalid : new String[]{"7:17 PM", "25:00", "05:99", "--:--", "05:10 extra"}) {
      String[] values = times(); values[4] = invalid;
      assertThrows(RuntimeException.class,
          () -> new PrayerSchedule(day, "2026-11-03T00:00:00", values));
    }
  }
}
