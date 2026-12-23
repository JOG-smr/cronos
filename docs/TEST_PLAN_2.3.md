# Plan de pruebas — Cronos 2.3 (estabilización y fiabilidad)

Fecha: 2026-12-07 · Versión de partida: 2.2 · Relacionado: [AUDITORIA_TECNICA.md](AUDITORIA_TECNICA.md), [PRODUCT_ROADMAP.md](PRODUCT_ROADMAP.md)

> [!important] Regla
> **Ninguna casilla de resultado se rellena sin haber ejecutado la prueba.** Cada resultado lleva el dispositivo, la versión de Android, la versión de Cronos, la fecha, quién la hizo y, si falla, qué se vio (y, si se puede, una captura o el `logcat`). Si una prueba no se pudo hacer, se escribe «no ejecutada» y el motivo.

## 1. Cómo se usa este plan

1. **Pasada de referencia en la 2.2** (antes de tocar código). Confirma o descarta los fallos que la auditoría encontró **leyendo el código**. Las columnas «Predicción 2.2» son lo que el código hace pensar que ocurrirá: **son predicciones, no resultados**.
2. Se corrige en la 2.3.
3. **Pasada completa en la 2.3.** La 2.3 solo se publica si pasan todas las pruebas **P0** y **P1** en el dispositivo principal y en los emuladores mínimos (sección 6).

### Tipos de prueba

| Código | Qué es | Necesita |
|---|---|---|
| **AUTO-JS** | Prueba unitaria de la lógica JavaScript (`node --test`) | Nada. Se ejecuta en la CI. **Hoy no existe**: antes hay que separar la lógica pura de `index.html`. |
| **AUTO-JVM** | Prueba JUnit de `Engine`/`Store` en el ordenador | Nada. Se ejecuta en la CI. Hay que añadir `org.json:json` como dependencia de pruebas, porque la de Android no funciona fuera del móvil. **Hoy no existe.** |
| **EMU** | Pasos con `adb` en un emulador de Android Studio | Un emulador. Se pueden guionizar, pero no van en la CI de momento. |
| **FÍSICO** | Pasos manuales en un móvil real | El Samsung del autor (y otros si se consiguen). Es imprescindible para el ahorro de batería del fabricante, el sonido real y la pantalla de bloqueo real. |

Una prueba puede tener varios tipos: la lógica se cubre con AUTO y el comportamiento real con FÍSICO.

### Valores por defecto que afectan a las pruebas (comprobados en el código)
- Duración del sonido: **1 min** (`ringMin`, Ajustes). Después, la alarma se pospone sola si se puede.
- Posponer: **5 min**, como máximo **3 veces** (`sn:{on:true,min:5,max:3}`).
- Una alarma nativa con más de **10 min** de retraso ya no suena: se marca como perdida (`Engine.catchUp`).

### Comandos `adb` útiles
Hay que comprobarlos en cada versión de Android antes de fiarse de ellos.

```
adb shell dumpsys alarm | grep -A3 cronos           # alarmas programadas por la app
adb shell am force-stop com.javierolivas.cronos    # forzar detención
adb shell dumpsys deviceidle force-idle            # entrar en Doze
adb shell dumpsys deviceidle unforce               # salir de Doze
adb shell am set-standby-bucket com.javierolivas.cronos rare   # app «poco usada»
adb shell pm revoke com.javierolivas.cronos android.permission.POST_NOTIFICATIONS   # Android 13+
adb shell appops set com.javierolivas.cronos USE_FULL_SCREEN_INTENT deny            # Android 14+
adb logcat -v time | grep -iE "cronos|AlarmManager"
adb reboot
```

### Plantilla para cada ejecución
```
Dispositivo / modelo:      Android (API):      One UI / capa:
Cronos versión:            Fecha:              Persona:
Ajustes relevantes: (volumen de alarma, No molestar, ahorro de batería, idioma, 12/24 h)
```

---

## 2. Pruebas

Prioridad: **P0** bloquea la 2.3 · **P1** necesaria para publicar · **P2** conveniente.
Para ganar tiempo, la mayoría usa alarmas **a +2 minutos**.

