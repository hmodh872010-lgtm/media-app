package com.media.app;
import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import com.chaquo.python.PyObject;
import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;
import org.json.*;
import java.io.*;

public class Skin extends Last {
  static final String PURPLE = "#8a2be2";
  static final String[] ACCENTS = {"", "#ff6ec7", "#4da3ff", "#31d26a", "#ff5252"};
  static final String PIC = String.join("\n",
    "import yt_dlp, urllib.request as u",
    "def pic(url, folder):",
    "    with yt_dlp.YoutubeDL({'ignore_no_formats_error': True}) as y:",
    "        info = y.extract_info(url, download=False)",
    "    if info.get('entries'): info = next((e for e in info['entries'] if e and not e.get('formats')), info)",
    "    if info.get('entries') or info.get('formats') or info.get('url'): return ''",
    "    pics = [t for t in info.get('thumbnails') or [] if t.get('url')]",
    "    if not pics: return ''",
    "    src = max(pics, key=lambda t: (t.get('width') or 0) * (t.get('height') or 0))['url']",
    "    path = folder + '/pinpic.jpg'",
    "    data = u.urlopen(u.Request(src, headers={'User-Agent': 'Mozilla/5.0'}), timeout=30).read()",
    "    open(path, 'wb').write(data)",
    "    return path");
  Bitmap neon;
  String drawn = "";
  final java.util.List<View> hidden = new java.util.ArrayList<>();
  TextView notice;
  long offered = -1;

  static synchronized Python py(Context c) {
    if (!Python.isStarted()) Python.start(new AndroidPlatform(c));
    return Python.getInstance();
  }

