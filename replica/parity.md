# Paridad de Cronos con el Reloj de Samsung

Fecha: 2026-12-06 · Herramienta: replica-diff (`parity.py`)

## Puntuación

| | Antes | Ahora |
|---|---|---|
| Funciones (ponderadas) | 39,8 | **92,5** |
| Imprescindibles hechas | 7 de 20 | 18 de 20 |
| Diseño (layout) | sin medir | sin medir |

El diseño no se ha comparado: no hay capturas del Reloj de Samsung en `replica/screens/`. Para medirlo, haz capturas de las cuatro pestañas en el móvil (misma resolución en las dos apps) y pásalas por `imgdiff.py`.

**Veredicto: todavía no se puede publicar como «igual que Samsung».** Las dos imprescindibles que faltan son el despertador nativo (sonar con la app cerrada y pantalla completa sobre el bloqueo). El código está escrito, pero no se ha compilado ni probado en un móvil.

## Qué se ha hecho
- **Pestaña Alarma:** selector de hora con ruedas, días de la semana o fecha concreta, nombre, sonido por alarma (Android), vibración, posponer (intervalo y número de veces), interruptor, cabecera «Alarma en X h Y min», aviso «sonará dentro de…», saltar solo la próxima, duplicar, eliminar con deshacer, activar o desactivar todas.
- **Motor nativo:** las alarmas pasan por `Engine` (tipo `a`) con `setAlarmClock`, se reprograman solas al sonar, posponen y descartan desde la notificación o la pantalla completa, se posponen solas si nadie las para, y avisan si se perdieron con el móvil apagado.
- **Pestaña Reloj mundial:** buscador de ciudades en español (más todas las zonas IANA), hora local, diferencia horaria, hoy/mañana/ayer, conversor de hora con deslizador, subir/bajar/eliminar.
- **Cronómetro:** centésimas opcionales (menú ⋮) y copiar vueltas.
- **General:** cuatro pestañas como en Samsung y formato de 12 o 24 horas según el móvil.

## Lo que falta, en orden
1. **[imprescindible]** Probar en un móvil: alarma con la app cerrada, con el móvil bloqueado y tras reiniciar.
2. **[imprescindible]** Probar en un móvil: pantalla completa con Descartar y Posponer.
3. [conviene] Volumen y subida progresiva por alarma (ahora son generales).
4. [conviene] Widget de la próxima alarma y de reloj.
5. [opcional] Anillo de progreso en temporizadores y mapa en el reloj mundial.

## Diferencias de comportamiento
| Flujo | Samsung | Cronos | Decisión |
|---|---|---|---|
| Crear alarma | + → ruedas → Guardar | + → ruedas → Guardar, o un toque en 7:00/7:30/8:00 si no hay ninguna | se queda (menos toques) |
| Saltar una alarma | apagarla y volver a encenderla | «Saltar la próxima» | se queda (mejor) |
| Cronómetros | uno solo | varios a la vez, con objetivos y estadísticas | se queda (mejor) |
| Temporizadores | uno a la vez con presets | varios a la vez y secuencias | se queda (mejor) |
| Tiempo en el reloj mundial | sí | no (necesita una API de pago) | fuera de alcance |

## Matriz completa
Ver `features.csv` y `parity-score.md`.