### AL — Alarmas con la app abierta

| ID | Escenario y pasos | Resultado esperado | Tipo | Prio. |
|---|---|---|---|---|
| AL-01 | Crear alarma a +2 min (sin repetir) y dejar la app abierta en primer plano | Suena a la hora (±5 s). Se ve la pantalla de alarma nativa o la de la app, **sin dos sonidos a la vez**. Descartar la apaga y la alarma queda desactivada. | FÍSICO, EMU | P0 |
| AL-02 | Igual, pero con la pestaña Alarma abierta y una edición a medias (hoja abierta) | Suena igual; no se pierde la edición ni la alarma | FÍSICO | P2 |
| AL-03 | Alarma repetida (L-V) a +2 min, con la app abierta | Suena. Después, la tarjeta muestra la siguiente repetición correcta (mañana o el lunes) | FÍSICO, AUTO-JS (cálculo) | P0 |
| AL-04 | Alarma a +2 min con «Saltar la próxima» | No suena hoy; la tarjeta muestra la siguiente | FÍSICO, AUTO-JS | P1 |

### AC — Alarmas con la app cerrada

| ID | Escenario y pasos | Resultado esperado | Tipo | Prio. |
|---|---|---|---|---|
| AC-01 | Alarma a +2 min → botón Inicio (app en segundo plano) | Suena a la hora con pantalla completa y notificación con Descartar y Posponer | FÍSICO, EMU | P0 |
| AC-02 | Alarma a +2 min → quitar la app de «Recientes» deslizándola | Suena igual que en AC-01 | FÍSICO, EMU | P0 |
| AC-03 | Alarma a +2 min → **forzar detención** (Ajustes → Apps → Cronos → Forzar detención, o `am force-stop`) | **Android cancela las alarmas de una app forzada.** Esperado: **no suena**, y al volver a abrir Cronos se muestra «La alarma de las X no sonó». Así se documenta el límite y se comprueba el aviso. | FÍSICO, EMU | P1 |
| AC-04 | Tras AC-02, comprobar con `dumpsys alarm` que la siguiente alarma sigue programada | Aparece una alarma de tipo *alarm clock* de `com.javierolivas.cronos` con la hora correcta | EMU | P1 |
| AC-05 | Alarma a +2 min y, sin abrir la app, comprobar el icono de alarma de la barra de estado y la «próxima alarma» del sistema | El sistema muestra la próxima alarma de Cronos (lo hace `setAlarmClock`) | FÍSICO | P2 |

### BL — Pantalla bloqueada

| ID | Escenario y pasos | Resultado esperado | Tipo | Prio. |
|---|---|---|---|---|
| BL-01 | Alarma a +2 min → bloquear con PIN o huella y apagar la pantalla | Se enciende la pantalla y aparece la alarma **encima del bloqueo**, sin desbloquear. Descartar y Posponer funcionan sin desbloquear. | FÍSICO | P0 |
| BL-02 | Igual, con la pantalla completa **denegada** (`appops … USE_FULL_SCREEN_INTENT deny` o desde Ajustes, Android 14+) | Suena y aparece una notificación emergente con Descartar y Posponer. A los 1 min se pospone sola. El panel de permisos de Cronos marca la pantalla completa como no permitida. | FÍSICO, EMU | P1 |
| BL-03 | Temporizador de 1 min con la pantalla bloqueada | Suena con pantalla completa; Parar y +1 min funcionan | FÍSICO | P0 |
| BL-04 | Alarma con **subida progresiva** y la pantalla bloqueada | El volumen sube durante unos 20 s hasta el volumen elegido | FÍSICO | P2 |

### RB — Reinicio del dispositivo

