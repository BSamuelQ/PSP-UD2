/*
 * java PrimosHilos.java 8 local
 * Compara AtomicLong por hallazgo y sumas locales tras join.
 * atomic: [2001, 2024, 2246, 2073, 1948] ms, mediana 2024 ms. Total 1.270.607.
 * local: [1948, 2107, 2080, 1962, 2039] ms, mediana 2039 ms. Total 1.270.607.
 * Se descarta el calentamiento. AtomicLong comparte una ubicación caliente.
 * La suma local evita esa contención. join publica cada parcial antes de sumar.
 */
import java.util.concurrent.atomic.AtomicLong;
public class PrimosHilos {
    static long total;
    public static void main(String[] args) throws InterruptedException {
        int n = Integer.parseInt(args[0]);
        if (n < 1 || n > 64) throw new IllegalArgumentException("Número de hilos fuera de rango");
        boolean atomic = args.length > 1 && args[1].equals("atomic");
        AtomicLong compartido = new AtomicLong();
        long[] parciales = new long[n];
        long desde = 2, hasta = 20_000_000;
        long paso = (hasta - desde) / n;
        long inicio = System.nanoTime();
        Thread[] hilos = new Thread[n];
        for (int i = 0; i < n; i++) {
            int trozo = i;
            long a = desde + i * paso, b = i == n - 1 ? hasta : a + paso;
            hilos[i] = new Thread(() -> {
                long local = 0;
                for (long x = a; x < b; x++) {
                    if (esPrimo(x)) { if (atomic) compartido.incrementAndGet(); else local++; }
                }
                parciales[trozo] = local;
            }, "trozo-" + trozo);
        }
        for (Thread hilo : hilos) hilo.start();
        for (Thread hilo : hilos) hilo.join();
        total = atomic ? compartido.get() : java.util.Arrays.stream(parciales).sum();
        if (total != 1_270_607) throw new AssertionError(total);
        System.out.printf("TOTAL %d hilos: %d ms total=%d%n", n, (System.nanoTime()-inicio)/1_000_000, total);
    }

    static boolean esPrimo(long x) {
        if (x < 2) return false;
        for (long d = 2; d * d <= x; d++) if (x % d == 0) return false;
        return true;
    }
}
