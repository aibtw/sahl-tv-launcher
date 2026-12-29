package home.tv.majlis;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** Per-TV preferences. No developer environment values enter the application. */
final class UserSettings {
  static final String FILE = "launcher-settings";
  final SharedPreferences prefs;

  UserSettings(Context context) {
    prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    SharedPreferences.Editor retired = null;
    for (String key : new String[]{"prayer-method", "prayer-school", "language", "clock", "temperature-unit"}) {
      if (prefs.contains(key)) {
        if (retired == null) retired = prefs.edit();
        retired.remove(key);
      }
    }
    if (retired != null) retired.apply();
  }

  String pin(int slot) { return prefs.getString("pin-" + slot, ""); }
  boolean enabled(String key) { return prefs.getBoolean(key, false); }

  Place place() {
    try {
      return new Place(prefs.getString("city-name", ""),
          Double.parseDouble(prefs.getString("latitude", "")),
          Double.parseDouble(prefs.getString("longitude", "")),
          prefs.getString("city-timezone", ""));
    } catch (RuntimeException error) { return null; }
  }

  void place(Place place) {
    prefs.edit().putString("city-name", place.name)
        .putString("latitude", Double.toString(place.latitude))
        .putString("longitude", Double.toString(place.longitude))
        .putString("city-timezone", place.zone.getId()).apply();
  }

  Set<String> favourites() {
    return new HashSet<>(prefs.getStringSet("youtube-favourites", Collections.emptySet()));
  }

  String dataKey() {
    Place place = place();
    return "kacst-v1:" + (place == null ? "unconfigured" : place.key())
        + ":celsius:" + enabled("weather") + ":" + enabled("prayers");
  }
}
