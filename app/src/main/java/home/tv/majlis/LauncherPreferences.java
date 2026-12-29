package home.tv.majlis;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.concurrent.ExecutorService;
import org.json.JSONArray;
import org.json.JSONObject;

/** Owner controls kept away from the everyday home screen. All changes stay on this TV. */
final class LauncherPreferences extends ScrollView {
  private final Activity activity;
  private final UserSettings settings;
  private final List<ResolveInfo> apps;
  private final Runnable changed;
  private final BooleanSupplier current;
  private final ExecutorService network;
  private final LinearLayout rows;
  private final float scale;
  private int selection;

  LauncherPreferences(Activity activity, UserSettings settings, List<ResolveInfo> apps,
      ExecutorService network, BooleanSupplier current, Runnable changed) {
    super(activity);
    this.activity = activity;
    this.settings = settings;
    this.apps = apps;
    this.network = network;
    this.current = current;
    this.changed = changed;
    scale = Math.min(getResources().getDisplayMetrics().widthPixels / 960f,
        getResources().getDisplayMetrics().heightPixels / 540f);
    setPadding(u(5), u(5), u(5), u(5));
    rows = new LinearLayout(activity);
    rows.setOrientation(LinearLayout.VERTICAL);
    rows.setLayoutDirection(getResources().getConfiguration().getLayoutDirection());
    addView(rows, new ScrollView.LayoutParams(-1, -2));
    render();
  }

  private int u(int value) { return Math.round(value * scale); }
  private String t(int id, Object... args) { return DisplayFormat.text(activity.getString(id), args); }
  private String on(boolean value) { return t(value ? R.string.enabled : R.string.disabled); }
  private String[] array(int id) { return getResources().getStringArray(id); }

