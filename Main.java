package com.media.app;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.util.Base64;
import android.widget.*;
import ai.onnxruntime.*;
import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.FloatBuffer;
import java.util.Collections;

public class MainActivity extends Activity {
  static final String REPO = "hmodh872010-lgtm/media-app";
  static final String API = "https://api.github.com/repos/" + REPO;
  final String[] COLORS = {"#2481cc", "#31a24c", "#d14e4e", "#555555"};
  interface Act { void run() throws Exception; }
  interface Str { void on(String v) throws Exception; }
  JSONObject cfg; LinearLayout box; TextView status; String sec = "", sha; boolean atHome;

  protected void onCreate(Bundle b) {
    super.onCreate(b);
    if (!Python.isStarted()) Python.start(new AndroidPlatform(this));
    try { cfg = new JSONObject(pref("cfg", defaults())); home(); } catch (Exception e) { toast(e); }
    work(() -> {
      String t = http("GET", "https://raw.githubusercontent.com/" + REPO + "/main/config.json?t=" + System.currentTimeMillis(), null);
      getPreferences(0).edit().putString("cfg", t).apply();
      runOnUiThread(() -> { try { cfg = new JSONObject(t); if (atHome) home(); } catch (Exception e) { toast(e); } });
    });
  }
  String defaults() throws Exception {
    String[][] d = {{"ig","📸 انستغرام"},{"tt","🎵 تيك توك"},{"yt","▶️ يوتيوب"},{"x","🐦 تويتر (X)"},{"cut","✂️ إزالة الخلفية"},{"hd","✨ تحسين الجودة"}};
    JSONArray a = new JSONArray();
    for (int i = 0; i < d.length; i++)
      a.put(new JSONObject().put("id", d[i][0]).put("name", d[i][1]).put("color", COLORS[i / 2]).put("desc", "").put("off", false));
    return new JSONObject().put("welcome", "أهلاً! اختار قسم").put("maint", false)
        .put("maint_msg", "التطبيق بالصيانة").put("support", "").put("sections", a).toString();
  }
  String pref(String k, String d) { return getPreferences(0).getString(k, d); }
  void toast(Object o) { Toast.makeText(this, String.valueOf(o), Toast.LENGTH_LONG).show(); }

