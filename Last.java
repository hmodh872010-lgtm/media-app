package com.media.app;
import android.animation.ValueAnimator;
import android.app.DownloadManager;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.view.View;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.net.*;

public class MainActivity extends Neat {
  final java.util.Map<String, Bitmap> icons = new java.util.concurrent.ConcurrentHashMap<>();
  Drawable ring;
  boolean updating;

  @Override void animate(View v, ValueAnimator a) {
    if (v instanceof Button || a.getDuration() == 14000) a.setCurrentFraction(.7f);
    else super.animate(v, a);
  }
  @Override Button button(String label, String color, Act a) {
    Button x = super.button(label, color, a);
    x.setShadowLayer(0, 0, 0, 0);
    return x;
  }
  @Override Drawable wreath() {
    if (ring == null) ring = super.wreath();
    return ring;
  }
  @Override Bitmap picture(String file) {
    File f = new File(getFilesDir(), "my_" + file);
    if (!f.exists())
      try (InputStream in = getAssets().open(file); OutputStream out = new FileOutputStream(f)) {
        out.write(read(in));
      } catch (Exception ignored) {}
    return super.picture(file);
  }

  Bitmap load(String file) {
    File f = new File(getFilesDir(), file);
    if (f.exists()) return BitmapFactory.decodeFile(f.getPath());
    try (InputStream in = getAssets().open(file)) { return BitmapFactory.decodeStream(in); }
    catch (Exception ignored) {}
    for (String base : new String[]{"https://raw.githubusercontent.com/" + REPO + "/main/logos/",
        "https://cdn.jsdelivr.net/gh/" + REPO + "@main/logos/"}) {
      try {
        HttpURLConnection c = (HttpURLConnection) new URL(base + file).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        byte[] data = read(c.getInputStream());
        try (OutputStream out = new FileOutputStream(f)) { out.write(data); }
        return BitmapFactory.decodeByteArray(data, 0, data.length);
      } catch (Exception ignored) {}
    }
    return null;
  }
  JSONObject section(String id) {
    JSONArray a = cfg.optJSONArray("sections");
    for (int i = 0; a != null && i < a.length(); i++)
      if (a.optJSONObject(i).optString("id").equals(id)) return a.optJSONObject(i);
    return new JSONObject();
  }
  void icon(Button x, String id, Bitmap b) {
    x.setCompoundDrawables(null, round(b, dp(58)), null, null);
    x.setText(name(id));
  }
  @Override void logo(Button x, String id) {
    String img = section(id).optString("img");
    String file = img.isEmpty() ? id + ".png" : img;
    if (icons.containsKey(file)) { icon(x, id, icons.get(file)); return; }
    new Thread(() -> {
      Bitmap found = load(file);
      if (found == null) found = load(id + ".png");
      if (found == null) return;
      Bitmap b = Bitmap.createScaledBitmap(found, 192, 192, true);
      icons.put(file, b);
      runOnUiThread(() -> icon(x, id, b));
    }).start();
  }

  void describe(String body, int at) {
    TextView t = new TextView(this);
    t.setText("ℹ️ " + tr("وصف القسم", "About") + "\n" + body);
    t.setTextSize(17);
    t.setGravity(17);
    t.setPadding(dp(16), dp(14), dp(16), dp(14));
    GradientDrawable g = shape(light() ? 0xffdffcf1 : 0xee06343a);
    g.setStroke(dp(2), 0xff2ee6a6, dp(8), dp(5));
    t.setBackground(g);
    box.addView(t, at);
    box.post(() -> box.post(() -> t.setTextColor(light() ? 0xff05402c : 0xffd8fff0)));
  }
  @Override void page(JSONObject o) throws Exception {
    super.page(o);
    String desc = o.optString("desc");
    if (desc.isEmpty()) return;
    for (int i = 0; i < box.getChildCount(); i++) {
      View v = box.getChildAt(i);
      if (v instanceof TextView && !(v instanceof Button) && ((TextView) v).getText().toString().equals(desc)) {
        box.removeViewAt(i);
        describe(desc, i);
        return;
      }
    }
  }
  @Override void web(String start) throws Exception {
    super.web(start);
    String desc = cfg.optString("chrome_desc");
    if (on("chrome") && !desc.isEmpty()) describe(desc, 1);
  }
  @Override void home() throws Exception {
    super.home();
    String title = cfg.optString("chrome_title");
    for (int i = 0; i < box.getChildCount(); i++) {
      View v = box.getChildAt(i);
      if (!title.isEmpty() && v instanceof Button && ((Button) v).getText().toString().startsWith("🌍"))
        ((Button) v).setText("🌍 " + title);
    }
  }