| ID | Escenario y pasos | Resultado esperado | Predicción 2.2 (código) | Tipo | Prio. |
|---|---|---|---|---|---|
| RB-01 | Alarma a +5 min → reiniciar → **desbloquear** enseguida → esperar | Suena a la hora | Debería sonar (`BootReceiver` reprograma) | FÍSICO, EMU | P0 |
| RB-02 | Alarma repetida → reiniciar → desbloquear → `dumpsys alarm` | La siguiente repetición sigue programada | Debería estar | EMU | P1 |
| RB-03 | Temporizador de 10 min en marcha → reiniciar → desbloquear | La notificación vuelve con el tiempo restante correcto y suena al final | Debería funcionar | FÍSICO, EMU | P1 |
| RB-04 | Alarma programada → apagar el móvil → encenderlo **10 min después** de la hora de la alarma → desbloquear | Aviso «La alarma de las X no sonó: el móvil estaba apagado» | Debería avisar (`notifyMissed` tras el arranque) | FÍSICO, EMU | P1 |
| RB-05 | Secuencia en marcha → reiniciar → desbloquear | Sigue en el paso correcto según el tiempo transcurrido | Debería | EMU, AUTO-JVM | P2 |

### DB — Reinicio antes del primer desbloqueo (*Direct Boot*)

| ID | Escenario y pasos | Resultado esperado (2.3) | Predicción 2.2 (código) | Tipo | Prio. |
|---|---|---|---|---|---|
| DB-01 | Alarma a +5 min → reiniciar → **NO desbloquear** (dejar en la pantalla de PIN) → esperar | **Suena a la hora** sobre la pantalla de bloqueo | **No sonará** hasta desbloquear: la app no es *Direct Boot aware* (hallazgo A1) | FÍSICO, EMU (con PIN) | **P0** |
| DB-02 | Como DB-01, y desbloquear 15 min después de la hora | En la 2.3 ya sonó (DB-01). Si por algún motivo no, aviso de alarma perdida al desbloquear. | Probablemente se marca como perdida al desbloquear | FÍSICO, EMU | P0 |
| DB-03 | Alarma repetida → reiniciar sin desbloquear → pasa la hora → desbloquear | La siguiente repetición queda bien programada | — | EMU | P1 |
| DB-04 | En Direct Boot, **pulsar Posponer** en la pantalla de alarma | Se pospone y vuelve a sonar 5 min después, aún sin desbloquear | — | FÍSICO, EMU | P1 |
| DB-05 | Después de DB-04, desbloquear y abrir la app | La app refleja la alarma pospuesta o descartada: el estado nativo y el JS coinciden | — | FÍSICO | P1 |

### TZ — Cambio de zona horaria

| ID | Escenario y pasos | Resultado esperado (2.3) | Predicción 2.2 (código) | Tipo | Prio. |
|---|---|---|---|---|---|
| TZ-01 | Alarma a las HH:MM locales (dentro de 1 h) → desactivar «zona automática» → cambiar a una zona +1 h **sin abrir la app** → esperar | Suena a las **HH:MM de la zona nueva** | Sonará a la hora de la zona **antigua** (hallazgo A2) | FÍSICO, EMU, AUTO-JS, AUTO-JVM | **P0** |
| TZ-02 | Como TZ-01, pero abriendo la app después del cambio | La tarjeta y la cabecera («en X h») se recalculan para la zona nueva | Mostrará y sonará a la hora antigua | FÍSICO, EMU, AUTO-JS | P0 |
| TZ-03 | Alarma repetida L-V → cambiar de zona → comprobar las siguientes 2 repeticiones | Todas a la hora local de la zona nueva | Solo la primera se desplaza; las siguientes se recalculan bien al sonar | AUTO-JS, AUTO-JVM, EMU | P1 |
| TZ-04 | **Cambio de horario de verano** (se simula poniendo la fecha y hora antes del cambio de marzo u octubre en Europe/Madrid, con una alarma a las 07:00 del día del cambio) | Suena a las 07:00 de la hora nueva | Debería estar bien: se calcula para esa fecha concreta | AUTO-JS, AUTO-JVM, EMU | P1 |
| TZ-05 | Reloj mundial tras cambiar de zona | Las diferencias horarias se recalculan | — | FÍSICO | P2 |

### HM — Cambio de hora manual

