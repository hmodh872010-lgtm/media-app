package com.media.app;
import android.app.*;
import android.content.Intent;
import android.os.*;

public class MainActivity extends Last {
  static int running;
  static boolean ok;
  static String doneText = "", workText = "";

  public static class Keep extends Service {
    PowerManager.WakeLock lock;

    Notification note(String title, boolean active) {
      Notification.Builder b;
      if (Build.VERSION.SDK_INT >= 26) {
        getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel("dl", "Downloads", NotificationManager.IMPORTANCE_LOW));
        b = new Notification.Builder(this, "dl");
      } else b = new Notification.Builder(this);
      b.setSmallIcon(android.R.drawable.stat_sys_download).setContentTitle(title).setOngoing(active);
      if (active) b.setProgress(100, 0, true);
      return b.build();
    }
    @Override public int onStartCommand(Intent i, int flags, int id) {
      startForeground(1, note(workText, true));
      if (lock == null) {
        lock = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "media:dl");
        lock.acquire(60 * 60 * 1000L);
      }
      return START_NOT_STICKY;
    }
    @Override public void onDestroy() {
      if (lock != null && lock.isHeld()) lock.release();
      stopForeground(STOP_FOREGROUND_REMOVE);
      if (ok) getSystemService(NotificationManager.class).notify(2, note(doneText, false));
    }
    @Override public IBinder onBind(Intent i) { return null; }
  }

  @Override void fetch(String url) throws Exception {
    workText = tr("جار التحميل", "Downloading");
    doneText = tr("تم الانتهاء ✅", "Done ✅");
    Intent keep = new Intent(getApplicationContext(), Keep.class);
    synchronized (Keep.class) { running++; ok = false; }
    boolean success = false;
    try {
      if (Build.VERSION.SDK_INT >= 26) getApplicationContext().startForegroundService(keep);
      else getApplicationContext().startService(keep);
      super.fetch(url);
      success = true;
    } finally {
      boolean result = success;
      new Handler(Looper.getMainLooper()).postDelayed(() -> {
        synchronized (Keep.class) {
          ok = result && on("notify");
          if (--running == 0) getApplicationContext().stopService(keep);
        }
      }, 800);
    }
  }

  @Override String reason(String error) {
    String s = super.reason(error);
    boolean unknown = s.contains("جرّب مرة تانية") || s.contains("try again");
    if (unknown && !pref("token", "").isEmpty())
      s += "\n(للأدمن: " + error.substring(0, Math.min(180, error.length())) + ")";
    return s;
  }
}
