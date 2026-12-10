# Cronos — Roadmap de producto

Fecha: 2026-12-06 · Base: [AUDITORIA_TECNICA.md](AUDITORIA_TECNICA.md), [replica/fixes.md](../replica/fixes.md) (1252 reseñas de 7 apps comparables + Reloj de Samsung), [replica/features.csv](../replica/features.csv).

**Principio:** primero que **no falle** (alarmas y datos), luego que **se pueda publicar** en Google Play y, solo después, **cobrar** por extras. No se añade nada que no responda a una queja documentada o a un requisito de Play.

---

## 1. Estado actual del producto (v2.2)

| Área | Implementado | Verificado | Pendiente de probar |
|---|---|---|---|
| Cronómetros múltiples, vueltas, objetivos, historial, estadísticas, CSV | ✔ | interfaz en navegador | notificación y widget en un móvil |
| Temporizadores múltiples, rápido con ruedas, repetición, +1 min | ✔ | interfaz en navegador | sonido con la app cerrada en un móvil |
| Secuencias (intervalos) con rondas | ✔ | interfaz en navegador | cambio de paso con la app cerrada |
| Pitidos 3-2-1 | ✔ solo con la app abierta | interfaz en navegador | — |
| Alarmas (días, fecha, posponer, saltar la próxima, volumen y subida por alarma) | ✔ | lógica JS en navegador | **todo lo nativo**: app cerrada, bloqueo, reinicio, pantalla completa, autoposponer |
| Reloj mundial y conversor | ✔ | interfaz en navegador | — |
| Panel de permisos (exactas, notificaciones, pantalla completa, batería) | ✔ | — | en un móvil |
| Widget de cronómetros y temporizadores | ✔ | — | en un móvil |
| Copia de seguridad y restauración (JSON) | ✔ | — | restaurar copias antiguas o dañadas |
| Actualización vía GitHub Releases | ✔ | CI compila y firma (2.1, 2.2) | — |
| Sin anuncios, sin cuenta, sin rastreo | ✔ | revisión del código | — |

**Diferencias con el Reloj de Samsung (de `parity.md`):** paridad funcional 92,5. Las 2 imprescindibles que faltan son *probar* las alarmas nativas en un móvil, no escribir más código.

## 2. Análisis de producto

### 2.1 Qué merece la pena desarrollar

| Funcionalidad (de fixes.md / features.csv) | Veredicto | Motivo |
|---|---|---|
| Fiabilidad de alarmas + comprobador | **Sí, lo primero** | Es la queja más grave (unas 31 reseñas en 4 fuentes, incluido Samsung) y además hay fallos reales en el código (A1, A2, A3). |
| «Gratis de verdad», sin anuncios | **Sí (ya se cumple)** | Es el dolor nº 1 (≈181 + 92 reseñas). No es código: es una política que hay que mantener y comunicar. |
| Avisos 3-2-1 y voz con la app cerrada | **Sí** | Sonidos y avisos: 132 reseñas en 4 fuentes. Es lo que piden los usuarios de HIIT. |
| Widget de próxima alarma y reloj | **Sí, tras Play** | 69 reseñas; Samsung lo tiene. Tamaño M. |
| Compartir e importar secuencias | **Más adelante** | 27 reseñas. Útil para el crecimiento (un entrenador lo comparte con sus alumnos), pero no es urgente. |
| Estadísticas avanzadas | **Sí, como Pro** | Ya hay estadísticas básicas. Lo avanzado (semanas, meses, objetivos) es el extra natural de pago. |
| Alarma por GPS | **No** | 1 reseña (dato escaso), permisos de ubicación delicados y no encaja con la promesa de privacidad. |
| Tiempo meteorológico, mapa | **No** | Necesita API de pago o servidor, y nadie lo pide en la muestra. |
| Sincronización en la nube | **No por ahora** | Requiere servidor y cuentas, y rompe el «sin cuenta». La copia JSON cubre la necesidad. |
| Reloj inteligente (Wear OS) | **No por ahora** | Tamaño L. En la muestra las peticiones son de Apple Watch, no de Android. |
| Inglés | **Sí, antes de Play** | Multiplica el mercado. Las reseñas de EE. UU. son la mitad de la muestra. |

### 2.2 Qué debe seguir siendo gratis (para siempre)

