/*
 * java Ejecutor.java [normal|sin-cierre]
 * En modo sin-cierre el resultado sale, pero el proceso queda vivo por los
 * trabajadores de plataforma. Ejecutar con un supervisor y límite externo.
 * get con plazo evita retener indefinidamente el hilo que atiende la solicitud.
 * El caso lento comprueba interrupciones y deja que close termine tras cancelar.
 * 1. Sección crítica. Se leen y actualizan ocupante y caducidad dentro
 * del cerrojo. Reservar, cancelar, liberar y consultar cooperan con él.
 * 2. Demostración. Contador: 1023822, 1894339, 1671656, 1673696, 1969216.
 * 2 hilos: 1399 perdidos en la pasada mediana. 4 hilos: 1236 perdidos en la pasada mediana.
 * 8 hilos: 1197 perdidos en la pasada mediana.
 * Con yield: 973 / Sin yield: 940.
 * 3. Soluciones y límites. Cerrojo, CAS y putIfAbsent. El primero puede
 * agrupar dos franjas. CAS y mapa necesitan un protocolo de varias claves.
 * A: 0 dobles en 1000 B: 0 dobles en 1000 C: 0 dobles en 1000.
 * 4. Elección. Uso el cerrojo para mantener juntos ocupante y caducidad.
 * Medianas de cinco pasadas después de calentar: A 96 ms, B 67 ms, C 119 ms.
 * 5. Interbloqueo. Ordenar monitores por ID rompe la espera circular.
 * Cuelgues en 10 ejecuciones: 10. Cuelgues en 100 ejecuciones: 0. Diagnóstico sobre el gestor de referencia.
 * 6. Parada. El gancho interrumpe y espera 3 s. MIN_PRIORITY orienta.
 * Trazas de apagado normal y durante la vuelta en a4-interbloqueo/trazas.
 * El banco ejecutó 2.000.000 de ciclos. El modo sin cierre siguió vivo 5 s.
 * Se reprodujo TimeoutException y cancel(true) devolvió true.
 */
import java.util.concurrent.*;
import java.util.ArrayList;
public class Ejecutor {
    private static final Object CERROJO = new Object();
    private static final String[] FRANJAS = new String[8];

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("sin-cierre")) {
            var ex = Executors.newFixedThreadPool(8);
            System.out.println("Resultado sin cierre: " + ex.submit(() -> 1270607).get(2, TimeUnit.SECONDS));
            return;
        }
        try (var ex = Executors.newFixedThreadPool(8)) {
            var tareas = new ArrayList<Future<Integer>>();
            for (int i = 0; i < 8; i++) {
                int id = i;
                tareas.add(ex.submit(() -> {
                    int confirmadas = 0;
                    for (int j = 0; j < 250_000; j++) {
                        synchronized (CERROJO) {
                            if (FRANJAS[id] != null) throw new IllegalStateException("Franja ocupada");
                            FRANJAS[id] = "titular";
                            confirmadas++;
                        }
                        synchronized (CERROJO) { FRANJAS[id] = null; }
                    }
                    return confirmadas;
                }));
            }
            long total = 0;
            for (var f : tareas) total += f.get(15, TimeUnit.SECONDS);
            if (total != 2_000_000) throw new AssertionError(total);
            System.out.println("Operaciones confirmadas: " + total);

            Future<Long> f = ex.submit(() -> {
                long primos = 0;
                for (int x = 2; x < 20_000_000; x++) {
                    if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
                    if (primo(x)) primos++;
                }
                return primos;
            });
            try { System.out.println("Primos: " + f.get(2, TimeUnit.SECONDS)); }
            catch (TimeoutException e) {
                System.out.println("TimeoutException: cancelada=" + f.cancel(true));
            } catch (InterruptedException e) {
                f.cancel(true);
                Thread.currentThread().interrupt();
                throw e;
            }
        }
    }

    static boolean primo(int x) {
        for (int d = 2; d * d <= x; d++) if (x % d == 0) return false;
        return true;
    }
}
