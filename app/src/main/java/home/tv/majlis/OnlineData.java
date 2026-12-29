package home.tv.majlis;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

/** HTTPS-only public data. No location permission, user account or desktop service. */
final class OnlineData {
  static final String[] LIVE_URLS = {
    "https://www.youtube.com/user/SaudiQuranTv/live",
    "https://www.youtube.com/user/SaudiSunnahTv/live",
    "https://www.youtube.com/@AlArabiya/live",
    "https://www.youtube.com/@SaudiNewsTV/live"
  };
  static final String[] OWNERS = {
    "UCos52azQNBgW63_9uDJoPDA", "UCROKYPep-UuODNwyipe6JMw",
    "UCahpxixMCwoANAftn6IxkTg", "UCV01ajGl6nt09h40iDoHDNg"
  };

  static String get(String address, int maxBytes) throws Exception {
    URL url = new URL(address);
    HttpURLConnection c = null;
    for (int hop = 0; hop < 5; hop++) {
      if (!url.getProtocol().equals("https")) throw new IllegalArgumentException("HTTPS required");
      String host = url.getHost();
      if (!(host.equals("api.open-meteo.com")
          || host.equals("umqserv.kacst.gov.sa")
          || host.equals("geocoding-api.open-meteo.com")
          || host.equals("www.youtube.com")))
        throw new IllegalArgumentException("Unexpected data host");
      c = (HttpURLConnection) url.openConnection();
      c.setConnectTimeout(12000);
      c.setReadTimeout(12000);
      c.setInstanceFollowRedirects(false);
      c.setRequestProperty(
          "User-Agent",
          "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 Chrome/130.0.0.0 Safari/537.36");
      c.setRequestProperty("Accept-Language", "en-US,en;q=0.9");
      int status = c.getResponseCode();
      if (status >= 300 && status < 400) {
        String location = c.getHeaderField("Location");
        c.disconnect();
        if (location == null) throw new IllegalStateException("Missing redirect");
        url = new URL(url, location);
        continue;
      }
      if (status != 200) {
        c.disconnect();
        throw new IllegalStateException("Data unavailable");
      }
      try (InputStream in = c.getInputStream();
          ByteArrayOutputStream out = new ByteArrayOutputStream()) {
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) != -1) {
          if (out.size() + n > maxBytes) throw new IllegalStateException("Response too large");
          out.write(buf, 0, n);
        }
        return out.toString(StandardCharsets.UTF_8.name());
      } finally {
        c.disconnect();
      }
    }
    throw new IllegalStateException("Too many redirects");
  }

  static String encode(String value) {
    try { return java.net.URLEncoder.encode(value, "UTF-8"); }
    catch (java.io.UnsupportedEncodingException impossible) { throw new AssertionError(impossible); }
  }

  static JSONArray cities(String query, String language) throws Exception {
    JSONObject response = new JSONObject(get("https://geocoding-api.open-meteo.com/v1/search?name="
        + encode(query) + "&count=10&language=" + encode(language) + "&format=json", 100000));
    JSONArray results = response.optJSONArray("results");
    return results == null ? new JSONArray() : results;
  }

  static JSONObject weather(Place place) throws Exception {
    String address = "https://api.open-meteo.com/v1/forecast?latitude=" + place.latitude
        + "&longitude=" + place.longitude
        + "&current=temperature_2m,weather_code&daily=weather_code,temperature_2m_max,temperature_2m_min"
        + "&timezone=" + encode(place.zone.getId()) + "&temperature_unit=celsius&forecast_days=7";
    JSONObject d = new JSONObject(get(address, 100000));
    JSONObject daily = d.getJSONObject("daily"), current = d.getJSONObject("current");
    JSONArray dates = daily.getJSONArray("time");
    if (dates.length() != 7
        || !dates.getString(0).equals(LocalDate.now(place.zone).toString()))
      throw new IllegalStateException("Forecast date mismatch");
    current.getDouble("temperature_2m");
    current.getInt("weather_code");
    for (String key : new String[] {"weather_code", "temperature_2m_max", "temperature_2m_min"})
      if (daily.getJSONArray(key).length() != 7)
        throw new IllegalStateException("Incomplete forecast");
    return d;
  }

  static JSONObject prayers(LocalDate date, Place place) throws Exception {
    double offsetHours = date.atTime(12, 0).atZone(place.zone).getOffset().getTotalSeconds() / 3600.0;
    String address = "https://umqserv.kacst.gov.sa/api/v1/Prayer/GetPrayers"
        + "?yg=" + date.getYear() + "&mg=" + date.getMonthValue() + "&dg=" + date.getDayOfMonth()
        + "&lat=" + place.latitude + "&lon=" + place.longitude + "&zone=" + offsetHours
        + "&format=24&lang=en";
    Object response = new JSONTokener(get(address, 100000)).nextValue();
    // The website accepts JSON encoded as a string as well as a direct JSON object.
    for (int depth = 0; response instanceof String && depth < 2; depth++)
      response = new JSONTokener((String) response).nextValue();
    if (!(response instanceof JSONObject)) throw new IllegalStateException("Invalid prayer response");
    JSONObject raw = (JSONObject) response, supplied = raw.getJSONObject("prayerTimes");
    String[] sourceKeys = {"fajr", "dhuhr", "asr", "maghrib", "isha"};
    String[] displayKeys = {"Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"};
    String[] values = new String[5];
    for (int i = 0; i < values.length; i++) values[i] = supplied.getString(sourceKeys[i]);
    PrayerSchedule schedule = new PrayerSchedule(date, raw.getString("date"), values);
    JSONObject timings = new JSONObject();
    for (int i = 0; i < values.length; i++) timings.put(displayKeys[i], schedule.times[i]);
    return new JSONObject().put("date", schedule.date.toString()).put("timings", timings)
        .put("source", "kacst-umm-al-qura");
  }

  static String liveVideo(int channel) throws Exception {
    return LauncherLogic.verifiedLiveVideo(get(LIVE_URLS[channel], 5000000), OWNERS[channel]);
  }
}
