/* Pruebas del horario de los despertadores (www/datos.js). node tests/horario.test.js · En el navegador: tests/horario.html
   Los mismos casos que HorarioTest.java. En Node se repiten en varias zonas; en el navegador, en la del equipo. */
(function (raiz) {
  const enNode = typeof require !== 'undefined';
  const D = enNode ? require('../www/datos.js') : raiz.CronosDatos;
  const res = [];
  const L = (y, mo, d, h, m) => new Date(y, mo - 1, d, h, m, 0, 0).getTime();
  const TODOS = [0, 1, 2, 3, 4, 5, 6];
  const pared = (ts, tz) => new Intl.DateTimeFormat('es-ES', { timeZone: tz, hourCycle: 'h23', dateStyle: 'short', timeStyle: 'medium' }).format(ts);
  function todas(zona) {
    const prueba = (n, f) => { try { f(); res.push([true, zona + ' · ' + n]); } catch (e) { res.push([false, zona + ' · ' + n + ': ' + e.message]); } };
    const igual = (a, b) => { if (a !== b) throw new Error('sale ' + (a && new Date(a)) + ', debe ' + (b && new Date(b))); };
    const ahora = L(2027, 1, 13, 22, 0);
    prueba('repetida: mañana a su hora local', () => igual(D.reprogramar({ h: 7, m: 0, days: TODOS }, ahora), L(2027, 1, 14, 7, 0)));
    prueba('solo los días marcados', () => igual(D.reprogramar({ h: 7, m: 0, days: [1, 2, 3, 4, 5] }, L(2027, 1, 15, 8, 0)), L(2027, 1, 18, 7, 0)));
    prueba('de una vez: hoy si aún no ha pasado, si no mañana', () => {
      igual(D.reprogramar({ h: 7, m: 0, days: [] }, ahora), L(2027, 1, 14, 7, 0)); igual(D.reprogramar({ h: 23, m: 0, days: [] }, ahora), L(2027, 1, 13, 23, 0)); });
    prueba('con fecha: conserva el día', () => igual(D.reprogramar({ h: 7, m: 30, days: [], date: '2027-02-01' }, ahora), L(2027, 2, 1, 7, 30)));
    prueba('la saltada sigue saltada', () => igual(D.reprogramar({ h: 7, m: 0, days: TODOS, skip: L(2027, 1, 14, 7, 0) }, ahora), L(2027, 1, 15, 7, 0)));
    prueba('no repite la que acaba de sonar', () => {
      const t = L(2027, 1, 13, 7, 0); igual(D.reprogramar({ h: 7, m: 0, days: TODOS, firedAt: t - 200 }, t - 150), L(2027, 1, 14, 7, 0));
      igual(D.reprogramar({ h: 7, m: 0, days: TODOS, firedAt: t }, L(2027, 1, 11, 12, 0)), L(2027, 1, 12, 7, 0)); });
    prueba('la noche del cambio de hora', () => [[3, 27], [3, 13], [10, 30], [11, 6]].forEach(([mo, d]) => igual(D.reprogramar({ h: 7, m: 0, days: TODOS }, L(2027, mo, d, 12, 0)), L(2027, mo, d + 1, 7, 0))));
    prueba('misma hora de reloj viniendo de otra zona', () => ['Europe/Madrid', 'America/New_York', 'Asia/Tokyo', 'Asia/Kathmandu', 'Pacific/Kiritimati'].forEach(tz => {
      const ts = Date.UTC(2027, 0, 14, 18, 30), aqui = Intl.DateTimeFormat().resolvedOptions().timeZone, r = D.mismaHora(ts, tz);
      if (pared(ts, tz) !== pared(r, aqui)) throw new Error(tz + ': ' + pared(ts, tz) + ' / ' + pared(r, aqui)); }));
    prueba('zona que no existe: no cambia nada', () => igual(D.mismaHora(ahora, 'No/Existe'), ahora));
  }
  if (enNode) ['Europe/Madrid', 'America/New_York', 'Asia/Tokyo', 'Asia/Kathmandu', 'Pacific/Auckland', 'UTC'].forEach(z => { process.env.TZ = z; todas(z); });
  else todas(Intl.DateTimeFormat().resolvedOptions().timeZone);
  const mal = res.filter(r => !r[0]).length;
  const texto = res.map(r => (r[0] ? 'BIEN  ' : 'FALLA ') + r[1]).join('\n') + '\n\n' + (res.length - mal) + ' de ' + res.length + ' pruebas bien';
  if (enNode) { console.log(texto); process.exit(mal ? 1 : 0); }
  document.title = mal ? 'FALLA' : 'BIEN'; document.body.innerHTML = '<pre></pre>'; document.body.firstChild.textContent = texto;
})(typeof self !== 'undefined' ? self : this);
