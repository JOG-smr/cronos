# Auditoría técnica de Cronos 2.2

Fecha: 2026-12-06 · Alcance: todo el repositorio (`www/`, `android/`, `.github/`, `replica/`) · Método: lectura del código. **No se ha ejecutado nada en un móvil.**

## Cómo leer este informe

Cada función se marca con uno de estos estados:

| Estado | Significado |
|---|---|
| **Implementada** | El código existe y compila. |
| **Verificada** | Además, se ha comprobado que funciona. Las pruebas están documentadas. |
| **Pendiente de probar** | El código existe, pero nadie lo ha comprobado donde importa (móvil físico). |

Qué está realmente **verificado** hoy:
- La compilación: GitHub Actions compiló y firmó las versiones 2.1 y 2.2 sin errores.
- La interfaz web: se revisó en el navegador de escritorio (vista previa local) mientras se desarrollaban la 2.1 y la 2.2.

**Nada del código nativo está verificado en un móvil físico**: alarmas, notificaciones, pantalla completa, widget, reinicio, posponer o la subida progresiva. Todo eso está *implementado y pendiente de probar*.

Gravedad de los hallazgos: **Crítica** (pérdida de alarmas o de datos, probable), **Alta** (pérdida posible en casos reales o bloquea Google Play), **Media** (molesta o arriesga valoraciones), **Baja** (mejora).

---

## 1. Arquitectura y organización

```
www/index.html (131 KB, 1677 líneas)   ← toda la app: HTML + CSS + JS en un archivo
www/sw.js, manifest.json, version.json ← demo web (PWA) y versión
android/…/cronos/*.java (11 clases)    ← motor nativo: Engine, Store, AlarmReceiver,
                                          AlarmService, AlarmActivity, Notifs, Sound,
                                          ActionReceiver, BootReceiver, CronosWidget, CronosPlugin
.github/workflows/android.yml          ← compila, firma y publica la APK en Releases
```

**Modelo de funcionamiento:**
1. El JavaScript es el dueño del estado (`S`, guardado en `localStorage['cronos-v1']`).
2. En cada cambio, `commit()` llama a `nativeSync()`. Este envía una **foto** de lo que está en marcha a `CronosPlugin.sync`, que la guarda en `SharedPreferences` y llama a `Engine.refresh`. Así se reprograman las alarmas, las notificaciones y el widget.
3. Lo que pasa con la app cerrada (suena una alarma, se pulsa un botón de una notificación) lo aplica el nativo. Además lo apunta en una cola (`Store.queue`), que el JS recoge al abrirse (`pullActions` → `applyAction`).

**Valoración:** el diseño es sencillo y adecuado para una app *offline* sin servidor. Que el JS mande y el nativo ejecute está bien pensado. Los problemas vienen del tamaño del archivo único y de la lógica duplicada (punto 2).

## 2. Calidad, mantenibilidad y duplicación

| # | Hallazgo | Gravedad | Dónde |
|---|---|---|---|
| Q1 | **Un único archivo de 131 KB** con unas 120 funciones, CSS, HTML y JS juntos, y líneas muy largas. Revisarlo es difícil, no se puede probar por partes y cualquier cambio arriesga romper otra pestaña. | Media | `www/index.html` |
| Q2 | **Lógica duplicada en JS y Java que tiene que coincidir:** próxima alarma (`nextAt` ↔ `Engine.nextOccurrence`), avance de secuencias (`advance` ↔ `Engine.advanceSeq`), acciones (`applyAction` ↔ `Engine.applyAction`) y dos pantallas de alarma (la superposición `#alarm` de la web y `AlarmActivity`). Si una cambia y la otra no, se producen errores silenciosos. | Media | `index.html` ~1271, 940, ~1545 · `Engine.java` 62, 170, 211 |
| Q3 | **No hay pruebas automáticas.** Solo están las plantillas `ExampleUnitTest`/`ExampleInstrumentedTest` de Capacitor. La CI compila, pero no comprueba nada. | Alta | `android/app/src/test`, `.github/workflows/android.yml` |
| Q4 | **Código muerto en Android:** la sincronización en la nube vía `window.claude.use('db')` (`remoteSave`, `docRef`) solo funciona dentro de un entorno de artefactos de Claude. En la app no se usa nunca, pero confunde y aparece en el texto de estado. | Baja | `index.html` 361-369, 1652-1670 |
| Q5 | `replica/features.csv` está desfasado: «Volumen y subida progresiva» figura como *global*, pero la 2.2 ya los tiene por alarma. «Estadísticas» aparece dos veces con estados distintos. | Baja | `replica/features.csv` |

