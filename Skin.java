package com.media.app;
import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.View;
import android.widget.*;
import com.chaquo.python.Python;
import com.chaquo.python.android.AndroidPlatform;
import org.json.*;
import java.io.*;

public class Skin extends Last {
  static final String PURPLE = "#8a2be2";
  Bitmap neon;

  static synchronized Python py(Context c) {
    if (!Python.isStarted()) Python.start(new AndroidPlatform(c));
    return Python.getInstance();
  }

  LayerDrawable look() {
    GradientDrawable out = shape(0x558a2be2), in = shape(0);
    in.setColors(light() ? new int[]{0xf2f6efff, 0xf2e2d2ff} : new int[]{0xe61a0b3d, 0xe6080316});
    in.setStroke(dp(2), 0xff9d4dff);
    LayerDrawable l = new LayerDrawable(new Drawable[]{out, in});
    l.setLayerInset(1, dp(3), dp(3), dp(3), dp(3));
    return l;
  }

  class Neon extends Drawable {
    final Paint p = new Paint(3);
    float t;
    Neon(View owner) {
      ValueAnimator a = ValueAnimator.ofFloat(0, 6.2832f);
      a.setDuration(4000);
      a.setRepeatCount(-1);
      a.setInterpolator(null);
      a.addUpdateListener(v -> { t = (float) v.getAnimatedValue(); invalidateSelf(); });
      Skin.this.animate(owner, a);
    }
    public void draw(Canvas c) {
      float w = getBounds().width(), h = getBounds().height();
      c.drawColor(0xff05010f);
      if (neon == null) return;
      float k = Math.max(w / neon.getWidth(), h / neon.getHeight());
      float x = (w - neon.getWidth() * k) / 2, y = (h - neon.getHeight() * k) / 2;
      c.drawBitmap(neon, null, new RectF(x, y, x + neon.getWidth() * k, y + neon.getHeight() * k), p);
      c.save();
      c.translate(x + 470 * k, y + (715 + 18 * (float) Math.sin(t)) * k);
      float turn = (float) Math.cos(t);
      c.scale(Math.abs(turn) < .08f ? .08f : turn, 1);
      Path a = new Path();
      float[] q = {-58, -128, 58, -128, 58, -18, 142, -18, 0, 136, -142, -18, -58, -18};
      a.moveTo(q[0] * k, q[1] * k);
      for (int i = 2; i < q.length; i += 2) a.lineTo(q[i] * k, q[i + 1] * k);
      a.close();
      Paint s = new Paint(1);
      s.setColor(0x88240055);
      c.drawPath(a, s);
      s.setStyle(Paint.Style.STROKE);
      s.setStrokeJoin(Paint.Join.ROUND);
      int[] colors = {0x338a2be2, 0x779d4dff, 0xffe6c7ff};
      float[] widths = {34, 18, 6};
      for (int i = 0; i < 3; i++) {
        s.setColor(colors[i]);
        s.setStrokeWidth(widths[i] * k);
        c.drawPath(a, s);
      }
      c.restore();
      if (light()) c.drawColor(0x99ffffff);
    }
    public void setAlpha(int a) {}
    public void setColorFilter(ColorFilter f) {}
    public int getOpacity() { return PixelFormat.OPAQUE; }
  }

  void backdrop() {
    if (neon == null) neon = load("neon_bg.jpg");
    ScrollView s = (ScrollView) box.getParent();
    if (wall() == null) s.setBackground(new Neon(s));
    getWindow().setStatusBarColor(0xff0a0118);
  }
  @Override Bitmap wall() {
    if (!new File(getFilesDir(), "user_bg.jpg").exists() && cfg.optString("bg").equals("bg_1798293392917.jpg")) return null;
    return super.wall();
  }
  @Override void screen(String title) {
    super.screen(title);
    backdrop();
  }
  @Override Button button(String label, String color, Act a) {
    Button x = super.button(label, PURPLE, a);
    x.setBackground(look());
    return x;
  }
  @Override GradientDrawable field() {
    GradientDrawable g = shape(light() ? 0xeef0e6ff : 0xdd140832);
    g.setStroke(dp(2), 0xff9d4dff);
    return g;
  }

