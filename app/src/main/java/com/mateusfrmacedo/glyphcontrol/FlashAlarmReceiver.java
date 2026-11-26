package com.mateusfrmacedo.glyphcontrol;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Only wakes an already-running user-started service; never restarts stopped effects. */
public final class FlashAlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context,Intent intent){GlyphService.deliverAlarm(intent.getStringExtra("token"));}
}
