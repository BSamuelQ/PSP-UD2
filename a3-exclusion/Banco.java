/*
 * java Banco.java
 * 8 hilos, 250.000 ciclos reservar/cancelar por hilo. Cada uno trabaja en su
 * franja, así que en A se contiende por el cerrojo global. B y C separan IDs.
 * Una pasada descartada y cinco medidas. Correcto si se reservan 2.000.000
 * veces y al final las ocho franjas están libres.
 * Versión | Cinco pasadas en ms | Mediana | Correcto
 * A | 107, 95, 90, 107, 96 | 96 ms | sí
 * B | 49, 47, 74, 69, 67 | 67 ms | sí
 * C | 118, 121, 122, 100, 119 | 119 ms | sí
 * Windows, Ryzen 5 5600X, OpenJDK 21.0.13.1. Carga de fondo sin controlar.
 * A serializa franjas distintas. B solo actualiza una celda por CAS.
 * C ofrece atomicidad por clave. B y C necesitan otro protocolo para dos IDs.
 */
public class Banco {
    public static void main(String[] args) throws InterruptedException {
        for (String modo : new String[]{"A", "B", "C"}) {
            for (int i = 0; i <= 5; i++) medir(modo, i);
        }
    }

    static void medir(String modo, int pasada) throws InterruptedException {
        Estado estado = new Estado();
        long[] correctas = new long[8];
        Thread[] hilos = new Thread[8];
        long inicio = System.nanoTime();
        for (int i = 0; i < 8; i++) {
            int id = i;
            hilos[i] = new Thread(() -> {
                long confirmadas = 0;
                for (int j = 0; j < 250_000; j++) {
                    if (estado.reservar(modo, id, "titular", false)) confirmadas++;
                    estado.cancelar(modo, id);
                }
                correctas[id] = confirmadas;
            });
            hilos[i].start();
        }
        for (Thread hilo : hilos) hilo.join();
        long total = java.util.Arrays.stream(correctas).sum();
        if (total != 2_000_000) throw new AssertionError(total);
        for (int i = 0; i < 8; i++)
            if (!estado.reservar(modo, i, "verificación", false)) throw new AssertionError(i);
        System.out.printf("%s %d %d ms total=%d%n", modo, pasada, (System.nanoTime()-inicio)/1_000_000, total);
    }

    static final class Estado {
        private final Object cerrojo = new Object();
        private final String[] franjas = new String[8];
        private final java.util.concurrent.atomic.AtomicReferenceArray<String> atomicas =
            new java.util.concurrent.atomic.AtomicReferenceArray<>(8);
        private final java.util.concurrent.ConcurrentHashMap<Integer, String> mapa =
            new java.util.concurrent.ConcurrentHashMap<>();

        boolean reservar(String modo, int id, String quien, boolean ceder) {
            return switch (modo) {
                case "A" -> {
                    synchronized (cerrojo) {
                        if (franjas[id] != null) yield false;
                        if (ceder) Thread.yield();
                        franjas[id] = quien;
                        yield true;
                    }
                }
                case "B" -> {
                    if (ceder) Thread.yield();
                    yield atomicas.compareAndSet(id, null, quien);
                }
                case "C" -> {
                    if (ceder) Thread.yield();
                    yield mapa.putIfAbsent(id, quien) == null;
                }
                case "MAL" -> {
                    if (mapa.get(id) != null) yield false;
                    if (ceder) Thread.yield();
                    mapa.put(id, quien);
                    yield true;
                }
                case "sin" -> {
                    if (franjas[id] != null) yield false;
                    if (ceder) Thread.yield();
                    franjas[id] = quien;
                    yield true;
                }
                default -> throw new IllegalArgumentException(modo);
            };
        }

        void cancelar(String modo, int id) {
            switch (modo) {
                case "A" -> { synchronized (cerrojo) { franjas[id] = null; } }
                case "B" -> atomicas.set(id, null);
                case "C" -> mapa.remove(id);
                default -> throw new IllegalArgumentException(modo);
            }
        }
    }
}