  TextView label(String v, int size) {
    TextView t = new TextView(this);
    t.setText(v);
    t.setTextSize(size);
    t.setGravity(17);
    t.setTextColor(light() ? 0xff1d0b3a : Color.WHITE);
    return t;
  }
  LinearLayout card(String file, String title, String sub, boolean big, Act a) {
    LinearLayout r = new LinearLayout(this);
    r.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
    r.setGravity(16);
    r.setPadding(dp(12), dp(10), dp(10), dp(10));
    r.setBackground(look());
    int size = dp(big ? 64 : 42);
    ImageView pic = new ImageView(this);
    r.addView(pic, new LinearLayout.LayoutParams(size, size));
    if (file == null) {
      TextView dots = label("•••", 18);
      dots.setTextColor(Color.WHITE);
      dots.setBackground(shape(0xff6a1fd0));
      r.removeView(pic);
      r.addView(dots, new LinearLayout.LayoutParams(size, size));
    } else new Thread(() -> {
      Bitmap b = load(file);
      if (b != null) runOnUiThread(() -> pic.setImageDrawable(round(b, size)));
    }).start();
    LinearLayout mid = new LinearLayout(this);
    mid.setOrientation(LinearLayout.VERTICAL);
    TextView first = label(title, big ? 20 : 15);
    first.setTypeface(Typeface.DEFAULT_BOLD);
    mid.addView(first);
    if (sub != null) mid.addView(label(sub, 11));
    r.addView(mid, new LinearLayout.LayoutParams(0, -2, 1));
    TextView go = label(big ? "⬇" : "›", big ? 26 : 18);
    go.setTextColor(Color.WHITE);
    go.setBackground(shape(0xff7b2ff7));
    int g = dp(big ? 56 : 24);
    r.addView(go, new LinearLayout.LayoutParams(g, g));
    r.setOnClickListener(v -> {
      v.animate().scaleX(.93f).scaleY(.93f).setDuration(90).withEndAction(() -> {
        v.animate().scaleX(1).scaleY(1).setDuration(90).start();
        try { a.run(); } catch (Exception e) { toast(e); }
      }).start();
    });
    return r;
  }

  @Override void home() throws Exception {
    super.home();
    if (cfg.getBoolean("maint")) return;
    int at = -1;
    for (int i = box.getChildCount() - 1; i >= 0; i--) {
      View v = box.getChildAt(i);
      boolean chrome = v instanceof Button && ((Button) v).getText().toString().startsWith("🌍");
      if (v instanceof LinearLayout || chrome) {
        box.removeViewAt(i);
        at = i;
      }
    }
    if (at < 0) at = box.getChildCount();
    if (on("chrome")) {
      String t = cfg.optString("chrome_title");
      LinearLayout c = card("chrome.png", t.isEmpty() ? tr("تحميل من\nGoogle Chrome", "Download from\nGoogle Chrome") : t,
          null, true, () -> web(""));
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(100));
      p.setMargins(0, dp(6), 0, dp(4));
      box.addView(c, at++, p);
    }
    JSONArray a = cfg.getJSONArray("sections");
    java.util.List<View> cards = new java.util.ArrayList<>();
    boolean photos = false;
    for (int i = 0; i < a.length(); i++) {
      JSONObject o = a.getJSONObject(i);
      if (o.getBoolean("off")) continue;
      String id = o.getString("id");
      if (id.equals("cut") || id.equals("hd")) { photos = true; continue; }
      String img = o.optString("img");
      cards.add(card(img.isEmpty() ? id + ".png" : img, name(id), tr("تحميل الفيديوهات", "Video download"), false, () -> page(o)));
    }
    if (photos) cards.add(card(null, tr("تعديل الصور", "Photo Edit"), tr("جودة وخلفية", "HD and BG"), false, this::photos));
    LinearLayout r = null;
    for (View c : cards) {
      if (r == null || r.getChildCount() == 2) {
        r = new LinearLayout(this);
        r.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        box.addView(r, at++);
      }
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(84), 1);
      p.setMargins(dp(3), dp(3), dp(3), dp(3));
      r.addView(c, p);
    }
  }

  void photos() throws Exception {
    screen(tr("تعديل الصور", "Photo editing"));
    JSONArray a = cfg.getJSONArray("sections");
    for (int i = 0; i < a.length(); i++) {
      JSONObject o = a.getJSONObject(i);
      String id = o.getString("id");
      if (o.getBoolean("off") || !(id.equals("cut") || id.equals("hd"))) continue;
      String img = o.optString("img");
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(100));
      p.setMargins(0, dp(8), 0, 0);
      box.addView(card(img.isEmpty() ? id + ".png" : img, name(id), null, false, () -> page(o)), p);
    }
    button(tr("رجوع", "Back"), PURPLE, this::home);
  }

  @Override void arrange(LinearLayout page) {
    super.arrange(page);
    for (int i = 0; i < page.getChildCount(); i++) {
      View v = page.getChildAt(i);
      if (v instanceof TextView && !(v instanceof Button) && v.getBackground() != null) v.setBackground(field());
    }
  }
  @Override void entry(LinearLayout list, AlertDialog d, String label, int color, Act a) {
    super.entry(list, d, label, 0xff9d4dff, a);
  }
  @Override void done() {
    super.done();
    status.setBackground(field());
    status.setTextColor(light() ? 0xff4b1299 : 0xffe6c7ff);
    status.setShadowLayer(0, 0, 0, 0);
  }
  @Override void describe(String body, int at) {
    super.describe(body, at);
    View v = box.getChildAt(at);
    v.setBackground(field());
    box.post(() -> box.post(() -> ((TextView) v).setTextColor(light() ? 0xff1d0b3a : Color.WHITE)));
  }
  @Override void admin() throws Exception {
    super.admin();
    backdrop();
    ((ScrollView) box.getParent()).setForeground(null);
  }
}
