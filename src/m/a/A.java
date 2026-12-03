package m.a;

import android.app.*;
import android.content.*;
import android.media.*;
import android.os.*;
import android.widget.Toast;
import java.util.Calendar;

public class A extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        set(this);
        Toast.makeText(this, "6:30 & 7:30 Set", Toast.LENGTH_SHORT).show();
        finish();
    }

    static void set(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        int f = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent show = PendingIntent.getActivity(c, 9, new Intent(c, A.class), f);
        int[] h = {6, 7};
        long now = System.currentTimeMillis();
        for (int i = 0; i < 2; i++) {
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.HOUR_OF_DAY, h[i]);
            cal.set(Calendar.MINUTE, 30);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            if (cal.getTimeInMillis() <= now + 60000L) cal.add(Calendar.DAY_OF_YEAR, 1);
            PendingIntent pi = PendingIntent.getBroadcast(c, i, new Intent(c, B.class).setAction("R"), f);
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(cal.getTimeInMillis(), show), pi);
        }
    }

    public static class B extends BroadcastReceiver {
        @Override
        public void onReceive(Context c, Intent i) {
            set(c);
            if (i != null && "R".equals(i.getAction())) {
                c.startForegroundService(new Intent(c, S.class));
            }
        }
    }

    public static class S extends Service {
        volatile boolean r;
        Thread th;
        PowerManager.WakeLock wl;

        @Override
        public int onStartCommand(Intent i, int f, int id) {
            if (i != null && "X".equals(i.getAction())) {
                stopSelf();
                return START_NOT_STICKY;
            }
            if (r) return START_NOT_STICKY;
            r = true;
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            NotificationChannel ch = new NotificationChannel("a", "Alarm", NotificationManager.IMPORTANCE_HIGH);
            ch.setSound(null, null);
            nm.createNotificationChannel(ch);
            PendingIntent pi = PendingIntent.getService(this, 9, new Intent(this, S.class).setAction("X"),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            startForeground(1, new Notification.Builder(this, "a")
                    .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                    .setContentTitle("Alarm")
                    .setContentText("Tap to STOP")
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .setOngoing(true)
                    .setCategory(Notification.CATEGORY_ALARM)
                    .setContentIntent(pi)
                    .build());
            wl = ((PowerManager) getSystemService(Context.POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "m:a");
            wl.acquire(130000L);
            th = new Thread(() -> {
                ToneGenerator g = null;
                try {
                    g = new ToneGenerator(AudioManager.STREAM_ALARM, 100);
                    for (int k = 0; k < 120 && r; k++) {
                        g.startTone(ToneGenerator.TONE_CDMA_MED_L, 140);
                        Thread.sleep(220);
                        if (!r) break;
                        g.startTone(ToneGenerator.TONE_CDMA_MED_L, 140);
                        Thread.sleep(780);
                    }
                } catch (Exception ignored) {
                } finally {
                    if (g != null) {
                        try { g.stopTone(); g.release(); } catch (Exception ignored) {}
                    }
                    stopSelf();
                }
            });
            th.start();
            return START_NOT_STICKY;
        }

        @Override
        public void onDestroy() {
            r = false;
            if (th != null) th.interrupt();
            if (wl != null && wl.isHeld()) wl.release();
            stopForeground(true);
        }

        @Override
        public IBinder onBind(Intent i) { return null; }
    }
}
