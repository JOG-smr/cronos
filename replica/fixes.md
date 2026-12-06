# Cronos — qué arreglar y cómo venderlo

Fecha: 2026-12-06 · Herramienta: `reviews.py` + lectura a mano · Datos: [reviews.csv](reviews.csv), ranking completo en [feedback.md](feedback.md)

## Muestra (léela antes que nada)

- **1252 reseñas de 4 fuentes**: App Store EE. UU. (656), App Store España (446), Hacker News (133), Google Play (20).
- **Del Reloj de Samsung solo hay 20 reseñas** (Google Play España, lo que muestra la ficha sin desplegar). Es poco: sirve para ilustrar, no para medir.
- El grueso son reseñas de **apps del nicho de Cronos** en App Store (Samsung Reloj no existe en iOS):

| App | Reseñas | Tipo |
|---|---|---|
| Alarm Clock for Me - Wake Up! | 200 | despertador |
| Seconds Interval Timer | 200 | HIIT / intervalos |
| Timer+ Countdown & Stopwatch | 198 | multitemporizador |
| Interval Timer · HIIT Timer | 183 | HIIT / intervalos |
| ATracker Time Tracker & Hours | 135 | registro de tiempo |
| MultiTimer: Multiple timers | 127 | multitemporizador |
| Multi-Stopwatch: Lap Timer | 59 | multicronómetro |

- Las reseñas de 1–2★ pesan más (por diseño de la herramienta), así que esto mide **dolor**, no satisfacción media.
- Algunos temas automáticos son ruidosos (p. ej. «rutinas» engloba frases como *set an alarm*). Donde lo he visto, lo indico.

---

## 1. Lo que odian (quejas sobre lo que las apps hacen)

