package com.media.app;
import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.*;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.util.Size;
import android.view.View;
import android.widget.*;
import com.chaquo.python.*;
import org.json.*;
import java.io.*;
import java.net.URL;
import java.nio.ByteBuffer;

public class MainActivity extends Base {
  static final String VERSION = "0.1";
  static final String PY = String.join("\n",
    "import yt_dlp",
    "def get(url, folder):",
    "    def run(f):",
    "        o = {'format': f, 'outtmpl': folder + '/%(id)s.%(format_id)s.%(ext)s', 'noplaylist': True}",
    "        with yt_dlp.YoutubeDL(o) as y:",
    "            return y.prepare_filename(y.extract_info(url, download=True))",
    "    try:",
    "        return run('bv[vcodec^=avc][ext=mp4][format_id!=download]') + '\\n' + run('ba[ext=m4a]')",
    "    except Exception:",
    "        return run('b[ext=mp4][format_id!=download]/b[format_id!=download]')");

  int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
  boolean en() { return pref("lang", "ar").equals("en"); }
  String tr(String ar, String eng) { return en() ? eng : ar; }
  GradientDrawable shape(int fill) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(fill);
    g.setCornerRadius(dp(24));
    return g;
  }
  String name(String id) {
    switch (id) {
      case "ig": return "Instagram";
      case "tt": return "TikTok";
      case "yt": return "YouTube";
      case "x": return "X (Twitter)";
      case "cut": return tr("إزالة الخلفية", "Remove BG");
      default: return tr("تحسين الجودة", "Enhance");
    }
  }
  void animate(View v, ValueAnimator a) {
    v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
      public void onViewAttachedToWindow(View w) { a.start(); }
      public void onViewDetachedFromWindow(View w) { a.cancel(); }
    });
    if (v.isAttachedToWindow()) a.start();
  }
  Drawable round(Bitmap b, int size) {
    Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
    Paint p = new Paint(3);
    p.setShader(new BitmapShader(Bitmap.createScaledBitmap(b, size, size, true),
        Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
    new Canvas(out).drawRoundRect(0, 0, size, size, size * .28f, size * .28f, p);
    Drawable d = new BitmapDrawable(getResources(), out);
    d.setBounds(0, 0, size, size);
    return d;
  }

  class Sky extends Drawable {
    final Paint p = new Paint(1);
    float t;
    Sky(View owner) {
      ValueAnimator a = ValueAnimator.ofFloat(0, 6.283f);
      a.setDuration(12000);
      a.setRepeatCount(-1);
      a.setInterpolator(null);
      a.addUpdateListener(v -> { t = (float) v.getAnimatedValue(); invalidateSelf(); });
      MainActivity.this.animate(owner, a);
    }
    public void draw(Canvas c) {
      float w = getBounds().width(), h = getBounds().height();
      p.setShader(new LinearGradient(0, 0, w, h, new int[]{0xff2a0a5e, 0xff170536, 0xff05010f},
          null, Shader.TileMode.CLAMP));
      c.drawRect(getBounds(), p);
      int[] colors = {0x999d4edd, 0x77ff2e93, 0x7700d4ff};
      for (int i = 0; i < 3; i++) {
        float x = w * (.5f + .45f * (float) Math.sin(t + i * 2.1f));
        float y = h * (.2f + .3f * i + .08f * (float) Math.cos(t + i));
        p.setShader(new RadialGradient(x, y, w * .65f, colors[i], 0, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, w * .65f, p);
      }
      p.setShader(null);
      for (int i = 0; i < 40; i++) {
        int alpha = (int) (120 + 110 * Math.sin(t * 6 + i));
        p.setColor((alpha << 24) | 0xffffff);
        c.drawCircle((i * 397 % 101) / 101f * w, (i * 211 % 97) / 97f * h, 1.5f + i % 4, p);
      }
    }
    public void setAlpha(int a) {}
    public void setColorFilter(ColorFilter f) {}
    public int getOpacity() { return PixelFormat.OPAQUE; }
  }

  @Override void screen(String title) {
    super.screen(title);
    ScrollView s = (ScrollView) box.getParent();
    s.setFillViewport(true);
    s.setBackground(new Sky(s));
    getWindow().setStatusBarColor(0xff2a0a5e);
    box.setLayoutDirection(en() ? View.LAYOUT_DIRECTION_LTR : View.LAYOUT_DIRECTION_RTL);
    box.setPadding(dp(16), dp(24), dp(16), dp(24));
    TextView t = (TextView) box.getChildAt(0);
    t.setTextSize(30);
    t.setTextColor(Color.WHITE);
    t.setTypeface(Typeface.DEFAULT_BOLD);
    t.setShadowLayer(32, 0, 0, 0xffc77dff);
  }

  @Override Button button(String label, String color, Act a) {
    Button x = super.button(label, color, a);
    int c = Color.parseColor(color) & 0xffffff;
    GradientDrawable far = shape(0), glow = shape(0), face = shape(0);
    face.setColors(new int[]{0x55000000 | c, 0x22ffffff});
    LayerDrawable layers = new LayerDrawable(new Drawable[]{far, glow, face});
    layers.setLayerInset(1, dp(3), dp(3), dp(3), dp(3));
    layers.setLayerInset(2, dp(7), dp(7), dp(7), dp(7));
    x.setBackground(layers);
    x.setTextColor(Color.WHITE);
    x.setShadowLayer(18, 0, 0, 0xff000000 | c);
    x.setStateListAnimator(null);
    ValueAnimator pulse = ValueAnimator.ofInt(30, 200);
    pulse.setDuration(1200);
    pulse.setRepeatCount(-1);
    pulse.setRepeatMode(ValueAnimator.REVERSE);
    pulse.addUpdateListener(v -> {
      int n = (int) v.getAnimatedValue();
      far.setStroke(dp(4), ((n / 3) << 24) | c);
      glow.setStroke(dp(4), (n << 24) | c);
      face.setStroke(dp(2), 0xff000000 | c);
    });
    animate(x, pulse);
    x.setOnTouchListener((v, e) -> {
      float k = e.getAction() == 0 || e.getAction() == 2 ? .94f : 1f;
      v.animate().scaleX(k).scaleY(k).setDuration(100).start();
      return false;
    });
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(70));
    p.setMargins(0, dp(7), 0, dp(7));
    x.setLayoutParams(p);
    return x;
  }

  LinearLayout row() {
    LinearLayout r = new LinearLayout(this);
    box.addView(r);
    return r;
  }
  Button cell(LinearLayout r, String label, String color, int h, Act a) {
    Button x = button(label, color, a);
    box.removeView(x);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(h), 1);
    p.setMargins(dp(5), dp(5), dp(5), dp(5));
    r.addView(x, p);
    return x;
  }

  void logo(Button x, String id) {
    File f = new File(getFilesDir(), id + ".png");
    Runnable show = () -> {
      Bitmap b = BitmapFactory.decodeFile(f.getPath());
      if (b == null) return;
      x.setCompoundDrawables(null, round(b, dp(58)), null, null);
      x.setText(name(id));
    };
    if (f.exists()) show.run();
    else new Thread(() -> {
      try {
        byte[] data = read(new URL("https://raw.githubusercontent.com/" + REPO + "/main/logos/" + id + ".png").openStream());
        try (OutputStream o = new FileOutputStream(f)) { o.write(data); }
        runOnUiThread(show);
      } catch (Exception ignored) {}
    }).start();
  }

  void open(String url) { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }

  @Override void home() throws Exception {
    screen("Install Media");
    atHome = true;
    TextView title = (TextView) box.getChildAt(0);
    Drawable icon = getApplicationInfo().loadIcon(getPackageManager());
    Bitmap b = Bitmap.createBitmap(dp(96), dp(96), Bitmap.Config.ARGB_8888);
    icon.setBounds(0, 0, dp(96), dp(96));
    icon.draw(new Canvas(b));
    title.setCompoundDrawables(null, round(b, dp(96)), null, null);
    title.setOnLongClickListener(v -> { login(); return true; });
    if (cfg.getBoolean("maint")) { text(cfg.getString("maint_msg")); return; }
    text(tr(cfg.getString("welcome"), "Welcome! Pick a section"));
    String news = cfg.optString("news"), latest = cfg.optString("latest");
    if (news.length() > 0) text("📣 " + news).setBackground(shape(0x44ffb300));
    if (latest.length() > 0 && !latest.equals(VERSION))
      button(tr("🚀 تحديث جديد ", "🚀 New update ") + latest, "#ffb300",
          () -> open("https://github.com/" + REPO + "/releases/latest"));
    JSONArray list = cfg.getJSONArray("sections");
    LinearLayout r = null;
    for (int i = 0; i < list.length(); i++) {
      JSONObject o = list.getJSONObject(i);
      if (o.getBoolean("off")) continue;
      if (r == null || r.getChildCount() == 2) r = row();
      String id = o.getString("id"), emoji = o.getString("name").split(" ")[0];
      logo(cell(r, emoji + "\n" + name(id), o.getString("color"), 130, () -> page(o)), id);
    }
    button("📥 Downloads", "#c77dff", this::downloads);
    String help = cfg.getString("support");
    if (help.length() > 0) button(tr("📞 الدعم", "📞 Support"), "#00d4ff", () -> open(help));
    button(tr("🌐 English", "🌐 العربية"), "#ff2e93", () -> {
      getPreferences(0).edit().putString("lang", en() ? "ar" : "en").apply();
      home();
    });
    text(tr("المطور: OZEX\nتحديث التطبيق ", "Developer: OZEX\nVersion ") + VERSION);
  }

  @Override void page(JSONObject o) throws Exception {
    sec = o.getString("id");
    screen(name(sec));
    text(o.getString("desc"));
    String color = o.getString("color");
    if (sec.equals("cut") || sec.equals("hd")) {
      button(tr("🖼 اختيار صورة", "🖼 Pick image"), color, () ->
          startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), 1));
    } else {
      EditText link = new EditText(this);
      link.setHint(tr("الصق الرابط هنا", "Paste link here"));
      link.setBackground(shape(0x33ffffff));
      link.setTextColor(Color.WHITE);
      link.setHintTextColor(0xccffffff);
      link.setSingleLine(true);
      link.setPadding(dp(18), dp(20), dp(18), dp(20));
      box.addView(link);
      button(tr("📋 لصق الرابط", "📋 Paste link"), "#00d4ff", () -> {
        ClipData clip = ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).getPrimaryClip();
        if (clip != null) link.setText(clip.getItemAt(0).coerceToText(this));
      });
      ProgressBar bar = new ProgressBar(this);
      bar.setVisibility(View.GONE);
      button(tr("⬇️ تنزيل", "⬇️ Download"), color, () -> {
        String url = link.getText().toString().trim();
        if (!url.startsWith("http")) { toast(tr("الصق رابط أولاً", "Paste a link first")); return; }
        status.setText(tr("جار التحميل...", "Downloading..."));
        bar.setVisibility(View.VISIBLE);
        work(() -> {
          try { fetch(url); }
          finally { runOnUiThread(() -> bar.setVisibility(View.GONE)); }
        });
      });
      box.addView(bar);
    }
    button(tr("رجوع", "Back"), "#8888aa", this::home);
  }

  void done() {
    status.setText(tr("✅ تم التنزيل", "✅ Download complete"));
    status.setTextSize(30);
    status.setTypeface(Typeface.DEFAULT_BOLD);
    status.setTextColor(0xff5dff9b);
    status.setShadowLayer(30, 0, 0, 0xff00ff88);
    status.setScaleX(.3f);
    status.setScaleY(.3f);
    status.animate().scaleX(1).scaleY(1).setDuration(400);
  }
  @Override void save(byte[] data, String name) throws IOException {
    super.save(data, name);
    runOnUiThread(this::done);
  }

  void fetch(String url) throws Exception {
    PyObject py = Python.getInstance().getBuiltins(), ns = py.callAttr("dict");
    py.callAttr("exec", PY, ns);
    String[] files = ns.callAttr("get", "get").call(url, getCacheDir().getPath()).toString().split("\n");
    File result = new File(files[0]);
    String file = "InstallMedia_" + System.currentTimeMillis() + ".mp4";
    if (files.length == 2) {
      result = new File(getCacheDir(), file);
      merge(files, result);
    }
    if (Build.VERSION.SDK_INT >= 29) {
      ContentValues v = new ContentValues();
      v.put(MediaStore.Downloads.DISPLAY_NAME, file);
      Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
      try (OutputStream out = getContentResolver().openOutputStream(uri)) {
        java.nio.file.Files.copy(result.toPath(), out);
      }
      runOnUiThread(this::done);
    } else {
      save(read(new FileInputStream(result)), file);
    }
    for (String f : files) new File(f).delete();
    result.delete();
  }

  void merge(String[] in, File out) throws IOException {
    MediaMuxer mux = new MediaMuxer(out.getPath(), 0);
    MediaExtractor[] ex = new MediaExtractor[2];
    int[] track = new int[2];
    for (int i = 0; i < 2; i++) {
      ex[i] = new MediaExtractor();
      ex[i].setDataSource(in[i]);
      ex[i].selectTrack(0);
      track[i] = mux.addTrack(ex[i].getTrackFormat(0));
    }
    mux.start();
    ByteBuffer buf = ByteBuffer.allocate(8 << 20);
    MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
    for (int i = 0; i < 2; i++) {
      for (int n; (n = ex[i].readSampleData(buf, 0)) >= 0; ex[i].advance()) {
        info.set(0, n, ex[i].getSampleTime(), ex[i].getSampleFlags() & 1);
        mux.writeSampleData(track[i], buf, info);
      }
      ex[i].release();
    }
    mux.stop();
    mux.release();
  }

  void downloads() throws Exception {
    screen("📥 Downloads");
    int count = 0;
    if (Build.VERSION.SDK_INT >= 29) {
      Uri base = MediaStore.Downloads.EXTERNAL_CONTENT_URI;
      try (Cursor c = getContentResolver().query(base, new String[]{"_id"}, null, null, "date_added DESC")) {
        while (c.moveToNext()) {
          Uri file = ContentUris.withAppendedId(base, c.getLong(0));
          String type = String.valueOf(getContentResolver().getType(file));
          ImageView pic = new ImageView(this);
          pic.setScaleType(ImageView.ScaleType.CENTER_CROP);
          pic.setBackground(shape(0x44c77dff));
          pic.setClipToOutline(true);
          pic.setOnClickListener(v -> view(file, type));
          LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(200));
          p.setMargins(0, dp(14), 0, 0);
          box.addView(pic, p);
          try { pic.setImageBitmap(getContentResolver().loadThumbnail(file, new Size(640, 640), null)); }
          catch (Exception ignored) {}
          actions(file, type);
          count++;
        }
      }
    }
    if (count == 0) text(tr("ما في تحميلات لسا", "No downloads yet"));
    button(tr("رجوع", "Back"), "#8888aa", this::home);
  }

  void actions(Uri file, String type) {
    LinearLayout r = row();
    cell(r, tr("▶️ تشغيل", "▶️ Play"), "#00d4ff", 58, () -> view(file, type));
    cell(r, tr("📤 مشاركة", "📤 Share"), "#31a24c", 58, () -> startActivity(Intent.createChooser(
        new Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM, file)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "")));
    cell(r, tr("🗑 حذف", "🗑 Delete"), "#d14e4e", 58, () -> new AlertDialog.Builder(this)
        .setMessage(tr("حذف الملف نهائياً؟", "Delete this file?"))
        .setPositiveButton(tr("حذف", "Delete"), (d, w) -> {
          try { getContentResolver().delete(file, null, null); downloads(); }
          catch (Exception e) { toast(e); }
        })
        .setNegativeButton(tr("إلغاء", "Cancel"), null).show());
  }

  void view(Uri file, String type) {
    try {
      screen(tr("المشغل", "Player"));
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(430));
      if (type.startsWith("video")) {
        VideoView v = new VideoView(this);
        v.setMediaController(new MediaController(this));
        v.setVideoURI(file);
        v.setOnPreparedListener(m -> { m.setLooping(true); v.start(); });
        box.addView(v, p);
      } else {
        ImageView v = new ImageView(this);
        v.setImageURI(file);
        box.addView(v, p);
      }
      actions(file, type);
      button(tr("رجوع", "Back"), "#8888aa", this::downloads);
    } catch (Exception e) { toast(e); }
  }

  @Override void admin() throws Exception {
    screen("👑 OZEX Panel");
    for (String k : new String[]{"news", "latest"}) if (!cfg.has(k)) cfg.put(k, "");
    boolean maint = cfg.getBoolean("maint");
    LinearLayout r = row();
    cell(r, "📝 الترحيب", "#2481cc", 80, () -> edit(cfg, "welcome"));
    cell(r, "📣 إعلان", "#ffb300", 80, () -> edit(cfg, "news"));
    r = row();
    cell(r, "📞 رابط الدعم", "#00d4ff", 80, () -> edit(cfg, "support"));
    cell(r, "🚀 رقم التحديث", "#c77dff", 80, () -> edit(cfg, "latest"));
    r = row();
    cell(r, maint ? "🔴 الصيانة شغالة" : "🟢 الصيانة مطفية", maint ? "#d14e4e" : "#31a24c", 80,
        () -> { cfg.put("maint", !maint); push(); });
    cell(r, "🛠 رسالة الصيانة", "#ff2e93", 80, () -> edit(cfg, "maint_msg"));
    text("الأقسام");
    JSONArray a = cfg.getJSONArray("sections");
    for (int i = 0; i < a.length(); i++) {
      int n = i;
      JSONObject o = a.getJSONObject(i);
      String color = o.getString("color");
      Switch s = new Switch(this);
      s.setText(name(o.getString("id")));
      s.setTextSize(20);
      s.setTextColor(Color.WHITE);
      s.setPadding(dp(14), dp(14), dp(14), dp(6));
      s.setChecked(!o.getBoolean("off"));
      s.setOnCheckedChangeListener((v, on) -> {
        try { o.put("off", !on); push(); } catch (Exception e) { toast(e); }
      });
      box.addView(s);
      r = row();
      cell(r, "✏️", color, 54, () -> edit(o, "desc"));
      cell(r, "🎨", color, 54, () -> {
        int c = 0;
        while (c < 3 && !COLORS[c].equals(color)) c++;
        o.put("color", COLORS[(c + 1) % 4]);
        push();
      });
      cell(r, "⬆️", color, 54, () -> move(a, n, n - 1));
      cell(r, "⬇️", color, 54, () -> move(a, n, n + 1));
    }
    button("خروج", "#8888aa", this::home);
  }
  void edit(JSONObject o, String key) throws Exception {
    ask("تعديل", o.getString(key), v -> { o.put(key, v); push(); });
  }
  void move(JSONArray a, int i, int j) throws Exception {
    if (j < 0 || j >= a.length()) return;
    Object x = a.get(i);
    a.put(i, a.get(j));
    a.put(j, x);
    push();
  }
}