  @Override protected void onCreate(Bundle b) {
    Thread.UncaughtExceptionHandler old = Thread.getDefaultUncaughtExceptionHandler();
    Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
      getPreferences(0).edit().putString("crash", android.util.Log.getStackTraceString(e)).commit();
      if (old != null) old.uncaughtException(t, e);
    });
    super.onCreate(b);
    String crash = pref("crash", "");
    if (crash.isEmpty()) return;
    getPreferences(0).edit().remove("crash").apply();
    new AlertDialog.Builder(this).setTitle("التطبيق سكّر آخر مرة")
        .setMessage(crash.substring(0, Math.min(1500, crash.length())))
        .setPositiveButton("نسخ", (d, w) -> ((android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
            .setPrimaryClip(android.content.ClipData.newPlainText("crash", crash)))
        .setNegativeButton("إغلاق", null).show();
  }

  @Override protected void onResume() {
    super.onResume();
    if (apkUrl == null) return;
    android.app.DownloadManager dm = (android.app.DownloadManager) getSystemService(DOWNLOAD_SERVICE);
    long id = -1;
    try (android.database.Cursor c = dm.query(new android.app.DownloadManager.Query()
        .setFilterByStatus(android.app.DownloadManager.STATUS_SUCCESSFUL))) {
      while (c.moveToNext()) {
        if (apkUrl.equals(c.getString(c.getColumnIndex(android.app.DownloadManager.COLUMN_URI))))
          id = Math.max(id, c.getLong(c.getColumnIndex(android.app.DownloadManager.COLUMN_ID)));
      }
    }
    if (id < 0 || id == offered) return;
    android.net.Uri file = dm.getUriForDownloadedFile(id);
    if (file == null) return;
    offered = id;
    startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(file, APK)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
  }

  @Override boolean holiday() {
    return (cfg == null || on("xmas"))
        && System.currentTimeMillis() < new java.util.GregorianCalendar(2027, 0, 1).getTimeInMillis();
  }

  LayerDrawable face(int top, int bottom, int line) {
    GradientDrawable out = shape(0x558a2be2), in = shape(0);
    in.setColors(new int[]{top, bottom});
    in.setStroke(dp(2), line);
    LayerDrawable l = new LayerDrawable(new Drawable[]{out, in});
    l.setLayerInset(1, dp(3), dp(3), dp(3), dp(3));
    return l;
  }
  LayerDrawable look() {
    return light() ? face(0xf2f6efff, 0xf2e2d2ff, 0xff9d4dff) : face(0xe61a0b3d, 0xe6080316, 0xff9d4dff);
  }

  class Neon extends Drawable {
    final Paint p = new Paint(3);
    final float[] mesh = new float[9 * 15 * 2];
    float t;
    Neon(View owner) {
      ValueAnimator a = ValueAnimator.ofFloat(0, 6.2832f);
      a.setDuration(4000);
      a.setRepeatCount(-1);
      a.setInterpolator(null);
      a.addUpdateListener(v -> { t = (float) v.getAnimatedValue(); invalidateSelf(); });
      Skin.this.animate(owner, a);
    }
    public void draw(Canvas c) {
      float w = getBounds().width(), h = getBounds().height();
      c.drawColor(0xff05010f);
      if (neon == null) return;
      float k = Math.max(w / neon.getWidth(), h / neon.getHeight());
      float bw = neon.getWidth() * k, bh = neon.getHeight() * k;
      float x = (w - bw) / 2, y = (h - bh) / 2;
      int n = 0;
      for (int j = 0; j <= 14; j++)
        for (int i = 0; i <= 8; i++) {
          float side = Math.max(0, Math.abs(i / 8f - .5f) * 2 - .25f);
          mesh[n++] = x + bw * i / 8 + side * 28 * k * (float) Math.sin(t + j * .8f);
          mesh[n++] = y + bh * j / 14 + side * 18 * k * (float) Math.cos(t + i + j * .5f);
        }
      c.drawBitmapMesh(neon, 8, 14, mesh, 0, null, 0, p);
      c.save();
      c.translate(x + 470 * k, y + (715 + 18 * (float) Math.sin(t)) * k);
      float turn = (float) Math.cos(t);
      c.scale(Math.abs(turn) < .08f ? .08f : turn, 1);
      Path a = new Path();
      float[] q = {-58, -128, 58, -128, 58, -18, 142, -18, 0, 136, -142, -18, -58, -18};
      a.moveTo(q[0] * k, q[1] * k);
      for (int i = 2; i < q.length; i += 2) a.lineTo(q[i] * k, q[i + 1] * k);
      a.close();
      Paint s = new Paint(1);
      s.setStyle(Paint.Style.STROKE);
      s.setStrokeJoin(Paint.Join.ROUND);
      int[] colors = {0x338a2be2, 0x779d4dff, 0xffe6c7ff};
      float[] widths = {34, 18, 6};
      for (int i = 0; i < 3; i++) {
        s.setColor(colors[i]);
        s.setStrokeWidth(widths[i] * k);
        c.drawPath(a, s);
      }
      c.restore();
      if (light()) c.drawColor(0x99ffffff);
    }
    public void setAlpha(int a) {}
    public void setColorFilter(ColorFilter f) {}
    public int getOpacity() { return PixelFormat.OPAQUE; }
  }
    void backdrop() {
    getWindow().setStatusBarColor(0xff0a0118);
    if (holiday()) return;
    if (neon == null) neon = load("neon_bg.jpg");
    ScrollView s = (ScrollView) box.getParent();
    if (wall() == null) s.setBackground(new Neon(s));
  }
  @Override Bitmap wall() {
    if (!new File(getFilesDir(), "user_bg.jpg").exists() && cfg.optString("bg").equals("bg_1798293392917.jpg")) return null;
    return super.wall();
  }
  @Override void screen(String title) {
    super.screen(title);
    backdrop();
  }
  @Override Button button(String label, String color, Act a) {
    Button x = super.button(label, PURPLE, a);
    if (label.startsWith("📥")) {
      x.setBackground(face(0xff00c6a7, 0xff0077d9, 0xff8ffff0));
      x.setTextColor(Color.WHITE);
    } else if (label.startsWith("⭐")) {
      x.setBackground(face(0xffffd54a, 0xffff9f1c, 0xfffff0a0));
      x.setTextColor(0xff3a2200);
    } else x.setBackground(look());
    return x;
  }
  @Override GradientDrawable field() {
    GradientDrawable g = shape(light() ? 0xeef0e6ff : 0xdd140832);
    g.setStroke(dp(2), 0xff9d4dff);
    return g;
  }

  TextView label(String v, int size) {
    TextView t = new TextView(this);
    t.setText(v);
    t.setTextSize(size);
    t.setGravity(17);
    t.setTextColor(light() ? 0xff1d0b3a : Color.WHITE);
    return t;
  }
  LinearLayout card(String file, String title, String sub, boolean big, Act a) {
    LinearLayout r = new LinearLayout(this);
    r.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
    r.setGravity(16);
    r.setPadding(dp(12), dp(8), dp(10), dp(8));
    r.setBackground(look());
    int size = dp(big ? 46 : 42);
    if (file == null) {
      TextView dots = label("•••", 18);
      dots.setTextColor(Color.WHITE);
      dots.setBackground(shape(0xff6a1fd0));
      r.addView(dots, new LinearLayout.LayoutParams(size, size));
    } else {
      ImageView pic = new ImageView(this);
      r.addView(pic, new LinearLayout.LayoutParams(size, size));
      new Thread(() -> {
        Bitmap b = load(file);
        if (b != null) runOnUiThread(() -> pic.setImageDrawable(round(b, size)));
      }).start();
    }
    LinearLayout mid = new LinearLayout(this);
    mid.setOrientation(LinearLayout.VERTICAL);
    TextView first = label(title, big ? 16 : 15);
    first.setTypeface(Typeface.DEFAULT_BOLD);
    mid.addView(first);
    if (sub != null) mid.addView(label(sub, 11));
    r.addView(mid, new LinearLayout.LayoutParams(0, -2, 1));
    TextView go = label(big ? "⬇" : "›", 18);
    go.setTextColor(Color.WHITE);
    go.setBackground(shape(0xff7b2ff7));
    int g = dp(big ? 38 : 24);
    r.addView(go, new LinearLayout.LayoutParams(g, g));
    r.setOnClickListener(v -> v.animate().scaleX(.93f).scaleY(.93f).setDuration(90).withEndAction(() -> {
      v.animate().scaleX(1).scaleY(1).setDuration(90).start();
      try { a.run(); } catch (Exception e) { toast(e); }
    }).start());
    return r;
  }
  void accent(View v, String key) {
    String c = cfg.optString(key + "_accent");
    if (c.isEmpty()) return;
    v.setBackground(face(light() ? 0xf2f6efff : 0xe61a0b3d, light() ? 0xf2e2d2ff : 0xe6080316, Color.parseColor(c)));
  }

  String signature() {
    return cfg.toString() + apkUrl + light() + tr("a", "e") + holiday()
        + new File(getFilesDir(), "user_bg.jpg").lastModified();
  }

  @Override void home() throws Exception {
    if (atHome && drawn.equals(signature())) return;
    super.home();
    drawn = signature();
    if (cfg.getBoolean("maint")) return;
    int at = -1;
    for (int i = box.getChildCount() - 1; i >= 0; i--) {
      View v = box.getChildAt(i);
      boolean chrome = v instanceof Button && ((Button) v).getText().toString().startsWith("🌍");
      if (v instanceof LinearLayout || chrome) {
        box.removeViewAt(i);
        at = i;
      }
    }
    if (at < 0) at = box.getChildCount();
    JSONArray a = cfg.getJSONArray("sections");
    java.util.List<View> cards = new java.util.ArrayList<>();
    boolean editing = false;
    for (int i = 0; i < a.length(); i++) {
      JSONObject o = a.getJSONObject(i);
      if (o.getBoolean("off")) continue;
      String id = o.getString("id");
      if (id.equals("cut") || id.equals("hd")) { editing = true; continue; }
      String img = o.optString("img");
      cards.add(card(img.isEmpty() ? id + ".png" : img, name(id), tr("تحميل الفيديوهات", "Video download"), false, () -> page(o)));
    }
    if (editing && on("photos")) {
      String t = cfg.optString("photos_title"), img = cfg.optString("photos_img");
      LinearLayout c = card(img.isEmpty() ? null : img, t.isEmpty() ? tr("تعديل الصور", "Photo Edit") : t,
          tr("جودة وخلفية", "HD and BG"), false, this::photos);
      accent(c, "photos");
      cards.add(Math.max(0, Math.min(cards.size(), cfg.optInt("photos_pos", 99))), c);
    }
    int first = at;
    LinearLayout r = null;
    for (View c : cards) {
      if (r == null || r.getChildCount() == 2) {
        r = new LinearLayout(this);
        r.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        box.addView(r, at++);
      }
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(84), 1);
      p.setMargins(dp(3), dp(3), dp(3), dp(3));
      r.addView(c, p);
    }
    if (on("chrome")) {
      String t = cfg.optString("chrome_title"), img = cfg.optString("chrome_img");
      LinearLayout c = card(img.isEmpty() ? "chrome.png" : img,
          t.isEmpty() ? tr("تحميل من Google Chrome", "Download from Chrome") : t, null, true, () -> web(""));
      accent(c, "chrome");
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(72));
      p.setMargins(dp(12), dp(16), dp(12), dp(4));
      box.addView(c, first + Math.max(0, Math.min(at - first, cfg.optInt("chrome_pos", 0))), p);
    }
    for (int i = 0; i < box.getChildCount(); i++) {
      View v = box.getChildAt(i);
      if (!(v instanceof Button) || !((Button) v).getText().toString().startsWith("🚀")) continue;
      String msg = cfg.optString("update_msg");
      TextView tip = label(msg.isEmpty() ? tr("⚠️ شغّل الـ VPN للتحديث", "⚠️ Turn on your VPN to update") : msg, 13);
      tip.setTextColor(Color.WHITE);
      tip.setBackground(shape(0xccd32f2f));
      tip.setPadding(dp(12), dp(6), dp(12), dp(6));
      tip.setTag("keep");
      box.addView(tip, i + 1);
      break;
    }
  }

  void photos() throws Exception {
    String t = cfg.optString("photos_title"), desc = cfg.optString("photos_desc");
    screen(t.isEmpty() ? tr("تعديل الصور", "Photo editing") : t);
    if (!desc.isEmpty()) describe(desc, 1);
    JSONArray a = cfg.getJSONArray("sections");
    for (int i = 0; i < a.length(); i++) {
      JSONObject o = a.getJSONObject(i);
      String id = o.getString("id");
      if (o.getBoolean("off") || !(id.equals("cut") || id.equals("hd"))) continue;
      String img = o.optString("img");
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(90));
      p.setMargins(0, dp(8), 0, 0);
      box.addView(card(img.isEmpty() ? id + ".png" : img, name(id), null, false, () -> page(o)), p);
    }
    button(tr("رجوع", "Back"), PURPLE, this::home);
  }

  @Override void arrange(LinearLayout page) {
    if (page != box) return;
    super.arrange(page);
    String welcome = tr(cfg.optString("welcome"), "Welcome! Pick a section");
    for (int i = 0; i < page.getChildCount(); i++) {
      View v = page.getChildAt(i);
      if (!(v instanceof TextView) || v instanceof Button) continue;
      TextView t = (TextView) v;
      if (t.getText().toString().equals(welcome)) {
        t.setBackground(null);
        t.setTextSize(14);
        t.setTextColor(light() ? 0xff1d0b3a : Color.WHITE);
        t.setShadowLayer(6, 0, 0, light() ? Color.WHITE : Color.BLACK);
        t.setPadding(dp(8), dp(4), dp(8), dp(4));
      } else if (t.getBackground() != null && t.getTag() == null) t.setBackground(field());
    }
    if (atHome && page.getChildAt(0) instanceof LinearLayout) {
      LinearLayout top = (LinearLayout) page.getChildAt(0);
      for (int i = 0; i < top.getChildCount(); i++) {
        View b = top.getChildAt(i);
        b.setBackground(face(0xffd66ee8, 0xff7b8cff, 0xffffc2f0));
        ((TextView) b).setTextColor(Color.WHITE);
      }
    }
  }

  void paintButtons(ViewGroup group, boolean pin) {
    for (int i = 0; i < group.getChildCount(); i++) {
      View v = group.getChildAt(i);
      if (v instanceof Button) {
        v.setBackground(pin ? face(0xffffb36b, 0xffff7ab8, 0xffff8f5e) : face(0xffffd6ee, 0xffe0ccff, 0xffe39be8));
        ((Button) v).setTextColor(0xff3b0a45);
      } else if (v instanceof ViewGroup) paintButtons((ViewGroup) v, pin);
    }
  }
  @Override void page(JSONObject o) throws Exception {
    super.page(o);
    paintButtons(box, o.getString("id").equals("pin"));
  }
  @Override void web(String start) throws Exception {
    super.web(start);
    paintButtons(box, false);
  }

  void busy() {
    free();
    for (int i = 0; i < box.getChildCount(); i++) {
      View v = box.getChildAt(i);
      if ((v instanceof Button || v instanceof LinearLayout) && v.getVisibility() == View.VISIBLE) {
        v.setVisibility(View.GONE);
        hidden.add(v);
      }
    }
    notice = label(tr("⏳ جار التنزيل، استنى لحتى يخلص ولا تسكّر التطبيق", "⏳ Downloading, please keep the app open"), 16);
    notice.setBackground(field());
    notice.setPadding(dp(14), dp(14), dp(14), dp(14));
    box.addView(notice, Math.max(0, box.indexOfChild(status)));
  }
  void free() {
    for (View v : hidden) v.setVisibility(View.VISIBLE);
    hidden.clear();
    if (notice != null && notice.getParent() != null) ((ViewGroup) notice.getParent()).removeView(notice);
    notice = null;
  }
  String pinImage(String url) {
    if (!url.contains("pin.it") && !url.contains("pinterest.") && !url.contains("instagram.")) return "";
    try {
      Python python = py(getApplicationContext());
      PyObject ns = python.getBuiltins().callAttr("dict");
      python.getBuiltins().callAttr("exec", PIC, ns);
      return ns.callAttr("get", "pic").call(url, getCacheDir().getPath()).toString();
    } catch (Exception e) {
      return "";
    }
  }
  @Override void fetch(String url) throws Exception {
    runOnUiThread(this::busy);
    try {
      String path = pinImage(url);
      if (path.isEmpty()) super.fetch(url);
      else {
        File f = new File(path);
        save(read(new FileInputStream(f)),
            "InstallMedia_" + System.currentTimeMillis() + path.substring(path.lastIndexOf('.')));
        f.delete();
      }
    } finally { runOnUiThread(this::free); }
  }

  @Override void entry(LinearLayout list, AlertDialog d, String label, int color, Act a) {
    super.entry(list, d, label, 0xff9d4dff, a);
  }
  @Override void done() {
    super.done();
    status.setBackground(field());
    status.setTextColor(light() ? 0xff4b1299 : 0xffe6c7ff);
    status.setShadowLayer(0, 0, 0, 0);
  }
  @Override void describe(String body, int at) {
    super.describe(body, at);
    View v = box.getChildAt(at);
    v.setBackground(field());
    box.post(() -> box.post(() -> ((TextView) v).setTextColor(light() ? 0xff1d0b3a : Color.WHITE)));
  }

  void beforeBack() {
    View added = box.getChildAt(box.getChildCount() - 1);
    box.removeView(added);
    box.addView(added, box.getChildCount() - 1);
  }
  void shift(String key, int step, int max) throws Exception {
    int now = Math.min(max, cfg.optInt(key + "_pos", key.equals("chrome") ? 0 : max));
    cfg.put(key + "_pos", Math.max(0, Math.min(max, now + step)));
    push();
  }
  void editor(String key, String title, int max) throws Exception {
    screen(title);
    feature("إظهار القسم", key);
    item("✏️ تغيير الاسم", PURPLE, () -> change("الاسم", cfg, key + "_title"));
    item("📄 تغيير الوصف", PURPLE, () -> change("الوصف", cfg, key + "_desc"));
    item("🖼 تغيير الصورة", PURPLE, () -> { target = key + "_img"; pick(2); });
    item("↩️ الصورة الأصلية", PURPLE, () -> { cfg.put(key + "_img", ""); push(); });
    item("🎨 تغيير اللون", PURPLE, () -> {
      int i = java.util.Arrays.asList(ACCENTS).indexOf(cfg.optString(key + "_accent"));
      cfg.put(key + "_accent", ACCENTS[(i + 1) % ACCENTS.length]);
      push();
    });
    item("⬆️ قدّمه", PURPLE, () -> shift(key, -1, max));
    item("⬇️ أخّره", PURPLE, () -> shift(key, 1, max));
    item("⬅️ رجوع", PURPLE, () -> go("sections"));
  }
  @Override void admin() throws Exception {
    if (tab.equals("chrome")) editor("chrome", "🌍 Google Chrome", 3);
    else if (tab.equals("photos")) editor("photos", "🖼 تعديل الصور", 5);
    else {
      super.admin();
      if (tab.equals("sections")) {
        item((on("photos") ? "🟢 " : "🔴 ") + "تعديل الصور", PURPLE, () -> go("photos"));
        beforeBack();
      } else if (tab.equals("features")) {
        feature("🎄 زينة الكريسماس (لحد 1/1/2027)", "xmas");
        beforeBack();
        item("✏️ تنبيه الـ VPN تحت زر التحديث", PURPLE, () -> change("تنبيه التحديث", cfg, "update_msg"));
        beforeBack();
      }
      backdrop();
    }
    ((ScrollView) box.getParent()).setForeground(null);
  }

  @Override protected void onActivityResult(int req, int res, Intent data) {
    if (req != 2 || target == null || !target.endsWith("_img")) { super.onActivityResult(req, res, data); return; }
    if (res != RESULT_OK || data == null) return;
    String key = target;
    status.setText("عم ارفع الصورة...");
    work(() -> {
      byte[] raw = read(getContentResolver().openInputStream(data.getData()));
      Bitmap b = BitmapFactory.decodeByteArray(raw, 0, raw.length);
      int side = Math.min(b.getWidth(), b.getHeight());
      b = Bitmap.createBitmap(b, (b.getWidth() - side) / 2, (b.getHeight() - side) / 2, side, side);
      b = Bitmap.createScaledBitmap(b, 256, 256, true);
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      b.compress(Bitmap.CompressFormat.PNG, 100, out);
      String file = key + "_" + System.currentTimeMillis() + ".png";
      JSONObject body = new JSONObject().put("message", "image")
          .put("content", android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP));
      http("PUT", API + "/contents/logos/" + file, body.toString());
      runOnUiThread(() -> {
        try { cfg.put(key, file); push(); } catch (Exception e) { toast(e); }
      });
    });
  }
}
