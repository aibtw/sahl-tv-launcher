package home.tv.majlis;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.text.format.DateFormat;
import java.time.ZoneId;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.json.JSONArray;
import org.json.JSONObject;

/** A deliberately small, remote-first native home screen. */
public class MainActivity extends Activity {
  private static final int BG = 0xffddd7c6,
      PAPER = 0xffece4d3,
      INK = 0xff36392d,
      MUTED = 0xff676052,
      LINE = 0xffbdb39e,
      OLIVE = 0xff4b5b42,
      SOFT = 0xffd6ddc8;
  private static final String YOUTUBE = "com.google.android.youtube.tv";
  private static final String[] PRAYER_KEYS = {"Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"};
  private UserSettings settings;
  private int dataGeneration;
  private final Handler handler = new Handler(Looper.getMainLooper());
  private final ExecutorService network = Executors.newFixedThreadPool(3);
  private SharedPreferences cache;
  private float scale = 2;
  private FrameLayout root;
  private LinearLayout main, prayerBox;
  private TextView clock, date, selection, liveStatus, weatherNow, weatherAge;
  private final List<View> homeTiles = new ArrayList<>();
  private JSONObject weather, prayers, tomorrow;
  private long weatherAt;
  private boolean active = false, fetching = false, resolving = false, receiverRegistered = false;
  private int generation = 0, homeSelection = 0;
  private String page = "home";
  private String lastLive = "none", weatherError = "none", prayerError = "none";
  private final Runnable ticker =
      new Runnable() {
        public void run() {
          if (active) {
            updateClockAndPrayers();
            refreshData(false);
            handler.postDelayed(this, 30000);
          }
        }
      };
  private final BroadcastReceiver packages =
      new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
          if (active && page.equals("more")) showMore();
          else if (active && page.equals("home")) showHome();
        }
      };

  @Override
  protected void attachBaseContext(Context base) {
    Configuration config = new Configuration(base.getResources().getConfiguration());
    config.setLocale(DisplayFormat.ARABIC);
    config.setLayoutDirection(DisplayFormat.ARABIC);
    base = base.createConfigurationContext(config);
    super.attachBaseContext(base);
  }

  private Locale locale() { return DisplayFormat.ARABIC; }
  private boolean rtl() { return getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL; }
  private String t(int id, Object... args) { return DisplayFormat.text(getString(id), args); }
  private ZoneId dataZone() { Place place = settings.place(); return place == null ? ZoneId.systemDefault() : place.zone; }

  @Override
  public void onCreate(Bundle saved) {
    super.onCreate(saved);
    getWindow()
        .setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
    getWindow()
        .getDecorView()
        .setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    scale =
        Math.min(
            getResources().getDisplayMetrics().widthPixels / 960f,
            getResources().getDisplayMetrics().heightPixels / 540f);
    settings = new UserSettings(this);
    cache = getSharedPreferences("public-data", MODE_PRIVATE);
    if (!settings.dataKey().equals(cache.getString("config-key", "")))
      cache.edit().clear().putString("config-key", settings.dataKey()).apply();
    weather = readObject("weather");
    prayers = readObject("prayers");
    tomorrow = readObject("tomorrow");
    weatherAt = cache.getLong("weather-at", 0);
    createShell();
    showHome();
    IntentFilter filter = new IntentFilter();
    filter.addAction(Intent.ACTION_PACKAGE_ADDED);
    filter.addAction(Intent.ACTION_PACKAGE_REMOVED);
    filter.addAction(Intent.ACTION_PACKAGE_CHANGED);
    filter.addDataScheme("package");
    if (android.os.Build.VERSION.SDK_INT >= 33)
      registerReceiver(packages, filter, Context.RECEIVER_EXPORTED);
    else registerReceiver(packages, filter);
    receiverRegistered = true;
  }

  @Override
  protected void onResume() {
    super.onResume();
    active = true;
    handler.removeCallbacks(ticker);
    handler.post(ticker);
    if (page.equals("more")) showMore();
    else if (page.equals("preferences")) showPreferences(-1);
    else if (page.equals("home")) showHome();
  }

  @Override
  protected void onPause() {
    super.onPause();
    active = false;
    generation++;
    resolving = false;
    handler.removeCallbacks(ticker);
  }

  @Override
  protected void onDestroy() {
    if (receiverRegistered) unregisterReceiver(packages);
    handler.removeCallbacksAndMessages(null);
    network.shutdownNow();
    super.onDestroy();
  }

  @Override
  protected void onNewIntent(Intent intent) {
    super.onNewIntent(intent);
    setIntent(intent);
    homeSelection = 0;
    showHome();
  }

  @Override
  public void onBackPressed() {
    if (!page.equals("home")) showHome();
  }

  private int u(float value) {
    return Math.round(value * scale);
  }

  private LinearLayout column() {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setLayoutDirection(getResources().getConfiguration().getLayoutDirection());
    l.setClipChildren(false);
    return l;
  }

  private LinearLayout row() {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.HORIZONTAL);
    l.setLayoutDirection(getResources().getConfiguration().getLayoutDirection());
    l.setClipChildren(false);
    l.setGravity(Gravity.CENTER_VERTICAL);
    return l;
  }

  private TextView text(String value, float size, int color) {
    TextView t = new TextView(this);
    t.setText(value);
    t.setTextSize(TypedValue.COMPLEX_UNIT_PX, u(size));
    t.setTextColor(color);
    t.setFontFeatureSettings("tnum");
    t.setGravity(Gravity.CENTER_VERTICAL);
    t.setIncludeFontPadding(false);
    t.setLayoutDirection(getResources().getConfiguration().getLayoutDirection());
    return t;
  }

  private GradientDrawable shape(int color, boolean selected) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadii(new float[] {u(23), u(23), u(23), u(23), u(8), u(8), u(8), u(8)});
    d.setStroke(u(selected ? 4 : 1), selected ? OLIVE : LINE);
    return d;
  }

  private void gap(LinearLayout l, int height) {
    View v = new View(this);
    l.addView(v, new LinearLayout.LayoutParams(1, u(height)));
  }

  private void divider(LinearLayout l) {
    View v = new View(this);
    v.setBackgroundColor(LINE);
    l.addView(v, new LinearLayout.LayoutParams(-1, u(1)));
  }

  private void beginPage(String name) {
    generation++;
    resolving = false;
    page = name;
    main.removeAllViews();
    selection = null;
    liveStatus = null;
    weatherNow = null;
    weatherAge = null;
  }

  private void createShell() {
    root = new FrameLayout(this);
    root.setBackgroundColor(BG);
    root.addView(new Decoration(this), new FrameLayout.LayoutParams(-1, -1));
    LinearLayout shell = new LinearLayout(this);
    shell.setOrientation(LinearLayout.HORIZONTAL);
    shell.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
    shell.setPadding(u(32), u(48), u(32), u(40));
    root.addView(shell, new FrameLayout.LayoutParams(-1, -1));
    main = column();
    shell.addView(main, new LinearLayout.LayoutParams(0, -1, 3.1f));
    View sep = new View(this);
    sep.setBackgroundColor(LINE);
    LinearLayout.LayoutParams sepLp = new LinearLayout.LayoutParams(u(1), -1);
    sepLp.setMargins(u(28), 0, u(18), 0);
    shell.addView(sep, sepLp);
    LinearLayout side = column();
    shell.addView(side, new LinearLayout.LayoutParams(0, -1, 1f));
    TextView greeting = text(t(R.string.greeting), 29, INK);
    greeting.setTypeface(Typeface.create("serif", Typeface.NORMAL));
    side.addView(greeting);
    gap(side, 12);
    clock = text("", 42, INK);
    clock.setTextDirection(View.TEXT_DIRECTION_LTR);
    side.addView(clock);
    gap(side, 9);
    date = text("", 12, MUTED);
    side.addView(date);
    prayerBox = column();
    prayerBox.setGravity(Gravity.CENTER_VERTICAL);
    side.addView(prayerBox, new LinearLayout.LayoutParams(-1, 0, 1));
    setContentView(root);
    updateClockAndPrayers();
  }

  private void showHome() {
    beginPage("home");
    homeTiles.clear();
    LinearLayout area = column();
    area.setGravity(Gravity.CENTER_VERTICAL);
    area.setPadding(u(4), u(4), u(4), u(4));
    main.addView(area, new LinearLayout.LayoutParams(-1, 0, 1));
    String[] names = new String[4];
    for (int i = 0; i < 3; i++) {
      names[i] = t(R.string.choose_app);
      if (!settings.pin(i).isEmpty()) {
        try { names[i] = getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(settings.pin(i), 0)).toString(); }
        catch (PackageManager.NameNotFoundException e) { names[i] = t(R.string.app_unavailable); }
      }
    }
    names[3] = t(R.string.more);
    for (int r = 0; r < 2; r++) {
      LinearLayout line = row();
      area.addView(line, new LinearLayout.LayoutParams(-1, u(112)));
      for (int c = 0; c < 2; c++) {
        int index = r * 2 + c;
        View tile =
            tile(names[index], index == 3 ? "more" : "add", index < 3 && !settings.pin(index).isEmpty() ? settings.pin(index) : null, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
        if (c == 0) lp.setMarginEnd(u(16));
        line.addView(tile, lp);
        homeTiles.add(tile);
        tile.setOnFocusChangeListener(
            (v, focused) -> {
              styleTile(v, focused);
              if (focused) {
                homeSelection = index;
                if (selection != null)
                  selection.setText("✓ " + t(R.string.selected_hint, names[index]));
              }
            });
        tile.setOnClickListener(
            v -> {
              homeSelection = index;
              if (index == 3) showMore();
              else if (settings.pin(index).isEmpty()) showPreferences(index);
              else if (settings.pin(index).equals(YOUTUBE) && settings.enabled("youtube-menu")) showYoutube();
              else launchPackage(settings.pin(index));
            });
        tile.setOnKeyListener(
            (v, key, event) -> {
              if (event.getAction() != KeyEvent.ACTION_DOWN) return false;
              int next = LauncherLogic.homeMove(index, key, rtl());
              if (next != index) {
                homeTiles.get(next).requestFocus();
                return true;
              }
              return key >= 19 && key <= 22;
            });
      }
      if (r == 0) gap(area, 16);
    }
    selection = text("", 12, OLIVE);
    selection.setGravity(Gravity.CENTER);
    main.addView(selection, new LinearLayout.LayoutParams(-1, u(30)));
    addWeather();
    homeTiles.get(Math.min(homeSelection, 3)).requestFocus();
  }

  private View tile(String name, String kind, String pkg, boolean small) {
    LinearLayout button = row();
    button.setGravity(Gravity.CENTER);
    button.setPadding(u(12), u(9), u(12), u(9));
    button.setFocusable(true);
    button.setFocusableInTouchMode(true);
    // Take focus on Down so Android still dispatches a single-tap click on Up.
    button.setOnTouchListener((target, event) -> {
      if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) target.requestFocus();
      return false;
    });
    button.setClickable(true);
    button.setId(View.generateViewId());
    button.setContentDescription(name);
    button.setBackground(shape(PAPER, false));
    View icon;
    if (pkg != null) {
      ImageView i = new ImageView(this);
      i.setScaleType(ImageView.ScaleType.FIT_CENTER);
      try {
        i.setImageDrawable(getPackageManager().getApplicationIcon(pkg));
      } catch (PackageManager.NameNotFoundException e) {
        i.setImageResource(R.drawable.ic_launcher);
      }
      icon = i;
    } else icon = new Symbol(this, kind, 0);
    icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    button.addView(icon, new LinearLayout.LayoutParams(u(small ? 40 : 56), u(small ? 40 : 56)));
    TextView label = text(name, small ? 19 : 27, INK);
    label.setGravity(Gravity.CENTER);
    label.setMaxLines(2);
    label.setEllipsize(android.text.TextUtils.TruncateAt.END);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
    lp.setMarginStart(u(17));
    button.addView(label, lp);
    button.setOnFocusChangeListener((v, f) -> styleTile(v, f));
    return button;
  }

  private void styleTile(View v, boolean focused) {
    v.setBackground(shape(focused ? SOFT : PAPER, focused));
    v.setScaleX(focused ? 1.018f : 1f);
    v.setScaleY(focused ? 1.018f : 1f);
  }

  private TextView action(String label, Runnable run) {
    TextView b = text(label, 17, INK);
    b.setGravity(Gravity.CENTER);
    b.setPadding(u(14), u(7), u(14), u(7));
    b.setFocusable(true);
    b.setFocusableInTouchMode(true);
    // Take focus on Down so Android still dispatches a single-tap click on Up.
    b.setOnTouchListener((target, event) -> {
      if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) target.requestFocus();
      return false;
    });
    b.setClickable(true);
    b.setId(View.generateViewId());
    b.setBackground(shape(PAPER, false));
    b.setOnFocusChangeListener((v, f) -> styleTile(v, f));
    b.setOnClickListener(v -> run.run());
    return b;
  }

  private void addHeader(String title, boolean settingsButtons) {
    LinearLayout header = row();
    header.addView(text(title, settingsButtons ? 20 : 27, INK), new LinearLayout.LayoutParams(0, u(48), 1));
    if (settingsButtons) {
      for (View button : new View[] {
          action(t(R.string.about), this::showAbout),
          action(t(R.string.launcher_settings), () -> showPreferences(-1)),
          action(t(R.string.device_settings), () -> {
            try { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
            catch (ActivityNotFoundException e) { Toast.makeText(this, R.string.launch_failed, Toast.LENGTH_LONG).show(); }
          })}) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, u(42));
        lp.setMarginEnd(u(7));
        header.addView(button, lp);
      }
    }
    header.addView(action(t(R.string.back), this::showHome), new LinearLayout.LayoutParams(-2, u(42)));
    main.addView(header, new LinearLayout.LayoutParams(-1, u(52)));
    gap(main, 12);
  }

  private void showPreferences(int slot) {
    beginPage("preferences");
    addHeader(t(R.string.launcher_settings), false);
    int token = generation;
    LauncherPreferences preferences = new LauncherPreferences(this, settings, installedApps(), network,
        () -> active && generation == token && page.equals("preferences"), this::settingsChanged);
    main.addView(preferences, new LinearLayout.LayoutParams(-1, 0, 1));
    if (slot >= 0) preferences.pickApp(slot);
  }

  private void settingsChanged() {
    String key = settings.dataKey();
    boolean changed = !key.equals(cache.getString("config-key", ""));
    if (changed) {
      dataGeneration++;
      weather = prayers = tomorrow = null;
      weatherAt = 0;
      cache.edit().clear().putString("config-key", key).apply();
    }
    updateClockAndPrayers();
    refreshData(changed);
  }

  private void showYoutube() {
    beginPage("youtube");
    addHeader(t(R.string.youtube), false);
    LinearLayout channels = column();
    channels.setGravity(Gravity.CENTER_VERTICAL);
    channels.setPadding(u(4), u(4), u(4), u(4));
    main.addView(channels, new LinearLayout.LayoutParams(-1, 0, 1));
    String[] names = getResources().getStringArray(R.array.live_names);
    String[] owners = getResources().getStringArray(R.array.live_owners);
    List<Integer> selected = new ArrayList<>();
    for (int i = 0; i < OnlineData.OWNERS.length; i++)
      if (settings.favourites().contains(OnlineData.OWNERS[i])) selected.add(i);
    List<View> links = new ArrayList<>();
    for (int r = 0; r < (selected.size() + 1) / 2; r++) {
      LinearLayout line = row();
      channels.addView(line, new LinearLayout.LayoutParams(-1, u(112)));
      for (int c = 0; c < 2; c++) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
        if (c == 0) lp.setMarginEnd(u(16));
        if (r * 2 + c >= selected.size()) { line.addView(new View(this), lp); continue; }
        int channel = selected.get(r * 2 + c);
        LinearLayout button = column();
        button.setGravity(Gravity.CENTER_VERTICAL);
        button.setPadding(u(18), u(10), u(18), u(10));
        button.setFocusable(true);
    button.setFocusableInTouchMode(true);
    // Take focus on Down so Android still dispatches a single-tap click on Up.
    button.setOnTouchListener((target, event) -> {
      if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) target.requestFocus();
      return false;
    });
        button.setClickable(true);
        button.setId(View.generateViewId());
        button.setBackground(shape(PAPER, false));
        button.setContentDescription(names[channel] + ", " + t(R.string.official_live));
        button.addView(text(names[channel], 25, INK));
        gap(button, 6);
        button.addView(text(owners[channel], 12, MUTED));
        gap(button, 10);
        button.addView(text(t(R.string.official_live), 11, 0xff8c332b));
        line.addView(button, lp);
        button.setOnFocusChangeListener((v, f) -> styleTile(v, f));
        button.setOnClickListener(v -> openLive(channel));
        links.add(button);
      }
      if (r == 0) gap(channels, 16);
    }
    liveStatus = text("", 12, MUTED);
    liveStatus.setGravity(Gravity.CENTER);
    main.addView(liveStatus, new LinearLayout.LayoutParams(-1, u(25)));
    View open = tile(t(R.string.open_youtube), "youtube", null, true);
    open.setOnClickListener(v -> launchPackage(YOUTUBE));
    main.addView(open, new LinearLayout.LayoutParams(-1, u(58)));
    for (int i = 0; i < links.size(); i++) {
      int at = i;
      links.get(i).setOnKeyListener((v, key, event) -> {
        if (event.getAction() != KeyEvent.ACTION_DOWN) return false;
        if (key == KeyEvent.KEYCODE_DPAD_DOWN && at + 2 >= links.size()) {
          open.requestFocus(); return true;
        }
        int next = LauncherLogic.gridMove(at, links.size(), key, rtl());
        if (next != at) { links.get(next).requestFocus(); return true; }
        return key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT;
      });
    }
    open.setOnKeyListener((v, key, event) -> {
      if (!links.isEmpty() && event.getAction() == KeyEvent.ACTION_DOWN && key == KeyEvent.KEYCODE_DPAD_UP) {
        links.get(Math.max(0, links.size() - 2)).requestFocus(); return true;
      }
      return false;
    });
    (links.isEmpty() ? open : links.get(0)).requestFocus();
  }

  private void openLive(int channel) {
    if (resolving) return;
    resolving = true;
    int token = generation;
    liveStatus.setText(t(R.string.opening_live));
    network.execute(
        () -> {
          String video = null;
          try {
            video = OnlineData.liveVideo(channel);
            lastLive = channel + ":" + video;
          } catch (Exception error) {
            lastLive = channel + ":" + error.getClass().getSimpleName();
          }
          final String resolved = video;
          handler.post(
              () -> {
                if (!active || token != generation || !page.equals("youtube")) return;
                resolving = false;
                liveStatus.setText("");
                if (resolved == null) {
                  Toast.makeText(
                          this,
                          t(R.string.live_unverified),
                          Toast.LENGTH_LONG)
                      .show();
                  openYoutubeUrl(OnlineData.LIVE_URLS[channel]);
                } else openYoutubeUrl("https://www.youtube.com/watch?v=" + resolved);
              });
        });
  }

  private void openYoutubeUrl(String url) {
    Intent view =
        new Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .setPackage(YOUTUBE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    try {
      startActivity(view);
    } catch (ActivityNotFoundException e) {
      Toast.makeText(this, t(R.string.youtube_unavailable), Toast.LENGTH_LONG).show();
    }
  }

  private void launchPackage(String pkg) {
    PackageManager pm = getPackageManager();
    Intent launch = pm.getLeanbackLaunchIntentForPackage(pkg);
    if (launch == null) launch = pm.getLaunchIntentForPackage(pkg);
    if (launch == null) {
      Toast.makeText(this, t(R.string.app_unavailable), Toast.LENGTH_LONG).show();
      return;
    }
    // No CLEAR_TASK: ordinary YouTube launch can resume its existing task.
    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    try {
      startActivity(launch);
    } catch (ActivityNotFoundException | SecurityException e) {
      Toast.makeText(this, t(R.string.launch_failed), Toast.LENGTH_LONG).show();
    }
  }

  private void showAbout() {
    new AlertDialog.Builder(this)
        .setTitle(getString(R.string.app_name) + " · " + BuildConfig.VERSION_NAME)
        .setMessage(R.string.about_data)
        .setPositiveButton(android.R.string.ok, (dialog, which) -> dialog.dismiss()).show();
  }

  @Override
  public void dump(
      String prefix, java.io.FileDescriptor fd, java.io.PrintWriter writer, String[] args) {
    super.dump(prefix, fd, writer, args);
    writer.println(prefix + "TVLauncher page=" + page + " active=" + active + " lastLive=" + lastLive);
    writer.println(
        prefix
            + "TVLauncher weather="
            + (weather != null)
            + " weatherAgeMinutes="
            + ((System.currentTimeMillis() - weatherAt) / 60000)
            + " weatherError="
            + weatherError);
    writer.println(
        prefix
            + "TVLauncher currentPrayerDate="
            + prayerDate(prayers, LocalDate.now(dataZone()))
            + " tomorrowPrayerDate="
            + prayerDate(tomorrow, LocalDate.now(dataZone()).plusDays(1))
            + " prayerError="
            + prayerError);
  }

  private List<ResolveInfo> installedApps() {
    PackageManager pm = getPackageManager();
    Map<String, ResolveInfo> apps = new LinkedHashMap<>();
    for (String category :
        new String[] {Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER})
      for (ResolveInfo info :
          pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(category), 0))
        if (!info.activityInfo.packageName.equals(getPackageName())
            && info.activityInfo.exported
            && info.activityInfo.enabled) apps.putIfAbsent(info.activityInfo.packageName, info);
    List<ResolveInfo> sorted = new ArrayList<>(apps.values());
    sorted.sort(
        Comparator.comparing(a -> a.loadLabel(pm).toString(), java.text.Collator.getInstance(locale())));
    return sorted;
  }

  private void showMore() {
    beginPage("more");
    addHeader(t(R.string.all_apps), true);
    PackageManager pm = getPackageManager();
    List<ResolveInfo> sorted = installedApps();
    ScrollView scroll = new ScrollView(this);
    scroll.setFillViewport(true);
    scroll.setClipToPadding(false);
    scroll.setPadding(u(4), u(4), u(4), u(4));
    main.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    LinearLayout grid = column();
    scroll.addView(grid, new ScrollView.LayoutParams(-1, -2));
    View first = null;
    for (int start = 0; start < sorted.size(); start += 4) {
      LinearLayout line = row();
      grid.addView(line, new LinearLayout.LayoutParams(-1, u(109)));
      for (int c = 0; c < 4; c++) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
        if (c < 3) lp.setMarginEnd(u(12));
        if (start + c >= sorted.size()) {
          line.addView(new View(this), lp);
          continue;
        }
        ResolveInfo info = sorted.get(start + c);
        String label = info.loadLabel(pm).toString();
        LinearLayout b = column();
        b.setGravity(Gravity.CENTER);
        b.setPadding(u(6), u(9), u(6), u(9));
        b.setFocusable(true);
    b.setFocusableInTouchMode(true);
    // Take focus on Down so Android still dispatches a single-tap click on Up.
    b.setOnTouchListener((target, event) -> {
      if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) target.requestFocus();
      return false;
    });
        b.setClickable(true);
        b.setId(View.generateViewId());
        b.setContentDescription(label);
        b.setBackground(shape(PAPER, false));
        ImageView icon = new ImageView(this);
        icon.setImageDrawable(info.loadIcon(pm));
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        b.addView(icon, new LinearLayout.LayoutParams(u(44), u(44)));
        gap(b, 8);
        TextView name = text(label, 15, INK);
        name.setGravity(Gravity.CENTER);
        name.setMaxLines(2);
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        b.addView(name, new LinearLayout.LayoutParams(-1, -2));
        line.addView(b, lp);
        b.setOnFocusChangeListener((v, f) -> styleTile(v, f));
        b.setOnClickListener(v -> launchPackage(info.activityInfo.packageName));
        if (first == null) first = b;
      }
      gap(grid, 12);
    }
    if (first != null) first.requestFocus();
    TextView count = text(t(R.string.app_count, sorted.size()), 11, MUTED);
    count.setGravity(Gravity.CENTER);
    main.addView(count, new LinearLayout.LayoutParams(-1, u(23)));
  }

  private JSONObject readObject(String key) {
    try {
      return new JSONObject(cache.getString(key, ""));
    } catch (Exception e) {
      return null;
    }
  }

  private boolean prayerDate(JSONObject d, LocalDate date) {
    try {
      return d != null && date.toString().equals(d.getString("date"));
    } catch (Exception e) {
      return false;
    }
  }

  private boolean weatherDate(LocalDate day) {
    try {
      return weather != null && weather.getJSONObject("daily").getJSONArray("time").getString(0).equals(day.toString());
    } catch (Exception e) {
      return false;
    }
  }

  private void refreshData(boolean force) {
    if (fetching || settings.place() == null) return;
    final Place place = settings.place();
    final String configKey = settings.dataKey();
    final int dataToken = dataGeneration;
    LocalDate today = LocalDate.now(place.zone);
    // Retain the prefetched schedule through midnight even if Wi-Fi is unavailable.
    if (!prayerDate(prayers, today) && prayerDate(tomorrow, today)) {
      prayers = tomorrow;
      tomorrow = null;
      cache.edit().putString("prayers", prayers.toString()).remove("tomorrow").apply();
      updateClockAndPrayers();
    }
    boolean needWeather =
        settings.enabled("weather") && (force || weather == null || !weatherDate(today)
            || System.currentTimeMillis() - weatherAt > 30 * 60 * 1000L);
    boolean needPrayers =
        settings.enabled("prayers")
            && (force || !prayerDate(prayers, today) || !prayerDate(tomorrow, today.plusDays(1)));
    if (!needWeather && !needPrayers) return;
    if (!force && System.currentTimeMillis() - cache.getLong("last-attempt", 0) < 5 * 60 * 1000L)
      return;
    fetching = true;
    cache.edit().putLong("last-attempt", System.currentTimeMillis()).apply();
    network.execute(
        () -> {
          JSONObject w = null, p = null, t = null;
          if (needWeather)
            try {
              w = OnlineData.weather(place);
              weatherError = "none";
            } catch (Exception error) {
              weatherError = error.getClass().getSimpleName();
            }
          if (needPrayers) {
            try {
              p = OnlineData.prayers(today, place);
              prayerError = "none";
            } catch (Exception error) {
              prayerError = error.getClass().getSimpleName();
            }
            try {
              t = OnlineData.prayers(today.plusDays(1), place);
            } catch (Exception error) {
              prayerError = error.getClass().getSimpleName();
            }
          }
          final JSONObject newWeather = w, newPrayers = p, newTomorrow = t;
          handler.post(
              () -> {
                if (isDestroyed()) return;
                fetching = false;
                if (dataToken != dataGeneration || !configKey.equals(settings.dataKey())) {
                  if (active) refreshData(true);
                  return;
                }
                SharedPreferences.Editor e = cache.edit();
                if (newWeather != null) {
                  weather = newWeather;
                  weatherAt = System.currentTimeMillis();
                  e.putString("weather", weather.toString()).putLong("weather-at", weatherAt);
                }
                if (newPrayers != null) {
                  prayers = newPrayers;
                  e.putString("prayers", prayers.toString());
                }
                if (newTomorrow != null) {
                  tomorrow = newTomorrow;
                  e.putString("tomorrow", tomorrow.toString());
                }
                e.apply();
                updateClockAndPrayers();
                if (page.equals("home")) updateWeather();
              });
        });
  }

  private DateTimeFormatter displayFormat(String pattern) {
    return DisplayFormat.date(pattern);
  }

  private String formatTime(String value) {
    return DisplayFormat.time(java.time.LocalTime.parse(value.substring(0, 5)));
  }

  private String num(int value) { return Integer.toString(value); }

  private void updateClockAndPrayers() {
    if (clock == null) return;
    ZonedDateTime deviceNow = ZonedDateTime.now(ZoneId.systemDefault());
    clock.setText(DisplayFormat.time(deviceNow.toLocalTime()));
    date.setText(deviceNow.format(displayFormat(DateFormat.getBestDateTimePattern(locale(), "EEEEdMMMM"))));
    prayerBox.removeAllViews();
    if (!settings.enabled("prayers") || settings.place() == null) return;
    ZonedDateTime now = ZonedDateTime.now(dataZone());
    prayerBox.addView(text(t(R.string.prayer_location, settings.place().name), 10, MUTED));
    gap(prayerBox, 6);
    if (!prayerDate(prayers, now.toLocalDate())) {
      TextView unavailable = text(t(R.string.waiting_prayers), 15, MUTED);
      unavailable.setGravity(Gravity.CENTER);
      prayerBox.addView(unavailable);
      return;
    }
    try {
      JSONObject values = prayers.getJSONObject("timings");
      String[] times = new String[5];
      for (int i = 0; i < 5; i++) times[i] = values.getString(PRAYER_KEYS[i]).substring(0, 5);
      int next = LauncherLogic.nextPrayer(now, times);
      for (int i = 0; i < 5; i++) {
        boolean selected = i == next;
        // After Isha, highlight tomorrow's Fajr only when its real schedule is cached.
        boolean tomorrowFajr =
            next < 0 && i == 0 && prayerDate(tomorrow, now.toLocalDate().plusDays(1));
        selected |= tomorrowFajr;
        LinearLayout box = column();
        box.setPadding(u(7), u(6), u(7), u(6));
        if (selected) {
          GradientDrawable d = new GradientDrawable();
          d.setColor(OLIVE);
          d.setCornerRadius(u(7));
          box.setBackground(d);
        }
        LinearLayout line = row();
        TextView name = text(getResources().getStringArray(R.array.prayer_names)[i], 16, selected ? PAPER : INK);
        line.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        String time =
            tomorrowFajr
                ? tomorrow.getJSONObject("timings").getString("Fajr").substring(0, 5)
                : times[i];
        TextView prayerTime = text(formatTime(time), 16, selected ? PAPER : INK);
        prayerTime.setTextDirection(View.TEXT_DIRECTION_LTR);
        line.addView(prayerTime);
        box.addView(line);
        if (selected) {
          long mins =
              LauncherLogic.minutesUntil(
                  now, now.toLocalDate().plusDays(tomorrowFajr ? 1 : 0), time);
          String remaining = (tomorrowFajr ? t(R.string.tomorrow_prefix) : "")
              + (mins < 1 ? t(R.string.prayer_now)
                  : mins < 60 ? t(R.string.in_minutes, num((int) mins))
                  : t(R.string.in_hours, num((int) mins / 60), num((int) mins % 60)));
          TextView left = text(remaining, 10, PAPER);
          left.setGravity(Gravity.CENTER);
          gap(box, 4);
          box.addView(left);
        }
        prayerBox.addView(box, new LinearLayout.LayoutParams(-1, -2));
        gap(prayerBox, 3);
      }
    } catch (Exception e) {
      prayerBox.removeAllViews();
      prayerBox.addView(text(t(R.string.prayer_unavailable), 15, MUTED));
    }
  }

  private LinearLayout weatherPanel, week;

  private void addWeather() {
    weatherPanel = null;
    if (!settings.enabled("weather") || settings.place() == null) {
      if (settings.pin(0).isEmpty() && settings.pin(1).isEmpty() && settings.pin(2).isEmpty()) {
        TextView hint = text(t(R.string.home_setup), 14, MUTED);
        hint.setGravity(Gravity.CENTER);
        main.addView(hint, new LinearLayout.LayoutParams(-1, u(70)));
      }
      return;
    }
    divider(main);
    weatherPanel = column();
    weatherPanel.setPadding(0, u(12), 0, 0);
    main.addView(weatherPanel, new LinearLayout.LayoutParams(-1, u(144)));
    updateWeather();
  }

  private void updateWeather() {
    if (!page.equals("home") || weatherPanel == null) return;
    weatherPanel.removeAllViews();
    if (weather == null) {
      TextView empty = text(t(R.string.weather_waiting, settings.place().name), 16, MUTED);
      empty.setGravity(Gravity.CENTER);
      weatherPanel.addView(empty, new LinearLayout.LayoutParams(-1, -1));
      return;
    }
    try {
      JSONObject current = weather.getJSONObject("current"), daily = weather.getJSONObject("daily");
      JSONArray dates = daily.getJSONArray("time"),
          codes = daily.getJSONArray("weather_code"),
          high = daily.getJSONArray("temperature_2m_max"),
          low = daily.getJSONArray("temperature_2m_min");
      boolean old =
          System.currentTimeMillis() - weatherAt > 2 * 60 * 60 * 1000L
              || !dates.getString(0).equals(LocalDate.now(dataZone()).toString());
      LinearLayout now = row();
      TextView place =
          text(settings.place().name + " · " + weatherName(current.getInt("weather_code")), 13, INK);
      now.addView(place, new LinearLayout.LayoutParams(0, -2, 1));
      Symbol symbol = new Symbol(this, "weather", current.getInt("weather_code"));
      now.addView(symbol, new LinearLayout.LayoutParams(u(28), u(28)));
      TextView temp =
          text(num((int) Math.round(current.getDouble("temperature_2m"))) + "°C", 29, INK);
      temp.setPadding(u(8), 0, u(8), 0);
      now.addView(temp);
      TextView range =
          text(
              t(R.string.weather_range, num((int) Math.round(high.getDouble(0))),
                  num((int) Math.round(low.getDouble(0)))),
              11,
              MUTED);
      range.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
      now.addView(range, new LinearLayout.LayoutParams(0, -2, 1));
      weatherPanel.addView(now, new LinearLayout.LayoutParams(-1, u(32)));
      gap(weatherPanel, 12);
      week = row();
      for (int i = 0; i < 7; i++) {
        LocalDate day = LocalDate.parse(dates.getString(i));
        LinearLayout item = column();
        item.setGravity(Gravity.CENTER);
        TextView dayLabel =
            text(
                i == 0 && !old ? t(R.string.today) : day.format(DateTimeFormatter.ofPattern("EEE", locale())),
                11,
                INK);
        item.addView(dayLabel);
        gap(item, 5);
        item.addView(
            new Symbol(this, "weather", codes.getInt(i)),
            new LinearLayout.LayoutParams(u(23), u(23)));
        gap(item, 5);
        TextView temps =
            text(
                num((int) Math.round(high.getDouble(i)))
                    + "°  "
                    + num((int) Math.round(low.getDouble(i)))
                    + "°",
                12,
                INK);
        temps.setGravity(Gravity.CENTER);
        item.addView(temps);
        week.addView(item, new LinearLayout.LayoutParams(0, -2, 1));
      }
      weatherPanel.addView(week, new LinearLayout.LayoutParams(-1, -2));
      if (old) {
        TextView age =
            text(
                t(R.string.cached_data, java.time.Instant.ofEpochMilli(weatherAt).atZone(dataZone()).format(displayFormat("d/M"))
                    + " " + DisplayFormat.time(java.time.Instant.ofEpochMilli(weatherAt).atZone(dataZone()).toLocalTime())),
                10,
                MUTED);
        age.setGravity(Gravity.CENTER);
        weatherPanel.addView(age);
      }
    } catch (Exception e) {
      weatherPanel.removeAllViews();
      weatherPanel.addView(text(t(R.string.weather_unavailable), 15, MUTED));
    }
  }

  private String weatherName(int code) {
    int[] names = {R.string.weather_clear, R.string.weather_partial, R.string.weather_cloudy,
        R.string.weather_fog, R.string.weather_thunder, R.string.weather_snow,
        R.string.weather_rain, R.string.weather_generic};
    return t(names[LauncherLogic.weatherKind(code)]);
  }

  private final class Decoration extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    Decoration(Context c) {
      super(c);
      setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onDraw(Canvas c) {
      paint.setColor(0x428b624a);
      float step = u(26), top = u(14), bottom = getHeight() - u(14);
      for (float x = 0; x < getWidth(); x += step) {
        Path p = new Path();
        p.moveTo(x, top + u(11));
        p.lineTo(x + step / 2, top);
        p.lineTo(x + step, top + u(11));
        p.close();
        c.drawPath(p, paint);
        Path q = new Path();
        q.moveTo(x, bottom - u(11));
        q.lineTo(x + step / 2, bottom);
        q.lineTo(x + step, bottom - u(11));
        q.close();
        c.drawPath(q, paint);
      }
      paint.setStrokeWidth(u(1));
      c.drawLine(0, top + u(14), getWidth(), top + u(14), paint);
      c.drawLine(0, bottom - u(14), getWidth(), bottom - u(14), paint);
    }
  }

  private final class Symbol extends View {
    private final String kind;
    private final int code;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    Symbol(Context c, String k, int weatherCode) {
      super(c);
      kind = k;
      code = weatherCode;
      setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onDraw(Canvas canvas) {
      float width = getWidth(), height = getHeight();
      canvas.save();
      canvas.scale(width / 64f, height / 64f);
      paint.setStyle(Paint.Style.FILL);
      paint.setColor(OLIVE);
      if (kind.equals("youtube")) {
        paint.setColor(0xffdf3028);
        canvas.drawRoundRect(new RectF(1, 10, 63, 54), 11, 11, paint);
        paint.setColor(Color.WHITE);
        Path triangle = new Path();
        triangle.moveTo(26, 22);
        triangle.lineTo(43, 32);
        triangle.lineTo(26, 42);
        triangle.close();
        canvas.drawPath(triangle, paint);
      } else if (kind.equals("more")) {
        for (int r = 0; r < 3; r++)
          for (int col = 0; col < 3; col++)
            canvas.drawRoundRect(
                new RectF(8 + col * 18, 8 + r * 18, 20 + col * 18, 20 + r * 18), 3, 3, paint);
      } else if (kind.equals("add")) {
        paint.setStrokeWidth(4);
        paint.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawLine(32, 13, 32, 51, paint);
        canvas.drawLine(13, 32, 51, 32, paint);
      } else {
        paint.setColor(0xff976c2c);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.6f);
        paint.setStrokeCap(Paint.Cap.ROUND);
        if (code <= 2) {
          canvas.drawCircle(31, 29, 11, paint);
          for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            canvas.drawLine(
                31 + (float) Math.cos(angle) * 17,
                29 + (float) Math.sin(angle) * 17,
                31 + (float) Math.cos(angle) * 23,
                29 + (float) Math.sin(angle) * 23,
                paint);
          }
        }
        if (code > 0) {
          Path cloud = new Path();
          cloud.moveTo(12, 45);
          cloud.cubicTo(1, 42, 6, 27, 17, 29);
          cloud.cubicTo(20, 12, 44, 14, 47, 29);
          cloud.cubicTo(62, 26, 65, 45, 53, 47);
          cloud.lineTo(13, 47);
          paint.setStyle(Paint.Style.FILL);
          paint.setColor(BG);
          canvas.drawPath(cloud, paint);
          paint.setStyle(Paint.Style.STROKE);
          paint.setColor(0xff976c2c);
          canvas.drawPath(cloud, paint);
          if (code >= 51) {
            canvas.drawLine(21, 53, 18, 59, paint);
            canvas.drawLine(36, 53, 33, 59, paint);
            canvas.drawLine(51, 53, 48, 59, paint);
          }
        }
      }
      canvas.restore();
    }
  }
}
