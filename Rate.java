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
      a.setDuration(12000);
      a.setRepeatCount(-1);
      a.setInterpolator(null);
      a.addUpdateListener(v -> { t = (float) v.getAnimatedValue(); invalidateSelf(); });
      MainActivity.this.animate(owner, a);
    }
    void flake(Canvas c, float x, float y, float r, float turn) {
      c.save();
      c.translate(x, y);
      c.rotate(turn);
      p.setStrokeWidth(Math.max(2f, r / 7));
      for (int arm = 0; arm
