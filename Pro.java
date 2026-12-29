package com.media.app;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.graphics.Color;
import android.text.*;
import android.view.View;
import android.widget.*;
import com.chaquo.python.*;
import org.json.*;
import java.io.*;
import java.net.*;

public class MainActivity extends Extra {
  static final String APK = "application/vnd.android.package-archive";
  static final String DL = String.join("\n",
    "import yt_dlp, re, urllib.request as u",
    "def image(url, folder):",
    "    def read(a): return u.urlopen(u.Request(a, headers={'User-Agent': 'Mozilla/5.0'}), timeout=30).read()",
    "    page = read(url).decode('utf-8', 'ignore')",
    "    v = re.search(r'https://v\\d*\\.pinimg\\.com/videos/[\\w/.-]+?\\.mp4', page)",
    "    if v:",
    "        path = folder + '/pin.mp4'",
    "        open(path, 'wb').write(read(v.group(0)))",
    "        return path",
    "    m = re.search('property=\"og:image\"[^>]*content=\"([^\"]+)\"', page)",
    "    f = re.search(r'https://i\\.pinimg\\.com/originals/[\\w/.-]+', page)",
    "    if not (m or f): raise Exception('404 no image')",
    "    src = m.group(1) if m else f.group(0)",
    "    try: data = read(re.sub(r'/\\d+x/', '/originals/', src))",
    "    except Exception: data = read(src)",
    "    path = folder + '/pin.' + src.split('.')[-1]",
    "    open(path, 'wb').write(data)",
    "    return path",
    "def get(url, folder, q, cb):",
    "    def hook(d):",
    "        t = d.get('total_bytes') or d.get('total_bytes_estimate')",
    "        if t: cb.progress(int(d.get('downloaded_bytes', 0) * 100 / t))",
    "    def run(f):",
    "        o = {'format': f, 'outtmpl': folder + '/%(title).80B~%(format_id)s.%(ext)s', 'noplaylist': True, 'progress_hooks': [hook]}",
    "        if q in ('1080', '720'): o['format_sort'] = ['res:' + q]",
    "        with yt_dlp.YoutubeDL(o) as y:",
    "            return y.prepare_filename(y.extract_info(url, download=True))",
    "    if 'pin.it' in url or 'pinterest.' in url:",
    "        try:",
    "            try: return run('b[protocol^=http][ext=mp4]/b')",
    "            except Exception:",
    "                v = run('bv[protocol^=http]/bv')",
    "                try: return v + '\\n' + run('ba')",
    "                except Exception: return v",
    "        except Exception as e:",
    "            if 'No video formats' in str(e): return image(url, folder)",
    "            raise Exception('PIN ' + str(e))",
    "    if q == 'audio': return run('ba[ext=m4a]/ba')",
    "    try:",
    "        return run('bv[vcodec^=avc][ext=mp4][format_id!=download]') + '\\n' + run('ba[ext=m4a]')",
    "    except Exception:",
    "        return run('b[ext=mp4][format_id!=download]/b[format_id!=download]')");
  String apkUrl;
  int shown = -1;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    try {
      long mine = getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;
      if (Long.parseLong(pref("upd_tag", "0")) > mine) {
        apkUrl = pref("upd_url", null);
        if (atHome) home();
      }
    } catch (Exception ignored) {}
    new Thread(() -> {
      try {
        JSONObject r = new JSONObject(http("GET", API + "/releases/latest", null));
        long mine = getPackageManager().getPackageInfo(getPackageName(), 0).versionCode;
        String tag = r.getString("tag_name").substring(1);
        if (Long.parseLong(tag) <= mine) return;
        String url = r.getJSONArray("assets").getJSONObject(0).getString("browser_download_url");
        getPreferences(0).edit().putString("upd_url", url).putString("upd_tag", tag).apply();
        boolean fresh = apkUrl == null;
        apkUrl = url;
        if (fresh) runOnUiThread(() -> { try { if (atHome) home(); } catch (Exception e) { toast(e); } });
      } catch (Exception ignored) {}
    }).start();
    if (b == null) shared(getIntent());
  }
  @Override protected void onNewIntent(Intent i) {
    super.onNewIntent(i);
    shared(i);
  }

  boolean on(String key) {
    JSONObject f = cfg.optJSONObject("feat");
    return f == null || f.optBoolean(key, true);
  }
  void addPin() throws Exception {
    JSONArray a = cfg.getJSONArray("sections");
    for (int i = 0; i < a.length(); i++)
      if (a.getJSONObject(i).getString("id").equals("pin")) return;
    a.put(new JSONObject().put("id", "pin").put("name", "📌 بينتريست")
        .put("color", "#d14e4e").put("desc", "").put("off", false));
  }
  @Override String name(String id) { return id.equals("pin") ? "Pinterest" : super.name(id); }

  void shared(Intent i) {
    String text = i.getStringExtra(Intent.EXTRA_TEXT);
    if (text == null || !on("direct")) return;
    for (String w : text.split("\\s+")) {
      if (!w.startsWith("http")) continue;
      String id = w.contains("tiktok") ? "tt" : w.contains("instagram") ? "ig"
          : w.contains("youtu") ? "yt" : w.contains("pin") ? "pin" : "x";
      try {
        addPin();
        JSONArray a = cfg.getJSONArray("sections");
        for (int n = 0; n < a.length(); n++) {
          JSONObject o = a.getJSONObject(n);
          if (!o.getString("id").equals(id) || o.getBoolean("off") || cfg.getBoolean("maint")) continue;
          page(o);
          for (int k = 0; k < box.getChildCount(); k++)
            if (box.getChildAt(k) instanceof EditText) ((EditText) box.getChildAt(k)).setText(w);
        }
      } catch (Exception e) { toast(e); }
      return;
    }
  }

  @Override void home() throws Exception {
    addPin();
    super.home();
    if (apkUrl != null && on("update")) {
      Button b = button(tr("🚀 تحديث جديد، اضغط للتثبيت", "🚀 Install new update"), "#ffb300", this::update);
      box.removeView(b);
      box.addView(b, 2);
    }
    if (!on("lang")) box.removeViewAt(0);
    for (int i = box.getChildCount() - 1; i >= 0; i--) {
      View v = box.getChildAt(i);
      if (!on("downloads") && v instanceof Button && ((Button) v).getText().toString().startsWith("📥"))
        box.removeViewAt(i);
    }
    if (on("share") && !cfg.getBoolean("maint"))
      button(tr("🔗 شارك التطبيق", "🔗 Share app"), "#31a24c", () -> startActivity(Intent.createChooser(
          new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,
              "Install Media\nhttps://github.com/" + REPO + "/releases/latest"), "")));
  }

  @Override void admin() throws Exception {
    addPin();
    super.admin();
    text("⚙️ تشغيل وإيقاف الميزات");
    String[][] list = {{"lang", "زر اللغة"}, {"downloads", "قسم التحميلات"}, {"share", "مشاركة التطبيق"},
        {"direct", "المشاركة من التطبيقات"}, {"quality", "اختيار الجودة"}, {"audio", "صوت فقط"},
        {"progress", "نسبة التحميل"}, {"update", "التحديث من التطبيق"}, {"errors", "تنبيه الأخطاء"}};
    for (String[] f : list) {
      Switch s = new Switch(this);
      s.setText(f[1]);
      s.setTextSize(19);
      s.setTextColor(light() ? 0xff1d0b3a : Color.WHITE);
      s.setPadding(30, 30, 30, 30);
      s.setChecked(on(f[0]));
      s.setOnCheckedChangeListener((v, checked) -> {
        try {
          JSONObject o = cfg.optJSONObject("feat");
          if (o == null) o = new JSONObject();
          cfg.put("feat", o.put(f[0], checked));
          push();
        } catch (Exception e) { toast(e); }
      });
      box.addView(s);
    }
  }

  @Override void actions(Uri file, String type) {
    try (Cursor c = getContentResolver().query(file, new String[]{"_display_name"}, null, null, null)) {
      if (c != null && c.moveToFirst()) text(c.getString(0));
    } catch (Exception ignored) {}
    super.actions(file, type);
  }

  void update() {
    if (Build.VERSION.SDK_INT < 29) { open(apkUrl); return; }
    status.setText(tr("عم نزّل التحديث...", "Downloading update..."));
    work(() -> {
      ContentValues v = new ContentValues();
      v.put(MediaStore.Downloads.DISPLAY_NAME, "InstallMedia_update.apk");
      v.put(MediaStore.Downloads.MIME_TYPE, APK);
      Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
      HttpURLConnection c = (HttpURLConnection) new URL(apkUrl).openConnection();
      long total = c.getContentLength(), got = 0;
      try (InputStream in = c.getInputStream(); OutputStream out = getContentResolver().openOutputStream(uri)) {
        byte[] buf = new byte[65536];
        for (int n; (n = in.read(buf)) > 0; ) {
          out.write(buf, 0, n);
          got += n;
          if (total > 0) progress((int) (got * 100 / total));
        }
      }
      startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(uri, APK)
          .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
    });
  }

  public void progress(int p) {
    if (p == shown || !on("progress")) return;
    shown = p;
    int filled = Math.max(0, Math.min(10, p / 10));
    String bar = "██████████".substring(0, filled) + "░░░░░░░░░░".substring(filled);
    runOnUiThread(() -> status.setText(bar + "  " + p + "%"));
  }

  String chosen() {
    String q = pref("q", "best");
    return !on("quality") || (q.equals("audio") && !on("audio")) ? "best" : q;
  }

  @Override void page(JSONObject o) throws Exception {
    super.page(o);
    if (!on("quality") || o.getString("id").equals("pin")) return;
    EditText link = null;
    Button get = null;
    for (int i = 0; i < box.getChildCount(); i++) {
      View v = box.getChildAt(i);
      if (v instanceof EditText) link = (EditText) v;
      if (v instanceof Button && ((Button) v).getText().toString().startsWith("⬇️")) get = (Button) v;
    }
    if (link == null || get == null) return;
    Button hidden = get;
    hidden.setVisibility(View.GONE);
    LinearLayout menu = new LinearLayout(this);
    menu.setOrientation(LinearLayout.VERTICAL);
    menu.setVisibility(View.GONE);
    TextView title = new TextView(this);
    title.setText(tr("👇 اختار شو بدك تنزّل", "👇 Choose what to download"));
    title.setTextColor(Color.WHITE);
    title.setTextSize(17);
    title.setGravity(17);
    menu.addView(title);
    LinearLayout first = new LinearLayout(this), second = new LinearLayout(this);
    menu.addView(first);
    menu.addView(second);
    option(first, tr("✨ أفضل جودة", "✨ Best"), "#c77dff", "best", hidden);
    option(first, "🎬 1080p", "#00d4ff", "1080", hidden);
    option(second, "📱 720p", "#31a24c", "720", hidden);
    if (on("audio")) option(second, tr("🎵 صوت بس", "🎵 Audio"), "#ffb300", "audio", hidden);
    box.addView(menu, box.indexOfChild(hidden));
    link.addTextChangedListener(new TextWatcher() {
      public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
      public void onTextChanged(CharSequence s, int a, int b, int c) {}
      public void afterTextChanged(Editable s) {
        menu.setVisibility(s.toString().trim().startsWith("http") ? View.VISIBLE : View.GONE);
      }
    });
  }

  void option(LinearLayout row, String label, String color, String q, Button start) {
    cell(row, label, color, 68, () -> {
      getPreferences(0).edit().putString("q", q).apply();
      shown = -1;
      start.performClick();
    });
  }

  @Override void fetch(String url) throws Exception {
    PyObject ns = Python.getInstance().getBuiltins().callAttr("dict");
    Python.getInstance().getBuiltins().callAttr("exec", DL, ns);
    String q = chosen();
    String[] files = ns.callAttr("get", "get")
        .call(url, getCacheDir().getPath(), q, this).toString().split("\n");
    File result = new File(files[0]);
    String ext = files.length == 2 ? ".mp4" : files[0].substring(files[0].lastIndexOf('.'));
    if (q.equals("audio") && ext.equals(".mp4")) ext = ".m4a";
    int cut = result.getName().lastIndexOf('~');
    String title = cut > 0 ? result.getName().substring(0, cut) : "InstallMedia_" + System.currentTimeMillis();
    String file = title + ext;
    if (files.length == 2) {
      result = new File(getCacheDir(), file);
      merge(files, result);
    }
    if (Build.VERSION.SDK_INT >= 29) {
      ContentValues v = new ContentValues();
      v.put(MediaStore.Downloads.DISPLAY_NAME, file);
      Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
      try (OutputStream out = getContentResolver().openOutputStream(uri)) {
        java.nio.file.Files.copy(result.toPath(), out);
      }
      runOnUiThread(this::done);
    } else {
      save(read(new FileInputStream(result)), file);
    }
    for (String f : files) new File(f).delete();
    result.delete();
  }

  @Override void view(Uri file, String type) {
    super.view(file, type.startsWith("audio") ? "video/mp4" : type);
  }

  String friendly(String m) {
    if (!on("errors")) return m;
    if (m.contains("429")) return tr("طلبات كتيرة، طفّي الـ VPN أو استنى شوي", "Too many requests, try later");
    if (m.contains("rivate") || m.contains("ogin")) return tr("المحتوى خاص أو بده تسجيل دخول", "Private or login required");
    if (m.contains("resolve") || m.contains("onnection") || m.contains("timed out"))
      return tr("تأكد من الإنترنت", "Check your internet");
    if (m.contains("nsupported") || m.contains("404")) return tr("الرابط غلط أو انحذف", "Bad or deleted link");
    return tr("ما زبط، جرّب مرة تانية", "Failed, try again") + "\n" + m;
  }
  @Override void work(Act a) {
    new Thread(() -> {
      try { a.run(); }
      catch (Throwable e) {
        String m = friendly(String.valueOf(e.getMessage()));
        runOnUiThread(() -> { if (status != null) status.setText(m); });
      }
    }).start();
  }
}
