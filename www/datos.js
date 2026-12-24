/* Cronos: comprobación de los datos guardados y de las copias de seguridad.
   Todo lo que entra en la app (almacenamiento, copia o sincronización) pasa por limpiar():
   cada campo conocido sale con su tipo y dentro de sus límites, o no sale.
   Sin DOM ni estado, para poder probarlo suelto (tests/datos.test.js). */
(function (raiz) {
  'use strict';
  const TS_MAX = 4102444800000; /* 1-1-2100 */
  const DUR_MAX = 3.2e10;       /* algo más de un año */
  const COLOR = '#2f6fe4';
  const RELEASES = 'https://github.com/JOG-smr/cronos/releases/';

  const esObj = o => !!o && typeof o === 'object' && !Array.isArray(o);
  const tiene = (o, k) => Object.prototype.hasOwnProperty.call(o, k);
  const nuevoId = () => Date.now().toString(36) + Math.random().toString(36).slice(2, 8);

  /* número dentro de [min, max]; si no lo es, el valor por defecto */
  function num(v, min, max, def) {
    const n = typeof v === 'number' ? v : typeof v === 'string' && v.trim() ? Number(v) : NaN;
    return Number.isFinite(n) ? Math.min(max, Math.max(min, n)) : def;
  }
  const ent = (v, min, max, def) => { const n = num(v, min, max, def); return typeof n === 'number' ? Math.round(n) : n; };
  const txt = (v, max, def) => typeof v === 'string' ? v.slice(0, max) : typeof v === 'number' ? String(v) : def;
  const color = v => typeof v === 'string' && /^#([0-9a-f]{3}|[0-9a-f]{6})$/i.test(v) ? v : COLOR;
  /* solo sonidos elegidos en el propio móvil: nunca una dirección de internet */
  const sonido = v => typeof v === 'string' && /^content:\/\//i.test(v) ? v.slice(0, 2000) : '';
  const urlOk = u => typeof u === 'string' && u.startsWith(RELEASES) && !/\.\.|\\|%2e/i.test(u);
  function zona(tz) {
    if (typeof tz !== 'string' || !/^[\w+\-/]{1,64}$/.test(tz)) return false;
    try { new Intl.DateTimeFormat('en-US', { timeZone: tz }); return true; } catch (e) { return false; }
  }

  /* o tiene la clave k: escribe en s el valor corregido; si no la tiene, no la inventa */
  const si = (s, o, k, f) => { if (tiene(o, k)) { const v = f(o[k]); if (v !== undefined) s[k] = v; } };
  const instante = v => v == null ? null : num(v, 0, TS_MAX, null);
  const suena = (s, o) => { si(s, o, 'sound', sonido); if (tiene(o, 'soundName')) s.soundName = s.sound ? txt(o.soundName, 200, '') : ''; };

  function cronometro(o, s) {
    s.color = color(o.color);
    s.base = num(o.base, -1e13, 1e13, 0);
    s.ses = (Array.isArray(o.ses) ? o.ses : []).filter(Array.isArray)
      .map(x => [num(x[0], 0, TS_MAX, NaN), num(x[1], 0, TS_MAX, NaN)]).filter(x => x[1] >= x[0]);
    s.run = instante(o.run);
    si(s, o, 'goal', v => num(v, 0, DUR_MAX, 0));
    si(s, o, 'adj', v => (Array.isArray(v) ? v : []).filter(Array.isArray)
      .map(x => [num(x[0], 0, TS_MAX, NaN), num(x[1], -1e13, 1e13, NaN)]).filter(x => x[0] >= 0 && Number.isFinite(x[1])));
    si(s, o, 'laps', v => (Array.isArray(v) ? v : []).filter(esObj).slice(-300)
      .map(x => ({ d: num(x.d, 0, 1e13, 0), at: num(x.at, 0, 1e13, 0), ts: num(x.ts, 0, TS_MAX, 0) })));
    si(s, o, 'lapBase', v => num(v, 0, 1e13, 0));
    si(s, o, 'np', v => !!v);
    return s;
  }
  function temporizador(o, s) {
    const dur = num(o.dur, 1000, DUR_MAX, NaN);
    if (!(num(o.dur, -Infinity, Infinity, 0) > 0)) return null;
    s.color = color(o.color); s.dur = dur; s.rep = !!o.rep;
    s.end = instante(o.end); s.done = instante(o.done);
    s.left = o.left == null ? null : num(o.left, 0, DUR_MAX, null);
    si(s, o, 'quick', v => !!v);
    suena(s, o);
    return s;
  }
  function secuencia(o, s) {
    const pasos = (Array.isArray(o.steps) ? o.steps : []).filter(x => esObj(x) && num(x.dur, 0, DUR_MAX, 0) > 0).slice(0, 500)
      .map((x, i) => ({ name: txt(x.name, 200, 'Paso ' + (i + 1)), dur: num(x.dur, 1000, DUR_MAX, 1000) }));
    if (!pasos.length) return null;
    s.color = color(o.color); s.steps = pasos;
    s.rounds = ent(o.rounds, 0, 99999, 1);
    s.si = ent(o.si, 0, pasos.length - 1, 0); s.ri = ent(o.ri, 0, 1e9, 0);
    s.end = instante(o.end); s.done = instante(o.done);
    s.left = o.left == null ? null : num(o.left, 0, DUR_MAX, null);
    suena(s, o);
    return s;
  }
  function fechaOk(f) {
    const m = typeof f === 'string' && /^(\d{4})-(\d{2})-(\d{2})$/.exec(f); if (!m) return '';
    const d = new Date(+m[1], m[2] - 1, +m[3]);
    return d.getMonth() === m[2] - 1 && d.getDate() === +m[3] ? f : '';
  }
  function alarma(o, s) {
    const h = ent(o.h, -1, 24, -1), m = ent(o.m, -1, 60, -1);
    if (h < 0 || h > 23 || m < 0 || m > 59) return null;
    s.color = color(o.color); s.h = h; s.m = m; s.on = !!o.on;
    s.days = [...new Set((Array.isArray(o.days) ? o.days : []).filter(x => Number.isInteger(x) && x >= 0 && x <= 6))];
    s.date = fechaOk(o.date);
    si(s, o, 'vib', v => v !== false);
    si(s, o, 'vol', v => ent(v, 10, 100, undefined));
    si(s, o, 'cresc', v => v == null ? undefined : !!v);
    if (esObj(o.sn)) s.sn = { on: !!o.sn.on, min: ent(o.sn.min, 1, 120, 5), max: ent(o.sn.max, 0, 99, 3) };
    ['at', 'snz'].forEach(k => si(s, o, k, instante));
    ['skip', 'firedAt'].forEach(k => si(s, o, k, v => num(v, 0, TS_MAX, 0)));
    si(s, o, 'snoozeN', v => ent(v, 0, 1000, 0));
    suena(s, o);
    return s;
  }
  function ciudad(o, s) { if (!zona(o.tz)) return null; s.tz = o.tz; return s; }

  const LISTAS = { timers: [cronometro, 'Cronómetro'], cd: [temporizador, 'Temporizador'], seq: [secuencia, 'Secuencia'], alarms: [alarma, ''], cities: [ciudad, 'Ciudad'] };
  const AJUSTES = {
    excl: v => !!v, snd: v => !!v, vib: v => !!v, keep: v => !!v, cresc: v => !!v, cs: v => !!v, b321: v => !!v, lock: v => !!v,
    view: v => v === 'total' ? 'total' : 'today',
    tab: v => ['c', 't', 'a', 'w'].includes(v) ? v : 'c',
    hf: v => v === '24' || v === '12' ? v : '',
    alert: v => ['both', 'snd', 'vib'].includes(v) ? v : undefined,
    vol: v => ent(v, 10, 100, undefined), vibPct: v => ent(v, 5, 100, undefined),
    ringMin: v => ent(v, 1, 10, undefined), qdur: v => num(v, 1000, 86399000, undefined)
  };
  /* cosas de este dispositivo: no se aceptan de una copia */
  const PROPIOS = {
    v: v => num(v, 0, TS_MAX, 0),
    tz: v => zona(v) ? v : undefined,
    updLatest: v => typeof v === 'string' && /^\d+(\.\d+){0,2}$/.test(v) ? v : '',
    updHide: v => typeof v === 'string' && /^\d+(\.\d+){0,2}$/.test(v) ? v : '',
    updUrl: v => urlOk(v) ? v : '',
    updChecked: v => { const n = num(v, 0, TS_MAX, 0); return n > Date.now() ? 0 : n; },
    askedNotif: v => !!v, demoHide: v => !!v
  };

  /* Devuelve {datos, descartados} o null si aquello no es un estado de Cronos.
     copia=true (archivo elegido por el usuario): además se ignora todo campo desconocido o propio del dispositivo.
     copia=false (datos de esta app): los campos desconocidos se conservan, por si los guardó otra versión. */
  function limpiar(d, copia) {
    if (!esObj(d) || (copia && !Array.isArray(d.timers))) return null;
    const datos = {}; let descartados = 0;
    const resto = (o, s) => { if (!copia) Object.keys(o).forEach(k => { if (k !== '__proto__' && !tiene(s, k) && !CONOCIDOS.has(k)) s[k] = o[k]; }); };
    Object.keys(LISTAS).forEach(k => {
      const [f, nombre] = LISTAS[k], ids = new Set();
      if (d[k] != null && !Array.isArray(d[k])) descartados++;
      datos[k] = [];
      (Array.isArray(d[k]) ? d[k] : []).forEach(o => {
        const id = esObj(o) && typeof o.id === 'string' && /^[\w-]{1,64}$/.test(o.id) && !ids.has(o.id) ? o.id : nuevoId();
        const s = esObj(o) ? f(o, { id, name: txt(o.name, 200, nombre) }) : null;
        if (!s) { descartados++; return; }
        ids.add(id); resto(o, s); datos[k].push(s);
      });
    });
    Object.keys(AJUSTES).forEach(k => si(datos, d, k, AJUSTES[k]));
    suena(datos, d);
    if (Array.isArray(d.log)) datos.log = d.log.filter(x => esObj(x) && (x.k === 't' || x.k === 'g')).slice(-2000)
      .map(x => ({ ts: num(x.ts, 0, TS_MAX, 0), k: x.k, id: txt(x.id, 64, ''), name: txt(x.name, 200, '') }));
    if (!copia) { Object.keys(PROPIOS).forEach(k => si(datos, d, k, PROPIOS[k])); resto(d, datos); }
    return { datos, descartados };
  }
  /* campos que ya se comprueban: si salieron mal no se recuperan del original */
  const CONOCIDOS = new Set(['id', 'name', 'color', 'base', 'ses', 'run', 'goal', 'adj', 'laps', 'lapBase', 'np', 'dur', 'rep', 'end', 'done', 'left', 'quick',
    'steps', 'rounds', 'si', 'ri', 'h', 'm', 'on', 'days', 'date', 'sn', 'at', 'snz', 'skip', 'firedAt', 'snoozeN', 'tz', 'sound', 'soundName', 'log',
    ...Object.keys(LISTAS), ...Object.keys(AJUSTES), ...Object.keys(PROPIOS)]);

  /* Ponerse al día tras mucho tiempo: salta de golpe las repeticiones que no van a dejar rastro
     (el registro guarda 2.000) para que el bucle que viene después sea siempre corto. */
  function saltarCiclos(t, ts) {
    if (!t.end || t.end > ts) return;
    const n = Math.floor((ts - t.end) / t.dur) - 2000;
    if (n > 0) t.end += n * t.dur;
  }
  function saltarRondas(g, ts) {
    if (!g.end || g.end > ts) return;
    const total = g.steps.reduce((a, s) => a + s.dur, 0);
    let n = Math.floor((ts - g.end) / total) - 1;
    if (g.rounds) n = Math.min(n, g.rounds - (g.ri || 0) - 1);
    if (n > 0) { g.end += n * total; g.ri = (g.ri || 0) + n; }
  }

  /* ---- Horario de los despertadores: misma regla que Horario.java; si cambia una, cambia la otra ---- */
  /* próxima vez que suena después de «desde» (null si ya no va a sonar) */
  function proxima(a, desde) {
    if (a.days && a.days.length) {
      const d = new Date(desde); d.setHours(a.h, a.m, 0, 0);
      for (let i = 0; i < 22; i++) {
        const t = d.getTime(); if (t > desde && a.days.includes(d.getDay()) && t > (a.skip || 0)) return t;
        d.setDate(d.getDate() + 1); d.setHours(a.h, a.m, 0, 0);
      }
      return null;
    }
    if (a.date) { const t = conFecha(a); return t > desde ? t : null; }
    const d = new Date(desde); d.setHours(a.h, a.m, 0, 0);
    if (d.getTime() <= desde) { d.setDate(d.getDate() + 1); d.setHours(a.h, a.m, 0, 0); }
    return d.getTime();
  }
  function conFecha(a) { const [y, mo, d] = a.date.split('-').map(Number); return new Date(y, mo - 1, d, a.h, a.m, 0, 0).getTime(); }
  /* cuándo toca tras cambiar la zona o el reloj; con fecha concreta puede quedar en el pasado */
  function reprogramar(a, ahora) {
    if (a.days && a.days.length) {
      const t = proxima(a, ahora);
      return t && Math.abs(t - (a.firedAt || 0)) < 60000 ? proxima(a, t) : t;
    }
    return a.date ? conFecha(a) : proxima(a, ahora);
  }
  /* el mismo día y hora de reloj que «ts» tenía en la zona «tz», ahora en la zona del dispositivo */
  function mismaHora(ts, tz) {
    try {
      const p = {}; new Intl.DateTimeFormat('en-US', { timeZone: tz, hourCycle: 'h23', year: 'numeric', month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit', second: '2-digit' })
        .formatToParts(new Date(ts)).forEach(x => { p[x.type] = +x.value; });
      return new Date(p.year, p.month - 1, p.day, p.hour % 24, p.minute, p.second).getTime();
    } catch (e) { return ts; }
  }

  const api = { limpiar, urlOk, saltarCiclos, saltarRondas, proxima, reprogramar, mismaHora };
  if (typeof module !== 'undefined' && module.exports) module.exports = api; else raiz.CronosDatos = api;
})(typeof self !== 'undefined' ? self : this);
