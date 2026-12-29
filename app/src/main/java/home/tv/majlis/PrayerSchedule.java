package home.tv.majlis;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Validated daily schedule supplied by the Saudi Umm al-Qura service. */
final class PrayerSchedule {
  final LocalDate date;
  final String[] times;

  PrayerSchedule(LocalDate requested, String providerDate, String[] values) {
    if (!requested.equals(LocalDateTime.parse(providerDate).toLocalDate()))
      throw new IllegalArgumentException("Prayer date mismatch");
    if (values == null || values.length != 5)
      throw new IllegalArgumentException("Incomplete prayer schedule");
    times = values.clone();
    for (String time : times) {
      if (time == null || !time.matches("[0-9]{2}:[0-9]{2}"))
        throw new IllegalArgumentException("Invalid prayer time");
      LocalTime.parse(time);
    }
    date = requested;
  }
}