Todo lo que existe hoy, sin límites de cantidad ni de usos:
- Cronómetros, temporizadores, secuencias y alarmas **ilimitados**.
- Notificaciones, pantalla completa, posponer y widget actual.
- Estadísticas actuales (hoy y total), historial, exportar CSV y copia de seguridad.
- Pitidos 3-2-1, comprobador de alarmas y widget de próxima alarma.
- Compartir e importar secuencias (si algo se comparte gratis, trae usuarios nuevos).

**Regla:** nada que hoy sea gratis pasa a ser de pago. La queja nº 1 de la muestra es justo eso.

### 2.3 Qué puede ser Cronos Pro (pago único)

| Candidata | Por qué encaja |
|---|---|
| Estadísticas avanzadas (semana, mes y año, comparativas, rachas, objetivos históricos) | Extra claro, sin coste de servidor; 38 reseñas piden estadísticas o exportar sin pagar (el CSV sigue gratis). |
| Voz de entrenador en secuencias («descanso», «última ronda») | Muy pedido. Los pitidos siguen gratis y la voz es el extra. |
| Temas, colores e iconos de app | Personalización: 73 reseñas; no quita nada a nadie. |
| Estilos extra de widget | El widget básico sigue gratis. |
| Plantillas de entrenamiento listas (HIIT, Tabata, EMOM, pomodoro) | Ahorra tiempo; las secuencias propias siguen gratis. |

Precio, prueba y ficha: en `/replica-launch`. Es necesaria **Google Play Billing**, porque los bienes digitales en Play deben pasar por su sistema de facturación.

### 2.4 Problemas actuales que pueden hundir las valoraciones

1. Alarma que no suena tras un reinicio nocturno (A1) o después de viajar (A2).
2. Alarma perdida sin ningún aviso (A3).
3. Perder todos los datos por corrupción o por una restauración mal hecha (D1, D2).
4. Descartar sin querer en vez de posponer (A6).
5. Ahorro de batería del fabricante que «mata» la app, sin que el usuario sepa por qué.
6. App solo en español para un usuario de otro país.
7. Gestos ocultos (doble toque) que el usuario no descubre.

### 2.5 Qué nos diferencia de verdad

- **Todo en una:** alarmas + varios cronómetros con estadísticas + temporizadores + secuencias HIIT. Las apps de la muestra cubren una parte cada una y cobran por separado.
- **Honesta:** gratis completa, sin anuncios, sin cuenta, sin rastreo y con un Pro de pago único. Ninguna de las 7 apps de la muestra ofrece esto.
- **Transparente con la fiabilidad:** el comprobador de alarmas explica *por qué* podría no sonar y lo prueba con la app cerrada. Nadie del nicho lo hace. Solo se puede prometer cuando esté probado.

---

## 3. Tareas

Prioridad: **P0** bloquea todo lo demás · **P1** imprescindible para la versión · **P2** importante · **P3** si sobra tiempo.
Dificultad: **S** (horas) · **M** (1-3 días) · **L** (más de una semana).

### 3.1 Problemas técnicos pendientes

