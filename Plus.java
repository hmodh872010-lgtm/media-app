package com.media.app;
import ai.onnxruntime.*;
import android.animation.ValueAnimator;
import android.app.*;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.util.Base64;
import android.view.View;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.URL;
import java.nio.FloatBuffer;
import java.util.Collections;

public class MainActivity extends Rate {
  Bitmap wall;
  String wallKey = "";
  int last = -1;
  boolean noting;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 9);
  }

  @Override boolean holiday() {
    return System.currentTimeMillis() < new java.util.GregorianCalendar(2027, 0, 2).getTimeInMillis();
  }

  Bitmap wall() {
    File f = new File(getFilesDir(), "user_bg.jpg");
    if (!on("userbg") || !f.exists()) {
      String g = cfg.optString("bg");
      if (holiday() || g.isEmpty()) return null;
      f = new File(getFilesDir(), g);
      if (!f.exists()) {
        File target = f;
        if (!wallKey.equals(g)) new Thread(() -> {
          try {
            byte[] data = read(new URL("https://raw.githubusercontent.com/" + REPO + "/main/logos/" + g).openStream());
            try (OutputStream o = new FileOutputStream(target)) { o.write(data); }
            runOnUiThread(() -> { try { if (atHome) home(); } catch (Exception e) { toast(e); } });
          } catch (Exception ignored) {}
        }).start();
        wallKey = g;
        return null;
      }
    }
    String key = f.getPath() + f.lastModified();
    if (!key.equals(wallKey)) {
      wall = BitmapFactory.decodeFile(f.getPath());
      wallKey = key;
    }
    return wall;
  }

  class Moving extends Drawable {
    final Paint p = new Paint(3);
    final Bitmap b;
    float t;
    Moving(Bitmap bitmap, View owner) {
      b = bitmap;
      ValueAnimator a = ValueAnimator.ofFloat(0, 6.283f);
      a.setDuration(20000);
      a.setRepeatCount(-1);
      a.setInterpolator(null);
      a.addUpdateListener(v -> { t = (float) v.getAnimatedValue(); invalidateSelf(); });
      MainActivity.this.animate(owner, a);
    }
    public void draw(Canvas c) {
      float w = getBounds().width(), h = getBounds().height();
      float k = Math.max(w / b.getWidth(), h / b.getHeight()) * (1.12f + .06f * (float) Math.sin(t));
      float x = (w - b.getWidth() * k) / 2 + w * .03f * (float) Math.cos(t);
      float y = (h - b.getHeight() * k) / 2;
      c.drawBitmap(b, null, new RectF(x, y, x + b.getWidth() * k, y + b.getHeight() * k), p);
      c.drawColor(light() ? 0x88ffffff : 0x77000000);
    }
    public void setAlpha(int a) {}
    public void setColorFilter(ColorFilter f) {}
    public int getOpacity() { return PixelFormat.OPAQUE; }
  }

  @Override void screen(String title) {
    super.screen(title);
    Bitmap b = wall();
    ScrollView s = (ScrollView) box.getParent();
    if (b != null) s.setBackground(new Moving(b, s));
  }

  @Override void home() throws Exception {
    super.home();
    for (int i = box.getChildCount() - 1; i >= 0; i--) {
      View v = box.getChildAt(i);
      if (!on("chrome") && v instanceof Button && ((Button) v).getText().toString().startsWith("🌍"))
        box.removeViewAt(i);
    }
    if (on("userbg") && !cfg.getBoolean("maint"))
      button(tr("🖼 خلفيتي", "🖼 My background"), "#c77dff", () -> new AlertDialog.Builder(this)
          .setItems(new String[]{tr("اختيار صورة", "Pick image"), tr("الخلفية الأصلية", "Default")}, (d, w) -> {
            if (w == 0) pick(3);
            else {
              new File(getFilesDir(), "user_bg.jpg").delete();
              try { home(); } catch (Exception e) { toast(e); }
            }
          }).show());
  }

  void pick(int req) {
    startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), req);
  }

  @Override void web(String start) throws Exception {
    if (on("chrome")) super.web(start);
    else toast(tr("هالقسم متوقف", "Section disabled"));
  }

  @Override protected void onActivityResult(int req, int res, Intent data) {
    if (req != 3 && req != 4) { super.onActivityResult(req, res, data); return; }
    if (res != RESULT_OK || data == null) return;
    work(() -> {
      byte[] raw = read(getContentResolver().openInputStream(data.getData()));
      Bitmap b = BitmapFactory.decodeByteArray(raw, 0, raw.length);
      float k = Math.min(1f, 1600f / Math.max(b.getWidth(), b.getHeight()));
      b = Bitmap.createScaledBitmap(b, (int) (b.getWidth() * k), (int) (b.getHeight() * k), true);
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      b.compress(Bitmap.CompressFormat.JPEG, 85, out);
      if (req == 3) {
        try (OutputStream o = new FileOutputStream(new File(getFilesDir(), "user_bg.jpg"))) { o.write(out.toByteArray()); }
        runOnUiThread(() -> { try { home(); } catch (Exception e) { toast(e); } });
        return;
      }
      String file = "bg_" + System.currentTimeMillis() + ".jpg";
      http("PUT", API + "/contents/logos/" + file, new JSONObject().put("message", "bg")
          .put("content", Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)).toString());
      runOnUiThread(() -> { try { cfg.put("bg", file); push(); } catch (Exception e) { toast(e); } });
    });
  }

  @Override void admin() throws Exception {
    super.admin();
    head("➕ الخلفية و Chrome والإشعارات");
    item("🌄 تغيير الخلفية العامة (بعد الكريسماس)", "#c77dff", () -> pick(4));
    item("↩️ إرجاع الخلفية الأصلية", "#8888aa", () -> { cfg.put("bg", ""); push(); });
    String[][] list = {{"chrome", "التنزيل من Chrome"}, {"userbg", "المستخدم يغير الخلفية"}, {"notify", "إشعار التحميل"}};
    for (String[] f : list)
      toggle(f[1], on(f[0]), v -> {
        JSONObject o = cfg.optJSONObject("feat");
        if (o == null) o = new JSONObject();
        cfg.put("feat", o.put(f[0], v.equals("1")));
      });
    item("🔄 تحديث الإحصائيات", "#31a24c", this::admin);
    item("🚪 خروج", "#8888aa", this::home);
  }

  void note(String title, int p) {
    if (!on("notify")) return;
    NotificationManager m = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
    Notification.Builder n;
    if (Build.VERSION.SDK_INT >= 26) {
      m.createNotificationChannel(new NotificationChannel("dl", "Downloads", NotificationManager.IMPORTANCE_LOW));
      n = new Notification.Builder(this, "dl");
    } else n = new Notification.Builder(this);
    n.setSmallIcon(android.R.drawable.stat_sys_download).setContentTitle(title).setOnlyAlertOnce(true);
    if (p >= 0) n.setProgress(100, p, false).setContentText(p + "%").setOngoing(true);
    m.notify(1, n.build());
  }
  @Override public void progress(int p) {
    super.progress(p);
    if (p == last) return;
    last = p;
    noting = true;
    note(tr("جار التحميل", "Downloading"), p);
  }
  @Override void done() {
    super.done();
    if (noting) note(tr("تم الانتهاء ✅", "Done ✅"), -1);
    noting = false;
    last = -1;
  }
  @Override String friendly(String error) {
    if (noting) ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).cancel(1);
    noting = false;
    return super.friendly(error);
  }

  @Override Bitmap cutout(Bitmap src) throws Exception {
    try {
      File f = new File(getFilesDir(), "isnet.onnx");
      if (!f.exists()) {
        runOnUiThread(() -> status.setText("أول مرة: عم نزّل أداة الإزالة القوية..."));
        File part = new File(f.getPath() + ".part");
        try (InputStream in = new URL("https://github.com/danielgatis/rembg/releases/download/v0.0.0/isnet-general-use.onnx").openStream()) {
          java.nio.file.Files.copy(in, part.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
        part.renameTo(f);
      }
      int s = 1024, n = s * s;
      int[] px = new int[n];
      Bitmap.createScaledBitmap(src, s, s, true).getPixels(px, 0, s, 0, 0, s, s);
      float[] in = new float[3 * n];
      for (int i = 0; i < n; i++)
        for (int c = 0; c < 3; c++) in[c * n + i] = ((px[i] >> (16 - 8 * c)) & 255) / 255f - .5f;
      OrtEnvironment env = OrtEnvironment.getEnvironment();
      try (OrtSession net = env.createSession(f.getPath());
           OnnxTensor t = OnnxTensor.createTensor(env, FloatBuffer.wrap(in), new long[]{1, 3, s, s});
           OrtSession.Result r = net.run(Collections.singletonMap(net.getInputNames().iterator().next(), t))) {
        float[][] m = ((float[][][][]) r.get(0).getValue())[0][0];
        for (int i = 0; i < n; i++) {
          float a = (m[i / s][i % s] - .5f) * 1.4f + .5f;
          px[i] = (int) (255 * Math.max(0, Math.min(1, a))) << 24;
        }
      }
      Bitmap mask = Bitmap.createScaledBitmap(Bitmap.createBitmap(px, s, s, Bitmap.Config.ARGB_8888),
          src.getWidth(), src.getHeight(), true);
      Bitmap out = src.copy(Bitmap.Config.ARGB_8888, true);
      out.setHasAlpha(true);
      Paint paint = new Paint();
      paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
      new Canvas(out).drawBitmap(mask, 0, 0, paint);
      return out;
    } catch (Throwable e) {
      return super.cutout(src);
    }
  }
}
