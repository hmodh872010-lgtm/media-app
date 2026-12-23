package com.media.app;
import android.animation.ValueAnimator;
import android.content.*;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.view.View;
import android.widget.*;
import org.json.*;

public class MainActivity extends Base {
  int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

  GradientDrawable shape(int fill) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(fill);
    g.setCornerRadius(dp(20));
    return g;
  }

  @Override void screen(String title) {
    super.screen(title);
    ScrollView s = (ScrollView) box.getParent();
    s.setFillViewport(true);
    s.setBackground(new GradientDrawable(GradientDrawable.Orientation.TR_BL,
        new int[]{0xff7b2ff7, 0xff3a1078, 0xff120524}));
    getWindow().setStatusBarColor(0xff3a1078);
    box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
    box.setPadding(dp(14), dp(24), dp(14), dp(24));
    TextView t = (TextView) box.getChildAt(0);
    t.setTextSize(30);
    t.setTextColor(Color.WHITE);
  }

  @Override Button button(String label, String color, Act a) {
    Button x = super.button(label, color, a);
    int c = Color.parseColor(color) & 0xffffff;
    GradientDrawable glow = shape(0), face = shape(0x26ffffff);
    LayerDrawable layers = new LayerDrawable(new Drawable[]{glow, face});
    layers.setLayerInset(1, dp(5), dp(5), dp(5), dp(5));
    x.setBackground(layers);
    x.setTextColor(Color.WHITE);
    x.setStateListAnimator(null);
    ValueAnimator pulse = ValueAnimator.ofInt(40, 160);
    pulse.setDuration(1200);
    pulse.setRepeatCount(-1);
    pulse.setRepeatMode(ValueAnimator.REVERSE);
    pulse.addUpdateListener(v -> {
      int alpha = (int) v.getAnimatedValue();
      glow.setStroke(dp(6), (alpha << 24) | c);
      face.setStroke(dp(2), 0xff000000 | c);
    });
    x.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
      public void onViewAttachedToWindow(View v) { pulse.start(); }
      public void onViewDetachedFromWindow(View v) { pulse.cancel(); }
    });
    pulse.start();
    x.setOnTouchListener((v, e) -> {
      float k = e.getAction() == 0 || e.getAction() == 2 ? .93f : 1f;
      v.animate().scaleX(k).scaleY(k).setDuration(100).start();
      return false;
    });
    x.setAlpha(0);
    x.setTranslationY(dp(40));
    x.animate().alpha(1).translationY(0).setStartDelay(box.getChildCount() * 60L).setDuration(350);
    x.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(72)));
    return x;
  }

  @Override void home() throws Exception {
    screen("Install Media");
    atHome = true;
    box.getChildAt(0).setOnLongClickListener(v -> { login(); return true; });
    if (cfg.getBoolean("maint")) { text(cfg.getString("maint_msg")); return; }
    text(cfg.getString("welcome"));
    JSONArray list = cfg.getJSONArray("sections");
    LinearLayout row = null;
    for (int i = 0; i < list.length(); i++) {
      JSONObject o = list.getJSONObject(i);
      if (o.getBoolean("off")) continue;
      if (row == null || row.getChildCount() == 2) {
        row = new LinearLayout(this);
        box.addView(row);
      }
      Button x = button(o.getString("name").replaceFirst(" ", "\n"), o.getString("color"), () -> page(o));
      box.removeView(x);
      row.addView(x, new LinearLayout.LayoutParams(0, dp(120), 1));
    }
    button("📥 Downloads", "#b26bff", this::downloads);
    String help = cfg.getString("support");
    if (help.length() > 0) button("📞 تواصل مع الدعم", "#b26bff",
        () -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(help))));
  }

  @Override void page(JSONObject o) throws Exception {
    super.page(o);
    for (int i = 0; i < box.getChildCount(); i++) {
      if (!(box.getChildAt(i) instanceof EditText)) continue;
      EditText link = (EditText) box.getChildAt(i);
      link.setBackground(shape(0x33ffffff));
      link.setTextColor(Color.WHITE);
      link.setHintTextColor(0xaaffffff);
      link.setPadding(dp(16), dp(18), dp(16), dp(18));
      link.setSingleLine(true);
      Button paste = button("📋 لصق الرابط", "#b26bff", () -> {
        ClipData clip = ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).getPrimaryClip();
        if (clip != null) link.setText(clip.getItemAt(0).coerceToText(this));
      });
      box.removeView(paste);
      box.addView(paste, i + 1);
      break;
    }
  }

  void downloads() throws Exception {
    screen("📥 Downloads");
    int count = 0;
    if (Build.VERSION.SDK_INT >= 29) {
      Uri base = MediaStore.Downloads.EXTERNAL_CONTENT_URI;
      try (Cursor c = getContentResolver().query(base,
          new String[]{"_id", "_display_name"}, null, null, "date_added DESC")) {
        while (c.moveToNext()) {
          Uri file = ContentUris.withAppendedId(base, c.getLong(0));
          button(c.getString(1), "#b26bff", () -> startActivity(new Intent(Intent.ACTION_VIEW)
              .setDataAndType(file, getContentResolver().getType(file))
              .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)));
          count++;
        }
      }
    }
    if (count == 0) text("ما في تحميلات لسا");
    button("رجوع", "#555555", this::home);
  }
}
