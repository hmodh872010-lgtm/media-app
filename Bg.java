package com.media.app;
import ai.onnxruntime.*;
import android.app.*;
import android.content.ContentUris;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.text.*;
import android.util.Size;
import android.view.View;
import android.widget.*;
import org.json.*;

public class MainActivity extends More {
  static final String PICS = String.join("\n",
    "import yt_dlp",
    "def pics(url):",
    "    with yt_dlp.YoutubeDL({'ignore_no_formats_error': True}) as y:",
    "        info = y.extract_info(url, download=False)",
    "    out = []",
    "    for e in (info.get('entries') or [info]):",
    "        if not e or e.get('formats') or e.get('url'): continue",
    "        t = [x for x in e.get('thumbnails') or [] if x.get('url')]",
    "        if t: out.append(sorted(t, key=lambda x: (x.get('width') or 0) * (x.get('height') or 0))[-1]['url'])",
    "    return chr(10).join(out)");

  @Override String pinImage(String url) {
    if (!url.contains("pin.it") && !url.contains("pinterest.") && !url.contains("instagram.")) return "";
    String found;
    try {
      com.chaquo.python.Python python = py(getApplicationContext());
      com.chaquo.python.PyObject ns = python.getBuiltins().callAttr("dict");
      python.getBuiltins().callAttr("exec", PICS, ns);
      found = ns.callAttr("get", "pics").call(url).toString();
    } catch (Exception e) {
      return "";
    }
    if (found.isEmpty()) return "";
    try {
      java.util.List<byte[]> all = new java.util.ArrayList<>();
      for (String link : found.split("\n")) {
        java.net.URLConnection c = new java.net.URL(link).openConnection();
        c.setRequestProperty("User-Agent", "Mozilla/5.0");
        all.add(read(c.getInputStream()));
      }
      java.util.List<Integer> chosen = new java.util.ArrayList<>();
      if (all.size() == 1) chosen.add(0);
      else chosen = choose(all);
      if (chosen.isEmpty()) throw new RuntimeException("CANCEL");
      long now = System.currentTimeMillis();
      for (int i = 0; i < chosen.size() - 1; i++)
        save(all.get(chosen.get(i)), "InstallMedia_" + now + "_" + i + ".jpg");
      java.io.File last = new java.io.File(getCacheDir(), "pinpic.jpg");
      try (java.io.FileOutputStream out = new java.io.FileOutputStream(last)) {
        out.write(all.get(chosen.get(chosen.size() - 1)));
      }
      return last.getPath();
    } catch (RuntimeException e) {
      throw e;
    } catch (Exception e) {
      throw new RuntimeException(e.getMessage());
    }
  }

  java.util.List<Integer> choose(java.util.List<byte[]> all) throws InterruptedException {
    java.util.List<Integer> picks = new java.util.ArrayList<>();
    java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
    runOnUiThread(() -> {
      LinearLayout items = new LinearLayout(this);
      items.setOrientation(LinearLayout.VERTICAL);
      CheckBox[] boxes = new CheckBox[all.size()];
      BitmapFactory.Options small = new BitmapFactory.Options();
      small.inSampleSize = 1;
      for (int i = 0; i < all.size(); i++) {
        CheckBox check = new CheckBox(this);
        check.setText(tr("صورة ", "Photo ") + (i + 1));
        check.setTextColor(Color.WHITE);
        check.setChecked(true);
        ImageView pic = new ImageView(this);
        pic.setImageBitmap(BitmapFactory.decodeByteArray(all.get(i), 0, all.get(i).length, small));
        pic.setOnClickListener(v -> check.toggle());
        items.addView(pic, new LinearLayout.LayoutParams(-1, dp(220)));
        items.addView(check);
        boxes[i] = check;
      }
      ScrollView scroll = new ScrollView(this);
      scroll.addView(items);
      new AlertDialog.Builder(this).setTitle(tr("اختار الصور", "Choose photos")).setView(scroll).setCancelable(false)
          .setPositiveButton(tr("نزّل المحدد", "Selected"), (d, w) -> {
            for (int i = 0; i < boxes.length; i++) if (boxes[i].isChecked()) picks.add(i);
            latch.countDown();
          })
          .setNeutralButton(tr("كل الصور", "All"), (d, w) -> {
            for (int i = 0; i < boxes.length; i++) picks.add(i);
            latch.countDown();
          })
          .setNegativeButton(tr("إلغاء", "Cancel"), (d, w) -> latch.countDown()).show()
          .getWindow().setBackgroundDrawable(face(0xff2a0f55, 0xff0d0522, 0xff9d4dff));
    });
    latch.await();
    return picks;
  }

  @Override String friendly(String m) {
    return "CANCEL".equals(m) ? tr("تم الإلغاء", "Cancelled") : super.friendly(m);
  }

  static int running;
  static boolean ok;
  static String doneText = "", workText = "";

  public static class Keep extends Service {
    PowerManager.WakeLock lock;

