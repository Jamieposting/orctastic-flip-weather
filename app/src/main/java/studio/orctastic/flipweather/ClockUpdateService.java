package studio.orctastic.flipweather;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.util.Log;

/** Draw the bundled-font widget independently of the settings window. */
public final class ClockUpdateService extends Service {
    static final String KEY_ENABLED = "painted_clock_enabled";
    private static final String STOP = "studio.orctastic.flipweather.STOP_PAINTED_CLOCK";
    private static final String CHANNEL = "widget_clock";
    private static final int NOTIFICATION_ID = 412;
    private static final String TAG = "OrctasticClock";
    private static volatile boolean running;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable boundary = this::redraw;
    private boolean registered;

    static boolean isRunning() { return running; }

    static boolean start(Context c) {
        if (!FlipWidget.prefs(c).getBoolean(KEY_ENABLED, false) || FlipWidget.ids(c).length == 0) return false;
        if (running) return true;
        try {
            c.startForegroundService(new Intent(c, ClockUpdateService.class));
            return true;
        } catch (RuntimeException e) {
            Log.w(TAG, "Android denied starting clock updates", e);
            return false;
        }
    }

    static void stop(Context c) { c.stopService(new Intent(c, ClockUpdateService.class)); }
    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && STOP.equals(intent.getAction())) {
            FlipWidget.prefs(this).edit().putBoolean(KEY_ENABLED, false).apply();
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!running) {
            try {
                Notification n = notification();
                if (Build.VERSION.SDK_INT >= 34) {
                    startForeground(NOTIFICATION_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
                } else {
                    startForeground(NOTIFICATION_ID, n);
                }
                running = true;
            } catch (RuntimeException e) {
                FlipWidget.prefs(this).edit().putBoolean(KEY_ENABLED, false).apply();
                Log.w(TAG, "Android denied showing the clock service", e);
                stopSelf();
                return START_NOT_STICKY;
            }
        }
        if (!registered) {
            IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_ON);
            f.addAction(Intent.ACTION_SCREEN_OFF);
            f.addAction(Intent.ACTION_USER_PRESENT);
            f.addAction(Intent.ACTION_TIME_CHANGED);
            f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
            if (Build.VERSION.SDK_INT >= 33) registerReceiver(events, f, Context.RECEIVER_NOT_EXPORTED);
            else registerReceiver(events, f);
            registered = true;
        }
        redraw();
        return canRun() ? START_STICKY : START_NOT_STICKY;
    }

    private boolean canRun() {
        return FlipWidget.prefs(this).getBoolean(KEY_ENABLED, false) && FlipWidget.ids(this).length > 0;
    }

    private final BroadcastReceiver events = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (Intent.ACTION_SCREEN_OFF.equals(i.getAction())) main.removeCallbacks(boundary);
            else redraw();
        }
    };

    private void redraw() {
        main.removeCallbacks(boundary);
        if (!canRun()) { stopSelf(); return; }
        PowerManager power = getSystemService(PowerManager.class);
        if (power != null && !power.isInteractive()) return;
        try {
            FlipWidget.refreshAll(this);
        } catch (RuntimeException e) {
            Log.w(TAG, "Clock draw failed; retrying next minute", e);
        }
        main.postDelayed(boundary, 60_000L - Math.floorMod(System.currentTimeMillis(), 60_000L) + 75L);
    }

    private Notification notification() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel(CHANNEL, "Flip clock updates", NotificationManager.IMPORTANCE_LOW);
        ch.setDescription("Keeps the fixed-font home-screen clock current.");
        ch.setShowBadge(false);
        nm.createNotificationChannel(ch);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent settings = PendingIntent.getActivity(this, 412,
                new Intent(this, SettingsActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP), flags);
        PendingIntent stop = PendingIntent.getService(this, 413,
                new Intent(this, ClockUpdateService.class).setAction(STOP), flags);
        Notification.Builder b = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("Orctastic Flip Weather")
                .setContentText("Keeping the home-screen clock ticking")
                .setContentIntent(settings)
                .setOnlyAlertOnce(true).setShowWhen(false).setOngoing(true)
                .setCategory(Notification.CATEGORY_SERVICE).setVisibility(Notification.VISIBILITY_PRIVATE)
                .addAction(new Notification.Action.Builder(null, "Stop clock updates", stop).build());
        if (Build.VERSION.SDK_INT >= 31) b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        return b.build();
    }

    @Override public void onDestroy() {
        running = false;
        main.removeCallbacks(boundary);
        if (registered) unregisterReceiver(events);
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }
}
