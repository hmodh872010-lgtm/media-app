package com.media.app;
import android.animation.ValueAnimator;
import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.*;
import android.media.*;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.view.View;
import android.widget.*;
import com.chaquo.python.*;
import org.json.*;
import java.io.*;
import java.net.URL;
import java.nio.ByteBuffer;

public class MainActivity extends Base {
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
    g.setCornerRadius(dp(22));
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
      int[] colors = {0x779d4edd, 0x55ff2e93, 0x5500d4ff};
      for (int i = 0; i < 3; i++) {
        float x = w * (.5f + .45f * (float) Math.sin(t + i * 2.1f));
        float y = h * (.2f + .3f * i + .08f * (float) Math.cos(t + i));
        p.setShader(new RadialGradient(x, y, w * .6f, colors[i], 0, Shader.TileMode.CLAMP));
        c.drawCircle(x, y, w * .6f, p);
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
    t.setTextSize(28);
    t.setTextColor(Color.WHITE);
    t.setTypeface(Typeface.DEFAULT_BOLD);
    t.setShadowLayer(24, 0, 0, 0xffc77dff);
  }

  @Override Button button(String label, String color, Act a) {
    Button x = super.button(label, color, a);
    int c = Color.parseColor(color) & 0xffffff;
    GradientDrawable glow = shape(0), face = shape(0x2affffff);
    LayerDrawable layers = new LayerDrawable(new Drawable[]{glow, face});
    layers.setLayerInset(1, dp(5), dp(5), dp(5), dp(5));
    x.setBackground(layers);
    x.setTextColor(Color.WHITE);
    x.setStateListAnimator(null);
    ValueAnimator pulse = ValueAnimator.ofInt(30, 170);
    pulse.setDuration(1200);
    pulse.setRepeatCount(-1);
    pulse.setRepeatMode(ValueAnimator.REVERSE);
    pulse.addUpdateListener(v -> {
      glow.setStroke(dp(6), ((int) v.getAnimatedValue() << 24) | c);
      face.setStroke(dp(2), 0xff000000 | c);
    });
    animate(x, pulse);
    x.setOnTouchListener((v, e) -> {
      float k = e.getAction() == 0 || e.getAction() == 2 ? .94f : 1f;
      v.animate().scaleX(k).scaleY(k).setDuration(100).start();
      return false;
    });
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(68));
    p.setMargins(0, dp(8), 0, dp(8));
    x.setLayoutParams(p);
    return x;
  }

  void logo(Button x, String id) {
    File f = new File(getFilesDir(), id + ".png");
    Runnable show = () -> {
      Bitmap b = BitmapFactory.decodeFile(f.getPath());
      if (b == null) return;
      Drawable d = new BitmapDrawable(getResources(), b);
      d.setBounds(0, 0, dp(52), dp(52));
      x.setCompoundDrawables(null, d, null, null);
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

  @Override void home() throws Exception {
    screen("Install Media");
    atHome = true;
    TextView title = (TextView) box.getChildAt(0);
    Drawable icon = getApplicationInfo().loadIcon(getPackageManager());
    icon.setBounds(0, 0, dp(90), dp(90));
    title.setCompoundDrawables(null, icon, null, null);
    title.setOnLongClickListener(v -> { login(); return true; });
    if (cfg.getBoolean("maint")) { text(cfg.getString("maint_msg")); return; }
    text(tr(cfg.getString("welcome"), "Welcome! Pick a section"));
    JSONArray list = cfg.getJSONArray("sections");
    LinearLayout row = null;
    for (int i = 0; i < list.length(); i++) {
      JSONObject o = list.getJSONObject(i);
      if (o.getBoolean("off")) continue;
      if (row == null || row.getChildCount() == 2) {
        row = new LinearLayout(this);
        box.addView(row);
      }
      String id = o.getString("id"), emoji = o.getString("name").split(" ")[0];
      Button x = button(emoji + "\n" + name(id), o.getString("color"), () -> page(o));
      box.removeView(x);
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(128), 1);
      p.setMargins(dp(7), dp(7), dp(7), dp(7));
      row.addView(x, p);
      logo(x, id);
    }
    button("📥 Downloads", "#c77dff", this::downloads);
    String help = cfg.getString("support");
    if (help.length() > 0) button(tr("📞 الدعم", "📞 Support"), "#00d4ff",
        () -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(help))));
    button(tr("🌐 English", "🌐 العربية"), "#ff2e93", () -> {
      getPreferences(0).edit().putString("lang", en() ? "ar" : "en").apply();
      home();
    });
    text(tr("المطور: OZEX\nتحديث التطبيق 0.1", "Developer: OZEX\nVersion 0.1"));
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

  void fetch(String url) throws Exception {
    PyObject py = Python.getInstance().getBuiltins(), ns = py.callAttr("dict");
    py.callAttr("exec", PY, ns);
    String[] files = ns.callAttr("get", "get").call(url, getCacheDir().getPath()).toString().split("\n");
    File result = new File(files[0]);
    if (files.length == 2) {
      result = new File(getCacheDir(), "video_" + System.currentTimeMillis() + ".mp4");
      merge(files, result);
    }
    if (Build.VERSION.SDK_INT >= 29) {
      ContentValues v = new ContentValues();
      v.put(MediaStore.Downloads.DISPLAY_NAME, result.getName());
      Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
      try (OutputStream out = getContentResolver().openOutputStream(uri)) {
        java.nio.file.Files.copy(result.toPath(), out);
      }
    } else {
      save(read(new FileInputStream(result)), result.getName());
    }
    for (String f : files) new File(f).delete();
    result.delete();
    runOnUiThread(() -> status.setText(tr("✅ تم الحفظ بالتحميلات", "✅ Saved to Downloads")));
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
      try (Cursor c = getContentResolver().query(base, new String[]{"_id", "_display_name"},
          null, null, "date_added DESC")) {
        while (c.moveToNext()) {
          Uri file = ContentUris.withAppendedId(base, c.getLong(0));
          button(c.getString(1), "#c77dff", () -> startActivity(new Intent(Intent.ACTION_VIEW)
              .setDataAndType(file, getContentResolver().getType(file))
              .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)));
          count++;
        }
      }
    }
    if (count == 0) text(tr("ما في تحميلات لسا", "No downloads yet"));
    button(tr("رجوع", "Back"), "#8888aa", this::home);
  }
}