    Notification note(String title, boolean active) {
      Notification.Builder b;
      if (Build.VERSION.SDK_INT >= 26) {
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel("dl", "Downloads", NotificationManager.IMPORTANCE_LOW));
        b = new Notification.Builder(this, "dl");
      } else b = new Notification.Builder(this);
      b.setSmallIcon(android.R.drawable.stat_sys_download).setContentTitle(title).setOngoing(active);
      if (active) b.setProgress(100, 0, true);
      return b.build();
    }
    @Override public int onStartCommand(Intent i, int flags, int id) {
      startForeground(1, note(workText, true));
      if (lock == null) {
        lock = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "media:dl");
        lock.acquire(60 * 60 * 1000L);
      }
      return START_NOT_STICKY;
    }
    @Override public void onDestroy() {
      if (lock != null && lock.isHeld()) lock.release();
      stopForeground(STOP_FOREGROUND_REMOVE);
      if (ok) getSystemService(NotificationManager.class).notify(2, note(doneText, false));
    }
    @Override public IBinder onBind(Intent i) { return null; }
  }

  @Override void fetch(String url) throws Exception {
    workText = tr("جار التحميل", "Downloading");
    doneText = tr("تم الانتهاء ✅", "Done ✅");
    Intent keep = new Intent(getApplicationContext(), Keep.class);
    synchronized (Keep.class) { running++; ok = false; }
    boolean success = false;
    try {
      if (Build.VERSION.SDK_INT >= 26) getApplicationContext().startForegroundService(keep);
      else getApplicationContext().startService(keep);
      super.fetch(url);
      success = true;
    } finally {
      boolean result = success;
      new Handler(Looper.getMainLooper()).postDelayed(() -> {
        synchronized (Keep.class) {
          ok = result && on("notify");
          if (--running == 0) getApplicationContext().stopService(keep);
        }
      }, 800);
    }
  }

  @Override String reason(String error) {
    String s = super.reason(error);
    boolean unknown = s.contains("جرّب مرة تانية") || s.contains("try again");
    if (unknown && !pref("token", "").isEmpty())
      s += "\n(للأدمن: " + error.substring(0, Math.min(180, error.length())) + ")";
    return s;
  }
}
class More extends Panel {
  final java.util.Set<String> asked = new java.util.HashSet<>();
  final java.util.Set<Uri> picked = new java.util.HashSet<>();
  final java.util.List<Object[]> files = new java.util.ArrayList<>();
  boolean picking;
  LinearLayout bar, list;
  String query = "", raw = "";

  boolean english() { return pref("lang", "ar").equals("en"); }

