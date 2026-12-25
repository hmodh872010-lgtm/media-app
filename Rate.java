package com.media.app;
import android.app.AlertDialog;
import android.graphics.Color;
import android.widget.*;
import org.json.*;

public class MainActivity extends Pro {
  @Override void home() throws Exception {
    super.home();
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
    s.setTextColor(light() ? 0xff1d0b3a : Color.WHITE);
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