| ID | Escenario y pasos | Resultado esperado | Tipo | Prio. |
|---|---|---|---|---|
| HM-01 | Alarma a las 08:00 → desactivar «hora automática» → poner la hora a las 07:58 → esperar | Suena a las 08:00 del reloj nuevo | FÍSICO, EMU | P1 |
| HM-02 | Alarma a las 08:00 → adelantar la hora a las 08:30 (saltando la alarma) | Aviso «La alarma de las 08:00 no sonó» (o suena enseguida si hay menos de 10 min de retraso). **Nunca un salto silencioso.** | FÍSICO, EMU | P1 |
| HM-03 | Cronómetro en marcha → retrasar la hora 1 h | El tiempo **no** se vuelve negativo ni salta hacia atrás de forma absurda. Lo que pase se documenta, porque el cronómetro usa la hora del reloj. | FÍSICO, EMU | P2 |
| HM-04 | Temporizador de 10 min → adelantar la hora 5 min | Lo que pase se documenta. Se espera que termine 5 min antes (usa la hora del reloj): limitación conocida, no un fallo de la 2.3. | EMU | P2 |

### BT — Ahorro de batería

| ID | Escenario y pasos | Resultado esperado | Tipo | Prio. |
|---|---|---|---|---|
| BT-01 | Alarma a +5 min → `dumpsys deviceidle force-idle` (Doze) | Suena a la hora (`setAlarmClock` está exenta de Doze) | EMU, FÍSICO (con cable) | P0 |
| BT-02 | Ahorro de energía del sistema activado + alarma a +5 min, pantalla apagada | Suena a la hora | FÍSICO | P0 |
| BT-03 | **Samsung:** añadir Cronos a «Apps en suspensión profunda» (Mantenimiento del dispositivo → Batería → Límites de uso en segundo plano) + alarma a +5 min con la app cerrada | Lo que pase se documenta. Si no suena, el comprobador de la 2.3 debe detectar la restricción o, como mínimo, explicarla. | FÍSICO | P0 |
| BT-04 | **Samsung:** «Apps en suspensión» (no profunda) + alarma | Igual que BT-03 | FÍSICO | P1 |
| BT-05 | `set-standby-bucket … rare` + alarma | Suena a la hora | EMU | P2 |
| BT-06 | Batería por debajo del 15 % + ahorro de energía máximo (si el móvil lo tiene) | Lo que pase se documenta | FÍSICO | P2 |

### PR — Permisos revocados

| ID | Escenario y pasos | Resultado esperado | Tipo | Prio. |
|---|---|---|---|---|
| PR-01 | Notificaciones denegadas (Android 13+) + alarma a +2 min con la app cerrada | Lo que pase se documenta (sonido sí o no, pantalla completa sí o no). El panel de permisos marca las notificaciones en rojo con «Permitir». | FÍSICO, EMU | P0 |
| PR-02 | Canal «Alarmas…» desactivado o en silencio en los ajustes de notificaciones + alarma | Lo que pase se documenta. En la 2.3, el comprobador detecta el canal desactivado. | FÍSICO | P1 |
| PR-03 | **Volumen de alarma del sistema a 0** + alarma | Lo que pase se documenta (se espera silencio con vibración). En la 2.3, el comprobador lo avisa. | FÍSICO | P0 |
| PR-04 | Modo **No molestar** activo (con «alarmas permitidas», que es lo habitual) + alarma | Suena | FÍSICO | P0 |
| PR-05 | Modo silencio o vibración del timbre + alarma | Suena (el volumen de alarma es independiente del timbre) | FÍSICO | P0 |
| PR-06 | Pantalla completa denegada | Ver BL-02 | — | — |
| PR-07 | Sonido personalizado desde un archivo → borrar el archivo → alarma | Suena el tono por defecto del sistema (hay respaldo en `Sound.play`) | FÍSICO | P1 |
| PR-08 | En llamada de voz cuando salta la alarma | Lo que pase se documenta. Hay una reseña de Samsung que se queja de que no sonaba en llamada. | FÍSICO | P2 |

### SD — Posponer y descartar

