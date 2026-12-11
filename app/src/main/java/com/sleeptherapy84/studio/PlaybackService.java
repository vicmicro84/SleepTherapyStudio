package com.sleeptherapy84.studio;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

public class PlaybackService extends Service {
    static final String CHANNEL = "sleep_therapy_playback";
    static final int NOTIFICATION_ID = 8401;
    static final String ACTION_START = "com.sleeptherapy84.studio.START";
    static final String ACTION_STOP = "com.sleeptherapy84.studio.STOP";
    static final String ACTION_PAUSE = "com.sleeptherapy84.studio.PAUSE";
    static final String ACTION_PLAY = "com.sleeptherapy84.studio.PLAY";
    private PowerManager.WakeLock wakeLock;

    static void ensureChannel(Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "Sleep Therapy playback", NotificationManager.IMPORTANCE_LOW);
            ch.setDescription("Keeps active Sleep Therapy Studio audio playing while the app is minimized.");
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
        }
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACTION_START : intent.getAction();
        if (ACTION_STOP.equals(action)) { stopForeground(true); stopSelf(); return START_NOT_STICKY; }
        if (ACTION_PAUSE.equals(action)) MainActivity.dispatchPlaybackAction("pause");
        if (ACTION_PLAY.equals(action)) MainActivity.dispatchPlaybackAction("play");
        ensureChannel(this);
        startForeground(NOTIFICATION_ID, buildNotification());
        acquireWakeLock();
        return START_STICKY;
    }

    private Notification buildNotification() {
        Intent open = new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent content = PendingIntent.getActivity(this, 1, open, PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0));
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        b.setSmallIcon(android.R.drawable.ic_media_play)
         .setContentTitle("Sleep Therapy Studio")
         .setContentText("Audio continues while the app is minimized")
         .setContentIntent(content).setOngoing(true).setOnlyAlertOnce(true);
        return b.build();
    }

    private void acquireWakeLock() {
        try {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (pm != null && (wakeLock == null || !wakeLock.isHeld())) {
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SleepTherapyStudio:Playback");
                wakeLock.acquire(4 * 60 * 60 * 1000L);
            }
        } catch (Exception ignored) {}
    }
    @Override public void onDestroy() { try { if (wakeLock != null && wakeLock.isHeld()) wakeLock.release(); } catch (Exception ignored) {} super.onDestroy(); }
    @Override public IBinder onBind(Intent intent) { return null; }
}
