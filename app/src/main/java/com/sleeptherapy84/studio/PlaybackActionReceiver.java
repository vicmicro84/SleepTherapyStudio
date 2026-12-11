package com.sleeptherapy84.studio;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class PlaybackActionReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (PlaybackService.ACTION_PAUSE.equals(action)) MainActivity.dispatchPlaybackAction("pause");
        else if (PlaybackService.ACTION_PLAY.equals(action)) MainActivity.dispatchPlaybackAction("play");
    }
}
