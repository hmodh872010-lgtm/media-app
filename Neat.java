package com.media.app;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.View;
import android.widget.*;
import org.json.*;

public class MainActivity extends Fun {
  String tab = "";

  void glow(View v, int c) {
    GradientDrawable g = shape((c & 0xffffff) | 0x77000000);
    g.setStroke(dp(6), c | 0xff000000);
    v.setOnTouchListener((view, e) -> {
      int act = e.getAction();
      if (act == 0) {
        g.setAlpha(255);
        view.setForeground(g);
        view.animate().scaleX(.95f).scaleY(.95f).setDuration(80).start();
      } else if (act == 1 || act == 3) {
        view.animate().scaleX(1).scaleY(1).setDuration(120).start();
        android.animation.ValueAnimator fade = android.animation.ValueAnimator.ofInt(255, 0);
        fade.addUpdateListener(a -> g.setAlpha((int) a.getAnimatedValue()));
        fade.setDuration(500);
        fade.start();
      }
      return false;
    });
  }

  @Override Button button(String label, String color, Act a) {
    Button[] me = new Button[1];
    Button x = super.button(label, color, () -> me[0].postDelayed(() -> {
      try { a.run(); } catch (Exception e) { toast(e); }
    }, 200));
    me[0] = x;
    x.setTextSize(15);
    glow(x, Color.parseColor(color));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(56));
    p.setMargins(0, dp(4), 0, dp(4));
    x.setLayoutParams(p);
    return x;
  }
  @Override Button cell(LinearLayout r, String label, String color, int h, Act a) {
    return super.cell(r, label, color, h >= 100 ? 112 : h, a);
  }

  @Override void home() throws Exception {
    tab = "";
    super.home();
    for (int i = 0; i < box.getChildCount(); i++) {
      View v = box.getChildAt(i);
      if (!(v instanceof TextView) || v instanceof Button) continue;
      Drawable d = ((TextView) v).getCompoundDrawables()[1];
      if (d == null) continue;
      d.setBounds(0, 0, dp(118), dp(118));
      ((TextView) v).setCompoundDrawables(null, d, null, null);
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
    ((LinearLayout) page.getChildAt(0)).addView(menu, 0, p);
    String welcome = tr(cfg.optString("welcome"), "Welcome! Pick a section");
    for (int i = 0; i < page.getChildCount(); i++) {
      View v = page.getChildAt(i);
      if (!(v instanceof TextView) || v instanceof Button
          || !((TextView) v).getText().toString().equals(welcome)) continue;
      TextView t = (TextView) v;
      GradientDrawable g = shape(0xee14082e);
      g.setStroke(dp(3), 0xffffd23f);
      t.setBackground(g);
      t.setTextColor(Color.WHITE);
      t.setTextSize(20);
      t.setTypeface(Typeface.DEFAULT_BOLD);
      t.setShadowLayer(8, 0, 0, Color.BLACK);
      t.setPadding(dp(16), dp(16), dp(16), dp(16));
    }
  }

  void entry(LinearLayout list, AlertDialog d, String label, int color, Act a) {
    TextView t = new TextView(this);
    t.setText(label);
    t.setTextColor(Color.WHITE);
    t.setTextSize(18);
    t.setGravity(17);
    t.setTypeface(Typeface.DEFAULT_BOLD);
    GradientDrawable g = shape((color & 0xffffff) | 0x33000000);
    g.setStroke(dp(2), color);
    t.setBackground(g);
    glow(t, color);
    t.setOnClickListener(v -> v.postDelayed(() -> {
      d.dismiss();
      try { a.run(); } catch (Exception e) { toast(e); }
    }, 200));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(58));
    p.setMargins(0, dp(6), 0, dp(6));
    list.addView(t, p);
  }

  void menu() {
    LinearLayout list = new LinearLayout(this);
    list.setOrientation(LinearLayout.VERTICAL);
    list.setPadding(dp(16), dp(14), dp(16), dp(14));
    GradientDrawable bg = shape(0xf5170834);
    bg.setStroke(dp(2), 0xffc77dff);
    list.setBackground(bg);
    AlertDialog d = new AlertDialog.Builder(this).setView(list).create();
    d.getWindow().setBackgroundDrawable(new ColorDrawable(0));
    if (on("userbg")) {
      entry(list, d, tr("🖼 خلفيتي", "🖼 My background"), 0xffc77dff, () -> pick(3));
      entry(list, d, tr("↩️ الخلفية الأصلية", "↩️ Default background"), 0xff8888aa, () -> {
        new java.io.File(getFilesDir(), "user_bg.jpg").delete();
        home();
      });
    }
    String help = cfg.optString("support");
    if (!help.isEmpty())
      entry(list, d, tr("📞 تواصل مع الدعم", "📞 Support"), 0xff00d4ff, () -> open(help));
    if (on("share"))
      entry(list, d, tr("🔗 مشاركة التطبيق", "🔗 Share app"), 0xff31d26a, () -> {
        String url = cfg.optString("share_url");
        if (url.isEmpty()) url = "https://github.com/" + REPO + "/releases/latest/download/Install-Media.apk";
        startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "Install Media\n" + url), ""));
      });
    d.show();
  }

  @Override void done() {
    super.done();
    status.setTextSize(28);
    status.setBackground(shape(0x9900aa55));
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
