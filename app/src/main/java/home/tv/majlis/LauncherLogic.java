package home.tv.majlis;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pure protocol/navigation helpers; intentionally independent of Android. */
public final class LauncherLogic {

  private LauncherLogic() {}

  public static String objectAfter(String input, String key) {
    int at = input.indexOf(key);
    if (at < 0) throw new IllegalArgumentException("Missing object");
    int start = input.indexOf('{', at + key.length());
    if (start < 0) throw new IllegalArgumentException("Missing object start");
    int depth = 0;
    boolean quoted = false, escaped = false;
    for (int i = start; i < input.length(); i++) {
      char c = input.charAt(i);
      if (quoted) {
        if (escaped) escaped = false;
        else if (c == '\\') escaped = true;
        else if (c == '"') quoted = false;
      } else if (c == '"') quoted = true;
      else if (c == '{') depth++;
      else if (c == '}' && --depth == 0) return input.substring(start, i + 1);
    }
    throw new IllegalArgumentException("Incomplete object");
  }

  public static String verifiedLiveVideo(String html, String owner) {
    Matcher assignment = Pattern.compile("ytInitialPlayerResponse\\s*=\\s*(?=\\{)").matcher(html);
    if (!assignment.find()) throw new IllegalArgumentException("Player data unavailable");
    String player = objectAfter(html.substring(assignment.end()), "");
    String details = objectAfter(player, "\"videoDetails\":");
    String id = field(details, "videoId");
    if (!id.matches("[A-Za-z0-9_-]{11}") || !owner.equals(field(details, "channelId")))
      throw new IllegalArgumentException("Unexpected channel");
    String broadcast = objectAfter(player, "\"liveBroadcastDetails\":");
    if (!Pattern.compile("\"isLiveNow\"\\s*:\\s*true").matcher(broadcast).find())
      throw new IllegalArgumentException("Channel is not live");
    Matcher canonical =
        Pattern.compile(
                "<link\\s+rel=\"canonical\"\\s+href=\"https://www\\.youtube\\.com/watch\\?v=([A-Za-z0-9_-]{11})\"")
            .matcher(html);
    if (!canonical.find() || !id.equals(canonical.group(1)))
      throw new IllegalArgumentException("Unexpected live page");
    return id;
  }

  private static String field(String object, String name) {
    Matcher m = Pattern.compile("\"" + name + "\"\\s*:\\s*\"([^\"]+)\"").matcher(object);
    if (!m.find()) throw new IllegalArgumentException("Missing field");
    return m.group(1);
  }

  public static long minutesUntil(ZonedDateTime now, LocalDate date, String time) {
    LocalTime t = LocalTime.parse(time.substring(0, 5));
    return java.time.Duration.between(now, date.atTime(t).atZone(now.getZone())).toMinutes();
  }

  public static int nextPrayer(ZonedDateTime now, String[] times) {
    for (int i = 0; i < times.length; i++)
      if (minutesUntil(now, now.toLocalDate(), times[i]) >= 0) return i;
    return -1;
  }

  public static int weatherKind(int code) {
    if (code == 0) return 0;
    if (code > 0 && code <= 2) return 1;
    if (code == 3) return 2;
    if (code == 45 || code == 48) return 3;
    if (code >= 95 && code <= 99) return 4;
    if ((code >= 71 && code <= 77) || code == 85 || code == 86) return 5;
    if ((code >= 51 && code <= 67) || (code >= 80 && code <= 82)) return 6;
    return 7;
  }

  public static int homeMove(int index, int key, boolean rtl) {
    return gridMove(index, 4, key, rtl);
  }

  public static int gridMove(int index, int count, int key, boolean rtl) {
    int next = index;
    if (key == (rtl ? 21 : 22)) next = index % 2 == 0 ? index + 1 : index;
    if (key == (rtl ? 22 : 21)) next = index % 2 == 1 ? index - 1 : index;
    if (key == 20) next = index + 2;
    if (key == 19) next = index - 2;
    return next >= 0 && next < count ? next : index;
  }
}