| ID | Tarea | Prioridad | Valor para el usuario | Dificultad | Dependencias | Terminada cuando… |
|---|---|---|---|---|---|---|
| T0 | **Protocolo de pruebas en móvil físico** (`docs/PRUEBAS_ALARMAS.md`): matriz de escenarios (app abierta, en segundo plano, cerrada y forzada; bloqueo; Doze; reinicio sin desbloquear; zona horaria; cambio de hora; No molestar; silencio; volumen 0; pantalla completa denegada; dos alarmas a la vez; posponer 3 veces + autoposponer; alarma única pospuesta) | **P0** | Saber si la promesa principal es cierta | S | Un móvil Samsung (el del autor); idealmente un segundo de otra marca | Existe el documento y hay una pasada completa en la 2.2 con resultados reales (dispositivo, Android, fecha, ✔/✘ y notas). Ningún resultado se rellena sin ejecutarlo. |
| T1 | **Alarmas tras reinicio sin desbloquear (A1):** `directBootAware`, `LOCKED_BOOT_COMPLETED` y copia del estado de alarmas en almacenamiento protegido por dispositivo | **P0** | La alarma suena aunque el móvil se reinicie de madrugada | M | T0 | En T0, «reiniciar → no desbloquear → la alarma suena» pasa en el Samsung. |
| T2 | **Zona horaria (A2):** recalcular la próxima alarma desde la hora y los días al recibir `TIMEZONE_CHANGED`/`TIME_SET` (nativo) y al abrir la app (JS) | **P0** | Suena a la hora local correcta al viajar | S | T0 | Prueba T0: cambiar la zona manualmente → la próxima alarma muestra y suena a la hora local correcta. |
| T3 | **Alarma perdida siempre avisada (A3):** notificación «La alarma de las X no sonó» en cualquier caso, no solo tras reiniciar | **P1** | Nunca hay un fallo silencioso | S | — | Simulación (adelantar la hora con la app forzada) → aparece el aviso. |
| T4 | **Bloqueo de activación al sonar (A4):** *wake lock* parcial en `AlarmService` y `setWakeMode` | **P1** | La subida progresiva y el autoposponer se cumplen con la pantalla apagada | S | T0 | Prueba T0 con pantalla completa denegada: el autoposponer ocurre a su hora. |
| T5 | **Datos a prueba de fallos (D1):** guardado con copia anterior (`cronos-v1` + `cronos-v1.prev`), validación al cargar, aviso visible si no se puede guardar y nunca sobrescribir un estado corrupto sin conservarlo | **P0** | Nunca se pierden los datos | M | — | Prueba manual: corromper `localStorage` → la app recupera la copia anterior y lo avisa; prueba unitaria del cargador. |
| T6 | **Restaurar con red de seguridad (D2):** validar la estructura completa, copia automática antes de restaurar y opción «deshacer restauración» | **P1** | Restaurar nunca deja la app rota | S | T5 | Restaurar un JSON incompleto o antiguo no rompe la interfaz y se puede deshacer. |
| T7 | **Pruebas automáticas mínimas:** separar la lógica pura de tiempo (próxima alarma, secuencias, acciones) en un módulo JS con pruebas (`node --test`) y pruebas JUnit de `Engine`, incluidos cambios de hora y zona; ejecutarlas en la CI | **P1** | Menos regresiones en cada versión | M | — | La CI falla si una prueba falla; los casos de T1, T2 y T3 están cubiertos. |
| T8 | **Sincronización con versión (A7):** el nativo ignora una foto del JS más antigua que su último cambio (`t` ya se envía) | **P2** | Evita alarmas dobles o posponer perdido en casos raros | S | T7 | Prueba unitaria que reproduce la carrera. |
| T9 | **Dos alarmas simultáneas (A8):** cola en `AlarmService` | **P3** | Ninguna alarma se pierde | S | T0 | Prueba T0 de dos alarmas a la misma hora. |
| T10 | **Registro de errores local:** guardar los últimos N errores (JS y nativo) en el móvil, con un botón «Copiar informe» en Ajustes. Nunca se envían solos. | **P2** | Poder diagnosticar fallos reales sin rastrear | S | — | Un error provocado aparece en el informe copiable. |
| T11 | **Medir la batería (P1)** y, si se confirma, pausar los temporizadores JS en segundo plano | **P2** | Menos consumo | S | — | Medición antes y después documentada con `batterystats`. |
| T12 | Quitar el código muerto de sincronización en la nube del build de Android (Q4) y poner al día `features.csv` (Q5) | **P3** | Claridad | S | — | Sin `claude.use` en la app; el CSV refleja la 2.2. |

### 3.2 Mejoras de experiencia de usuario y accesibilidad