  @Override String translate(String s) {
    if (!english() || s.isEmpty() || !s.matches("(?s).*[\\u0600-\\u06FF].*")) return s;
    String saved = pref("en:" + s, "");
    if (!saved.isEmpty()) return saved;
    if (asked.add(s)) new Thread(() -> {
      try {
        java.net.URL url = new java.net.URL(
            "https://translate.googleapis.com/translate_a/single?client=gtx&sl=ar&tl=en&dt=t&q="
                + java.net.URLEncoder.encode(s, "UTF-8"));
        String json = new String(read(url.openStream()), "UTF-8");
        JSONArray parts = new JSONArray(json).getJSONArray(0);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < parts.length(); i++) out.append(parts.getJSONArray(i).getString(0));
        getPreferences(0).edit().putString("en:" + s, out.toString()).apply();
        runOnUiThread(() -> {
          drawn = "";
          raw = "";
          try { if (atHome) home(); } catch (Exception e) { toast(e); }
        });
      } catch (Exception ignored) {}
    }).start();
    return s;
  }

  @Override String tr(String ar, String eng) {
    if (english() && cfg != null && ar.equals(cfg.optString("welcome"))) return translate(ar);
    return super.tr(ar, eng);
  }
  @Override TextView text(String v) {
    if (cfg != null && (v.startsWith("📣 ") || v.equals(cfg.optString("maint_msg")))) v = translate(v);
    return super.text(v);
  }
  @Override void describe(String body, int at) { super.describe(translate(body), at); }

  @Override String signature() {
    java.util.Map<String, Object> prefs = new java.util.TreeMap<>(getPreferences(0).getAll());
    prefs.remove("cfg");
    prefs.remove("crash");
    return super.signature() + prefs;
  }

  @Override void home() throws Exception {
    boolean again = atHome;
    if (again) addPin();
    String before = signature();
    if (again && before.equals(raw)) return;
    super.home();
    raw = before;
    if (again) {
      LinearLayout page = box;
      page.post(() -> page.post(() -> {
        page.setAlpha(1);
        for (int i = 0; i < page.getChildCount(); i++) {
          View v = page.getChildAt(i);
          v.animate().cancel();
          v.setAlpha(1);
          v.setTranslationY(0);
          v.setScaleX(1);
          v.setScaleY(1);
          v.setRotationX(0);
        }
      }));
    }
    if (!english()) return;
    translate(cfg.optString("chrome_desc"));
    translate(cfg.optString("photos_desc"));
    JSONArray a = cfg.getJSONArray("sections");
    for (int i = 0; i < a.length(); i++) translate(a.getJSONObject(i).optString("desc"));
  }

  @Override String reason(String error) {
    String m = error.toLowerCase();
    if (m.contains("429"))
      return tr("❌ الموقع مشغول بطلبات كتيرة\nاستنى كم دقيقة، أو طفّي الـ VPN", "❌ Too many requests\nWait a few minutes or turn off your VPN");
    if (m.contains("private") || m.contains("login") || m.contains("cookies"))
      return tr("❌ المنشور خاص أو الموقع طالب تسجيل دخول", "❌ Private post or login required");
    if (m.contains("403"))
      return tr("❌ الموقع رفض الطلب\nطفّي الـ VPN وحاول من جديد", "❌ The site refused\nTurn off your VPN and retry");
    if (m.contains("404") || m.contains("unsupported") || m.contains("valid url"))
      return tr("❌ الرابط غلط أو المنشور انحذف\nانسخ الرابط من جديد", "❌ Bad or deleted link\nCopy the link again");
    if (m.contains("space") || m.contains("enospc"))
      return tr("❌ ما في مساحة بالموبايل\nاحذف ملفات قديمة من التنزيلات", "❌ Not enough storage\nDelete some old downloads");
    if (m.contains("resolve") || m.contains("connect") || m.contains("timed out") || m.contains("ssl") || m.contains("reset"))
      return tr("❌ ما في اتصال\nتأكد من النت، أو طفّي الـ VPN", "❌ No connection\nCheck your internet or turn off your VPN");
    return super.reason(error);
  }

  @Override void admin() throws Exception {
    super.admin();
    if (!tab.isEmpty()) return;
    String[][] hints = {{"📊", "المستخدمين والتقييمات"}, {"📝", "الترحيب والإعلان والصيانة"},
        {"📂", "الأسماء والصور والترتيب"}, {"⚙", "تشغيل وإيقاف"}, {"🌄", "خلفية التطبيق"}};
    for (int i = 0; i < box.getChildCount(); i++) {
      if (!(box.getChildAt(i) instanceof Button)) continue;
      Button b = (Button) box.getChildAt(i);
      for (String[] h : hints)
        if (b.getText().toString().startsWith(h[0])) b.setText(b.getText() + "\n" + h[1]);
    }
  }

  @Override void arrange(LinearLayout page) {
    if (page != box) return;
    super.arrange(page);
    String welcome = tr(cfg.optString("welcome"), "Welcome! Pick a section");
    for (int i = 0; i < page.getChildCount(); i++) {
      View v = page.getChildAt(i);
      if (!(v instanceof TextView) || v instanceof Button) continue;
      TextView t = (TextView) v;
      if (!t.getText().toString().equals(welcome)) continue;
      t.setTypeface(Typeface.create("serif", Typeface.BOLD));
      t.setTextSize(19);
      t.setTextColor(light() ? 0xff4b1299 : 0xffffe3fb);
      t.setShadowLayer(14, 0, 0, light() ? Color.WHITE : 0xffd63cff);
    }
  }

  float[] blur(float[] in, int w, int h, int r) {
    float[] mid = new float[w * h], out = new float[w * h];
    for (int y = 0; y < h; y++) {
      float sum = 0;
      for (int x = -r; x <= r; x++) sum += in[y * w + Math.max(0, Math.min(w - 1, x))];
      for (int x = 0; x < w; x++) {
        mid[y * w + x] = sum / (2 * r + 1);
        sum += in[y * w + Math.min(w - 1, x + r + 1)] - in[y * w + Math.max(0, x - r)];
      }
    }
    for (int x = 0; x < w; x++) {
      float sum = 0;
      for (int y = -r; y <= r; y++) sum += mid[Math.max(0, Math.min(h - 1, y)) * w + x];
      for (int y = 0; y < h; y++) {
        out[y * w + x] = sum / (2 * r + 1);
        sum += mid[Math.min(h - 1, y + r + 1) * w + x] - mid[Math.max(0, y - r) * w + x];
      }
    }
    return out;
  }

  @Override Bitmap cutout(Bitmap src) throws Exception {
    Bitmap rough = super.cutout(src);
    try {
      float k = Math.min(1f, 1024f / Math.max(src.getWidth(), src.getHeight()));
      int w = Math.max(1, (int) (src.getWidth() * k)), h = Math.max(1, (int) (src.getHeight() * k)), n = w * h;
      int[] color = new int[n], mask = new int[n];
      Bitmap.createScaledBitmap(src, w, h, true).getPixels(color, 0, w, 0, 0, w, h);
      Bitmap.createScaledBitmap(rough, w, h, true).getPixels(mask, 0, w, 0, 0, w, h);
      float[] g = new float[n], m = new float[n], gg = new float[n], gm = new float[n];
      for (int i = 0; i < n; i++) {
        int c = color[i];
        g[i] = (((c >> 16) & 255) * .299f + ((c >> 8) & 255) * .587f + (c & 255) * .114f) / 255f;
        m[i] = (mask[i] >>> 24) / 255f;
        gg[i] = g[i] * g[i];
        gm[i] = g[i] * m[i];
      }
      int r = 6;
      float[] mg = blur(g, w, h, r), mm = blur(m, w, h, r);
      gg = blur(gg, w, h, r);
      gm = blur(gm, w, h, r);
      for (int i = 0; i < n; i++) {
        float a = (gm[i] - mg[i] * mm[i]) / (gg[i] - mg[i] * mg[i] + .0004f);
        gm[i] = a;
        gg[i] = mm[i] - a * mg[i];
      }
      float[] ma = blur(gm, w, h, r), mb = blur(gg, w, h, r);
      for (int i = 0; i < n; i++) {
        float a = (ma[i] * g[i] + mb[i] - .08f) / .84f;
        mask[i] = (int) (255 * Math.max(0, Math.min(1, a))) << 24;
      }
      Bitmap fine = Bitmap.createScaledBitmap(Bitmap.createBitmap(mask, w, h, Bitmap.Config.ARGB_8888),
          src.getWidth(), src.getHeight(), true);
      Bitmap out = src.copy(Bitmap.Config.ARGB_8888, true);
      out.setHasAlpha(true);
      Paint paint = new Paint();
      paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
      new Canvas(out).drawBitmap(fine, 0, 0, paint);
      return out;
    } catch (Throwable e) {
      return rough;
    }
  }

  @Override Bitmap enhance(Bitmap src) throws Exception {
    int w = src.getWidth(), h = src.getHeight();
    Bitmap out = Bitmap.createBitmap(w * 3, h * 3, Bitmap.Config.ARGB_8888);
    Canvas canvas = new Canvas(out);
    Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    int total = ((w + 191) / 192) * ((h + 191) / 192), count = 0;
    try (OrtSession.SessionOptions options = new OrtSession.SessionOptions()) {
      options.setIntraOpNumThreads(2);
      try (OrtSession s = OrtEnvironment.getEnvironment()
          .createSession(read(getAssets().open("hd.onnx")), options)) {
        for (int y = 0; y < h; y += 192)
          for (int x = 0; x < w; x += 192) {
            int x0 = Math.max(x - 12, 0), y0 = Math.max(y - 12, 0);
            float[][][] r = infer(s, Bitmap.createBitmap(src, x0, y0,
                Math.min(x + 204, w) - x0, Math.min(y + 204, h) - y0), false);
            int cw = Math.min(192, w - x), ch = Math.min(192, h - y), tw = cw * 4, th = ch * 4;
            int[] p = new int[tw * th];
            for (int i = 0; i < p.length; i++) {
              int px = (x - x0) * 4 + i % tw, py = (y - y0) * 4 + i / tw, value = 255;
              for (int c = 0; c < 3; c++)
                value = (value << 8) | (int) (Math.max(0, Math.min(1, r[c][py][px])) * 255 + .5f);
              p[i] = value;
            }
            Bitmap tile = Bitmap.createBitmap(p, tw, th, Bitmap.Config.ARGB_8888);
            canvas.drawBitmap(tile, null, new Rect(x * 3, y * 3, (x + cw) * 3, (y + ch) * 3), paint);
            tile.recycle();
            int percent = ++count * 100 / total;
            runOnUiThread(() -> status.setText(tr("عم حسّن الصورة ", "Enhancing ") + percent + "%"));
          }
      }
    }
    return out;
  }

  @Override void downloads() throws Exception {
    screen("📥 Downloads");
    files.clear();
    picked.clear();
    picking = false;
    query = "";
    EditText search = new EditText(this);
    search.setHint(tr("🔍 ابحث بالاسم", "🔍 Search by name"));
    search.setSingleLine(true);
    search.setTextColor(light() ? 0xff1d0b3a : Color.WHITE);
    search.setHintTextColor(0xff9a8ab8);
    search.setBackground(field());
    search.setPadding(dp(18), dp(14), dp(18), dp(14));
    box.addView(search);
    bar = new LinearLayout(this);
    box.addView(bar);
    list = new LinearLayout(this);
    list.setOrientation(LinearLayout.VERTICAL);
    box.addView(list);
    button(tr("رجوع", "Back"), "#8888aa", this::home);
    if (Build.VERSION.SDK_INT >= 29) {
      Uri base = MediaStore.Downloads.EXTERNAL_CONTENT_URI;
      try (Cursor c = getContentResolver().query(base,
          new String[]{"_id", "_display_name", "_size"}, null, null, "date_added DESC")) {
        while (c.moveToNext()) {
          String name = String.valueOf(c.getString(1));
          if (name.endsWith(".apk")) continue;
          Uri file = ContentUris.withAppendedId(base, c.getLong(0));
          String type = String.valueOf(getContentResolver().getType(file));
          files.add(new Object[]{file, name, type, c.getLong(2), null});
        }
      }
    }
    search.addTextChangedListener(new TextWatcher() {
      public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
      public void onTextChanged(CharSequence s, int a, int b, int c) {}
      public void afterTextChanged(Editable s) {
        query = s.toString().toLowerCase();
        render();
      }
    });
    render();
  }

  void render() {
    bar.removeAllViews();
    list.removeAllViews();
    if (!picking) {
      if (!files.isEmpty()) cell(bar, tr("☑️ تحديد", "☑️ Select"), "#8a2be2", 52, () -> { picking = true; render(); });
    } else {
      cell(bar, tr("تحديد الكل", "All"), "#8a2be2", 52, () -> {
        for (Object[] f : files)
          if (((String) f[1]).toLowerCase().contains(query)) picked.add((Uri) f[0]);
        render();
      });
      cell(bar, tr("🗑 حذف ", "🗑 Delete ") + "(" + picked.size() + ")", "#d14e4e", 52, this::deletePicked);
      cell(bar, tr("✖ إلغاء", "✖ Cancel"), "#8888aa", 52, () -> {
        picking = false;
        picked.clear();
        render();
      });
    }
    String[][] groups = {{"video", tr("🎬 فيديو", "🎬 Videos")}, {"image", tr("🖼 صور", "🖼 Images")},
        {"audio", tr("🎵 صوت", "🎵 Audio")}, {"", tr("📄 ملفات تانية", "📄 Other")}};
    int shownCount = 0;
    for (String[] group : groups) {
      boolean titled = false;
      for (Object[] f : files) {
        String name = (String) f[1], type = (String) f[2];
        String kind = type.startsWith("video") ? "video" : type.startsWith("image") ? "image"
            : type.startsWith("audio") ? "audio" : "";
        if (!kind.equals(group[0]) || !name.toLowerCase().contains(query)) continue;
        if (!titled) {
          TextView h = label(group[1], 18);
          h.setTypeface(Typeface.DEFAULT_BOLD);
          h.setPadding(0, dp(14), 0, dp(4));
          list.addView(h);
          titled = true;
        }
        row(f);
        shownCount++;
      }
    }
    if (shownCount == 0) list.addView(label(tr("ما في تحميلات", "No downloads"), 17));
  }

  void row(Object[] f) {
    Uri file = (Uri) f[0];
    String type = (String) f[2];
    LinearLayout r = new LinearLayout(this);
    r.setGravity(16);
    r.setPadding(dp(10), dp(10), dp(10), dp(10));
    r.setBackground(picked.contains(file) ? face(0xff6a1fd0, 0xff3b0f7a, 0xffff6ec7) : look());
    ImageView pic = new ImageView(this);
    pic.setScaleType(ImageView.ScaleType.CENTER_CROP);
    pic.setBackground(shape(0x44c77dff));
    pic.setClipToOutline(true);
    r.addView(pic, new LinearLayout.LayoutParams(dp(64), dp(64)));
    if (type.startsWith("audio")) {
      pic.setImageResource(android.R.drawable.ic_media_play);
      pic.setScaleType(ImageView.ScaleType.CENTER);
    } else if (f[4] != null) pic.setImageBitmap((Bitmap) f[4]);
    else new Thread(() -> {
      try {
        Bitmap b = getContentResolver().loadThumbnail(file, new Size(256, 256), null);
        f[4] = b;
        runOnUiThread(() -> pic.setImageBitmap(b));
      } catch (Exception ignored) {}
    }).start();
    String size = String.format(java.util.Locale.US, "%.1f MB", (Long) f[3] / 1048576.0);
    TextView t = label((picking ? (picked.contains(file) ? "✅ " : "⬜ ") : "") + f[1] + "\n" + size, 14);
    t.setMaxLines(3);
    t.setPadding(dp(10), 0, dp(10), 0);
    r.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
    r.setOnClickListener(v -> {
      if (!picking) { view(file, type); return; }
      if (!picked.remove(file)) picked.add(file);
      render();
    });
    r.setOnLongClickListener(v -> {
      picking = true;
      picked.add(file);
      render();
      return true;
    });
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
    p.setMargins(0, dp(4), 0, dp(4));
    list.addView(r, p);
  }

  void deletePicked() {
    if (picked.isEmpty()) return;
    new AlertDialog.Builder(this)
        .setMessage(tr("حذف الملفات المحددة نهائياً؟", "Delete the selected files?") + " (" + picked.size() + ")")
        .setPositiveButton(tr("حذف", "Delete"), (d, w) -> {
          for (Uri file : picked) {
            try { getContentResolver().delete(file, null, null); }
            catch (Exception e) { toast(e); }
          }
          try { downloads(); } catch (Exception e) { toast(e); }
        })
        .setNegativeButton(tr("إلغاء", "Cancel"), null).show();
  }
}
class Panel extends Skin {
  long versionCode() {
    try { return getPackageManager().getPackageInfo(getPackageName(), 0).versionCode; }
    catch (Exception e) { return 0; }
  }

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    String version = String.valueOf(versionCode());
    if (pref("seen_v", "").equals(version)) return;
    new Thread(() -> {
      try {
        http("GET", COUNT + "hit" + SPACE + "v_" + version, null);
        getPreferences(0).edit().putString("seen_v", version).apply();
      } catch (Exception ignored) {}
    }).start();
  }

  @Override void fetch(String url) throws Exception {
    for (int attempt = 1; ; attempt++) {
      try {
        super.fetch(url);
        return;
      } catch (Exception e) {
        String m = String.valueOf(e.getMessage()).toLowerCase();
        boolean temporary = m.contains("timed out") || m.contains("reset") || m.contains("connect")
            || m.contains("resolve") || m.contains("ssl") || m.contains("unable to download");
        if (attempt >= 3 || !temporary || m.contains("private") || m.contains("404") || m.contains("stopped"))
          throw e;
        int next = attempt + 1;
        runOnUiThread(() -> status.setText(tr("عم جرّب من جديد ", "Retrying ") + next + "/3"));
        SystemClock.sleep(2500);
      }
    }
  }

  @Override protected void onActivityResult(int req, int res, Intent data) {
    if (req != 3) { super.onActivityResult(req, res, data); return; }
    if (res != RESULT_OK || data == null) return;
    work(() -> {
      byte[] bytes = read(getContentResolver().openInputStream(data.getData()));
      BitmapFactory.Options o = new BitmapFactory.Options();
      o.inJustDecodeBounds = true;
      BitmapFactory.decodeByteArray(bytes, 0, bytes.length, o);
      int sample = 1;
      while (Math.max(o.outWidth, o.outHeight) / sample > 2400) sample *= 2;
      o.inJustDecodeBounds = false;
      o.inSampleSize = sample;
      Bitmap picture = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, o);
      runOnUiThread(() -> crop(picture));
    });
  }

  class Cropper extends View {
    final Bitmap picture;
    final Matrix matrix = new Matrix();
    final RectF frame = new RectF();
    final android.view.ScaleGestureDetector zoom;
    final Paint paint = new Paint(3);
    final float ratio;
    float x, y;
    int fingers;

    Cropper(Bitmap picture, float ratio) {
      super(Panel.this);
      this.picture = picture;
      this.ratio = ratio;
      zoom = new android.view.ScaleGestureDetector(Panel.this,
          new android.view.ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(android.view.ScaleGestureDetector d) {
              matrix.postScale(d.getScaleFactor(), d.getScaleFactor(), d.getFocusX(), d.getFocusY());
              fit();
              return true;
            }
          });
    }
    float smallest() {
      return Math.max(frame.width() / picture.getWidth(), frame.height() / picture.getHeight());
    }
    void fit() {
      float[] v = new float[9];
      matrix.getValues(v);
      float min = smallest(), now = v[Matrix.MSCALE_X];
      if (now < min) matrix.postScale(min / now, min / now, frame.centerX(), frame.centerY());
      if (now > min * 5) matrix.postScale(min * 5 / now, min * 5 / now, frame.centerX(), frame.centerY());
      RectF r = new RectF(0, 0, picture.getWidth(), picture.getHeight());
      matrix.mapRect(r);
      float dx = r.left > frame.left ? frame.left - r.left : r.right < frame.right ? frame.right - r.right : 0;
      float dy = r.top > frame.top ? frame.top - r.top : r.bottom < frame.bottom ? frame.bottom - r.bottom : 0;
      matrix.postTranslate(dx, dy);
      invalidate();
    }
    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
      float height = h * .96f, width = height * ratio;
      if (width > w * .92f) {
        width = w * .92f;
        height = width / ratio;
      }
      frame.set((w - width) / 2, (h - height) / 2, (w + width) / 2, (h + height) / 2);
      float k = smallest();
      matrix.setScale(k, k);
      matrix.postTranslate(frame.centerX() - picture.getWidth() * k / 2, frame.centerY() - picture.getHeight() * k / 2);
      fit();
    }
    @Override public boolean onTouchEvent(android.view.MotionEvent e) {
      zoom.onTouchEvent(e);
      if (e.getActionMasked() == 2 && e.getPointerCount() == 1 && fingers == 1) {
        matrix.postTranslate(e.getX() - x, e.getY() - y);
        fit();
      }
      fingers = e.getPointerCount();
      x = e.getX();
      y = e.getY();
      return true;
    }
    @Override protected void onDraw(Canvas c) {
      c.drawBitmap(picture, matrix, paint);
      Paint shade = new Paint();
      shade.setColor(0xbb000000);
      c.drawRect(0, 0, getWidth(), frame.top, shade);
      c.drawRect(0, frame.bottom, getWidth(), getHeight(), shade);
      c.drawRect(0, frame.top, frame.left, frame.bottom, shade);
      c.drawRect(frame.right, frame.top, getWidth(), frame.bottom, shade);
      shade.setColor(0xffd63cff);
      shade.setStyle(Paint.Style.STROKE);
      shade.setStrokeWidth(dp(2));
      c.drawRect(frame, shade);
    }
    Bitmap result() {
      float k = Math.min(3f, 1920f / frame.height());
      Bitmap out = Bitmap.createBitmap((int) (frame.width() * k), (int) (frame.height() * k), Bitmap.Config.ARGB_8888);
      Canvas c = new Canvas(out);
      c.scale(k, k);
      c.translate(-frame.left, -frame.top);
      c.drawBitmap(picture, matrix, paint);
      return out;
    }
  }

  void crop(Bitmap picture) {
    View screen = (View) box.getParent();
    float ratio = screen.getHeight() > 0 ? (float) screen.getWidth() / screen.getHeight() : 9f / 19f;
    Dialog dialog = new Dialog(this, android.R.style.Theme_Black_NoTitleBar);
    LinearLayout page = new LinearLayout(this);
    page.setOrientation(LinearLayout.VERTICAL);
    page.setBackgroundColor(0xff0d0522);
    TextView tips = label(tr("💡 حرّك الصورة بإصبعك، وكبّرها بإصبعين\nخلّي الوجه أو الشي المهم بالنص، والصورة الطولية والهادية بتطلع أحلى",
        "💡 Drag to move, pinch to zoom\nKeep the main subject centred. Tall, calm photos look best"), 14);
    tips.setTextColor(Color.WHITE);
    tips.setPadding(dp(12), dp(10), dp(12), dp(10));
    page.addView(tips);
    Cropper cropper = new Cropper(picture, ratio);
    page.addView(cropper, new LinearLayout.LayoutParams(-1, 0, 1));
    LinearLayout row = new LinearLayout(this);
    String[] names = {tr("✅ حطها خلفية", "✅ Set background"), tr("✖ إلغاء", "✖ Cancel")};
    for (int i = 0; i < 2; i++) {
      boolean save = i == 0;
      TextView b = label(names[i], 16);
      b.setTextColor(Color.WHITE);
      b.setPadding(dp(10), dp(16), dp(10), dp(16));
      b.setBackground(save ? face(0xffd63cff, 0xff6a2bd9, 0xffffc2f0) : face(0xff5a5270, 0xff39324d, 0xff9a8ab8));
      b.setOnClickListener(v -> {
        if (save) {
          try (java.io.OutputStream out = new java.io.FileOutputStream(new java.io.File(getFilesDir(), "user_bg.jpg"))) {
            cropper.result().compress(Bitmap.CompressFormat.JPEG, 90, out);
          } catch (Exception e) { toast(e); }
        }
        dialog.dismiss();
        if (save) try { home(); } catch (Exception e) { toast(e); }
      });
      row.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
    }
    page.addView(row);
    dialog.setContentView(page);
    dialog.show();
  }
    boolean fetchingApk;
  Uri readyApk;

  void install(Uri file) {
    startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(file, APK)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
  }

  @Override protected void onResume() {
    super.onResume();
    if (readyApk == null) return;
    Uri file = readyApk;
    readyApk = null;
    install(file);
  }

  @Override void update() {
    if (Build.VERSION.SDK_INT < 29) { super.update(); return; }
    if (fetchingApk) return;
    fetchingApk = true;
    String link = apkUrl;
    status.setText(tr("التحديث: عم يتصل...", "Update: connecting..."));
    new Thread(() -> {
      java.io.File part = new java.io.File(getCacheDir(), "update_" + link.hashCode() + ".part");
      boolean complete = false;
      String error = "";
      for (int attempt = 0; attempt < 5 && !complete; attempt++) {
        try {
          long have = part.length();
          java.net.HttpURLConnection c = (java.net.HttpURLConnection) new java.net.URL(link).openConnection();
          c.setConnectTimeout(15000);
          c.setReadTimeout(20000);
          if (have > 0) c.setRequestProperty("Range", "bytes=" + have + "-");
          int code = c.getResponseCode();
          if (code == 416) { part.delete(); continue; }
          if (code != 200 && code != 206) throw new java.io.IOException("HTTP " + code);
          boolean more = code == 206;
          if (!more) have = 0;
          long length = c.getContentLengthLong(), total = have + length, got = have;
          try (java.io.InputStream in = c.getInputStream();
               java.io.OutputStream out = new java.io.FileOutputStream(part, more)) {
            byte[] buffer = new byte[65536];
            int shown = -1;
            for (int n; (n = in.read(buffer)) > 0; ) {
              out.write(buffer, 0, n);
              got += n;
              int percent = length > 0 ? (int) (got * 100 / total) : 0;
              if (percent != shown) {
                shown = percent;
                runOnUiThread(() -> status.setText(tr("التحديث: ", "Update: ") + percent + "%"));
              }
            }
          }
          complete = length <= 0 || got >= total;
        } catch (Exception e) {
          error = String.valueOf(e.getMessage());
          runOnUiThread(() -> status.setText(tr("الاتصال ضعيف، عم جرّب من جديد...", "Retrying...")));
          SystemClock.sleep(2000);
        }
      }
      Uri file = null;
      if (complete) {
        try {
          android.content.ContentValues values = new android.content.ContentValues();
          values.put(MediaStore.Downloads.DISPLAY_NAME, "InstallMedia_update_" + System.currentTimeMillis() + ".apk");
          values.put(MediaStore.Downloads.MIME_TYPE, APK);
          file = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
          try (java.io.OutputStream out = getContentResolver().openOutputStream(file)) {
            java.nio.file.Files.copy(part.toPath(), out);
          }
          part.delete();
        } catch (Exception e) {
          error = String.valueOf(e.getMessage());
          file = null;
        }
      }
      Uri result = file;
      String why = error;
      runOnUiThread(() -> {
        fetchingApk = false;
        if (result == null) {
          status.setText(tr("ما قدرت نزّل التحديث. جرّب شبكة تانية أو شغّل الـ VPN", "Update failed. Try another network or a VPN")
              + "\n" + why);
          return;
        }
        status.setText(tr("التحديث جاهز ✅", "Update ready ✅"));
        if (hasWindowFocus()) install(result);
        else readyApk = result;
      });
    }).start();
  }

  void copyMenu(java.util.List<String> rows, java.util.List<String> values) {
    Dialog dialog = new Dialog(this);
    dialog.requestWindowFeature(1);
    LinearLayout items = new LinearLayout(this);
    items.setOrientation(LinearLayout.VERTICAL);
    items.setPadding(dp(14), dp(14), dp(14), dp(14));
    items.setBackground(face(0xff2a0f55, 0xff0d0522, 0xff9d4dff));
    TextView title = label(tr("✨ اضغط على الشي اللي بدك تنسخه", "✨ Tap what you want to copy"), 17);
    title.setTextColor(Color.WHITE);
    title.setTypeface(Typeface.DEFAULT_BOLD);
    title.setPadding(0, dp(6), 0, dp(10));
    items.addView(title);
    for (int i = 0; i <= rows.size(); i++) {
      boolean close = i == rows.size();
      boolean top = !close && (rows.get(i).startsWith("📋") || rows.get(i).startsWith("#️⃣"));
      String value = close ? "" : values.get(i);
      TextView t = label(close ? tr("إغلاق", "Close") : rows.get(i), top || close ? 16 : 14);
      t.setTextColor(Color.WHITE);
      t.setPadding(dp(14), dp(12), dp(14), dp(12));
      t.setBackground(top ? face(0xffd63cff, 0xff6a2bd9, 0xffffc2f0)
          : close ? face(0xff5a5270, 0xff39324d, 0xff9a8ab8) : face(0xee3a1a6e, 0xee1c0a3d, 0xff7b4fd0));
      if (!top && !close) {
        t.setGravity(8388611);
        t.setTextDirection(View.TEXT_DIRECTION_FIRST_STRONG);
      }
      if (!close && rows.get(i).startsWith("📝")) {
        t.setMaxLines(5);
        t.setEllipsize(TextUtils.TruncateAt.END);
      }
      t.setOnClickListener(v -> {
        if (!close) clip(value);
        else dialog.dismiss();
      });
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
      p.setMargins(0, dp(4), 0, dp(4));
      items.addView(t, p);
    }
    ScrollView scroll = new ScrollView(this);
    scroll.addView(items);
    dialog.setContentView(scroll);
    dialog.show();
    dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
    dialog.getWindow().setLayout(-1, -2);
  }

  @Override String reason(String error) {
    if (error.toLowerCase().contains("no video"))
      return tr("❌ الموقع ما رجّع فيديو\nإذا المنشور صورة أو خاص، أو الموقع طالب تسجيل دخول",
          "❌ The site returned no video\nThe post may be a photo, private, or require login");
    return super.reason(error);
  }

  @Override void caption(String url) {
    if (!url.startsWith("http")) { toast(tr("الصق رابط أولاً", "Paste a link first")); return; }
    if (!url.contains("instagram.")) { super.caption(url); return; }
    java.util.regex.Matcher link = java.util.regex.Pattern.compile("(?:comment_id=|/c/)(\\d+)").matcher(url);
    String wanted = link.find() ? link.group(1) : "";
    busy();
    notice.setText(tr("⏳ عم جيب الوصف والتعليقات، استنى شوي", "⏳ Getting caption and comments"));
    new Thread(() -> {
      try {
        com.chaquo.python.PyObject b = py(getApplicationContext()).getBuiltins(), ns = b.callAttr("dict");
        b.callAttr("exec", String.join("\n",
            "import yt_dlp",
            "def d(u):",
            "    o = {'quiet': True, 'getcomments': True, 'ignore_no_formats_error': True}",
            "    with yt_dlp.YoutubeDL(o) as y:",
            "        i = y.extract_info(u, download=False)",
            "    c = [str(x.get('id')) + chr(31) + (x.get('author') or '') + ': ' + (x.get('text') or '') for x in (i.get('comments') or [])]",
            "    return chr(30).join([i.get('description') or i.get('title') or ''] + c)"), ns);
        String[] got = ns.callAttr("get", "d").call(url).toString().split(String.valueOf((char) 30), -1);
        String text = got[0];
        StringBuilder tags = new StringBuilder(), comments = new StringBuilder();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("#[\\p{L}\\p{M}\\p{N}_]+").matcher(text);
        while (m.find()) tags.append(m.group()).append(' ');
        java.util.List<String> rows = new java.util.ArrayList<>(), values = new java.util.ArrayList<>();
        String mine = null;
        for (int i = 1; i < got.length; i++) {
          String[] part = got[i].split(String.valueOf((char) 31), 2);
          if (part.length < 2) continue;
          comments.append(part[1]).append('\n');
          if (!wanted.isEmpty() && part[0].equals(wanted)) mine = part[1];
          rows.add("💬 " + part[1]);
          values.add(part[1]);
        }
        if (mine != null) {
          rows.clear();
          values.clear();
          rows.add("⭐ " + mine);
          values.add(mine);
        } else {
          rows.add(0, tr("📋 نسخ وصف وهاشتاغات وتعليقات", "📋 Copy everything"));
          values.add(0, text + "\n\n" + comments);
          rows.add(1, tr("#️⃣ نسخ الهاشتاغات", "#️⃣ Copy hashtags"));
          values.add(1, tags.toString());
          rows.add(2, "📝 " + text);
          values.add(2, text);
        }
        boolean missing = !wanted.isEmpty() && mine == null;
        runOnUiThread(() -> {
          free();
          status.setText(missing ? tr("انستغرام ما رجّع التعليق اللي بعتّه", "Instagram did not return that comment") : "");
          copyMenu(rows, values);
        });
      } catch (Exception e) {
        String why = String.valueOf(e.getMessage());
        runOnUiThread(() -> {
          free();
          status.setText(reason(why) + "\n\n" + tr("السبب: ", "Details: ")
              + why.substring(0, Math.min(200, why.length())));
        });
      }
    }).start();
  }

  @Override TextView text(String v) {
    boolean credit = v.startsWith("المطور: OZEX") || v.startsWith("Developer: OZEX");
    if (credit && cfg != null && !cfg.optString("app_version").isEmpty())
      v = v.substring(0, v.length() - VERSION.length()) + cfg.optString("app_version");
    return super.text(v);
  }
  @Override void beforeBack() {
    super.beforeBack();
    if (!tab.isEmpty()) return;
    item("🔢 رقم النسخة تحت المطور", "#8a2be2", () -> change("رقم النسخة", cfg, "app_version"));
    super.beforeBack();
  }

  String translate(String s) { return s; }

  @Override String tr(String ar, String eng) {
    if (cfg != null && ar.startsWith("⚠️ ضروري تشوفوه") && !cfg.optString("vpn_msg").isEmpty())
      return translate(cfg.optString("vpn_msg"));
    return super.tr(ar, eng);
  }

  boolean flag(String key, String id, boolean def) {
    JSONObject m = cfg.optJSONObject(key);
    return m == null ? def : m.optBoolean(id, def);
  }
  void setFlag(String key, String id, boolean value) throws Exception {
    JSONObject m = cfg.optJSONObject(key);
    if (m == null) m = new JSONObject();
    cfg.put(key, m.put(id, value));
  }
  boolean vpnDefault(String id) {
    return id.equals("ig") || id.equals("yt") || id.equals("pin") || id.equals("tt");
  }
  String warning() {
    return tr("⚠️ ضروري تشوفوه\nطفّي الـ VPN قبل ما تنزّل", "⚠️ Important\nTurn off your VPN before downloading");
  }
  TextView alert(String message) {
    TextView t = label(message, 17);
    t.setTextColor(Color.WHITE);
    t.setTypeface(Typeface.DEFAULT_BOLD);
    GradientDrawable g = shape(0xffd32f2f);
    g.setStroke(dp(2), 0xffffcdd2);
    t.setBackground(g);
    t.setPadding(dp(14), dp(12), dp(14), dp(12));
    return t;
  }
  String downMessage() {
    String custom = cfg.optString("sec_msg");
    return custom.isEmpty()
        ? tr("🛠 هالقسم بالصيانة حالياً\nارجع بعد شوي", "🛠 This section is under maintenance\nPlease come back later")
        : translate(custom);
  }
  void closed(String title) {
    screen(title);
    View head = box.getChildAt(0), state = status;
    TextView note = alert(downMessage());
    box.addView(note);
    Button back = button(tr("رجوع", "Back"), "#8a2be2", this::home);
    LinearLayout page = box;
    page.post(() -> {
      for (int i = page.getChildCount() - 1; i >= 0; i--) {
        View v = page.getChildAt(i);
        if (v != head && v != state && v != note && v != back) page.removeViewAt(i);
      }
    });
  }

  @Override void page(JSONObject o) throws Exception {
    String id = o.getString("id");
    if (flag("maint_sec", id, false)) {
      closed(name(id));
      return;
    }
    super.page(o);
    if (id.equals("ig")) {
      String old = tr("📝 الوصف والهاشتاغات", "📝 Caption and hashtags");
      for (int i = 0; i < box.getChildCount(); i++) {
        View v = box.getChildAt(i);
        if (v instanceof Button && ((Button) v).getText().toString().equals(old))
          ((Button) v).setText(tr("📝 نسخ وصف وهاشتاغات وتعليقات", "📝 Copy caption, tags and comments"));
      }
    }
    if (flag("vpn_sec", id, vpnDefault(id))) box.addView(alert(warning()), 1);
  }
  @Override void web(String start) throws Exception {
    if (flag("maint_sec", "chrome", false)) closed("Google Chrome");
    else super.web(start);
  }
  @Override void photos() throws Exception {
    if (flag("maint_sec", "photos", false)) closed(tr("تعديل الصور", "Photo editing"));
    else super.photos();
  }

  void explain(String text) {
    TextView t = label(text, 13);
    t.setPadding(dp(8), dp(12), dp(8), dp(4));
    box.addView(t);
  }
  void controls(String id, String title, boolean vpn) throws Exception {
    explain("━━━━  " + title + "  ━━━━");
    toggle("🚧 صيانة " + title, flag("maint_sec", id, false), v -> setFlag("maint_sec", id, v.equals("1")));
    if (vpn) toggle("⚠️ تنبيه VPN", flag("vpn_sec", id, vpnDefault(id)), v -> setFlag("vpn_sec", id, v.equals("1")));
  }

  @Override void admin() throws Exception {
    if (!tab.equals("alerts")) {
      super.admin();
      if (tab.equals("stats")) {
        long latest = Math.max(versionCode(), Long.parseLong(pref("upd_tag", "0")));
        TextView line = text("🚀 عم أحسب المستخدمين على آخر تحديث...");
        line.setTextSize(19);
        beforeBack();
        new Thread(() -> {
          String out = "🚀 المستخدمين على آخر تحديث (" + latest + "): " + value("v_" + latest);
          runOnUiThread(() -> line.setText(out));
        }).start();
      }
      if (tab.isEmpty()) {
        item("🚧 الصيانة والتنبيهات\nإيقاف قسم لحاله ورسائل التنبيه", "#d32f2f", () -> go("alerts"));
        beforeBack();
      }
      return;
    }
    screen("🚧 الصيانة والتنبيهات");
    explain("رسالة التنبيه الأحمر اللي بتطلع فوق الأقسام. اتركها فاضية لترجع الأصلية.");
    item("✏️ تعديل رسالة الـ VPN", "#8a2be2", () -> change("رسالة التنبيه", cfg, "vpn_msg"));
    explain("الرسالة اللي بيشوفها الناس لما يفوتوا على قسم مسكّر للصيانة.");
    item("✏️ تعديل رسالة صيانة القسم", "#8a2be2", () -> change("رسالة الصيانة", cfg, "sec_msg"));
    explain("الصيانة: بتسكّر هالقسم بس، والباقي بيضل شغال.\nتنبيه VPN: بيظهر أو بيخفي المربع الأحمر.\nلتسكير التطبيق كله: النصوص والروابط ← وضع الصيانة.");
    JSONArray a = cfg.getJSONArray("sections");
    for (int i = 0; i < a.length(); i++) {
      String id = a.getJSONObject(i).getString("id");
      controls(id, name(id), !(id.equals("cut") || id.equals("hd")));
    }
    controls("chrome", "Google Chrome", false);
    controls("photos", "تعديل الصور", false);
    item("⬅️ رجوع", "#8888aa", () -> go(""));
    backdrop();
    ((ScrollView) box.getParent()).setForeground(null);
  }
}
