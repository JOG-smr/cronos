package com.javierolivas.cronos;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.TimeZone;
import org.junit.Test;

/** Los mismos casos que tests/horario.test.js, en la parte de Android. */
public class HorarioTest {
    private static final TimeZone MAD = TimeZone.getTimeZone("Europe/Madrid");
    private static final TimeZone NY = TimeZone.getTimeZone("America/New_York");
    private static final TimeZone TOK = TimeZone.getTimeZone("Asia/Tokyo");
    private static final boolean[] ALL = {true, true, true, true, true, true, true};
    private static final boolean[] WORK = {false, true, true, true, true, true, false};

    private static long at(TimeZone z, int y, int mo, int d, int h, int m) {
        Calendar c = new GregorianCalendar(z);
        c.clear();
        c.set(y, mo - 1, d, h, m, 0);
        return c.getTimeInMillis();
    }

    @Test public void repetidaSuenaALaHoraLocalNueva() {
        long now = at(MAD, 2027, 1, 13, 22, 0);
        assertEquals(at(NY, 2027, 1, 14, 7, 0), Horario.retime(ALL, "", 7, 0, 0, 0, now, NY));
        assertEquals(at(TOK, 2027, 1, 14, 7, 0), Horario.retime(ALL, "", 7, 0, 0, 0, now, TOK));
    }

    @Test public void soloDiasMarcados() {
        long now = at(MAD, 2027, 1, 15, 8, 0); // viernes
        assertEquals(at(MAD, 2027, 1, 18, 7, 0), Horario.retime(WORK, "", 7, 0, 0, 0, now, MAD));
    }

    @Test public void deUnaVezVaALaProximaHoraLocal() {
        long now = at(NY, 2027, 1, 13, 20, 0);
        assertEquals(at(NY, 2027, 1, 14, 7, 0), Horario.retime(null, "", 7, 0, 0, 0, now, NY));
        assertEquals(at(NY, 2027, 1, 13, 21, 0), Horario.retime(null, "", 21, 0, 0, 0, now, NY));
    }

    @Test public void conFechaConservaElDia() {
        long now = at(MAD, 2027, 1, 13, 22, 0);
        assertEquals(at(TOK, 2027, 2, 1, 7, 30), Horario.retime(null, "2027-02-01", 7, 30, 0, 0, now, TOK));
    }

    @Test public void laSaltadaSigueSaltada() {
        long now = at(MAD, 2027, 1, 13, 22, 0), skip = at(MAD, 2027, 1, 14, 7, 0);
        long s = Horario.sameWall(skip, MAD, NY);
        assertEquals(at(NY, 2027, 1, 14, 7, 0), s);
        assertEquals(at(NY, 2027, 1, 15, 7, 0), Horario.retime(ALL, "", 7, 0, s, 0, now, NY));
    }

    @Test public void noRepiteLaQueAcabaDeSonar() {
        long t = at(MAD, 2027, 1, 13, 7, 0);
        assertEquals(at(MAD, 2027, 1, 14, 7, 0), Horario.retime(ALL, "", 7, 0, 0, t - 200, t - 150, MAD));
        assertEquals(at(MAD, 2027, 1, 12, 7, 0), Horario.retime(ALL, "", 7, 0, 0, t, at(MAD, 2027, 1, 11, 12, 0), MAD));
    }

    @Test public void cambioDeHora() {
        long now = at(MAD, 2027, 3, 27, 12, 0); // esa noche se adelanta el reloj
        assertEquals(at(MAD, 2027, 3, 28, 7, 0), Horario.retime(ALL, "", 7, 0, 0, 0, now, MAD));
        assertEquals(18 * 3600000L, Horario.retime(ALL, "", 7, 0, 0, 0, now, MAD) - now);
    }

    @Test public void zonaDesconocida() {
        assertNull(Horario.zone("No/Existe"));
        assertNull(Horario.zone(""));
        assertNotNull(Horario.zone("Europe/Madrid"));
    }
}