| ID | Escenario y pasos | Resultado esperado | Tipo | Prio. |
|---|---|---|---|---|
| SD-01 | Alarma única → Posponer desde la pantalla completa | Para el sonido. Notificación fija «pospuesta · suena a las X» con Descartar. Vuelve a sonar a los 5 min. | FÍSICO, EMU | P0 |
| SD-02 | Posponer desde la notificación (sin abrir la pantalla) | Igual que SD-01 | FÍSICO | P0 |
| SD-03 | Posponer 3 veces seguidas | En el 4.º sonido ya no aparece Posponer (máximo 3) | FÍSICO, AUTO-JVM | P1 |
| SD-04 | No tocar nada mientras suena | A 1 min deja de sonar y se pospone sola (si quedan posposiciones). Si no quedan, se calla. | FÍSICO, EMU | P1 |
| SD-05 | Alarma pospuesta → Descartar desde la notificación fija | Desaparece la notificación y no vuelve a sonar. Si es repetida, queda la siguiente repetición. | FÍSICO, AUTO-JVM | P0 |
| SD-06 | Alarma **única** → Posponer → abrir la app antes de que vuelva a sonar | La app la muestra pospuesta y **no** la desactiva: sigue sonando a los 5 min (corregido antes de publicar la 2.2) | FÍSICO | P0 |
| SD-07 | Alarma suena con la app abierta → Descartar desde la app | Para el sonido nativo y desaparece la notificación | FÍSICO | P0 |
| SD-08 | Dos alarmas a la misma hora | Lo que pase se documenta. Predicción por el código: la segunda sustituye a la primera en el servicio (hallazgo A8). | FÍSICO, EMU | P2 |
| SD-09 | Tras Descartar, abrir la app | El estado coincide: alarma única desactivada, repetida con la siguiente fecha. Sin «sonó dos veces». | FÍSICO | P0 |

### TM — Temporizadores y secuencias

| ID | Escenario y pasos | Resultado esperado | Tipo | Prio. |
|---|---|---|---|---|
| TM-01 | Temporizador de 1 min con la app cerrada | Suena a la hora con pantalla completa; Parar y +1 min | FÍSICO, EMU | P0 |
| TM-02 | Temporizador con «repetir» de 1 min, 3 ciclos con la app cerrada | Avisa en cada ciclo y la notificación muestra el siguiente | FÍSICO | P1 |
| TM-03 | Pausar y reanudar desde la notificación, y luego abrir la app | La app muestra el mismo tiempo restante (±1 s) | FÍSICO, AUTO-JVM | P0 |
| TM-04 | Secuencia de 3 pasos × 2 rondas con la app cerrada y la pantalla bloqueada | Doble pitido y notificación en cada cambio de paso; aviso final «Secuencia completada» | FÍSICO | P0 |
| TM-05 | «Siguiente paso» desde la notificación, en pausa y en marcha | Avanza correctamente y la app lo refleja al abrirse | FÍSICO, AUTO-JVM, AUTO-JS | P1 |
| TM-06 | Temporizador rápido con las ruedas (1 h 2 min 3 s) | Dura exactamente eso | AUTO-JS, FÍSICO | P1 |
| TM-07 | Cronómetro en marcha → cerrar la app 30 min → abrir | Muestra 30 min (±1 s); la notificación y el widget también | FÍSICO | P0 |
| TM-08 | Pitidos 3-2-1 con la app abierta | Suenan los 3 pitidos. Con la app cerrada **no** suenan (limitación conocida; está en la 2.4). | FÍSICO | P2 |
| TM-09 | 5 temporizadores a la vez con la app cerrada | Cada uno suena a su hora y la notificación de resumen es correcta | FÍSICO, EMU | P1 |
| TM-10 | **Regresión (fallo visto en 2.2 por el autor, 2026-12-10):** secuencia creada con «+ Secuencia» (pasos de 1, 2 y 3 s) con la **app abierta** | Suena (doble pitido) en cada cambio de paso y suena al terminar la secuencia, sin pulsar nada | FÍSICO | **P0** |
| TM-11 | Igual que TM-10 con pasos de 30 s y la app en segundo plano | Suena en cada paso y al final | FÍSICO | P0 |
| TM-12 | Temporizador creado con «+ Temporizador» (10 s) con la app abierta y con la app cerrada | Suena en los dos casos | FÍSICO | **P0** |