  private void row(String title, String value, Runnable clicked) {
    int index = rows.getChildCount();
    TextView view = new TextView(activity);
    view.setText(title + "\n" + value);
    view.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, u(16));
    view.setTextColor(0xff36392d);
    view.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
    view.setPadding(u(16), u(8), u(16), u(8));
    view.setFocusable(true);
    view.setFocusableInTouchMode(true);
    // Take focus on Down so Android still dispatches a single-tap click on Up.
    view.setOnTouchListener((target, event) -> {
      if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) target.requestFocus();
      return false;
    });
    view.setClickable(true);
    view.setId(View.generateViewId());
    view.setOnClickListener(v -> { selection = index; clicked.run(); });
    view.setOnFocusChangeListener((v, focused) -> {
      if (focused) selection = index;
      background(view, focused);
    });
    background(view, false);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, u(68));
    lp.bottomMargin = u(9);
    rows.addView(view, lp);
  }

  private void background(View view, boolean focused) {
    GradientDrawable shape = new GradientDrawable();
    shape.setColor(focused ? 0xffd6ddc8 : 0xffece4d3);
    shape.setCornerRadius(u(9));
    shape.setStroke(u(focused ? 4 : 1), focused ? 0xff4b5b42 : 0xffbdb39e);
    view.setBackground(shape);
  }

  private void saved() {
    changed.run();
    render();
  }

  private void render() {
    int scroll = getScrollY();
    rows.removeAllViews();
    for (int i = 0; i < 3; i++) {
      final int slot = i;
      String label = t(R.string.choose_app);
      try {
        label = activity.getPackageManager().getApplicationLabel(
            activity.getPackageManager().getApplicationInfo(settings.pin(i), 0)).toString();
      } catch (Exception ignored) { if (!settings.pin(i).isEmpty()) label = t(R.string.app_unavailable); }
      row(t(R.string.tile_number, i + 1), label, () -> pickApp(slot));
    }
    Place place = settings.place();
    row(t(R.string.location), place == null ? t(R.string.not_configured)
        : place.name + " · " + place.zone.getId(), this::searchCity);
    row(t(R.string.weather_widget), on(settings.enabled("weather")), () -> toggleWidget("weather"));
    row(t(R.string.prayer_widget), on(settings.enabled("prayers")), () -> toggleWidget("prayers"));
    row(t(R.string.youtube_shortcuts), on(settings.enabled("youtube-menu")), () -> {
      settings.prefs.edit().putBoolean("youtube-menu", !settings.enabled("youtube-menu")).apply(); saved();
    });
    row(t(R.string.live_favourites), t(R.string.selected_count, settings.favourites().size()), this::pickFavourites);
    row(t(R.string.clear_location), t(R.string.clear_location_hint), () ->
        new AlertDialog.Builder(activity).setTitle(R.string.clear_location)
            .setMessage(R.string.clear_location_hint).setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(android.R.string.ok, (d, which) -> {
              settings.prefs.edit().remove("city-name").remove("latitude").remove("longitude")
                  .remove("city-timezone").putBoolean("weather", false).putBoolean("prayers", false).apply(); saved();
            }).show());
    post(() -> {
      if (!current.getAsBoolean()) return;
      rows.getChildAt(Math.min(selection, rows.getChildCount() - 1)).requestFocus();
      scrollTo(0, scroll);
    });
  }

  void pickApp(int slot) {
    String[] labels = new String[apps.size() + 1];
    labels[0] = t(R.string.remove_shortcut);
    for (int i = 0; i < apps.size(); i++) labels[i + 1] = apps.get(i).loadLabel(activity.getPackageManager()).toString();
    new AlertDialog.Builder(activity).setTitle(t(R.string.tile_number, slot + 1))
        .setItems(labels, (d, which) -> {
          settings.prefs.edit().putString("pin-" + slot,
              which == 0 ? "" : apps.get(which - 1).activityInfo.packageName).apply(); saved();
        }).show();
  }

  private void toggleWidget(String key) {
    if (!settings.enabled(key) && settings.place() == null) {
      Toast.makeText(activity, R.string.select_city_first, Toast.LENGTH_LONG).show(); searchCity(); return;
    }
    settings.prefs.edit().putBoolean(key, !settings.enabled(key)).apply(); saved();
  }

  private void pickFavourites() {
    Set<String> selected = settings.favourites();
    boolean[] checked = new boolean[OnlineData.LIVE_URLS.length];
    for (int i = 0; i < checked.length; i++) checked[i] = selected.contains(OnlineData.OWNERS[i]);
    new AlertDialog.Builder(activity).setTitle(R.string.live_favourites)
        .setMultiChoiceItems(array(R.array.live_names), checked, (d, which, value) -> {
          if (value) selected.add(OnlineData.OWNERS[which]); else selected.remove(OnlineData.OWNERS[which]);
        }).setNegativeButton(android.R.string.cancel, null)
        .setPositiveButton(android.R.string.ok, (d, which) -> {
          settings.prefs.edit().putStringSet("youtube-favourites", new HashSet<>(selected)).apply(); saved();
        }).show();
  }

  private void searchCity() {
    EditText input = new EditText(activity);
    input.setSingleLine(true);
    input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
    input.setHint(R.string.city_hint);
    new AlertDialog.Builder(activity).setTitle(R.string.location).setView(input)
        .setNegativeButton(android.R.string.cancel, null)
        .setPositiveButton(R.string.search, (d, which) -> {
          String query = input.getText().toString().trim();
          if (query.length() < 2) { Toast.makeText(activity, R.string.city_hint, Toast.LENGTH_LONG).show(); return; }
          Toast.makeText(activity, R.string.searching, Toast.LENGTH_SHORT).show();
          String language = getResources().getConfiguration().getLocales().get(0).getLanguage();
          network.execute(() -> {
            List<Place> places = new ArrayList<>();
            List<String> labels = new ArrayList<>();
            boolean failed = false;
            try {
              JSONArray results = OnlineData.cities(query, language);
              for (int i = 0; i < results.length(); i++) {
                JSONObject item = results.getJSONObject(i);
                try {
                  Place place = new Place(item.getString("name"), item.getDouble("latitude"),
                      item.getDouble("longitude"), item.getString("timezone"));
                  places.add(place);
                  labels.add(place.name + " · " + item.optString("admin1") + " · " + item.optString("country"));
                } catch (RuntimeException | org.json.JSONException invalidCity) { /* Skip unusable entries. */ }
              }
            } catch (Exception error) { failed = true; }
            final boolean networkFailed = failed;
            activity.runOnUiThread(() -> {
              if (!current.getAsBoolean() || activity.isDestroyed()) return;
              if (places.isEmpty()) {
                Toast.makeText(activity, networkFailed ? R.string.search_failed : R.string.no_cities, Toast.LENGTH_LONG).show(); return;
              }
              new AlertDialog.Builder(activity).setTitle(R.string.location)
                  .setItems(labels.toArray(new String[0]), (dialog, index) -> { settings.place(places.get(index)); saved(); }).show();
            });
          });
        }).show();
  }
}
