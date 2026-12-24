/* Pruebas de www/datos.js. En la terminal: node tests/datos.test.js · En el navegador: tests/datos.html */
(function (raiz) {
  const D = typeof require !== 'undefined' ? require('../www/datos.js') : raiz.CronosDatos;
  const res = [];
  const prueba = (n, f) => { try { f(); res.push([true, n]); } catch (e) { res.push([false, n + ': ' + e.message]); } };
  const orden = o => Array.isArray(o) ? o.map(orden) : o && typeof o === 'object' ? Object.keys(o).sort().reduce((a, k) => (a[k] = orden(o[k]), a), {}) : o;
  const igual = (a, b) => { const x = JSON.stringify(orden(a)), y = JSON.stringify(orden(b)); if (x !== y) throw new Error('\n  sale ' + x + '\n  debe ' + y); };
  const T = 1766500000000, IMG = '<img src=x onerror=alert(1)>';
  const normal = () => ({
    timers: [{ id: 'a1', name: 'Estudio <b>', color: '#e8402a', base: 5000, ses: [[T, T + 60000]], run: T, goal: 3600000, adj: [[T, -10000]], laps: [{ d: 10, at: 20, ts: T }], lapBase: 20, np: false }],
    cd: [{ id: 'b1', name: 'Té', dur: 300000, left: null, end: T, done: null, rep: true, color: '#1f9d6b', quick: true, sound: 'content://media/1', soundName: 'Tono' }],
    seq: [{ id: 'c1', name: 'HIIT', steps: [{ name: 'Uno', dur: 30000 }, { name: 'Dos', dur: 15000 }], rounds: 0, color: '#2f6fe4', si: 1, ri: 4, end: null, left: 5000, done: null }],
    alarms: [{ id: 'd1', color: '#2f6fe4', h: 7, m: 30, days: [1, 5, 0], date: '', name: '', sound: '', soundName: '', vib: false, vol: 70, cresc: true, sn: { on: true, min: 5, max: 0 }, on: true, skip: 0, at: T, snz: null, snoozeN: 0, firedAt: T }],
    cities: [{ id: 'e1', tz: 'Asia/Tokyo', name: 'Tokio' }],
    excl: true, view: 'total', tab: 'a', hf: '24', snd: true, vib: false, keep: false, cresc: true, cs: true, b321: true, lock: false, vol: 85, vibPct: 40, ringMin: 5, qdur: 60000,
    sound: 'content://x', soundName: 'Campana', log: [{ ts: T, k: 't', id: 'b1', name: 'Té' }]
  });

  prueba('una copia correcta entra igual que salió', () => { const r = D.limpiar(normal(), true); igual(r.datos, normal()); igual(r.descartados, 0); });
  prueba('los datos propios conservan todo, también lo desconocido', () => {
    const d = Object.assign(normal(), { v: T, updLatest: '2.2.6', updUrl: 'https://github.com/JOG-smr/cronos/releases/download/v2.2.6/cronos.apk', updChecked: T, askedNotif: true, tz: 'Europe/Madrid', futuro: { x: 1 } });
    d.timers[0].nuevo = 'z'; igual(D.limpiar(d).datos, d); });
  prueba('una copia no trae nada desconocido ni del dispositivo', () => {
    const d = Object.assign(normal(), { v: 9, updLatest: '99.0', updUrl: 'https://malo.example/x.apk', updChecked: 4e12, askedNotif: true, tz: 'Asia/Tokyo', futuro: 1 }); d.cd[0].otro = 1;
    igual(D.limpiar(d, true).datos, normal()); });
  prueba('lo que no es una copia se rechaza', () => [null, 5, 'x', [], {}, { timers: 3 }].forEach(x => igual(D.limpiar(x, true), null)));
  prueba('listas falsas con HTML quedan vacías', () => {
    const r = D.limpiar({ timers: [], cd: { length: IMG }, seq: IMG, alarms: 7 }, true); igual([r.datos.cd, r.datos.seq, r.datos.alarms, r.descartados], [[], [], [], 3]); });
  prueba('HTML en ajustes y campos numéricos no pasa', () => {
    const d = normal(); d.vol = IMG; d.vibPct = IMG; d.ringMin = IMG; d.hf = IMG; d.seq[0].rounds = IMG; d.alarms[0].vol = IMG; d.alarms[0].sn.min = IMG; d.timers[0].color = IMG; d.timers[0].id = IMG; d.cd[0].dur = IMG;
    const s = JSON.stringify(D.limpiar(d, true).datos); if (s.includes('onerror')) throw new Error(s); });
  prueba('el HTML dañado tampoco vuelve por la carga normal', () => { const d = normal(); d.vol = IMG; if (JSON.stringify(D.limpiar(d).datos).includes('onerror')) throw new Error('ha pasado'); });
  prueba('elementos nulos o rotos se descartan y se cuentan', () => {
    const r = D.limpiar({ timers: [null, 3], cd: [{ dur: 0, rep: true, end: 1 }, { dur: -5 }], seq: [{ steps: [] }, { steps: [null] }], alarms: [{ h: 25, m: 0 }, {}], cities: [{ tz: 'No/Existe' }] }, true);
    igual([r.datos.timers, r.datos.cd, r.datos.seq, r.datos.alarms, r.datos.cities, r.descartados], [[], [], [], [], [], 9]); });
  prueba('el paso actual nunca apunta fuera de la secuencia', () => { const d = normal(); d.seq[0].si = 99; igual(D.limpiar(d, true).datos.seq[0].si, 1); });
  prueba('identificadores repetidos se separan', () => { const d = normal(); d.timers.push(normal().timers[0]); const t = D.limpiar(d, true).datos.timers; if (t.length !== 2 || t[0].id === t[1].id) throw new Error('repetidos'); });
  prueba('fechas imposibles se quitan', () => { const d = normal(); d.alarms[0].date = '2026-02-31'; igual(D.limpiar(d, true).datos.alarms[0].date, ''); });
  prueba('sonidos de internet no entran', () => { const d = normal(); d.sound = 'https://malo.example/a.mp3'; const r = D.limpiar(d, true).datos; igual([r.sound, r.soundName], ['', '']); });
  prueba('__proto__ no contamina', () => { [true, false].forEach(c => { const r = D.limpiar(JSON.parse('{"timers":[],"__proto__":{"malo":1}}'), c).datos; if (r.malo || ({}).malo) throw new Error('contaminado'); }); });
  prueba('solo se aceptan descargas de este repositorio', () => {
    const ok = 'https://github.com/JOG-smr/cronos/releases/latest/download/cronos.apk'; igual(D.urlOk(ok), true);
    ['http://github.com/JOG-smr/cronos/releases/x', 'https://github.com.malo.example/JOG-smr/cronos/releases/x', 'https://github.com/JOG-smr/cronos/releases/../../../malo/x', 'https://github.com/JOG-smr/cronos/releases/%2e%2e/x', 'intent://x', '', null].forEach(u => { if (D.urlOk(u)) throw new Error(u); }); });
  prueba('un temporizador repetido atrasado años se pone al día sin bloquear', () => {
    const t = { dur: 1000, end: 1000 }; D.saltarCiclos(t, T + 500); const faltan = (T + 500 - t.end) / 1000; if (faltan < 0 || faltan > 2001 || t.end % 1000) throw new Error(faltan); });
  prueba('un temporizador poco atrasado no cambia', () => { const t = { dur: 60000, end: T - 90000 }; D.saltarCiclos(t, T); igual(t.end, T - 90000); });
  prueba('saltar rondas acaba igual que ir paso a paso', () => {
    const avanza = (g, ts) => { while (g.end && g.end <= ts) { if (++g.si >= g.steps.length) { g.si = 0; g.ri++; if (g.rounds && g.ri >= g.rounds) { g.done = g.end; g.end = null; g.ri = 0; return; } } g.end += g.steps[g.si].dur; } };
    [0, 1, 7, 5000].forEach(rounds => [0, 1, 2].forEach(paso => [0, 999, 6000, 12345678].forEach(dt => {
      const g = () => ({ steps: [{ dur: 1000 }, { dur: 2000 }, { dur: 3000 }], rounds, si: paso, ri: 0, end: T });
      const a = g(), b = g(); avanza(a, T + dt); D.saltarRondas(b, T + dt); avanza(b, T + dt); igual(b, a); }))); });

  const mal = res.filter(r => !r[0]).length;
  const texto = res.map(r => (r[0] ? 'BIEN  ' : 'FALLA ') + r[1]).join('\n') + '\n\n' + (res.length - mal) + ' de ' + res.length + ' pruebas bien';
  if (typeof process !== 'undefined' && process.exit) { console.log(texto); process.exit(mal ? 1 : 0); }
  else { document.title = mal ? 'FALLA' : 'BIEN'; document.body.innerHTML = '<pre></pre>'; document.body.firstChild.textContent = texto; }
})(typeof self !== 'undefined' ? self : this);