### CR — Cronómetro (nuevas en 2.3)

| ID | Escenario y pasos | Resultado esperado | Tipo | Prio. |
|---|---|---|---|---|
| CR-01 | Un toque en el nombre o en el tiempo de un cronómetro | Se abre en grande con milésimas; × o el botón Atrás lo cierra; la pantalla no se apaga mientras está abierto | FÍSICO, navegador | P1 |
| CR-02 | Dos toques en el nombre o en el tiempo | Sigue abriendo la edición (renombrar o editar el tiempo), no la vista grande | FÍSICO, navegador | P1 |
| CR-03 | En la vista grande: Vuelta varias veces | La lista muestra cada vuelta (la más rápida en verde y la más lenta en rojo); los botones no se mueven | FÍSICO, navegador | P1 |
| CR-04 | Notificación del cronómetro desplegada: Pausar, Vuelta, −10 s, +10 s con la **app cerrada** → abrir la app | La notificación se actualiza al momento; al abrir la app están la vuelta y los ajustes con su hora | FÍSICO | P1 |
| CR-05 | Mantener pulsado un cronómetro y arrastrarlo (móvil y PC) | Cambia de sitio, la página no se desplaza mientras se arrastra y el orden se guarda al reabrir | FÍSICO, navegador | P1 |
| CR-06 | Mantener pulsado sin mover (móvil) | Se abre el menú del cronómetro, como antes | FÍSICO, navegador | P2 |
| CR-07 | Arrastrar un cronómetro con el ratón sin esperar | Se mueve al instante; un clic sin mover abre la vista grande | navegador | P2 |
| CR-08 | Android 16+: cronómetro y temporizador en marcha, pantalla bloqueada | Aparecen como notificación «en directo» (chip / Now Bar en Samsung, si el fabricante lo admite) | FÍSICO | P1 |
| TM-13 | **Regresión (vídeo del autor, 2026-12-10, v2.2.2):** secuencia 1 s + 2 s + 3 s, 2 rondas, app abierta | Cada paso cambia a su hora exacta (sin quedarse 4 s en 0:00); un solo sonido por cambio y uno solo al terminar | FÍSICO | **P0** |
| AL-20 | Alarma o temporizador termina mientras se ve un vídeo en otra app, con «Mostrar sobre otras apps» permitido | Se abre a pantalla completa encima del vídeo; se descarta deslizando el botón ✕ | FÍSICO | P1 |
| AL-21 | Lo mismo sin ese permiso | Aparece el aviso arriba (heads-up), como hasta ahora | FÍSICO | P2 |
| WC-01 | Reloj mundial → Convertir hora a +4 h 45 min desde Madrid | Muestra «Katmandú · UTC+5:45» y su hora; sin ciudad posible, solo el UTC | navegador | P3 |

### BK — Copias de seguridad, restauración y corrupción de datos

