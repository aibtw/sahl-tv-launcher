package home.tv.majlis;

import java.time.ZoneId;

/** User-selected city, independent of device location permissions. */
final class Place {
  final String name;
  final double latitude, longitude;
  final ZoneId zone;

  Place(String name, double latitude, double longitude, String timezone) {
    if (name == null || name.trim().isEmpty() || name.length() > 250
        || !Double.isFinite(latitude) || !Double.isFinite(longitude)
        || Math.abs(latitude) > 90 || Math.abs(longitude) > 180)
      throw new IllegalArgumentException("Invalid city");
    this.name = name.trim();
    this.latitude = latitude;
    this.longitude = longitude;
    this.zone = ZoneId.of(timezone);
  }

  String key() {
    return latitude + ":" + longitude + ":" + zone.getId();
  }
}