| ID | Tarea | Prioridad | Valor | Dificultad | Dependencias | Terminada cuando… |
|---|---|---|---|---|---|---|
| X1 | **Comprobador de alarmas** (ampliar el panel actual): volumen de alarma del sistema, canal de notificación activo, app no restringida por el ahorro de Samsung (con instrucciones) y **botón «Probar alarma en 1 minuto»** para cerrar la app y comprobarlo | **P1** | Confianza: «sé que va a sonar» | M | T1, T2, T4 | En un móvil: con el volumen a 0, el comprobador lo marca; la prueba de 1 min suena con la app cerrada. |
| X2 | **Pantalla de alarma:** Posponer grande y principal, Descartar con deslizamiento o mantener pulsado | **P1** | Menos descartes sin querer | S | T0 | Prueba T0 y revisión con el usuario. |
| X3 | Pedir el permiso de notificaciones **en contexto** (primera alarma o temporizador), explicando para qué | **P2** | Más permisos concedidos | S | — | En una instalación limpia, el diálogo aparece al crear la primera alarma. |
| X4 | **Accesibilidad:** alternativa visible a todos los dobles toques, ruedas usables con TalkBack y prueba con fuente grande (200 %) | **P1** | App usable por más gente; Play lo valora | M | — | Pasada completa con TalkBack y fuente al 200 % documentada sin bloqueos. |
| X5 | Renombrar el canal de alarma y mostrar las horas nativas en 12/24 h según el sistema (A9, A10) | **P3** | Coherencia | S | — | Las notificaciones respetan el formato del móvil. |
| X6 | **Idioma inglés** (textos web + nativos) | **P1 para 2.4** | Mercado mayor | M | T7 (para no romper nada) | La app entera en inglés con el móvil en inglés; ningún texto en español suelto. |

### 3.3 Funcionalidades prioritarias (gratis)

| ID | Tarea | Prioridad | Valor | Dificultad | Dependencias | Terminada cuando… |
|---|---|---|---|---|---|---|
| F1 | **Avisos 3-2-1 en segundo plano** para temporizadores y secuencias (alarmas exactas previas al final) | **P1** | El HIIT funciona con el móvil bloqueado | M | T0, T7 | En un móvil bloqueado, una secuencia suena 3-2-1 en cada cambio. |
| F2 | **Widget de próxima alarma + reloj** | **P2** | Paridad con Samsung; 69 reseñas | M | T1, T2 | Se ve en el Samsung, se actualiza al crear o posponer y abre la app. |
| F3 | **Compartir e importar secuencias** con texto o enlace | **P2** | Entrenador → alumno; crecimiento | M | T6 (validación) | Exportar una secuencia en un móvil e importarla en otro funciona; una entrada mala no rompe nada. |

### 3.4 Funcionalidades premium (Cronos Pro, pago único)

| ID | Tarea | Prioridad | Valor | Dificultad | Dependencias | Terminada cuando… |
|---|---|---|---|---|---|---|
| M1 | **Google Play Billing** (pago único, restauración de compras, funciona sin conexión una vez comprado) | **P1 para 3.0** | Ingresos | L | G1-G6 (app en Play) | Compra y restauración probadas en la pista de pruebas interna con cuentas de prueba de Play. |
| M2 | Estadísticas avanzadas | P1 | Extra de valor | M | M1 | Vistas por semana, mes y año, y rachas. |
| M3 | Voz de entrenador en secuencias (TTS del sistema) | P2 | Extra de valor | M | F1, M1 | Se oye con la app cerrada en un móvil. |
| M4 | Temas y colores | P2 | Personalización | S | M1 | — |
| M5 | Plantillas de entrenamiento | P3 | Comodidad | S | F3, M1 | — |

**Regla de M1:** ninguna función gratuita actual pasa detrás del pago (ver 2.2).

### 3.5 Mejoras de seguridad

| ID | Tarea | Prioridad | Valor | Dificultad | Dependencias | Terminada cuando… |
|---|---|---|---|---|---|---|
| S1 | **Copia de seguridad de la clave de firma** (`.jks` + contraseña) fuera de GitHub, en dos sitios. **Sin cambiar la firma.** | **P0** | Que las actualizaciones nunca se rompan | S | — | El autor confirma que tiene dos copias y ha probado que se pueden leer. |
| S2 | Revisar permisos para Play: justificar o quitar `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` en el build de Play (el panel puede llevar a los ajustes de batería sin el diálogo directo); revisar el tipo de servicio en primer plano con la documentación vigente | **P1** | Aprobación en Play | S | T0 (comprobar que la alarma sigue sonando) | Manifiesto del build de Play revisado y alarmas que pasan T0. |
| S3 | Fijar las acciones de la CI por hash y separar los permisos de escritura al paso de publicación | **P3** | Cadena de compilación más segura | S | — | El workflow usa hashes. |
| S4 | Revisar los `innerHTML` uno por uno con texto procedente de copias importadas | **P2** | Una copia manipulada no ejecuta código | S | T6 | Lista revisada; prueba con una copia que lleva `<img onerror>` en un nombre. |

### 3.6 Preparación para Google Play

