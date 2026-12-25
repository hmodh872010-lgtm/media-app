package com.media.app;
import android.animation.ValueAnimator;
import android.app.*;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.view.View;
import android.webkit.URLUtil;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.Random;

public class MainActivity extends Pro {
  Bitmap photo, mylogo;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    new Thread(() -> {
      photo = picture("tree.png");
      mylogo = picture("logo.png");
      runOnUiThread(() -> { try { if (atHome) home(); } catch (Exception e) { toast(e); } });
    }).start();
  }

  Bitmap picture(String name) {
    File f = new File(getFilesDir(), "my_" + name);
    try {
      byte[] data = read(new URL("https://raw.githubusercontent.com/" + REPO + "/main/logos/" + name).openStream());
      try (OutputStream o = new FileOutputStream(f)) { o.write(data); }
    } catch (Exception ignored) {}
    return BitmapFactory.decodeFile(f.getPath());
  }

  class Tree extends Drawable {
    final Paint p = new Paint(3);
    public void draw(Canvas c) {
      if (photo == null) return;
      float w = getBounds().width(), h = getBounds().height();
      float k = Math.min(w / photo.getWidth(), h / photo.getHeight());
      float x = (w - photo.getWidth() * k) / 2, y = h - photo.getHeight() * k;
      p.setAlpha(light() ? 120 : 175);
      c.drawBitmap(photo, null, new RectF(x, y, w - x, h), p);
    }
    public void setAlpha(int a) {}
    public void setColorFilter(ColorFilter f) {}
    public int getOpacity() { return PixelFormat.TRANSLUCENT; }
  }

  class Flakes extends Drawable {
    final Paint p = new Paint(1);
    float t;
    Flakes(View owner) {
      ValueAnimator a = ValueAnimator.ofFloat(0, 1);
      a.setDuration(9000);
      a.setRepeatCount(-1);
      a.setInterpolator(null);
      a.addUpdateListener(v -> { t = (float) v.getAnimatedValue(); invalidateSelf(); });
      MainActivity.this.animate(owner, a);
    }
    public void draw(Canvas c) {
      float w = getBounds().width(), h = getBounds().height();
      p.setColor(light() ? 0xaa6aa8ff : 0xccffffff);
      for (int i = 0; i < 70; i++) {
        float y = ((i * 211 % 97) / 97f + t * (1 + i % 3)) % 1f * h;
        float x = (i * 397 % 101) / 101f * w + dp(8) * (float) Math.sin(t * 12.566f + i);
        c.drawCircle(x, y, dp(1) + i % 4, p);
      }
    }
    public void setAlpha(int a) {}
    public void setColorFilter(ColorFilter f) {}
    public int getOpacity() { return PixelFormat.TRANSLUCENT; }
  }

  @Override void screen(String title) {
    super.screen(title);
    if (!holiday()) return;
    ScrollView s = (ScrollView) box.getParent();
    Drawable sky = s.getBackground();
    s.setBackground(null);
    s.setBackground(new LayerDrawable(new Drawable[]{sky, new Tree()}));
    s.setForeground(new Flakes(s));
  }

  Drawable wreath() {
    int size = dp(176);
    Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
    Canvas c = new Canvas(b);
    Paint p = new Paint(3);
    Random r = new Random(3);
    float m = size / 2f;
    Path circle = new Path();
    circle.addCircle(m, m, dp(64), Path.Direction.CW);
    c.save();
    c.clipPath(circle);
    Rect area = new Rect((int) m - dp(66), (int) m - dp(66), (int) m + dp(66), (int) m + dp(66));
    if (mylogo != null) c.drawBitmap(mylogo, null, area, p);
    else {
      Drawable icon = getApplicationInfo().loadIcon(getPackageManager());
      icon.setBounds(area);
      icon.draw(c);
    }
    c.restore();
    p.setStrokeWidth(dp(1));
    int[] greens = {0xff0b4d2c, 0xff1f8a4c, 0xff2fa862};
    for (int i = 0; i < 900; i++) {
      double a = r.nextDouble() * 6.283, turn = r.nextDouble() * 6.283;
      float d = dp(68) + r.nextInt(dp(9)), x = m + d * (float) Math.cos(a), y = m + d * (float) Math.sin(a);
      p.setColor(greens[i % 3]);
      c.drawLine(x, y, x + dp(10) * (float) Math.cos(turn), y + dp(10) * (float) Math.sin(turn), p);
    }
    for (int i = 0; i < 70; i++) {
      double a = 3.5 + r.nextDouble() * 2.4;
      float d = dp(68) + r.nextInt(dp(12));
      p.setColor(i % 8 == 0 ? 0xffd92b3a : 0xffdff4ff);
      c.drawCircle(m + d * (float) Math.cos(a), m + d * (float) Math.sin(a), dp(1) + r.nextInt(dp(3)), p);
    }
    Drawable out = new BitmapDrawable(getResources(), b);
    out.setBounds(0, 0, size, size);
    return out;
  }

  @Override void home() throws Exception {
    super.home();
    if (holiday())
      for (int i = 0; i < box.getChildCount(); i++) {
        View v = box.getChildAt(i);
        if (v instanceof TextView && !(v instanceof Button) && ((TextView) v).getCompoundDrawables()[1] != null) {
          ((TextView) v).setCompoundDrawables(null, wreath(), null, null);
          break;
        }
      }
    if (cfg.getBoolean("maint")) return;
    button(tr("🌍 تنزيل من Chrome (رابط مباشر)", "🌍 Direct link download"), "#00d4ff", () -> web(""));
    if (on("rate")) button(tr("⭐ قيّم التطبيق", "⭐ Rate the app"), "#ffb300", this::rate);
  }

  @Override void shared(Intent i) {
    String text = i.getStringExtra(Intent.EXTRA_TEXT);
    if (text == null) return;
    for (String w : text.split("\\s+")) {
      if (!w.startsWith("http")) continue;
      String host = String.valueOf(Uri.parse(w).getHost());
      if (host.matches(".*(tiktok|instagram|youtu|pinterest|pin\\.it|twitter).*") || host.matches("(.*\\.)?x\\.com"))
        super.shared(i);
      else try { web(w); } catch (Exception e) { toast(e); }
      return;
    }
  }

  void web(String start) throws Exception {
    screen(tr("🌍 رابط مباشر", "🌍 Direct link"));
    text(tr("👇 الصق رابط الفيديو أو الصورة أو الملف", "👇 Paste the file link"));
    EditText link = new EditText(this);
    link.setText(start);
    link.setHint("https://...");
    link.setSingleLine(true);
    link.setTextColor(Color.WHITE);
    link.setBackground(field());
    link.setPadding(dp(18), dp(20), dp(18), dp(20));
    box.addView(link);
    button(tr("📋 لصق الرابط", "📋 Paste"), "#c77dff", () -> {
      android.content.ClipData clip = ((android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).getPrimaryClip();
      if (clip != null) link.setText(clip.getItemAt(0).coerceToText(this));
    });
    button(tr("⬇️ تنزيل", "⬇️ Download"), "#31a24c", () -> {
      String url = link.getText().toString().trim();
      if (!url.startsWith("http")) { toast(tr("الصق رابط أولاً", "Paste a link first")); return; }
      status.setText(tr("عم افحص الرابط...", "Checking..."));
      work(() -> direct(url));
    });
    button(tr("رجوع", "Back"), "#8888aa", this::home);
  }

  void direct(String url) throws Exception {
    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
    c.setRequestMethod("HEAD");
    c.setRequestProperty("User-Agent", "Mozilla/5.0");
    String type = String.valueOf(c.getContentType());
    String name = URLUtil.guessFileName(c.getURL().toString(), c.getHeaderField("Content-Disposition"), c.getContentType());
    c.disconnect();
    if (type.startsWith("text/html")) {
      runOnUiThread(() -> status.setText(tr("هاد رابط صفحة مو ملف. بـ Chrome اضغط مطولاً على الفيديو أو الصورة وانسخ رابطه",
          "This is a web page, not a file link")));
      return;
    }
    DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
    r.setTitle(name);
    r.addRequestHeader("User-Agent", "Mozilla/5.0");
    r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
    if (Build.VERSION.SDK_INT >= 29) r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
    else r.setDestinationInExternalFilesDir(this, Environment.DIRECTORY_DOWNLOADS, name);
    ((DownloadManager) getSystemService(DOWNLOAD_SERVICE)).enqueue(r);
    hit("uses", today());
    runOnUiThread(() -> status.setText(tr("✅ بلّش التنزيل، تابعه من الإشعارات", "✅ Started, see notifications")));
  }

  void rate() {
    if (!pref("rated", "").isEmpty()) { toast(tr("وصلنا تقييمك ❤️", "Already rated ❤️")); return; }
    new AlertDialog.Builder(this).setTitle(tr("قيّم التطبيق", "Rate the app"))
        .setItems(new String[]{"⭐⭐⭐⭐⭐", "⭐⭐⭐⭐", "⭐⭐⭐", "⭐⭐", "⭐"}, (d, w) -> {
          getPreferences(0).edit().putString("rated", "" + (5 - w)).apply();
          hit("r_" + (5 - w));
          toast(tr("شكراً ❤️", "Thanks ❤️"));
        }).show();
  }

  @Override void admin() throws Exception {
    super.admin();
    TextView t = text("⭐ ...");
    box.removeView(t);
    box.addView(t, 1);
    new Thread(() -> {
      long count = 0, sum = 0;
      for (int n = 1; n <= 5; n++) {
        long v = value("r_" + n);
        count += v;
        sum += v * n;
      }
      String s = "⭐ التقييمات: " + count + (count == 0 ? "" : " | المعدل: "
          + String.format(java.util.Locale.US, "%.1f", (double) sum / count));
      runOnUiThread(() -> t.setText(s));
    }).start();
    Switch s = new Switch(this);
    s.setText("زر التقييم");
    s.setTextColor(light() ? 0xff1d0b3a : 0xffffffff);
    s.setChecked(on("rate"));
    s.setOnCheckedChangeListener((v, checked) -> {
      try {
        JSONObject o = cfg.optJSONObject("feat");
        if (o == null) o = new JSONObject();
        cfg.put("feat", o.put("rate", checked));
        push();
      } catch (Exception e) { toast(e); }
    });
    box.addView(s);
  }
}