| # | Problema | Reseñas | Fuentes | Citas |
|---|---|---|---|---|
| 1 | **Muro de pago tras el primer uso / suscripción.** Instalas «gratis», haces un entreno y te bloquea. | 140 en el tema + **41 más** que leí a mano (la mayoría de *Interval Timer HIIT*) ≈ **181** | 4 | «Only lets you do one workout, then requires you to buy the “pro” version. Disgusting.» — [App Store US, Interval Timer](https://apps.apple.com/us/app/id1124297113?see-all=reviews) · «Si no pagas solo la puedes usar 1 vez» — [App Store ES, Interval Timer](https://apps.apple.com/es/app/id1124297113?see-all=reviews) |
| 2 | **Anuncios invasivos**, incluso a pantalla completa en mitad del entreno o al poner la alarma. | 92 | 3 | «Adds that completely cover the screen, and doesn’t allow using the app.» — [App Store US, Alarm Clock for Me](https://apps.apple.com/us/app/id749124884?see-all=reviews) · «Shuts off in sauna to give me an add.» — [App Store US, Timer+](https://apps.apple.com/us/app/id391564049?see-all=reviews) |
| 3 | **Actualizaciones que empeoran la app** (quitan funciones, cambian lo que funcionaba). | 87 | 4 | «Las últimas actualizaciones eliminaron la opción de elegir cuanto postergar directamente en la notificación de alarma» — [Google Play, Reloj Samsung](https://play.google.com/store/apps/details?id=com.sec.android.app.clockpackage&hl=es&gl=ES) · «Used to be great.» — [App Store US, Alarm Clock for Me](https://apps.apple.com/us/app/id749124884?see-all=reviews) |
| 4 | **Fallos y cierres.** | 70 | 4 | «Crashes a lot.» — [App Store US, Multi-Stopwatch](https://apps.apple.com/us/app/id933638040?see-all=reviews) |
| 5 | **Sincronización entre dispositivos que falla.** | 40 | 4 | «Often does not sync.» — [App Store US, Seconds](https://apps.apple.com/us/app/id475816966?see-all=reviews) |
| 6 | **La alarma no suena** (o solo con la app abierta). El fallo más grave aunque no el más numeroso. | 25 en el tema + ~6 leídas a mano | 4 | «la alarma estaba bien hasta que varias veces las alarmas que he puesto no han sonado, después cuando veo mi celular y veo las notificaciones dice alarma perdida» — [Google Play, Reloj Samsung](https://play.google.com/store/apps/details?id=com.sec.android.app.clockpackage&hl=es&gl=ES) · «Doesn’t ring unless the app is open. Useless for me.» — [App Store US, Timer+](https://apps.apple.com/us/app/id391564049?see-all=reviews) |
| 7 | **Ventanas pidiendo reseña** una y otra vez. | 5 (leídas a mano) · **fino** | 1 | «Everytime I use the stopwatch it asks me everytime to write a review.» — [App Store US, Multi-Stopwatch](https://apps.apple.com/us/app/id933638040?see-all=reviews) |
| 8 | **Permisos y rastreo excesivos para una app simple.** | 52 (tema ruidoso: muchas menciones neutras en HN) | 3 | «Major violation of privacy for a simple stopwatch.» — [App Store US, Timer+](https://apps.apple.com/us/app/id391564049?see-all=reviews) |

## 2. Lo que falta (funciones que piden por nombre)

| # | Petición | Reseñas | Fuentes | Citas |
|---|---|---|---|---|
| 1 | **Sonidos y avisos**: música propia, volumen fiable, aviso sonoro al acabar cada intervalo y en los últimos segundos. | 132 | 4 | «Debería de avisar cuando quedan 3 sg en el ultimo ejercicio del entreno» — [App Store ES, Interval Timer](https://apps.apple.com/es/app/id1124297113?see-all=reviews) · «ojalá permitiera utilizar YT music para sonido de alarma» — [Google Play, Reloj Samsung](https://play.google.com/store/apps/details?id=com.sec.android.app.clockpackage&hl=es&gl=ES) |
| 2 | **Widgets** (y relojes inteligentes; en iOS es sobre todo Apple Watch). | 69 | 4 | «podrian añadir segundos al reloj que ya era hora» (widget) — [Google Play, Reloj Samsung](https://play.google.com/store/apps/details?id=com.sec.android.app.clockpackage&hl=es&gl=ES) |
| 3 | **Personalización** (temas, nombres, colores) y configuración de entrenos más fácil. | 73 | 3 | «Setting up a workout for the first time is a bit confusing and not super intuitive.» — [App Store US, Interval Timer](https://apps.apple.com/us/app/id1124297113?see-all=reviews) |
| 4 | **Estadísticas y exportar** sin pagar. | 38 | 3 | «You can’t export without Pro, you can’t adjust the time unless you have pro.» — [App Store US, Multi-Stopwatch](https://apps.apple.com/us/app/id933638040?see-all=reviews) |
| 5 | **Compartir / importar entrenos** (entrenador → alumno). | 27 | 3 | «Impossible to import timers from web to mobile.» — [App Store US, Seconds](https://apps.apple.com/us/app/id475816966?see-all=reviews) |
| 6 | **Varios cronómetros a la vez, sin límite.** | 32 | 3 | «Latest update makes it so you have to pay to have multiple stopwatches what a waste» — [App Store US, Multi-Stopwatch](https://apps.apple.com/us/app/id933638040?see-all=reviews) |
| 7 | **Que funcione en segundo plano / pantalla bloqueada.** | 27 | 3 | «Useless. Didn’t go off until I unlocked my phone» — [App Store US, Alarm Clock for Me](https://apps.apple.com/us/app/id749124884?see-all=reviews) |
| 8 | **Alarma por GPS** (despertar cerca del destino). | 1 · **fino** | 1 | «me gustaría poder definir una alarma para que me suene cuando este a x cantidad de Km de mi destino» — [Google Play, Reloj Samsung](https://play.google.com/store/apps/details?id=com.sec.android.app.clockpackage&hl=es&gl=ES) |

## 3. Lo que nadie resuelve (trabajos y grupos ignorados → posicionamiento)

1. **«Quiero una herramienta de tiempo honrada»**: gente que solo necesita un temporizador y se siente engañada por el modelo «gratis → muro». Es el tema nº 1 de lejos (≈181 + 92 de anuncios). Nadie del nicho ofrece *todo lo básico gratis, sin anuncios, y un extra de pago único*.
2. **«Uso tres apps para medir mi tiempo»**: despertador + HIIT + multicronómetro + registro de horas. Cada app de la muestra cubre una parte y cobra por separado; Cronos ya junta las cuatro. Evidencia **indirecta** (es una deducción de que las 7 apps son de nichos distintos con quejas parecidas), no lo dicen literalmente.
3. **Entrenadores y deportistas que comparten sesiones**: piden importar/compartir entrenos (27 reseñas, 3 fuentes). Grupo pequeño pero que paga.

---

## 4. Plan de mejoras (evidencia × lo barato que es)

Cronos ya tiene a su favor: multicronómetros sin límite, secuencias de intervalos, historial, exportar CSV y copia de seguridad, sin anuncios ni cuenta.

| # | Qué hacer | Tamaño | Skill | Evidencia |
|---|---|---|---|---|
| 1 | **Compromiso escrito «gratis de verdad»**: todo lo básico gratis para siempre (cronómetros, temporizadores, alarmas, secuencias, exportar). Nada de muros tras X usos. El precio concreto, en `/replica-launch`. | S | replica-launch | Muro de pago ≈181 · 4 fuentes |
| 2 | **Sin anuncios y sin pedir reseña con ventanas**; como mucho una línea discreta en Ajustes. | S | replica-build | Anuncios 92 · 3 fuentes; ventanas 5 (fino) |
| 3 | **Comprobador de alarma**: pantalla que revisa permisos (alarmas exactas, notificaciones, pantalla completa, optimización de batería, volumen de alarma) y hace una prueba de 10 s con la app cerrada. Y probarlo en un móvil real. | M | replica-build + replica-test | Alarma no suena 25+~6 · 4 fuentes |
| 4 | **Avisos en secuencias con la app cerrada**: los pitidos 3-2-1 ya existen con la app abierta; falta que suenen también en segundo plano (nativo) y una opción de voz («descanso», «último»). | M | replica-build | Sonidos y avisos 132 · 4 fuentes |
| 5 | **Widgets de próxima alarma y de reloj** (con segundos opcional). | M | replica-build | Widgets 69 · 4 fuentes (parte es Apple Watch) |
| 6 | **Compartir/importar secuencias** con un enlace o texto copiable. | M | replica-build | Compartir/importar 27 · 3 fuentes |
| 7 | **Estadísticas** de tiempo por cronómetro (día/semana/mes). Candidata a extra **Pro de pago único**, junto con temas. | M | replica-build | Estadísticas 38 · 3 fuentes |

## 5. El ángulo (tres opciones)

**A. Honesta**
> Para quien descargó un temporizador «gratis» y a los dos días le pidió suscripción, **Cronos** hace todo lo básico gratis, sin anuncios y sin cuenta, y lo extra se paga una vez.
> Evidencia: muro de pago/suscripción ≈181 reseñas en 4 fuentes + anuncios 92 en 3.

**B. Fiable**
> Para quien llegó tarde porque la alarma «no sonó», **Cronos** te comprueba en un minuto que la alarma sonará con el móvil bloqueado y la app cerrada.
> Evidencia: alarma no suena 25 + ~6 en 4 fuentes, incluidas reseñas del Reloj de Samsung. Ojo: es una promesa fuerte; solo vale cuando el punto 3 esté probado en móviles reales.

**C. Todo en una**
> Para quien usa una app para despertarse, otra para el HIIT y otra para medir horas, **Cronos** junta alarmas, intervalos y varios cronómetros en una sola app.
> Evidencia: indirecta; quejas parecidas repartidas en 7 apps de nichos distintos; multicronómetro 32 en 3 fuentes.

### Recomendación: **A (Honesta)**, con B como prueba de calidad

Es el dolor más repetido con mucha diferencia, se cumple desde el primer día (Cronos ya no tiene anuncios ni muros) y encaja con un modelo de ingresos sencillo: **app gratis completa + «Cronos Pro» de pago único** (estadísticas, temas, widgets extra). B se usa como argumento secundario cuando el comprobador de alarma esté probado. C sirve para la descripción larga de la ficha.

En la ficha y los anuncios **no se nombra** al Reloj de Samsung ni a las apps de la muestra. Las citas de este documento son investigación, **no testimonios**: no van en la web ni en la tienda.

Siguiente paso: `/replica-brand` (nombre, voz y colores a partir del ángulo A), luego `/replica-launch` (precio y ficha de Google Play).
