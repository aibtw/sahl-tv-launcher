package home.tv.majlis;

import static org.junit.Assert.*;

import java.time.ZonedDateTime;
import org.junit.Test;

public class LauncherLogicTest {
  private String page(String channel, boolean live, String canonical) {
    return "<link rel=\"canonical\" href=\"https://www.youtube.com/watch?v="
        + canonical
        + "\">var ytInitialPlayerResponse ="
        + " {\"videoDetails\":{\"videoId\":\"abcdefghijk\",\"channelId\":\""
        + channel
        + "\",\"title\":\"A {braced}"
        + " \\\"title\\\"\"},\"microformat\":{\"liveBroadcastDetails\":{\"isLiveNow\":"
        + live
        + "}}};";
  }

  @Test
  public void acceptsOnlyTheExpectedLiveBroadcaster() {
    assertEquals(
        "abcdefghijk",
        LauncherLogic.verifiedLiveVideo(page("official", true, "abcdefghijk"), "official"));
  }

  @Test
  public void rejectsLookalikeChannel() {
    assertThrows(
        IllegalArgumentException.class,
        () -> LauncherLogic.verifiedLiveVideo(page("copycat", true, "abcdefghijk"), "official"));
  }

  @Test
  public void rejectsEndedBroadcast() {
    assertThrows(
        IllegalArgumentException.class,
        () -> LauncherLogic.verifiedLiveVideo(page("official", false, "abcdefghijk"), "official"));
  }

  @Test
  public void rejectsDifferentCanonicalVideo() {
    assertThrows(
        IllegalArgumentException.class,
        () -> LauncherLogic.verifiedLiveVideo(page("official", true, "differentid"), "official"));
  }

  @Test
  public void recommendedChannelCannotOverrideOwner() {
    String html = page("copycat", true, "abcdefghijk") + "{\"channelId\":\"official\"}";
    assertThrows(
        IllegalArgumentException.class, () -> LauncherLogic.verifiedLiveVideo(html, "official"));
  }

  @Test
  public void handlesJsonStringsWithBracesAndEscapes() {
    assertEquals(
        "{\"title\":\"}\\\"{\",\"x\":{}}",
        LauncherLogic.objectAfter("prefix {\"title\":\"}\\\"{\",\"x\":{}} suffix", "prefix"));
  }

  @Test
  public void homeOrderKeepsMoreBottomLeft() {
    assertEquals(1, LauncherLogic.homeMove(0, 21, true));
    assertEquals(2, LauncherLogic.homeMove(0, 20, true));
    assertEquals(3, LauncherLogic.homeMove(2, 21, true));
    assertEquals(3, LauncherLogic.homeMove(1, 20, true));
    assertEquals(3, LauncherLogic.homeMove(3, 20, true));
  }

  @Test
  public void nextPrayerStopsAtMidnightBoundary() {
    String[] t = {"05:10", "12:10", "15:30", "17:45", "19:15"};
    assertEquals(
        3,
        LauncherLogic.nextPrayer(ZonedDateTime.parse("2026-11-02T16:00:00+03:00[Asia/Riyadh]"), t));
    assertEquals(
        -1,
        LauncherLogic.nextPrayer(ZonedDateTime.parse("2026-11-02T23:00:00+03:00[Asia/Riyadh]"), t));
  }

  @Test
  public void tomorrowFajrUsesSelectedTimezone() {
    assertEquals(
        370,
        LauncherLogic.minutesUntil(
            ZonedDateTime.parse("2026-11-02T23:00:00+03:00[Asia/Riyadh]"),
            java.time.LocalDate.parse("2026-11-03"),
            "05:10"));
  }

  @Test
  public void weatherDistinguishesSnowFromThunderstorms() {
    assertEquals(5, LauncherLogic.weatherKind(85));
    assertEquals(4, LauncherLogic.weatherKind(95));
    assertEquals(6, LauncherLogic.weatherKind(61));
  }
  @Test
  public void englishNavigationAndPartialFavouriteRowsStayInBounds() {
    assertEquals(1, LauncherLogic.homeMove(0, 22, false));
    assertEquals(0, LauncherLogic.homeMove(1, 21, false));
    assertEquals(2, LauncherLogic.gridMove(2, 3, 22, false));
    assertEquals(2, LauncherLogic.gridMove(2, 3, 21, true));
    assertEquals(0, LauncherLogic.gridMove(0, 1, 22, false));
  }

  @Test
  public void prayerCountdownUsesCallerZoneAcrossDaylightSavingChange() {
    assertEquals(430, LauncherLogic.minutesUntil(
        ZonedDateTime.parse("2026-10-24T23:00:00+02:00[Europe/Berlin]"),
        java.time.LocalDate.parse("2026-10-25"), "05:10"));
    String[] times = {"05:10", "12:10", "15:30", "17:45", "19:15"};
    assertEquals(0, LauncherLogic.nextPrayer(
        ZonedDateTime.parse("2026-11-03T04:00:00+13:00[Pacific/Auckland]"), times));
  }

  @Test
  public void cityRejectsMissingNamesInvalidZonesAndNonFiniteCoordinates() {
    assertThrows(IllegalArgumentException.class, () -> new Place("", 0, 0, "UTC"));
    assertThrows(IllegalArgumentException.class, () -> new Place("City", Double.NaN, 0, "UTC"));
    assertThrows(IllegalArgumentException.class, () -> new Place("City", 0, Double.POSITIVE_INFINITY, "UTC"));
    assertThrows(IllegalArgumentException.class, () -> new Place("City", 91, 0, "UTC"));
    assertThrows(java.time.DateTimeException.class, () -> new Place("City", 0, 0, "Invalid/Zone"));
    assertNotEquals(new Place("City", 1, 1, "UTC").key(),
        new Place("City", 1, 1, "Europe/Berlin").key());
  }

}
