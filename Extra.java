package com.media.app;
import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Bundle;
import android.util.Base64;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.URL;

public class MainActivity extends Mid {
  static final String COUNT = "https://abacus.jasoncameron.dev/";
  static final String SPACE = "/ozex-installmedia-872010/";
  String target;

  boolean light() { return pref("theme", "dark").equals("light"); }
  boolean holiday() {
    return System.currentTimeMillis() < new java.util.GregorianCalendar(2027, 0, 1).getTimeInMillis();
  }
  String today() {
    return "d_" + new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.US).format(new java.util.Date());
  }
  void hit(String... keys) {
    new Thread(() -> {
      for (String k : keys)
        try { http("GET", COUNT + "hit" + SPACE + k, null); } catch (Exception ignored) {}
    }).start();
  }

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    if (!pref("counted", "").equals("1")) new Thread(() -> {
      try {
        http("GET", COUNT + "hit" + SPACE + "users", null);
        getPreferences(0).edit().putString("counted", "1").apply();
      } catch (Exception ignored) {}
    }).start();
  }

  @Override void done() {
    super.done();
    if (light()) status.setTextColor(0xff0a7a3d);
    hit("uses", today(), "s_" + sec);
  }

  class Snow extends Drawable {
    final Paint p = new Paint(1);
    float t;
    Snow(View owner) {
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
      float x = dp(46), y = h - dp(16);
      p.setColor(0xff7a4a21);
      c.drawRect(x - dp(6), y - dp(14), x + dp(6), y, p);
      p.setColor(0xff1f9d55);
      for (int i = 0; i < 3; i++) {
        float base = y - dp(14) - i * dp(22), half = dp(38 - i * 8);
        Path tree = new Path();
        tree.moveTo(x - half, base);
        tree.lineTo(x + half, base);
        tree.lineTo(x, base - dp(36));
        tree.close();
        c.drawPath(tree, p);
      }
      int[] colors = {0xffff4d4d, 0xffffd23f, 0xff4dc3ff};
      for (int i = 0; i < 8; i++) {
        p.setColor(colors[(i + (int) (t * 18)) % 3]);
        c.drawCircle(x + dp((i % 2 == 0 ? -1 : 1) * (18 - i * 2)), y - dp(22 + i * 8), dp(4), p);
      }
      p.setColor(0xffffd700);
      p.setTextSize(dp(24));
      p.setTextAlign(Paint.Align.CENTER);
      c.drawText("★", x, y - dp(88), p);
    }
    public void setAlpha(int a) {}
    public void setColorFilter(ColorFilter f) {}
    public int getOpacity() { return PixelFormat.TRANSLUCENT; }
  }

  void paint(ViewGroup g) {
    if (!light()) return;
    for (int i = 0; i < g.getChildCount(); i++) {
      View v = g.getChildAt(i);
      if (v instanceof TextView) {
        ((TextView) v).setTextColor(0xff1d0b3a);
        ((TextView) v).setShadowLayer(0, 0, 0, 0);
        if (v instanceof EditText) ((EditText) v).setHintTextColor(0x99000000);
      }
      if (v instanceof ViewGroup) paint((ViewGroup) v);
    }
  }

  @Override void screen(String title) {
    super.screen(title);
    ScrollView s = (ScrollView) box.getParent();
    if (light()) s.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
        new int[]{0xfff7f2ff, 0xffd9c8ff}));
    if (holiday()) s.setForeground(new Snow(s));
    LinearLayout page = box;
    page.post(() -> paint(page));
  }

  GradientDrawable field() {
    GradientDrawable g = shape(light() ? 0x22000000 : 0x33ffffff);
    g.setStroke(dp(2), 0xff00d4ff);
    return g;
  }

  @Override void home() throws Exception {
    super.home();
    for (int i = box.getChildCount() - 1; i >= 0; i--)
      if (box.getChildAt(i) instanceof Button
          && ((Button) box.getChildAt(i)).getText().toString().startsWith("🌐"))
        box.removeViewAt(i);
    Button x = button(tr("🌐 EN", "🌐 عربي"), "#ff2e93", () -> {
      getPreferences(0).edit().putString("lang", en() ? "ar" : "en").apply();
      home();
    });
    box.removeView(x);
    box.addView(x, 0);
    LinearLayout page = box;
    page.post(() -> arrange(page));
  }

  Button find(LinearLayout page, String start) {
    for (int i = 0; i < page.getChildCount(); i++) {
      View v = page.getChildAt(i);
      if (v instanceof Button && ((Button) v).getText().toString().startsWith(start)) return (Button) v;
    }
    return null;
  }

  void arrange(LinearLayout page) {
    Button lang = find(page, "🌐"), share = find(page, "🔗"), help = find(page, "📞");
    Button theme = button(light() ? "🌙" : "☀️", "#ffb300", () -> {
      getPreferences(0).edit().putString("theme", light() ? "dark" : "light").apply();
      home();
    });
    LinearLayout top = new LinearLayout(this);
    top.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
    if (share != null) share.setText("🔗");
    if (help != null) help.setText("📞");
    for (Button b : new Button[]{lang, theme, share, help}) {
      if (b == null) continue;
      page.removeView(b);
      b.setTextSize(15);
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(56), 1);
      p.setMargins(dp(3), 0, dp(3), 0);
      top.addView(b, p);
    }
    page.addView(top, 0);
    paint(page);
  }

  @Override void page(JSONObject o) throws Exception {
    super.page(o);
    for (int i = 0; i < box.getChildCount(); i++) {
      if (!(box.getChildAt(i) instanceof EditText)) continue;
      box.getChildAt(i).setBackground(field());
      TextView t = text(tr("👇 الصق الرابط بهالمربع", "👇 Paste your link in this box"));
      box.removeView(t);
      box.addView(t, i);
      break;
    }
  }

  @Override void ask(String title, String old, Str done) {
    EditText e = new EditText(this);
    e.setText(old);
    e.setHint("✏️ اكتب هنا");
    e.setPadding(dp(16), dp(18), dp(16), dp(18));
    LinearLayout wrap = new LinearLayout(this);
    wrap.setPadding(dp(20), dp(12), dp(20), dp(4));
    wrap.addView(e, new LinearLayout.LayoutParams(-1, -2));
    AlertDialog d = new AlertDialog.Builder(this).setTitle(title).setView(wrap)
        .setPositiveButton("حفظ", (x, w) -> {
          try { done.on(e.getText().toString().trim()); } catch (Exception ex) { toast(ex); }
        }).setNegativeButton("إلغاء", null).create();
    d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
    d.show();
    e.requestFocus();
  }

  @Override void logo(Button x, String id) {
    String img = "";
    try {
      JSONArray a = cfg.getJSONArray("sections");
      for (int i = 0; i < a.length(); i++)
        if (a.getJSONObject(i).getString("id").equals(id)) img = a.getJSONObject(i).optString("img");
    } catch (Exception ignored) {}
    if (img.isEmpty()) { super.logo(x, id); return; }
    String file = img;
    File f = new File(getFilesDir(), file);
    new Thread(() -> {
      try {
        if (!f.exists()) {
          byte[] data = read(new URL("https://raw.githubusercontent.com/" + REPO + "/main/logos/" + file).openStream());
          try (OutputStream out = new FileOutputStream(f)) { out.write(data); }
        }
        Bitmap b = BitmapFactory.decodeFile(f.getPath());
        runOnUiThread(() -> {
          x.setCompoundDrawables(null, round(b, dp(58)), null, null);
          x.setText(name(id));
        });
      } catch (Exception ignored) {}
    }).start();
  }

  @Override void admin() throws Exception {
    super.admin();
    TextView stats = text("📊 جار جلب الإحصائيات...");
    stats.setTextSize(19);
    stats.setBackground(field());
    box.removeView(stats);
    box.addView(stats, 1);
    JSONArray a = cfg.getJSONArray("sections");
    new Thread(() -> {
      StringBuilder s = new StringBuilder("👥 المستخدمين: " + value("users")
          + "\n⚡ كل الاستخدام: " + value("uses")
          + "\n📅 اليوم: " + value(today()) + "\n───────");
      for (int i = 0; i < a.length(); i++) {
        String id = a.optJSONObject(i).optString("id");
        s.append("\n").append(name(id)).append(": ").append(value("s_" + id));
      }
      runOnUiThread(() -> stats.setText(s));
    }).start();
    text("🖼 تغيير صور الأقسام");
    for (int i = 0; i < a.length(); i++) {
      String id = a.getJSONObject(i).getString("id");
      button("🖼 " + name(id), "#c77dff", () -> {
        target = id;
        startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), 2);
      });
    }
  }
  long value(String key) {
    try { return new JSONObject(http("GET", COUNT + "get" + SPACE + key, null)).getLong("value"); }
    catch (Exception e) { return 0; }
  }

  @Override protected void onActivityResult(int req, int res, Intent data) {
    if (req != 2) { super.onActivityResult(req, res, data); return; }
    if (res != RESULT_OK || data == null) return;
    status.setText("عم ارفع الصورة...");
    work(() -> {
      byte[] raw = read(getContentResolver().openInputStream(data.getData()));
      Bitmap b = BitmapFactory.decodeByteArray(raw, 0, raw.length);
      int side = Math.min(b.getWidth(), b.getHeight());
      b = Bitmap.createBitmap(b, (b.getWidth() - side) / 2, (b.getHeight() - side) / 2, side, side);
      b = Bitmap.createScaledBitmap(b, 256, 256, true);
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      b.compress(Bitmap.CompressFormat.PNG, 100, out);
      String file = target + "_" + System.currentTimeMillis() + ".png";
      JSONObject body = new JSONObject().put("message", "image")
          .put("content", Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP));
      http("PUT", API + "/contents/logos/" + file, body.toString());
      runOnUiThread(() -> {
        try {
          JSONArray a = cfg.getJSONArray("sections");
          for (int i = 0; i < a.length(); i++)
            if (a.getJSONObject(i).getString("id").equals(target)) a.getJSONObject(i).put("img", file);
          push();
        } catch (Exception e) { toast(e); }
      });
    });
  }
}