**Lo que está bien:** nombres y comentarios en español claros, `esc()` usado en el HTML generado, `PendingIntent` inmutables y receptores no exportados.

## 3. Rendimiento y batería

| # | Hallazgo | Gravedad | Dónde |
|---|---|---|---|
| P1 | **Varios temporizadores JS a la vez:** cada 250 ms (6 funciones que tocan el DOM), cada 500 ms (`tick`), cada 1 s (`lockSync`, que en Android sale al instante), cada 20 s y cada 30 s, más un bucle `requestAnimationFrame` que se reprograma siempre mientras la app es visible. Capacitor no pausa los temporizadores de la WebView en segundo plano por defecto, así que **probablemente siguen ejecutándose con la app en segundo plano mientras el proceso vive**. Es una *hipótesis*: hay que medirla. | Media (sin medir) | `index.html` 486-489, 1252-1254 |
| P2 | Las notificaciones y el widget usan `Chronometer` del sistema: Android dibuja el tiempo sin despertar la app. Buen diseño. | — | `Notifs.java`, `CronosWidget.java` |
| P3 | Solo se programa una alarma exacta por elemento en marcha y no hay sondeos periódicos nativos. Buen diseño. | — | `Engine.schedule` |

**Para medir P1:** activar «Opciones de desarrollador → Batería» o usar `adb shell dumpsys batterystats --charged com.javierolivas.cronos` con un cronómetro en marcha y la app en segundo plano durante 1 h. Comparar con la app cerrada del todo.

## 4. Seguridad y permisos

| # | Hallazgo | Gravedad | Dónde |
|---|---|---|---|
| S1 | **`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`** con el diálogo directo `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`. Google Play limita este permiso a casos concretos y es motivo habitual de rechazo. Con `setAlarmClock` no hace falta para que suene la alarma. | Alta (Play) | `AndroidManifest.xml:14`, `CronosPlugin.openSettings` («battery») |
| S2 | **`USE_EXACT_ALARM`**: Play solo lo permite si la función principal es de despertador o calendario. Con la pestaña Alarma, Cronos encaja, pero hay que declararlo y justificarlo en la consola. | Media (Play) | `AndroidManifest.xml:6` |
| S3 | **`USE_FULL_SCREEN_INTENT`**: desde Android 14 solo se concede automáticamente a apps de alarma o llamadas, y Play pide declaración. | Media (Play) | `AndroidManifest.xml:13` |
| S4 | **Servicio en primer plano de tipo `mediaPlayback`** para hacer sonar la alarma. Play exige declarar el tipo (con vídeo). Hay que revisar si es el tipo más adecuado para un despertador antes de publicar (comprobar en la documentación oficial vigente, sin suponerlo). | Media (Play) | `AndroidManifest.xml:12,49-52`, `AlarmService.java:133` |
| S5 | **Firma:** toda la continuidad de actualizaciones depende de `cronos-release.jks` y de una contraseña, que es la misma para el almacén y para la clave. Si se pierde, nadie podrá actualizar. | Alta (operativa) | `android/app/build.gradle`, secretos de GitHub |
| S6 | `BootReceiver` exportado: es necesario para recibir los avisos del sistema. Las acciones de arranque están protegidas por Android y cualquier otra solo provoca un `refresh` inofensivo. | Baja | `AndroidManifest.xml:59` |
| S7 | El actualizador abre la URL de la APK que devuelve la API de GitHub. Si alguien comprometiera el repositorio, la **firma** impediría instalar una APK falsa encima de la app. Es otra razón para proteger la clave (S5). | Baja | `index.html` 1577-1610 |
| S8 | No hay analíticas, anuncios, SDK de terceros ni cuenta, y la única conexión es a GitHub para buscar versiones. Es un punto fuerte de privacidad que se puede vender. | — | — |
| S9 | No se han auditado los 23 `innerHTML` uno por uno. Los vistos usan `esc()`. Una copia de seguridad manipulada es la única vía de entrada de texto externo. | Baja | `index.html` |

