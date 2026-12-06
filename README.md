# Cronos

Cronómetros, temporizadores en secuencia y estadísticas de tu tiempo. App para Android hecha con [Capacitor](https://capacitorjs.com/).

**Descargar la última versión:** [cronos.apk](https://github.com/JOG-smr/cronos/releases/latest/download/cronos.apk) · **Demo web:** https://javierolivas.com/aplicacion/cronos/

## Qué hace
- Varios cronómetros a la vez, con vueltas, objetivo diario, historial y estadísticas.
- Temporizadores y secuencias (por ejemplo 30 s + 1 min + 20 s, repetidas N veces o sin fin).
- Notificaciones con el tiempo contando en directo, también en la pantalla de bloqueo, con botones Pausar / +1 min / Siguiente paso.
- Alarmas exactas que suenan con la app cerrada o tras reiniciar el móvil, con sonido propio, volumen, subida progresiva e intensidad de vibración.
- Widget para la pantalla de inicio.

## Estructura
- `www/` → la app (HTML/CSS/JS). Es también la demo web que se sube a `/aplicacion/cronos/`.
- `www/version.json` → **la versión de la app** y sus novedades.
- `android/` → proyecto Android. El código nativo está en `android/app/src/main/java/com/javierolivas/cronos/`.
- `.github/workflows/android.yml` → compila la APK firmada y la publica en *Releases* en cada `push` a `main`.

## Publicar una versión nueva
1. Cambia `"version"` en `www/version.json` (2.0 → 2.1 para mejoras, 2.1 → 2.1.1 para arreglos pequeños, 3.0 para cambios grandes) y escribe las novedades.
2. Haz commit y push a `main`.
3. GitHub compila la APK y crea la versión `v2.1` en *Releases* con `cronos.apk`. La web y la app detectan la nueva versión solas.

Si subes cambios sin cambiar el número de versión, se sustituye la APK de la versión actual.

## Firma
La APK se firma con los secretos `CRONOS_KEYSTORE_BASE64` y `CRONOS_KEYSTORE_PASSWORD` del repositorio. La llave (`cronos-release.jks`) no está en el repositorio: si se pierde, las versiones nuevas no se podrán instalar encima de las antiguas.