| ID | Tarea | Prioridad | Valor | Dificultad | Dependencias | Terminada cuando… |
|---|---|---|---|---|---|---|
| G1 | **Dos variantes de compilación:** `github` (con actualizador, como ahora) y `play` (sin actualizador ni descarga de APK) | **P0 para Play** | Cumplir la política de Play | M | — | El AAB de Play no contiene `checkUpdate` ni enlaces a la APK; la APK de GitHub sigue igual. |
| G2 | **AAB firmado en la CI** (`bundleRelease`) para la variante de Play | P1 | Formato obligatorio | S | G1 | La CI genera el `.aab` como artefacto (sin subirlo solo). |
| G3 | **Firma en Play:** inscribirse en Play App Signing **con la clave actual** para que quienes instalaron la APK de GitHub puedan actualizar desde Play. Hay que decidirlo antes de la primera subida porque no se puede deshacer. | P1 | Continuidad para los usuarios actuales | S | S1 | Decisión documentada y aprobada por el autor antes de subir nada. |
| G4 | **Política de privacidad** pública (no se recoge ningún dato) y formulario de **Seguridad de los datos** | P1 | Obligatorio | S | — | URL publicada; formulario completado. |
| G5 | Declaraciones de permisos: `USE_EXACT_ALARM`, pantalla completa y tipo de servicio en primer plano (con vídeo de demostración) | P1 | Aprobación | S | S2, T0 | Declaraciones enviadas. |
| G6 | **Ficha:** textos en español e inglés, capturas, icono y clasificación de contenido. Sin nombrar a Samsung ni a otras apps. | P1 | Descargas | M | `/replica-brand`, `/replica-launch`, X6 | Ficha revisada con las reglas de copia de la tienda. |
| G7 | **Pruebas cerradas:** las cuentas personales nuevas deben pasar una prueba cerrada con un mínimo de testers durante un periodo antes de producción. **Comprobar los requisitos vigentes en la consola**: no se asumen. | P1 | Requisito para publicar | S (pero lleva semanas) | G1-G5 | Requisito cumplido según la consola. |

---

## 4. Plan de versiones

### v2.3 — «Que no falle» (fiabilidad)
**Objetivo:** que las alarmas y los datos sean fiables, con pruebas reales que lo demuestren. **No incluye funciones nuevas.**
- P0: T0, T1, T2, T5, S1.
- P1: T3, T4, T6, X1 (comprobador + «Probar alarma en 1 minuto»), X2 (Posponer principal).
- P3: T12.
- **Criterio de salida:** la matriz T0 pasa entera en el Samsung del autor (resultados documentados), hay pruebas automáticas de T5 y no hay ningún hallazgo Crítico abierto. Si algo de T0 falla, la 2.3 no sale hasta corregirlo.

### v2.4 — «Lista para Google Play»
**Objetivo:** cumplir Play y abrir el mercado.
- G1, G2, G4, G5, S2, T7 (pruebas en la CI), X3, X4 (accesibilidad), X6 (inglés), F1 (3-2-1 en segundo plano), T8, T10, T11.
- Decisión G3 (firma en Play) aprobada por el autor.
- Inicio de G7 (pruebas cerradas) con esta versión.
- **Criterio de salida:** AAB de Play compilado por la CI, pruebas cerradas en marcha, T0 repetido en esta versión, pasada de TalkBack y fuente grande documentada.

### v3.0 — «Cronos Pro»
**Objetivo:** primera versión en producción en Play con Pro de pago único.
- M1 (Billing), M2 (estadísticas avanzadas), M4 (temas), F2 (widget de próxima alarma, gratis), F3 (compartir secuencias, gratis).
- Después, en 3.x: M3 (voz), M5 (plantillas), T9.
- **Criterio de salida:** compra y restauración probadas en la pista interna, todo lo gratis de la 2.x sigue gratis, G6 y G7 completados y la ficha sin el nombre del original.

---

## 5. Qué NO se hará (y por qué)

- Anuncios, suscripción obligatoria o límites de uso: son el dolor nº 1 de la muestra.
- Mover a Pro algo que hoy es gratis.
- Alarma por GPS, tiempo meteorológico, mapa o nube con cuenta: la evidencia es escasa o rompe la promesa de privacidad y de «sin cuenta».
- Cambiar la firma de la app.
- Publicar una versión sin pasar su criterio de salida.