| ID | Escenario y pasos | Resultado esperado (2.3) | Predicción 2.2 (código) | Tipo | Prio. |
|---|---|---|---|---|---|
| BK-01 | Guardar copia → borrar todo → restaurar | Todo vuelve exactamente igual: cronómetros, sesiones, temporizadores, secuencias, alarmas, ciudades y ajustes | Debería | AUTO-JS, FÍSICO | P0 |
| BK-02 | Restaurar una copia de la **2.0** (sin alarmas ni ciudades) | Se restaura sin errores y la interfaz funciona | Se restaura, pero **borra las alarmas actuales** sin una copia previa (D2) | AUTO-JS, FÍSICO | P0 |
| BK-03 | Restaurar un JSON **incompleto** (p. ej. una secuencia sin `steps`) | Se rechaza con un mensaje claro y nada cambia | Probablemente la interfaz se rompe (D2) | AUTO-JS | P0 |
| BK-04 | Restaurar un archivo que no es JSON | Mensaje «no es una copia válida» y nada cambia | Lo rechaza (correcto) | AUTO-JS | P1 |
| BK-05 | Restaurar y luego «Deshacer restauración» | Vuelve al estado anterior exacto | No existe | AUTO-JS, FÍSICO | P1 |
| BK-06 | Copia con un nombre `<img src=x onerror=alert(1)>` | Se muestra como texto y no se ejecuta nada | Debería (`esc()`), sin revisión exhaustiva | AUTO-JS | P1 |
| BK-07 | **Corrupción:** escribir texto inválido en `localStorage['cronos-v1']` (por depuración remota de la WebView) → abrir la app | Recupera la última copia válida y avisa. **Nunca** sobrescribe la copia dañada sin conservarla. | Arranca vacía y **el siguiente cambio borra todo** (D1) | AUTO-JS, EMU | **P0** |
| BK-08 | **Error al guardar** (simular un `localStorage.setItem` que falla por cuota) | Aviso visible «No se pudo guardar» | Error silencioso (D1) | AUTO-JS | P0 |
| BK-09 | Estado muy grande (3000 sesiones por cronómetro, 20 cronómetros) | Guarda, carga y exporta sin bloquearse; se mide el tiempo | — | AUTO-JS | P2 |
| BK-10 | Actualizar de la 2.2 a la 2.3 instalando la APK encima | No se pierde ningún dato y las alarmas siguen programadas | — | FÍSICO, EMU | **P0** |
| BK-11 | Exportar CSV con 2 cronómetros y ajustes manuales | Filas correctas, separador `;`, se abre bien en Excel o LibreOffice | — | FÍSICO | P2 |

### SY — Coherencia entre la app y el nativo

| ID | Escenario y pasos | Resultado esperado | Tipo | Prio. |
|---|---|---|---|---|
| SY-01 | Acciones desde la notificación con la app cerrada (pausar, +1 min, posponer) → abrir la app | Todas aplicadas, en orden y sin duplicados | FÍSICO, AUTO-JS | P0 |
| SY-02 | Carrera: alarma que suena justo cuando se guarda un cambio en la app (ver A7) | No suena dos veces y no se pierde el posponer. Es difícil de reproducir a mano: se cubre con AUTO-JVM simulando el orden. | AUTO-JVM | P1 |
| SY-03 | Editar la hora de una alarma con otra ya pospuesta | La pospuesta conserva su hora | FÍSICO, AUTO-JS | P2 |

---

## 3. Qué se puede automatizar y qué no

| Grupo | Automatizable ahora | Automatizable tras la 2.3 | Necesita móvil físico |
|---|---|---|---|
| Cálculo de la próxima alarma, días, saltar, fechas, horario de verano y zonas | — | **AUTO-JS + AUTO-JVM** (con la lógica separada y la zona inyectable en las pruebas) | Confirmación final (TZ-01) |
| Posponer y descartar (estado) | — | AUTO-JS + AUTO-JVM | Sonido y pantalla (SD-01…07) |
| Secuencias y temporizadores (estado) | — | AUTO-JS + AUTO-JVM | Aviso real (TM-01, TM-04) |
| Cargar, guardar, corrupción, restaurar y validar | — | **AUTO-JS** (con un `localStorage` simulado) | BK-10 (actualizar encima) |
| Reinicio, Direct Boot, Doze, forzar detención | EMU con `adb` (guionizable) | Script `adb` reproducible | Confirmación en Samsung (DB-01, RB-01) |
| Ahorro de batería del fabricante, volumen, No molestar, llamada, pantalla de bloqueo real | — | — | **Siempre FÍSICO** |

Hoy **no hay ninguna prueba automática**. Crearlas es parte de la 2.3: T7 del roadmap, adelantada en la parte que cubre T1, T2 y T5.

## 4. Orden de ejecución recomendado

1. **Pasada de referencia en la 2.2** con el Samsung: AL-01, AC-01, AC-02, BL-01, RB-01, **DB-01**, **TZ-01**, BT-02, BT-03, PR-03, PR-04, SD-01, SD-04, SD-06, TM-01, TM-04, TM-07, BK-01 y BK-02. Son unos 90 min. Confirman o descartan las predicciones de la auditoría antes de cambiar nada.
2. Pruebas automáticas, a medida que se corrige cada fallo.
3. Pasada completa en la 2.3 (todas las P0 y P1) en el Samsung y en los emuladores mínimos.

