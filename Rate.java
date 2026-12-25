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

public class MainActivity extends Pro {
  Bitmap photo, frame;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    new Thread(() -> {
      photo = picture("tree.png", false);
      frame = picture("logo.png", true);
      runOnUiThread(() -> { try { if (atHome) home(); } catch (Exception e) { toast(e); } });
    }).start();
  }

  Bitmap picture(String name, boolean hole) {
    File f = new File(getFilesDir(), "my_" + name);
    try {
      if (!f.exists()) {
        byte[] data = read(new URL("https://raw.githubusercontent.com/" + REPO + "/main/logos/" + name).openStream());
        try (OutputStream o = new FileOutputStream(f)) { o.write(data); }
      }
      Bitmap b = BitmapFactory.decodeFile(f.getPath());
      float k = Math.min(1f, 800f / Math.max(b.getWidth(), b.getHeight()));
      return clear(Bitmap.createScaledBitmap(b, (int) (b.getWidth() * k), (int) (b.getHeight() * k), true), hole);
    } catch (Exception e) { return null; }
  }

  Bitmap clear(Bitmap src, boolean hole) {
    int w = src.getWidth(), h = src.getHeight();
    int[] p = new int[w * h], stack = new int[w * h];
    src.getPixels(p, 0, w, 0, 0, w, h);
    boolean[] seen = new boolean[w * h];
    int top = 0;
    for (int i = 0; i < w * h; i++) {
      int x = i % w, y = i / w;
      if (x == 0 || y == 0 || x == w - 1 || y == h - 1 || (hole && x == w / 2 && y == h / 2)) {
        seen[i] = true;
        stack[top++] = i;
      }
    }
    while (top > 0) {
      int i = stack[--top], c = p[i];
      if (Color.alpha(c) > 20 && Math.min(Color.red(c), Math.min(Color.green(c), Color.blue(c))) < 228) continue;
      p[i] = 0;
      int[] next = {i % w > 0 ? i - 1 : -1, i % w < w - 1 ? i + 1 : -1, i - w, i + w};
      for (int n : next)
        if (n >= 0 && n < w * h && !seen[n]) {
          seen[n] = true;
          stack[top++] = n;
        }
    }
    return Bitmap.createBitmap(p, w, h, Bitmap.Config.ARGB_8888);
  }

  class Tree extends Drawable {
    final Paint p = new Paint(3);
    public void draw(Canvas c) {
      if (photo == null) return;
      float w = getBounds().width(), h = getBounds().height();
      float k = Math.min(w / photo.getWidth(), h / photo.getHeight());
      float x = (w - photo.getWidth() * k) / 2, y = h - photo.getHeight() * k;
      p.setAlpha(light() ? 120 : 150);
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
    ScrollView s = (ScrollView) box.getParent();
    if (holiday()) {
      Drawable sky = s.getBackground();
      s.setBackground(null);
      s.setBackground(new LayerDrawable(new Drawable[]{sky, new Tree()}));
      s.setForeground(new Flakes(s));
    }
    box.setAlpha(0);
    box.setTranslationX(dp(90));
    box.setScaleX(.9f);
    box.setScaleY(.9f);
    box.animate().alpha(1).translationX(0).scaleX(1).scaleY(1).setDuration(380)
        .setInterpolator(new android.view.animation.DecelerateInterpolator());
  }

  Drawable framed() {
    int size = dp(190);
    Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
    Canvas c = new Canvas(b);
    Drawable icon = getApplicationInfo().loadIcon(getPackageManager());
    Path circle = new Path();
    circle.addCircle(size / 2f, size / 2f, dp(56), Path.Direction.CW);
    c.save();
    c.clipPath(circle);
    icon.setBounds(size / 2 - dp(58), size / 2 - dp(58), size / 2 + dp(58), size / 2 + dp(58));
    icon.draw(c);
    c.restore();
    if (frame != null) c.drawBitmap(frame, null, new Rect(0, 0, size, size), new Paint(3));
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
          ((TextView) v).setCompoundDrawables(null, framed(), null, null);
          break;
        }
      }
    if (cfg.getBoolean("maint")) return;
    Button chrome = button(tr("🌍 تنزيل من Google Chrome", "🌍 Download from Chrome"), "#00d4ff", () -> web(""));
    box.removeView(chrome);
    int at = 0;
    while (at < box.getChildCount() && !(box.getChildAt(at) instanceof LinearLayout)) at++;
    box.addView(chrome, at);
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
    screen(tr("🌍 من Chrome", "🌍 From Chrome"));
    text(tr("بـ Chrome اضغط مطولاً على الفيديو أو الصورة، انسخ الرابط والصقه هون 👇",
        "In Chrome long-press the media, copy its link, paste below 👇"));
    EditText link = new EditText(this);
    link.setText(start);
    link.setHint("https://...");
    link.setSingleLine(true);
    link.setTextColor(light() ? 0xff1d0b3a : Color.WHITE);
    link.setBackground(field());
    link.setPadding(dp(18), dp(20), dp(18), dp(20));
    box.addView(link);
    button(tr("🌐 افتح Chrome", "🌐 Open Chrome"), "#00d4ff", () -> open("https://www.google.com"));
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
      runOnUiThread(() -> status.setText(tr("هاد رابط صفحة مو ملف", "This is a web page, not a file")));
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