## 5. Sistema de alarmas y temporizadores

**Estado:** implementado y **pendiente de probar en un móvil físico** en su totalidad.

| # | Hallazgo | Gravedad | Dónde |
|---|---|---|---|
| A1 | **Tras un reinicio, las alarmas no suenan hasta que se desbloquea el móvil.** La app no es *Direct Boot aware*: no escucha `LOCKED_BOOT_COMPLETED` y guarda el estado en almacenamiento cifrado por credenciales, que no se puede leer antes del primer desbloqueo. Android borra todas las alarmas al reiniciar. Si el móvil se reinicia de madrugada (actualización o «reinicio automático» de Samsung), **la alarma de las 7:00 no suena**. El Reloj de Samsung sí suena en ese caso. | **Crítica** | `AndroidManifest.xml:59-66`, `BootReceiver.java`, `Store.java` |
| A2 | **Cambio de zona horaria:** la hora de la alarma se guarda como instante absoluto (`a.at` en JS, `end` en nativo) y no se recalcula al cambiar de zona. `BootReceiver` recibe `TIMEZONE_CHANGED`, pero solo vuelve a programar el `end` antiguo. **La primera alarma después de viajar suena a la hora de la zona anterior.** Hay reseñas en la muestra sobre este fallo exacto en otras apps. | Alta | `index.html` `nextAt`/`arm` ~1271-1283 · `Engine.refresh`/`schedule` |
| A3 | **Alarma perdida en silencio:** si al refrescar se ve que una alarma lleva más de 10 min de retraso (por ejemplo, la mató el ahorro de batería del fabricante), se marca como sonada. **Solo se avisa si fue tras un reinicio.** Es justo la queja de «alarma perdida» de las reseñas. | Alta | `Engine.java:127-147` (`notifyMissed`) |
| A4 | **Sin bloqueo de activación (*wake lock*) mientras suena.** `AlarmService` no lo coge y el `MediaPlayer` no usa `setWakeMode`, aunque el permiso `WAKE_LOCK` está declarado. Si la pantalla completa está denegada y la pantalla sigue apagada, la subida progresiva y el «autoposponer» (`postDelayed`) podrían retrasarse. | Media (sin probar) | `AlarmService.java:68-115, 139` |
| A5 | **Volumen de alarma del sistema a 0 = alarma muda.** El sonido usa `USAGE_ALARM`, que respeta el volumen de alarma del móvil, y nada lo comprueba ni avisa. | Media | `Sound.java`, panel de permisos en `index.html:809-812` |
| A6 | **Descartar es el botón grande y principal; Posponer, el secundario.** Medio dormido es fácil descartar sin querer. Una reseña del Reloj de Samsung se queja exactamente de esto. | Media (UX) | `AlarmActivity.java:83-101` |
| A7 | **Sincronización en la que gana el último que escribe:** `CronosPlugin.sync` sustituye todo el estado nativo sin comprobar versiones. Si una alarma suena justo entre `pullActions` y `CN.sync`, el JS manda el estado anterior y la alarma podría volver a sonar o perder el «posponer». La ventana es de milisegundos: probabilidad baja. | Media | `CronosPlugin.java:58-70`, `index.html` `doSync` 1522-1541 |
| A8 | **Dos alarmas a la misma hora:** la segunda sustituye a la primera en el servicio y el «posponer» de la primera se pierde. | Baja | `AlarmService.onStartCommand` |
| A9 | El canal de notificación se llama «Alarmas de los temporizadores», pero ahora también lo usan los despertadores. Si el usuario lo silencia pensando en los temporizadores, afecta a todo. | Baja | `Notifs.java:46` |
| A10 | Las horas nativas se muestran siempre en formato 24 h y en español fijo, aunque el móvil use 12 h. | Baja | `Fmt.java:35`, `AlarmActivity.java:64` |

