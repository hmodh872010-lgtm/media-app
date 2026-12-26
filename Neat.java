package com.media.app;
import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.View;
import android.widget.*;
import org.json.*;

public class MainActivity extends Fun {
  String tab = "";

  @Override Button button(String label, String color, Act a) {
    Button x = super.button(label, color, a);
    x.setTextSize(15);
    x.setForeground(new RippleDrawable(ColorStateList.valueOf(0xaa000000 | (Color.parseColor(color) & 0xffffff)),
        null, shape(0xffffffff)));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(56));
    p.setMargins(0, dp(4), 0, dp(4));
    x.setLayoutParams(p);
    return x;
  }
  @Override Button cell(LinearLayout r, String label, String color, int h, Act a) {
    return super.cell(r, label, color, h >= 100 ? 112 : h, a);
  }

  class Aurora extends Drawable {
    final Paint p = new Paint(1);
    float t;
    Aurora(View owner) {
      ValueAnimator a = ValueAnimator.ofFloat(0, 1);
      a.setDuration(14000);
      a.setRepeatCount(-1);
      a.setInterpolator(null);
      a.addUpdateListener(v -> { t = (float) v.getAnimatedValue(); invalidateSelf(); });
      MainActivity.this.animate(owner, a);
    }
    public void draw(Canvas c) {
      float w = getBounds().width(), h = getBounds().height(), turn = t * 6.2832f;
      p.setShader(new LinearGradient(0, 0, 0, h, 0xff1b0645, 0xff05010f, Shader.TileMode.CLAMP));
      c.drawRect(getBounds(), p);
      p.setShader(null);
      int[] colors = {0x559d4edd, 0x4400d4ff, 0x44ff2e93};
      for (int i = 0; i < 3; i++) {
        Path wave = new Path();
        wave.moveTo(0, h);
        for (int k = 0; k <= 20; k++)
          wave.lineTo(w * k / 20, h * (.3f + .22f * i) + h * .07f * (float) Math.sin(k * .5f + turn * (i + 1) + i));
        wave.lineTo(w, h);
        p.setColor(colors[i]);
        c.drawPath(wave, p);
      }
      for (int i = 0; i < 18; i++) {
        float y = h - ((i * 211 % 97) / 97f + t * (1 + i % 2)) % 1f * h;
        float x = (i * 397 % 101) / 101f * w + dp(20) * (float) Math.sin(turn * 2 + i);
        p.setColor(0x22ffffff);
        c.drawCircle(x, y, dp(8 + i % 4 * 4), p);
        p.setColor(0x99ffffff);
        c.drawCircle(x, y, dp(2), p);
      }
    }
    public void setAlpha(int a) {}
    public void setColorFilter(ColorFilter f) {}
    public int getOpacity() { return PixelFormat.OPAQUE; }
  }

  @Override void screen(String title) {
    super.screen(title);
    ScrollView s = (ScrollView) box.getParent();
    if (light() || wall() != null) return;
    s.setBackground(holiday() ? new LayerDrawable(new Drawable[]{new Aurora(s), new Tree()}) : new Aurora(s));
  }

  @Override void home() throws Exception {
    tab = "";
    super.home();
    for (int i = 0; i < box.getChildCount(); i++) {
      View v = box.getChildAt(i);
      if (!(v instanceof TextView) || v instanceof Button) continue;
      TextView t = (TextView) v;
      Drawable d = t.getCompoundDrawables()[1];
      if (d == null) continue;
      d.setBounds(0, 0, dp(118), dp(118));
      t.setCompoundDrawables(null, d, null, null);
    }
  }

  @Override void arrange(LinearLayout page) {
    for (String start : new String[]{"🔗", "📞", "🖼"}) {
      Button old = find(page, start);
      if (old != null) page.removeView(old);
    }
    super.arrange(page);
    Button menu = button("☰", "#00d4ff", this::menu);
    menu.setTextSize(22);
    page.removeView(menu);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(56), 1);
    p.setMargins(dp(3), 0, dp(3), 0);
    ((LinearLayout) page.getChildAt(0)).addView(menu, p);
    String welcome = tr(cfg.optString("welcome"), "Welcome! Pick a section");
    for (int i = 0; i < page.getChildCount(); i++) {
      View v = page.getChildAt(i);
      if (v instanceof TextView && !(v instanceof Button) && ((TextView) v).getText().toString().equals(welcome)) {
        TextView t = (TextView) v;
        t.setTextSize(21);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setBackground(field());
        t.setPadding(dp(14), dp(14), dp(14), dp(14));
      }
    }
  }

  void menu() {
    java.util.List<String> names = new java.util.ArrayList<>();
    java.util.List<Act> acts = new java.util.ArrayList<>();
    if (on("userbg")) {
      names.add(tr("🖼 خلفيتي", "🖼 My background"));
      acts.add(() -> pick(3));
      names.add(tr("↩️ الخلفية الأصلية", "↩️ Default background"));
      acts.add(() -> { new java.io.File(getFilesDir(), "user_bg.jpg").delete(); home(); });
    }
    String help = cfg.optString("support");
    if (!help.isEmpty()) {
      names.add(tr("📞 تواصل مع الدعم", "📞 Support"));
      acts.add(() -> open(help));
    }
    if (on("share")) {
      names.add(tr("🔗 مشاركة التطبيق", "🔗 Share app"));
      acts.add(() -> {
        String url = cfg.optString("share_url");
        if (url.isEmpty()) url = "https://github.com/" + REPO + "/releases/latest/download/Install-Media.apk";
        startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "Install Media\n" + url), ""));
      });
    }
    new AlertDialog.Builder(this).setItems(names.toArray(new String[0]), (d, w) -> {
      try { acts.get(w).run(); } catch (Exception e) { toast(e); }
    }).show();
  }

  @Override void done() {
    super.done();
    status.setTextSize(28);
    status.setBackground(shape(0x6600aa55));
    status.setPadding(dp(12), dp(16), dp(12), dp(16));
  }

  void go(String next) throws Exception {
    tab = next;
    admin();
  }
  void feature(String label, String key) {
    toggle(label, on(key), v -> {
      JSONObject o = cfg.optJSONObject("feat");
      if (o == null) o = new JSONObject();
      cfg.put("feat", o.put(key, v.equals("1")));
    });
  }

  @Override void admin() throws Exception {
    addPin();
    screen("👑 لوحة التحكم");
    ScrollView s = (ScrollView) box.getParent();
    s.setBackgroundColor(0xff14082e);
    s.setForeground(null);
    JSONArray a = cfg.getJSONArray("sections");
    if (tab.isEmpty()) {
      item("📊 الإحصائيات", "#31a24c", () -> go("stats"));
      item("📝 النصوص والروابط", "#2481cc", () -> go("texts"));
      item("📂 الأقسام", "#c77dff", () -> go("sections"));
      item("⚙️ الميزات", "#ffb300", () -> go("features"));
      item("🌄 الخلفية", "#00d4ff", () -> go("look"));
      item("🚪 خروج", "#8888aa", this::home);
      return;
    }
    if (tab.equals("stats")) {
      TextView t = text("جار الجلب...");
      t.setTextSize(19);
      new Thread(() -> {
        StringBuilder out = new StringBuilder("👥 المستخدمين: " + value("users")
            + "\n⚡ كل الاستخدام: " + value("uses") + "\n📅 اليوم: " + value(today()));
        for (int i = 0; i < a.length(); i++) {
          String id = a.optJSONObject(i).optString("id");
          out.append("\n").append(name(id)).append(": ").append(value("s_" + id));
        }
        long count = 0, sum = 0;
        for (int n = 1; n <= 5; n++) {
          long v = value("r_" + n);
          count += v;
          sum += v * n;
        }
        out.append("\n⭐ التقييمات: ").append(count);
        if (count > 0) out.append(" | المعدل: ").append(sum * 10 / count / 10.0);
        runOnUiThread(() -> t.setText(out));
      }).start();
    } else if (tab.equals("texts")) {
      item("👋 رسالة الترحيب", "#2481cc", () -> change("الترحيب", cfg, "welcome"));
      item("📣 الإعلان", "#ffb300", () -> change("الإعلان", cfg, "news"));
      item("📞 رابط الدعم", "#00d4ff", () -> change("https://t.me/...", cfg, "support"));
      item("🔗 رابط مشاركة التطبيق", "#31a24c", () -> change("فاضي = الرابط الأصلي", cfg, "share_url"));
      item("🛠 رسالة الصيانة", "#ff2e93", () -> change("رسالة الصيانة", cfg, "maint_msg"));
      toggle("وضع الصيانة", cfg.getBoolean("maint"), v -> cfg.put("maint", v.equals("1")));
    } else if (tab.equals("sections")) {
      for (int i = 0; i < a.length(); i++) {
        JSONObject o = a.getJSONObject(i);
        String id = o.getString("id");
        item((o.getBoolean("off") ? "🔴 " : "🟢 ") + name(id), o.getString("color"), () -> go("s:" + id));
      }
    } else if (tab.startsWith("s:")) {
      for (int i = 0; i < a.length(); i++) {
        int n = i;
        JSONObject o = a.getJSONObject(i);
        String id = o.getString("id"), color = o.getString("color");
        if (!tab.equals("s:" + id)) continue;
        head(name(id));
        toggle("إظهار القسم", !o.getBoolean("off"), v -> o.put("off", v.equals("0")));
        item("✏️ تغيير الاسم", color, () -> change("الاسم", o, "title"));
        item("📄 تغيير الوصف", color, () -> change("الوصف", o, "desc"));
        item("🖼 تغيير الصورة", color, () -> { target = id; pick(2); });
        item("↩️ الصورة الأصلية", color, () -> { o.put("img", ""); push(); });
        item("🎨 تغيير اللون", color, () -> {
          int c = 0;
          while (c < 3 && !COLORS[c].equals(color)) c++;
          o.put("color", COLORS[(c + 1) % 4]);
          push();
        });
        item("⬆️ قدّمه", color, () -> move(a, n, n - 1));
        item("⬇️ أخّره", color, () -> move(a, n, n + 1));
        break;
      }
    } else if (tab.equals("features")) {
      String[][] list = {{"lang", "زر اللغة"}, {"downloads", "قسم التحميلات"}, {"share", "مشاركة التطبيق"},
          {"direct", "المشاركة من التطبيقات"}, {"chrome", "التنزيل من Chrome"}, {"quality", "اختيار الجودة"},
          {"audio", "صوت فقط"}, {"progress", "نسبة التحميل"}, {"notify", "إشعار التحميل"},
          {"update", "التحديث من التطبيق"}, {"errors", "أخطاء مفهومة"}, {"rate", "زر التقييم"}};
      for (String[] f : list) feature(f[1], f[0]);
    } else {
      item("🌄 خلفية عامة (بعد الكريسماس)", "#c77dff", () -> pick(4));
      item("↩️ الخلفية الأصلية", "#8888aa", () -> { cfg.put("bg", ""); push(); });
      feature("المستخدم يغير خلفيته", "userbg");
    }
    item("⬅️ رجوع", "#8888aa", () -> go(tab.startsWith("s:") ? "sections" : ""));
  }
}
