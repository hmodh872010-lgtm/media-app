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
  Bitmap photo;
  int adminY;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    new Thread(() -> {
      photo = picture("tree.png");
      runOnUiThread(() -> { try { if (atHome) home(); } catch (Exception e) { toast(e); } });
    }).start();
  }

  Bitmap picture(String name) {
    File f = new File(getFilesDir(), "my_" + name);
    try {
      if (!f.exists()) {
        byte[] data = read(new URL("https://raw.githubusercontent.com/" + REPO + "/main/logos/" + name).openStream());
        try (OutputStream o = new FileOutputStream(f)) { o.write(data); }
      }
      Bitmap b = BitmapFactory.decodeFile(f.getPath());
      float k = Math.min(1f, 800f / Math.max(b.getWidth(), b.getHeight()));
      return clear(Bitmap.createScaledBitmap(b, (int) (b.getWidth() * k), (int) (b.getHeight() * k), true));
    } catch (Exception e) { return null; }
  }

  Bitmap clear(Bitmap src) {
    int w = src.getWidth(), h = src.getHeight();
    int[] p = new int[w * h], stack = new int[w * h];
    src.getPixels(p, 0, w, 0, 0, w, h);
    boolean[] seen = new boolean[w * h];
    int top = 0;
    for (int i = 0; i < w * h; i++) {
      int x = i % w, y = i / w;
      if (x == 0 || y == 0 || x == w - 1 || y == h - 1) {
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
      a.setDuration(12000);
      a.setRepeatCount(-1);
      a.setInterpolator(null);
      a.addUpdateListener(v -> { t = (float) v.getAnimatedValue(); invalidateSelf(); });
      MainActivity.this.animate(owner, a);
    }
    public void draw(Canvas c) {
      float w = getBounds().width(), h = getBounds().height();
      p.setColor(light() ? 0xcc4f8fe8 : 0xddffffff);
      p.setStrokeCap(Paint.Cap.ROUND);
      for (int i = 0; i < 40; i++) {
        float y = ((i * 211 % 97) / 97f + t * (1 + i % 3)) % 1f * h;
        float x = (i * 397 % 101) / 101f * w + dp(10) * (float) Math.sin(t * 12.566f + i);
        float r = dp(4 + i % 4 * 2);
        c.save();
        c.translate(x, y);
        c.rotate(t * 360 * (i % 2 == 0 ? 1 : -1) + i * 17);
        p.setStrokeWidth(Math.max(2f, r / 7));
        for (int arm = 0; arm < 6; arm++) {
          c.drawLine(0, 0, 0, -r, p);
          c.drawLine(0, -r * .55f, -r * .28f, -r * .82f, p);
          c.drawLine(0, -r * .55f, r * .28f, -r * .82f, p);
          c.rotate(60);
        }
        c.restore();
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
    LinearLayout page = box;
    page.setAlpha(0);
    page.post(() -> page.post(() -> {
      page.setAlpha(1);
      for (int i = 0; i < page.getChildCount(); i++) {
        View v = page.getChildAt(i);
        v.setAlpha(0);
        v.setTranslationY(dp(70));
        v.setScaleX(.7f);
        v.setScaleY(.7f);
        v.setRotationX(55);
        v.animate().alpha(1).translationY(0).scaleX(1).scaleY(1).rotationX(0)
            .setStartDelay(Math.min(i, 12) * 55L).setDuration(450)
            .setInterpolator(new android.view.animation.OvershootInterpolator(1.3f));
      }
    }));
  }

  void needles(Canvas c, Paint p, Random r, float x, float y, float len) {
    int[] greens = {0xff0b4d2c, 0xff14663a, 0xff1f8a4c, 0xff2fa862};
    p.setStrokeWidth(dp(1));
    for (int i = 0; i < 5; i++) {
      double a = r.nextDouble() * 6.283;
      p.setColor(greens[r.nextInt(4)]);
      c.drawLine(x, y, x + len * (float) Math.cos(a), y + len * (float) Math.sin(a), p);
    }
  }

  Drawable wreath() {
    int size = dp(176);
    Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
    Canvas c = new Canvas(b);
    Paint p = new Paint(1);
    Random r = new Random(3);
    float m = size / 2f;
    Drawable icon = getApplicationInfo().loadIcon(getPackageManager());
    Path circle = new Path();
    circle.addCircle(m, m, dp(62), Path.Direction.CW);
    c.save();
    c.clipPath(circle);
    icon.setBounds((int) m - dp(66), (int) m - dp(66), (int) m + dp(66), (int) m + dp(66));
    icon.draw(c);
    c.restore();
    for (int i = 0; i < 260; i++) {
      double a = i / 260.0 * 6.283;
      float d = dp(68) + r.nextInt(dp(9));
      needles(c, p, r, m + d * (float) Math.cos(a), m + d * (float) Math.sin(a), dp(11));
    }
    for (int i = 0; i < 9; i++) {
      double a = i * .698 + .2;
      float x = m + dp(72) * (float) Math.cos(a), y = m + dp(72) * (float) Math.sin(a);
      p.setColor(0xffd92b3a);
      c.drawCircle(x, y, dp(5), p);
      c.drawCircle(x + dp(7), y + dp(3), dp(4), p);
    }
    p.setStyle(Paint.Style.STROKE);
    p.setStrokeWidth(dp(4));
    p.setColor(0xeecfefff);
    c.drawCircle(m, m, dp(63), p);
    p.setStyle(Paint.Style.FILL);
    for (int i = -4; i <= 4; i++) {
      float x = m + i * dp(11), y = m + (float) Math.sqrt(dp(63) * dp(63) - (i * dp(11)) * (i * dp(11)));
      Path ice = new Path();
      ice.moveTo(x - dp(4), y - dp(2));
      ice.lineTo(x + dp(4), y - dp(2));
      ice.lineTo(x, y + dp(9 + r.nextInt(12)));
      ice.close();
      c.drawPath(ice, p);
    }
    Drawable out = new BitmapDrawable(getResources(), b);
    out.setBounds(0, 0, size, size);
    return out;
  }

  @Override String name(String id) {
    try {
      JSONArray a = cfg.getJSONArray("sections");
      for (int i = 0; i < a.length(); i++) {
        JSONObject o = a.getJSONObject(i);
        if (o.getString("id").equals(id) && !o.optString("title").isEmpty()) return o.optString("title");
      }
    } catch (Exception ignored) {}
    return super.name(id);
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
    text(tr("انسخ رابط الفيديو أو الصورة من Chrome والصقه هون 👇", "Paste the file link from Chrome 👇"));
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

  void head(String title) {
    TextView t = text(title);
    t.setTextSize(20);
    t.setBackground(field());
  }
  void item(String label, String color, Act a) {
    button(label, color, a).setTextSize(15);
  }
  void change(String label, JSONObject o, String key) throws Exception {
    ask(label, o.optString(key), v -> { o.put(key, v); push(); });
  }
  void toggle(String label, boolean on, Str save) {
    Switch s = new Switch(this);
    s.setText(label);
    s.setTextSize(18);
    s.setTextColor(light() ? 0xff1d0b3a : Color.WHITE);
    s.setPadding(dp(12), dp(14), dp(12), dp(14));
    s.setChecked(on);
    s.setOnCheckedChangeListener((v, c) -> {
      try { save.on(c ? "1" : "0"); push(); } catch (Exception e) { toast(e); }
    });
    box.addView(s);
  }

  @Override void admin() throws Exception {
    if (box != null && box.getTag() != null) adminY = ((ScrollView) box.getParent()).getScrollY();
    addPin();
    screen("👑 لوحة التحكم");
    box.setTag("admin");
    TextView stats = text("📊 جار جلب الإحصائيات...");
    stats.setBackground(field());
    JSONArray a = cfg.getJSONArray("sections");
    new Thread(() -> {
      StringBuilder s = new StringBuilder("👥 المستخدمين: " + value("users")
          + "\n⚡ كل الاستخدام: " + value("uses") + "\n📅 اليوم: " + value(today()));
      for (int i = 0; i < a.length(); i++) {
        String id = a.optJSONObject(i).optString("id");
        s.append("\n").append(name(id)).append(": ").append(value("s_" + id));
      }
      long count = 0, sum = 0;
      for (int n = 1; n <= 5; n++) {
        long v = value("r_" + n);
        count += v;
        sum += v * n;
      }
      s.append("\n⭐ عدد التقييمات: ").append(count);
      if (count > 0) s.append(" | المعدل: ").append(String.format(java.util.Locale.US, "%.1f", (double) sum / count));
      runOnUiThread(() -> stats.setText(s));
    }).start();

    head("📝 النصوص العامة");
    item("👋 تعديل رسالة الترحيب", "#2481cc", () -> change("رسالة الترحيب", cfg, "welcome"));
    item("📣 تعديل الإعلان (فاضي = بلا إعلان)", "#ffb300", () -> change("الإعلان", cfg, "news"));
    item("📞 تعديل رابط الدعم (https://t.me/...)", "#00d4ff", () -> change("رابط الدعم", cfg, "support"));
    item("🛠 تعديل رسالة الصيانة", "#ff2e93", () -> change("رسالة الصيانة", cfg, "maint_msg"));
    toggle("وضع الصيانة (بيوقف التطبيق عند الناس)", cfg.getBoolean("maint"), v -> cfg.put("maint", v.equals("1")));

    for (int i = 0; i < a.length(); i++) {
      int n = i;
      JSONObject o = a.getJSONObject(i);
      String id = o.getString("id"), color = o.getString("color");
      head("📂 قسم " + name(id));
      toggle("إظهار هالقسم", !o.getBoolean("off"), v -> o.put("off", v.equals("0")));
      item("✏️ تغيير اسم القسم", color, () -> change("اسم القسم (فاضي = الأصلي)", o, "title"));
      item("📄 تغيير وصف القسم", color, () -> change("الوصف", o, "desc"));
      item("🖼 تغيير صورة القسم", color, () -> {
        target = id;
        startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), 2);
      });
      item("↩️ رجوع للصورة الأصلية", color, () -> { o.put("img", ""); push(); });
      item("🎨 تغيير لون الزر", color, () -> {
        int c = 0;
        while (c < 3 && !COLORS[c].equals(color)) c++;
        o.put("color", COLORS[(c + 1) % 4]);
        push();
      });
      LinearLayout r = row();
      cell(r, "⬆️ قدّمه", color, 56, () -> move(a, n, n - 1));
      cell(r, "⬇️ أخّره", color, 56, () -> move(a, n, n + 1));
    }

    head("⚙️ الميزات");
    String[][] list = {{"lang", "زر اللغة"}, {"downloads", "قسم التحميلات"}, {"share", "مشاركة التطبيق"},
        {"direct", "المشاركة من التطبيقات"}, {"quality", "اختيار الجودة"}, {"audio", "تنزيل صوت فقط"},
        {"progress", "نسبة التحميل"}, {"update", "التحديث من التطبيق"}, {"errors", "رسائل أخطاء مفهومة"},
        {"rate", "زر التقييم"}};
    for (String[] f : list)
      toggle(f[1], on(f[0]), v -> {
        JSONObject o = cfg.optJSONObject("feat");
        if (o == null) o = new JSONObject();
        cfg.put("feat", o.put(f[0], v.equals("1")));
      });
    button("خروج", "#8888aa", () -> { adminY = 0; home(); });
    ScrollView scroll = (ScrollView) box.getParent();
    scroll.postDelayed(() -> scroll.scrollTo(0, adminY), 100);
  }
}