**Lo que está bien:** `setAlarmClock` (el método más fiable y exento de Doze), reprogramación al arrancar, al actualizar la app y al cambiar la hora, cola de acciones, pantalla completa sobre el bloqueo, autoposponer y repetición por días con «saltar la próxima».

## 6. Funcionamiento en segundo plano

- **Implementado:** notificaciones fijas con cronómetro del sistema, botones de Pausar, +1 min y Siguiente paso, avisos de cambio de paso mediante `AlarmReceiver` y el servicio en modo «step», widget y reprogramación tras reinicio.
- **Pendiente de probar:** todo lo anterior en un móvil, con la app deslizada fuera de recientes, en Doze (`adb shell dumpsys deviceidle force-idle`) y con el ahorro de batería de Samsung («Apps en suspensión profunda»).
- **Falta:** los pitidos 3-2-1 solo existen con la app abierta (`tick321`, `index.html` 1624). En segundo plano solo suena el cambio de paso.
- **Riesgo de los fabricantes:** si el usuario o el sistema **fuerza la detención** de la app, Android cancela sus alarmas hasta que se vuelve a abrir. No se puede evitar, pero sí detectar y explicar (comprobador de alarmas).

## 7. Compatibilidad (versiones y fabricantes)

| Aspecto | Estado |
|---|---|
| minSdk 26 (Android 8) · targetSdk/compileSdk 37 | Implementado. Cumple el requisito de API objetivo de Play. |
| Android 12+: alarmas exactas | `USE_EXACT_ALARM` (13+) y `SCHEDULE_EXACT_ALARM` hasta la 12. Si falla, se usa `setAndAllowWhileIdle` (inexacta). |
| Android 13+: permiso de notificaciones | Se pide **una sola vez** en el primer arranque y sin explicar para qué. Si se deniega, solo queda el panel de Ajustes. |
| Android 14+: pantalla completa | Se comprueba en el panel (`canUseFullScreenIntent`). |
| Android 15+: pantalla de borde a borde | `EdgeToEdge.enable` en `MainActivity`. **Pendiente de probar visualmente.** |
| Samsung One UI, Xiaomi/HyperOS, Pixel… | **Sin probar.** Es la mayor incógnita. Ver el plan de pruebas en el roadmap. |
| WebView | Se actualiza desde Play. El selector de ruedas usa `scroll-snap`: falta probarlo en una WebView antigua (Android 8-9). |

## 8. Sistema de actualizaciones

| # | Hallazgo | Gravedad | Dónde |
|---|---|---|---|
| U1 | **El actualizador propio (API de GitHub + abrir la APK) está prohibido en Google Play**: una app de Play no puede actualizarse por otra vía. Hace falta una variante de compilación sin él. | Alta (Play) | `index.html` 1512-1610 (`checkUpdate`, `showUpd`) |
| U2 | **Volver a publicar la misma versión sustituye la APK con el mismo `versionCode`.** Quien ya instaló ese número nunca recibirá el aviso, y dos APK distintas comparten el mismo número. | Media | `README.md`, `android.yml` («Publicar la versión») |
| U3 | La CI genera una APK, pero Play exige un **AAB** (`bundleRelease`). | Alta (Play) | `.github/workflows/android.yml` |
| U4 | La demo web tiene en `sw.js` la versión de caché `cronos-2.0` fija y sirve `version.json` desde la caché antes que de la red, así que puede anunciar una versión antigua. Solo afecta a la web. | Baja | `www/sw.js` |
| U5 | Las acciones de la CI se fijan por versión mayor (`@v5`) y no por hash, sin pasos de *lint* ni de pruebas. | Baja | `.github/workflows/android.yml` |

