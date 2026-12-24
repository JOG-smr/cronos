package com.javierolivas.cronos;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Al encender el móvil, actualizar la app o cambiar la hora o la zona vuelve a poner las notificaciones,
 * alarmas y el widget. LOCKED_BOOT_COMPLETED llega antes de desbloquear por primera vez: así el despertador
 * suena aunque el móvil se reinicie de madrugada.
 */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        String a = intent.getAction();
        boolean boot = Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(a);
        boolean clock = Intent.ACTION_TIME_CHANGED.equals(a);
        if (!boot && !clock && !Intent.ACTION_TIMEZONE_CHANGED.equals(a) && !Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) return;
        Engine.refresh(c, boot, clock);
    }
}
