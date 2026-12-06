package com.javierolivas.cronos;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Al encender el móvil (o actualizar la app) vuelve a poner las notificaciones, alarmas y el widget. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        boolean boot = Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction());
        Engine.refresh(c, boot);
    }
}