  @Override void admin() throws Exception {
    if (tab.equals("chrome")) {
      screen("🌍 Google Chrome");
      ScrollView s = (ScrollView) box.getParent();
      s.setBackgroundColor(0xff14082e);
      s.setForeground(null);
      feature("إظهار القسم", "chrome");
      item("✏️ تغيير اسم الزر", "#00d4ff", () -> change("اسم الزر", cfg, "chrome_title"));
      item("📄 تغيير الوصف", "#2ee6a6", () -> change("الوصف", cfg, "chrome_desc"));
      item("⬅️ رجوع", "#8888aa", () -> go("sections"));
      return;
    }
    super.admin();
    if (tab.equals("sections")) {
      item((on("chrome") ? "🟢 " : "🔴 ") + "Google Chrome", "#00d4ff", () -> go("chrome"));
      View added = box.getChildAt(box.getChildCount() - 1);
      box.removeView(added);
      box.addView(added, box.getChildCount() - 1);
    }
  }

  @Override void update() {
    if (updating) return;
    updating = true;
    DownloadManager dm = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
    DownloadManager.Request r = new DownloadManager.Request(Uri.parse(apkUrl));
    String file = "InstallMedia_update_" + System.currentTimeMillis() + ".apk";
    r.setTitle(tr("تحديث Install Media", "Install Media update"));
    r.setDescription(tr("بعد الانتهاء اضغط الإشعار للتثبيت", "Tap when done to install"));
    r.setMimeType(APK);
    r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
    if (Build.VERSION.SDK_INT >= 29) r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, file);
    else r.setDestinationInExternalFilesDir(this, Environment.DIRECTORY_DOWNLOADS, file);
    long id = dm.enqueue(r);
    new Thread(() -> {
      try {
        while (true) {
          Thread.sleep(700);
          try (Cursor c = dm.query(new DownloadManager.Query().setFilterById(id))) {
            if (!c.moveToFirst()) break;
            int state = c.getInt(c.getColumnIndex(DownloadManager.COLUMN_STATUS));
            long got = c.getLong(c.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
            long all = c.getLong(c.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
            runOnUiThread(() -> status.setText(tr("التحديث: ", "Update: ") + (all > 0 ? got * 100 / all : 0) + "%"));
            if (state == DownloadManager.STATUS_FAILED) {
              runOnUiThread(() -> status.setText(reason("connection")));
              break;
            }
            if (state == DownloadManager.STATUS_SUCCESSFUL) {
              startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(dm.getUriForDownloadedFile(id), APK)
                  .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK));
              break;
            }
          }
        }
      } catch (Exception ignored) {}
      updating = false;
    }).start();
  }

  String reason(String error) {
    String m = error.toLowerCase();
    String why;
    if (m.contains("429")) why = tr("طلبات كتيرة، استنى شوي أو غيّر الـ VPN", "Too many requests");
    else if (m.contains("401")) why = tr("مفتاح الأدمن غلط أو منتهي", "Bad or expired admin key");
    else if (m.contains("private") || m.contains("login") || m.contains("cookies")) why = tr("المحتوى خاص أو بده تسجيل دخول", "Private content");
    else if (m.contains("403")) why = tr("الموقع رفض الطلب، جرّب بدون VPN", "Blocked by the site");
    else if (m.contains("404") || m.contains("unsupported") || m.contains("valid url")) why = tr("الرابط غلط أو انحذف", "Bad or deleted link");
    else if (m.contains("no video")) why = tr("المنشور ما فيه فيديو", "No video in this post");
    else if (m.contains("space") || m.contains("enospc")) why = tr("ما في مساحة بالموبايل", "Not enough storage");
    else if (m.contains("memory")) why = tr("الملف كبير على موبايلك", "File too large");
    else if (m.contains("resolve") || m.contains("connect") || m.contains("timed out") || m.contains("ssl") || m.contains("reset"))
      why = tr("مشكلة بالإنترنت أو الـ VPN", "Internet or VPN problem");
    else why = tr("صار خطأ، جرّب مرة تانية", "Something went wrong, try again");
    return "❌ " + why;
  }
  @Override String friendly(String error) {
    String s = super.friendly(error);
    return stop > 0 || !on("errors") ? s : reason(error);
  }
  @Override void toast(Object o) {
    super.toast(o instanceof Throwable ? reason(o.toString()) : o);
  }
}