  void screen(String title) {
    atHome = false;
    ScrollView s = new ScrollView(this);
    box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setPadding(40, 100, 40, 40);
    s.addView(box);
    setContentView(s);
    text(title).setTextSize(24);
    status = text("");
  }
  TextView text(String v) {
    TextView t = new TextView(this);
    t.setText(v); t.setTextSize(16); t.setGravity(17); t.setPadding(0, 16, 0, 16);
    box.addView(t);
    return t;
  }
  Button button(String label, String color, Act a) {
    Button x = new Button(this);
    x.setText(label); x.setTextSize(18); x.setAllCaps(false);
    x.getBackground().setTint(Color.parseColor(color));
    x.setOnClickListener(v -> { try { a.run(); } catch (Exception e) { toast(e); } });
    box.addView(x);
    return x;
  }
  void home() throws Exception {
    screen("Install Media");
    atHome = true;
    box.getChildAt(0).setOnLongClickListener(v -> { login(); return true; });
    if (cfg.getBoolean("maint")) { text(cfg.getString("maint_msg")); return; }
    text(cfg.getString("welcome"));
    JSONArray a = cfg.getJSONArray("sections");
    for (int i = 0; i < a.length(); i++) {
      JSONObject o = a.getJSONObject(i);
      if (!o.getBoolean("off")) button(o.getString("name"), o.getString("color"), () -> page(o));
    }
    String help = cfg.getString("support");
    if (help.length() > 0) button("📞 تواصل مع الدعم", COLORS[3],
        () -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(help))));
  }
  void page(JSONObject o) throws Exception {
    sec = o.getString("id");
    screen(o.getString("name"));
    text(o.getString("desc"));
    if (sec.equals("cut") || sec.equals("hd")) {
      button("اختيار صورة", o.getString("color"), () ->
          startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), 1));
    } else {
      EditText link = new EditText(this);
      link.setHint("الصق الرابط");
      box.addView(link);
      button("تنزيل", o.getString("color"), () -> {
        String url = link.getText().toString().trim();
        status.setText("جار التحميل...");
        work(() -> {
          File f = new File(Python.getInstance().getModule("dl")
              .callAttr("download", url, getCacheDir().getPath()).toString());
          save(read(new FileInputStream(f)), f.getName());
          f.delete();
        });
      });
    }
    button("رجوع", COLORS[3], this::home);
  }
  public void onBackPressed() {
    if (atHome) finish(); else try { home(); } catch (Exception e) { toast(e); }
  }
  void work(Act a) {
    new Thread(() -> {
      try { a.run(); }
      catch (Throwable e) { runOnUiThread(() -> { if (status != null) status.setText("فشل: " + e.getMessage()); }); }
    }).start();
  }
  static byte[] read(InputStream in) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte[] buf = new byte[65536];
    for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
    in.close();
    return out.toByteArray();
  }
  void save(byte[] data, String name) throws IOException {
    String msg = "تم الحفظ بمجلد Download";
    if (Build.VERSION.SDK_INT >= 29) {
      ContentValues v = new ContentValues();
      v.put(MediaStore.Downloads.DISPLAY_NAME, name);
      try (OutputStream out = getContentResolver().openOutputStream(
          getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v))) { out.write(data); }
    } else {
      File f = new File(getExternalFilesDir(null), name);
      try (OutputStream out = new FileOutputStream(f)) { out.write(data); }
      msg = "تم الحفظ: " + f.getPath();
    }
    String m = msg;
    runOnUiThread(() -> status.setText(m));
  }

  protected void onActivityResult(int req, int res, Intent data) {
    if (res != RESULT_OK || data == null) return;
    status.setText("جار المعالجة...");
    work(() -> {
      byte[] raw = read(getContentResolver().openInputStream(data.getData()));
      Bitmap src = BitmapFactory.decodeByteArray(raw, 0, raw.length);
      boolean cut = sec.equals("cut");
      float k = Math.min(1f, (cut ? 2048f : 1024f) / Math.max(src.getWidth(), src.getHeight()));
      src = Bitmap.createScaledBitmap(src, (int) (src.getWidth() * k), (int) (src.getHeight() * k), true);
      Bitmap out = cut ? cutout(src) : enhance(src);
      ByteArrayOutputStream bytes = new ByteArrayOutputStream();
      out.compress(cut ? Bitmap.CompressFormat.PNG : Bitmap.CompressFormat.JPEG, 95, bytes);
      save(bytes.toByteArray(), "img_" + System.currentTimeMillis() + (cut ? ".png" : ".jpg"));
    });
  }
  float[][][] infer(OrtSession s, Bitmap b, boolean norm) throws Exception {
    int w = b.getWidth(), h = b.getHeight(), n = w * h;
    int[] p = new int[n];
    b.getPixels(p, 0, w, 0, 0, w, h);
    float[] in = new float[3 * n], mean = {.485f, .456f, .406f}, dev = {.229f, .224f, .225f};
    for (int i = 0; i < n; i++)
      for (int c = 0; c < 3; c++) {
        float v = ((p[i] >> (16 - 8 * c)) & 255) / 255f;
        in[c * n + i] = norm ? (v - mean[c]) / dev[c] : v;
      }
    OrtEnvironment env = OrtEnvironment.getEnvironment();
    try (OnnxTensor t = OnnxTensor.createTensor(env, FloatBuffer.wrap(in), new long[]{1, 3, h, w});
         OrtSession.Result r = s.run(Collections.singletonMap(s.getInputNames().iterator().next(), t))) {
      return ((float[][][][]) r.get(0).getValue())[0];
    }
  }
  OrtSession model(String name) throws Exception {
    return OrtEnvironment.getEnvironment().createSession(read(getAssets().open(name)));
  }
  Bitmap cutout(Bitmap src) throws Exception {
    try (OrtSession s = model("cut.onnx")) {
      float[][] m = infer(s, Bitmap.createScaledBitmap(src, 320, 320, true), true)[0];
      float lo = 1e9f, hi = -1e9f;
      for (float[] row : m) for (float v : row) { lo = Math.min(lo, v); hi = Math.max(hi, v); }
      int[] a = new int[320 * 320];
      for (int i = 0; i < a.length; i++)
        a[i] = (int) (255 * (m[i / 320][i % 320] - lo) / (hi - lo + 1e-6f)) << 24;
      Bitmap mask = Bitmap.createScaledBitmap(Bitmap.createBitmap(a, 320, 320, Bitmap.Config.ARGB_8888),
          src.getWidth(), src.getHeight(), true);
      Bitmap out = src.copy(Bitmap.Config.ARGB_8888, true);
      out.setHasAlpha(true);
      Paint paint = new Paint();
      paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
      new Canvas(out).drawBitmap(mask, 0, 0, paint);
      return out;
    }
  }
  Bitmap enhance(Bitmap src) throws Exception {
    int w = src.getWidth(), h = src.getHeight();
    Bitmap out = Bitmap.createBitmap(w * 4, h * 4, Bitmap.Config.ARGB_8888);
    try (OrtSession s = model("hd.onnx")) {
      for (int y = 0; y < h; y += 192)
        for (int x = 0; x < w; x += 192) {
          int x0 = Math.max(x - 12, 0), y0 = Math.max(y - 12, 0);
          float[][][] r = infer(s, Bitmap.createBitmap(src, x0, y0,
              Math.min(x + 204, w) - x0, Math.min(y + 204, h) - y0), false);
          int tw = Math.min(192, w - x) * 4, th = Math.min(192, h - y) * 4;
          int[] p = new int[tw * th];
          for (int i = 0; i < p.length; i++) {
            int px = (x - x0) * 4 + i % tw, py = (y - y0) * 4 + i / tw, color = 255;
            for (int c = 0; c < 3; c++)
              color = (color << 8) | (int) (Math.max(0, Math.min(1, r[c][py][px])) * 255 + .5f);
            p[i] = color;
          }
          out.setPixels(p, 0, tw, x * 4, y * 4, tw, th);
        }
    }
    return out;
  }

  String http(String method, String url, String body) throws Exception {
    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
    c.setRequestMethod(method);
    String token = pref("token", "");
    if (url.startsWith(API) && token.length() > 0) c.setRequestProperty("Authorization", "Bearer " + token);
    if (body != null) { c.setDoOutput(true); c.getOutputStream().write(body.getBytes("UTF-8")); }
    if (c.getResponseCode() >= 300) throw new IOException("HTTP " + c.getResponseCode());
    return new String(read(c.getInputStream()), "UTF-8");
  }
  void ask(String title, String old, Str done) {
    EditText e = new EditText(this);
    e.setText(old);
    new AlertDialog.Builder(this).setTitle(title).setView(e).setPositiveButton("حفظ", (d, i) -> {
      try { done.on(e.getText().toString().trim()); } catch (Exception x) { toast(x); }
    }).show();
  }
  void login() {
    Str enter = t -> {
      getPreferences(0).edit().putString("token", t).apply();
      status.setText("عم اتأكد...");
      work(() -> {
        if (!new JSONObject(http("GET", API, null)).getJSONObject("permissions").getBoolean("push"))
          throw new IOException("غير مسموح");
        try {
          JSONObject f = new JSONObject(http("GET", API + "/contents/config.json", null));
          sha = f.getString("sha");
          cfg = new JSONObject(new String(Base64.decode(f.getString("content"), 0), "UTF-8"));
        } catch (IOException first) { if (!first.getMessage().endsWith("404")) throw first; }
        runOnUiThread(() -> { try { admin(); } catch (Exception e) { toast(e); } });
      });
    };
    String saved = pref("token", "");
    try { if (saved.length() > 0) enter.on(saved); else ask("مفتاح الأدمن", "", enter); }
    catch (Exception e) { toast(e); }
  }
  void push() throws Exception {
    admin();
    status.setText("عم احفظ...");
    JSONObject body = new JSONObject().put("message", "config")
        .put("content", Base64.encodeToString(cfg.toString().getBytes("UTF-8"), Base64.NO_WRAP));
    if (sha != null) body.put("sha", sha);
    work(() -> {
      sha = new JSONObject(http("PUT", API + "/contents/config.json", body.toString()))
          .getJSONObject("content").getString("sha");
      runOnUiThread(() -> status.setText("تم الحفظ ✅"));
    });
  }
  void field(String label, JSONObject o, String key) {
    button(label, COLORS[0], () -> ask(label, o.getString(key), v -> { o.put(key, v); push(); }));
  }
  void admin() throws Exception {
    screen("لوحة الأدمن");
    field("رسالة الترحيب", cfg, "welcome");
    field("رسالة الصيانة", cfg, "maint_msg");
    field("رابط الدعم (https://t.me/...)", cfg, "support");
    button(cfg.getBoolean("maint") ? "الصيانة: مفعّلة" : "الصيانة: مطفية", COLORS[2],
        () -> { cfg.put("maint", !cfg.getBoolean("maint")); push(); });
    JSONArray a = cfg.getJSONArray("sections");
    for (int i = 0; i < a.length(); i++) {
      int n = i;
      JSONObject o = a.getJSONObject(i);
      button((o.getBoolean("off") ? "🔴 " : "🟢 ") + o.getString("name"), o.getString("color"), () -> edit(a, n));
    }
    button("خروج", COLORS[3], this::home);
  }
  void edit(JSONArray a, int i) {
    String[] items = {"الاسم", "الوصف", "تشغيل / إيقاف", "تغيير اللون", "لفوق", "لتحت"};
    new AlertDialog.Builder(this).setItems(items, (d, w) -> {
      try {
        JSONObject o = a.getJSONObject(i);
        if (w < 2) { String key = w == 0 ? "name" : "desc"; ask(items[w], o.getString(key), v -> { o.put(key, v); push(); }); return; }
        if (w == 2) o.put("off", !o.getBoolean("off"));
        if (w == 3) {
          int c = 0;
          while (c < 3 && !COLORS[c].equals(o.getString("color"))) c++;
          o.put("color", COLORS[(c + 1) % 4]);
        }
        int j = w == 4 ? i - 1 : w == 5 ? i + 1 : i;
        if (j >= 0 && j < a.length() && j != i) { a.put(i, a.getJSONObject(j)); a.put(j, o); }
        push();
      } catch (Exception e) { toast(e); }
    }).show();
  }
}
