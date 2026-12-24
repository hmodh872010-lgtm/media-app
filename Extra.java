package com.media.app;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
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
    new Thread(() -> {
      try { http("GET", COUNT + "hit" + SPACE + "uses", null); } catch (Exception ignored) {}
    }).start();
  }

  GradientDrawable field() {
    GradientDrawable g = shape(0x33ffffff);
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
    LinearLayout top = new LinearLayout(this);
    top.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
    if (share != null) share.setText(tr("🔗 مشاركة", "🔗 Share"));
    for (Button b : new Button[]{lang, share}) {
      if (b == null) continue;
      page.removeView(b);
      b.setTextSize(14);
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(120), dp(54));
      p.setMargins(0, 0, dp(8), 0);
      top.addView(b, p);
    }
    page.addView(top, 0);
    if (help == null) return;
    help.setText(tr("📞 تواصل مع الدعم", "📞 Contact support"));
    page.removeView(help);
    for (int i = 1; i < page.getChildCount(); i++) {
      View v = page.getChildAt(i);
      if (v instanceof LinearLayout) { page.addView(help, i); return; }
    }
    page.addView(help);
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
    e.setBackground(field());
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
    stats.setTextSize(20);
    stats.setBackground(field());
    box.removeView(stats);
    box.addView(stats, 1);
    new Thread(() -> {
      String s = "👥 المستخدمين: " + value("users") + "\n⚡ مرات الاستخدام: " + value("uses");
      runOnUiThread(() -> stats.setText(s));
    }).start();
    text("🖼 تغيير صور الأقسام");
    JSONArray a = cfg.getJSONArray("sections");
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