## 5. Registro de resultados

Se copia una fila por prueba y ejecución. **Vacío = no ejecutada.**

| ID | Versión | Dispositivo / API | Fecha | Resultado (✔ / ✘ / no ejecutada) | Notas y evidencia |
|---|---|---|---|---|---|
| | | | | | |

## 6. Matriz de compatibilidad

`minSdk 26` · `targetSdk 37`. Cada casilla indica la **cobertura prevista**. Ninguna está ejecutada todavía.

| Android (API) | Cambios que afectan a Cronos | Dispositivo | Cobertura mínima para la 2.3 |
|---|---|---|---|
| 8.0-8.1 (26-27) | Versión mínima. Canales de notificación. WebView antigua (ruedas con `scroll-snap`). | Emulador | Humo: AL-01, AC-02, TM-01, RB-01 y las ruedas |
| 9 (28) | Restricciones de segundo plano | Emulador | Humo |
| 10-11 (29-30) | Tipo de servicio en primer plano; actividades en segundo plano limitadas (la pantalla completa va por notificación) | Emulador | AC, BL-01, TM |
| 12-12L (31-32) | `SCHEDULE_EXACT_ALARM` (Cronos lo pide hasta la 32); arranque de servicios en primer plano desde segundo plano restringido | Emulador | AC, BT-01, RB, SD |
| 13 (33) | Permiso de notificaciones; `USE_EXACT_ALARM` | Emulador | PR-01, AC, DB |
| 14 (34) | Pantalla completa restringida; tipo de servicio obligatorio | Emulador | BL-02, AC, DB, SD |
| 15 (35) | Borde a borde obligatorio; más límites a los servicios en primer plano | Emulador | Diseño visual, AC, DB |
| 16 (36) | — (revisar las notas de la versión antes de probar) | Emulador | AC, DB, TZ |
| 17 (37) | Versión objetivo actual (revisar las notas de la versión) | Emulador | **Pasada completa EMU** |
| **Samsung del autor** (rellenar modelo, Android y One UI) | Ahorro de batería de Samsung, «reinicio automático», One UI | **FÍSICO** | **Pasada completa P0 + P1** |

| Fabricante (capa) | Riesgo conocido | Prioridad |
|---|---|---|
| Samsung (One UI) | Apps en suspensión o suspensión profunda; reinicio automático programado | **Obligatorio** (dispositivo principal) |
| Google Pixel / Android puro | Referencia de comportamiento estándar | Emulador |
| Xiaomi (MIUI/HyperOS) | Inicio automático desactivado por defecto; ahorro de batería agresivo | Si se consigue un móvil (P2) |
| Oppo/Realme/OnePlus (ColorOS) | Congelación de apps en segundo plano | P2 |
| Huawei (EMUI, sin Google) | Gestor de inicio | Fuera de alcance |

**Criterio de salida de la 2.3:** todas las P0 y P1 en ✔ (o con un límite documentado y aceptado por el autor, como AC-03) en el Samsung y en los emuladores API 26, 33, 34 y 37, y todas las pruebas AUTO en verde en la CI.

## Resultados del autor en su Samsung (v2.2.3, leídos el 2026-12-23 en Visto bueno)

| Prueba | Resultado | Nota del autor |
|---|---|---|
| TM-13 | FUNCIONA | Secuencias a su hora y con un solo sonido |
| AL-20 | FALLA en parte | Fuera de Cronos funciona; con Cronos abierto no sale a pantalla completa |
| CR-08 | FALLA | «Permitir» lleva a la ficha de la app, no al ajuste; los permisos activados no se pueden quitar desde Ajustes |
| WC-01 | FUNCIONA | Pide una forma fácil de volver a la hora actual |
| CR-07 | FUNCIONA | |

Corregido en el código después de estas pruebas y **pendiente de probar en el móvil**: AL-20 con la app abierta, CR-08 (pantallas de permisos), «+1 min» en la pantalla de alarma con la app abierta y formato 24 h en las notificaciones.