## 9. Errores y posibles pérdidas de datos

| # | Hallazgo | Gravedad | Dónde |
|---|---|---|---|
| D1 | **Todo el estado vive en una sola clave de `localStorage`.** Si el JSON se corrompe, al arrancar se ignora en silencio y la app empieza vacía. **El siguiente cambio sobrescribe la copia corrupta y se pierde todo.** Además, `saveLS` se traga los errores (p. ej. de espacio): la app parecería guardar sin hacerlo. | **Crítica** | `index.html:354-360` |
| D2 | **Restaurar una copia sustituye todo el estado**, alarmas incluidas, y solo valida que exista `timers`. No se guarda una copia automática previa. Una copia antigua o manipulada puede dejar la interfaz en blanco (p. ej. una secuencia sin `steps` rompe `renderSeq`). | Alta | `index.html:719`, `1053` |
| D3 | Recortes silenciosos: más de 3000 sesiones por cronómetro se compactan en `base` (se pierde el detalle para las estadísticas y el CSV), 300 vueltas y 2000 registros. Es razonable, pero no se avisa. | Baja | `index.html` `stop`, `addLap`, `logDone` |
| D4 | La copia automática de Android (`allowBackup=true`) debería incluir los datos de la WebView, pero no está comprobado. | Baja | `AndroidManifest.xml:17` |
| D5 | Muchos `catch(e){}` vacíos (51 `catch`) y ningún registro de errores. Cuando algo falle en el móvil de un usuario no habrá ninguna pista. | Media | `index.html`, Java |

## 10. Experiencia de usuario y accesibilidad

**Bien:** 35 `aria-label`, roles `tab`, `switch` y `dialog`, `aria-pressed` y `aria-selected`, `prefers-reduced-motion`, tema claro u oscuro según el sistema, pestañas abajo, «Deshacer» al borrar.

| # | Hallazgo | Gravedad | Dónde |
|---|---|---|---|
| X1 | **Gestos ocultos de doble toque** para renombrar y editar el tiempo. No se descubren, y con TalkBack el doble toque es «activar», así que entran en conflicto. Existe una alternativa en el menú ⋯; falta comprobar que cubra todo. | Media | `index.html` `dblTap`/`dblTime` 493-494 |
| X2 | Selectores de ruedas (alarma y temporizador rápido) **sin verificar con lector de pantalla** ni con teclado. | Media | `wheelHTML` (1323), `qWheels` |
| X3 | Tamaños de letra en `px`: falta comprobar que respetan el tamaño de fuente del sistema dentro de la WebView. | Media | CSS de `index.html` |
| X4 | **Solo en español.** Limita mucho el mercado en Play y el texto nativo tiene `es-ES` fijo. | Media (negocio) | todo |
| X5 | El permiso de notificaciones se pide en el primer arranque sin contexto. Mejor pedirlo al crear la primera alarma o temporizador, explicando para qué. | Baja | `index.html` ~1644 |
| X6 | Pantalla de alarma: ver A6 (Descartar y Posponer). | Media | `AlarmActivity.java` |

---

## Resumen de prioridades

1. **Críticas:** A1 (alarmas tras reinicio sin desbloquear) y D1 (corrupción o pérdida de datos).
2. **Altas:** A2 (zona horaria), A3 (alarma perdida sin aviso), D2 (restaurar sin red de seguridad), Q3 (sin pruebas), S5 (clave de firma) y los bloqueos de Play (S1, U1, U3).
3. **Antes de nada:** el **protocolo de pruebas en móvil físico** (en el roadmap). Sin él, ninguna afirmación sobre las alarmas es verificable.
