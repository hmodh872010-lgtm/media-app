package com.media.app;
import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.View;
import android.widget.*;
import org.json.*;
import java.util.Random;

public class MainActivity extends Pro {
  Bitmap tree;

  void needles(Canvas c, Paint p, Random r, float x, float y, float len) {
    int[] greens = {0xff0b4d2c, 0xff14663a, 0xff1f8a4c, 0xff2fa862};
    p.setStrokeWidth(dp(1));
    for (int i = 0; i < 5; i++) {
      double a = r.nextDouble() * 6.283;
      p.setColor(greens[r.nextInt(4)]);
      c.drawLine(x, y, x + len * (float) Math.cos(a), y + len * (float) Math.sin(a), p);
    }
  }

  Bitmap makeTree(int w, int h) {
    Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
    Canvas c = new Canvas(b);
    Paint p = new Paint(1);
    Random r = new Random(7);
    float cx = w / 2f, top = h * .12f, bottom = h * .9f;
    p.setColor(0xff4a2c17);
    c.drawRect(cx - w * .035f, top + dp(30), cx + w * .035f, h * .97f, p);
    for (float y = top; y < bottom; y += h * .02f) {
      float half = dp(14) + (y - top) / (bottom - top) * w * .45f;
      for (int side = -1; side <= 1; side += 2) {
        float reach = half * (.8f + r.nextFloat() * .3f);
        for (float d = 0; d < reach; d += dp(4))
          needles(c, p, r, cx + side * d, y + d * .28f + r.nextInt(dp(6)), dp(11));
        p.setColor(0xddeef8ff);
        c.drawOval(cx + side * reach - dp(9), y + reach * .28f - dp(5),
            cx + side * reach + dp(9), y + reach * .28f + dp(1), p);
      }
    }
    int[] lights = {0xffff4d4d, 0xffffd23f, 0xff4dc3ff, 0xffff7ad9};
    for (int i = 0; i < 45; i++) {
      float y = top + r.nextFloat() * (bottom - top);
      float x = cx + (r.nextFloat() * 2 - 1) * (y - top) / (bottom - top) * w * .4f;
      int color = lights[i % 4];
      p.setColor(color & 0x55ffffff);
      c.drawCircle(x, y, dp(9), p);
      p.setColor(color);
      c.drawCircle(x, y, dp(4), p);
    }
    p.setColor(0xffffd700);
    p.setTextSize(dp(42));
    p.setTextAlign(Paint.Align.CENTER);
    c.drawText("★", cx, top + dp(8), p);
    return b;
  }

  class Tree extends Drawable {
    final Paint p = new Paint(2);
    public void draw(Canvas c) {
      int w = getBounds().width(), h = getBounds().height();
      if (w <= 0 || h <= 0) return;
      if (tree == null || tree.getWidth() != w || tree.getHeight() != h) tree = makeTree(w, h);
      p.setAlpha(light() ? 110 : 165);
      c.drawBitmap(tree, 0, 0, p);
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
    for (int i = 0; i < 60; i++) {
      double a = 3.6 + r.nextDouble() * 2.2;
      float d = dp(70) + r.nextInt(dp(10));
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
        if (v instanceof TextView && !(v instanceof Button)
            && ((TextView) v).getCompoundDrawables()[1] != null) {
          ((TextView) v).setCompoundDrawables(null, wreath(), null, null);
          break;
        }
      }
    if (on("rate") && !cfg.getBoolean("maint"))
      button(tr("⭐ قيّم التطبيق", "⭐ Rate the app"), "#ffb300", this::rate);
  }

  void rate() {
    if (!pref("rated", "").isEmpty()) {
      toast(tr("وصلنا تقييمك، شكراً ❤️", "You already rated, thanks ❤️"));
      return;
    }
    String[] stars = {"⭐⭐⭐⭐⭐", "⭐⭐⭐⭐", "⭐⭐⭐", "⭐⭐", "⭐"};
    new AlertDialog.Builder(this).setTitle(tr("قيّم التطبيق", "Rate the app"))
        .setItems(stars, (d, w) -> {
          getPreferences(0).edit().putString("rated", "" + (5 - w)).apply();
          hit("r_" + (5 - w));
          toast(tr("شكراً على تقييمك ❤️", "Thanks for rating ❤️"));
        }).show();
  }

  @Override void admin() throws Exception {
    super.admin();
    TextView t = text("⭐ جار جلب التقييمات...");
    t.setTextSize(19);
    t.setBackground(field());
    box.removeView(t);
    box.addView(t, 1);
    new Thread(() -> {
      long count = 0, sum = 0;
      for (int n = 1; n <= 5; n++) {
        long v = value("r_" + n);
        count += v;
        sum += v * n;
      }
      String s = count == 0 ? "⭐ ما في تقييمات لسا"
          : "⭐ المعدل: " + String.format(java.util.Locale.US, "%.1f", (double) sum / count)
              + " من 5\n🗳 عدد التقييمات: " + count;
      runOnUiThread(() -> t.setText(s));
    }).start();
    Switch s = new Switch(this);
    s.setText("زر التقييم");
    s.setTextSize(19);
    s.setTextColor(light() ? 0xff1d0b3a : 0xffffffff);
    s.setPadding(30, 30, 30, 30);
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
