package com.media.app;
import android.content.*;
import android.database.Cursor;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.text.*;
import android.view.View;
import android.widget.*;
import com.chaquo.python.*;
import org.json.*;
import java.io.*;

public class MainActivity extends Plus {
  volatile int stop;
  Uri before;
  View compare;
  LinearLayout controls;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    album();
  }

  void album() {
    if (Build.VERSION.SDK_INT < 29) return;
    new Thread(() -> {
      Uri base = MediaStore.Downloads.EXTERNAL_CONTENT_URI;
      try (Cursor c = getContentResolver().query(base, new String[]{"_id", "_display_name"},
          "relative_path=?", new String[]{"Download/"}, null)) {
        while (c.moveToNext()) {
          if (c.getString(1).endsWith(".apk")) continue;
          ContentValues v = new ContentValues();
          v.put("relative_path", "Download/Install Media/");
          try { getContentResolver().update(ContentUris.withAppendedId(base, c.getLong(0)), v, null, null); }
          catch (Exception ignored) {}
        }
      } catch (Exception ignored) {}
    }).start();
  }
  @Override void done() {
    super.done();
    album();
  }

  @Override public void progress(int p) {
    if (stop > 0) throw new RuntimeException("stopped");
    super.progress(p);
  }
  @Override String friendly(String error) {
    String m = super.friendly(error);
    if (stop == 1) return tr("⏸ توقف مؤقتاً", "⏸ Paused");
    if (stop == 2) return tr("✖ انلغى التحميل", "✖ Cancelled");
    return m;
  }

  @Override void fetch(String url) throws Exception {
    stop = 0;
    String section = sec;
    show(true);
    try {
      super.fetch(url);
      getPreferences(0).edit().remove("paused").apply();
    } finally {
      show(false);
      if (stop == 1)
        getPreferences(0).edit().putString("paused", url).putString("paused_sec", section)
            .putString("paused_q", pref("q", "best")).apply();
      if (stop == 2) {
        getPreferences(0).edit().remove("paused").apply();
        File[] files = getCacheDir().listFiles();
        if (files != null)
          for (File f : files)
            if (f.getName().contains("~")) f.delete();
      }
    }
  }
  void show(boolean visible) {
    runOnUiThread(() -> { if (controls != null) controls.setVisibility(visible ? View.VISIBLE : View.GONE); });
  }

  void confirmCancel() {
    new android.app.AlertDialog.Builder(this)
        .setTitle(tr("إلغاء التحميل؟", "Cancel download?"))
        .setMessage(tr("رح ينمسح اللي نزل لحد هلأ.", "The downloaded part will be deleted."))
        .setPositiveButton(tr("نعم، إلغاء", "Yes, cancel"), (d, w) -> stop = 2)
        .setNegativeButton(tr("لا، كمّل", "No, continue"), null)
        .show();
  }

  void resume() throws Exception {
    JSONArray a = cfg.getJSONArray("sections");
    for (int i = 0; i < a.length(); i++) {
      JSONObject o = a.getJSONObject(i);
      if (!o.getString("id").equals(pref("paused_sec", "")) || o.getBoolean("off")) continue;
      String url = pref("paused", "");
      getPreferences(0).edit().putString("q", pref("paused_q", "best")).apply();
      page(o);
      status.setText(tr("جار إكمال التحميل...", "Resuming..."));
      work(() -> fetch(url));
    }
  }

  @Override void home() throws Exception {
    super.home();
    if (!pref("paused", "").isEmpty() && !cfg.getBoolean("maint")) {
      Button b = button(tr("▶️ أكمل التحميل المتوقف", "▶️ Resume download"), "#31a24c", this::resume);
      box.removeView(b);
      box.addView(b, 1);
    }
  }

  @Override void page(JSONObject o) throws Exception {
    super.page(o);
    String id = o.getString("id");
    if (id.equals("cut") || id.equals("hd")) return;
    EditText link = null;
    for (int i = 0; i < box.getChildCount(); i++)
      if (box.getChildAt(i) instanceof EditText) link = (EditText) box.getChildAt(i);
    if (link == null) return;
    EditText input = link;
    controls = new LinearLayout(this);
    cell(controls, tr("⏸ وقّف", "⏸ Pause"), "#ffb300", 60, () -> stop = 1);
    cell(controls, tr("✖ إلغاء", "✖ Cancel"), "#d14e4e", 60, this::confirmCancel);
    controls.setVisibility(View.GONE);
    box.addView(controls, box.indexOfChild(status) + 1);
    Button copy = button(tr("📝 الوصف والهاشتاغات", "📝 Caption and hashtags"), "#ff2e93",
        () -> caption(input.getText().toString().trim()));
    box.removeView(copy);
    box.addView(copy, box.getChildCount() - 1);
  }

  void caption(String url) {
    if (!url.startsWith("http")) { toast(tr("الصق رابط أولاً", "Paste a link first")); return; }
    status.setText(tr("عم جيب الوصف...", "Getting caption..."));
    work(() -> {
      PyObject py = Python.getInstance().getBuiltins(), ns = py.callAttr("dict");
      py.callAttr("exec", "import yt_dlp\ndef d(u):\n    i = yt_dlp.YoutubeDL({'noplaylist': True, 'quiet': True}).extract_info(u, download=False)\n    return i.get('description') or i.get('title') or ''", ns);
      String text = ns.callAttr("get", "d").call(url).toString();
      StringBuilder tags = new StringBuilder();
      java.util.regex.Matcher m = java.util.regex.Pattern.compile("#[\\p{L}\\p{M}\\p{N}_]+").matcher(text);
      while (m.find()) tags.append(m.group()).append(' ');
      runOnUiThread(() -> {
        status.setText("");
        new android.app.AlertDialog.Builder(this).setMessage(text.isEmpty() ? tr("ما في وصف", "No caption") : text)
            .setPositiveButton(tr("نسخ الكل", "Copy all"), (d, w) -> clip(text))
            .setNeutralButton(tr("نسخ الهاشتاغات", "Copy hashtags"), (d, w) -> clip(tags.toString())).show();
      });
    });
  }
  void clip(String s) {
    ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("text", s));
    toast(tr("تم النسخ ✅", "Copied ✅"));
  }

  @Override void downloads() throws Exception {
    super.downloads();
    EditText search = new EditText(this);
    search.setHint(tr("🔍 ابحث بالاسم", "🔍 Search by name"));
    search.setSingleLine(true);
    search.setTextColor(light() ? 0xff1d0b3a : Color.WHITE);
    search.setBackground(field());
    search.setPadding(dp(18), dp(16), dp(18), dp(16));
    box.addView(search, 1);
    search.addTextChangedListener(new TextWatcher() {
      public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
      public void onTextChanged(CharSequence s, int a, int b, int c) {}
      public void afterTextChanged(Editable s) { filter(s.toString().toLowerCase()); }
    });
  }
  void filter(String q) {
    int n = box.getChildCount();
    for (int i = 0; i < n; i++) {
      if (!(box.getChildAt(i) instanceof ImageView)) continue;
      int end = i + 1;
      String name = "";
      while (end < n - 1 && !(box.getChildAt(end) instanceof ImageView)) {
        View v = box.getChildAt(end++);
        if (v instanceof TextView) name = ((TextView) v).getText().toString().toLowerCase();
      }
      for (int k = i; k < end; k++) box.getChildAt(k).setVisibility(name.contains(q) ? View.VISIBLE : View.GONE);
    }
  }

  @Override protected void onActivityResult(int req, int res, Intent data) {
    if (req == 1 && data != null) before = data.getData();
    super.onActivityResult(req, res, data);
  }
  Bitmap small(byte[] raw) {
    BitmapFactory.Options o = new BitmapFactory.Options();
    o.inJustDecodeBounds = true;
    BitmapFactory.decodeByteArray(raw, 0, raw.length, o);
    o.inSampleSize = Math.max(1, Math.max(o.outWidth, o.outHeight) / 1000);
    o.inJustDecodeBounds = false;
    return BitmapFactory.decodeByteArray(raw, 0, raw.length, o);
  }
  @Override void save(byte[] data, String name) throws IOException {
    super.save(data, name);
    if (before == null || !("cut".equals(sec) || "hd".equals(sec))) return;
    Bitmap old = small(read(getContentResolver().openInputStream(before))), now = small(data);
    runOnUiThread(() -> {
      if (compare != null) box.removeView(compare);
      compare = new View(this) {
        float at = .5f;
        @Override protected void onDraw(Canvas c) {
          float k = Math.min((float) getWidth() / now.getWidth(), (float) getHeight() / now.getHeight());
          float w = now.getWidth() * k, h = now.getHeight() * k, x = (getWidth() - w) / 2;
          RectF all = new RectF(x, 0, x + w, h);
          float line = x + w * at;
          Paint p = new Paint(3);
          c.save();
          c.clipRect(x, 0, line, h);
          c.drawBitmap(old, null, all, p);
          c.restore();
          c.save();
          c.clipRect(line, 0, x + w, h);
          c.drawBitmap(now, null, all, p);
          c.restore();
          p.setColor(Color.WHITE);
          c.drawRect(line - dp(2), 0, line + dp(2), h, p);
          p.setTextSize(dp(16));
          p.setShadowLayer(6, 0, 0, Color.BLACK);
          c.drawText(tr("قبل", "Before"), x + dp(8), dp(24), p);
          c.drawText(tr("بعد", "After"), x + w - dp(56), dp(24), p);
        }
        @Override public boolean onTouchEvent(android.view.MotionEvent e) {
          getParent().requestDisallowInterceptTouchEvent(true);
          at = Math.max(0, Math.min(1, e.getX() / getWidth()));
          invalidate();
          return true;
        }
      };
      box.addView(compare, box.indexOfChild(status) + 1, new LinearLayout.LayoutParams(-1, dp(360)));
    });
  }
}
