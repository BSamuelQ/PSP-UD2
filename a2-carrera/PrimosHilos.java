/*
 * java PrimosHilos.java 8
 * Demostración del acumulador compartido sin protección.
 * 2 hilos: 1399 perdidos en la pasada mediana.
 * 4 hilos: 1236 perdidos en la pasada mediana.
 * 8 hilos: 1197 perdidos en la pasada mediana.
 * Un hilo produce 1.270.607 porque nadie pisa su escritura. Con varios,
 * dos lecturas del mismo total pueden producir dos escrituras del mismo valor.
 */

public class PrimosHilos {
    static long total;
    public static void main(String[] args) throws InterruptedException {
        int n = Integer.parseInt(args[0]);
        if (n < 1 || n > 64) throw new IllegalArgumentException("Número de hilos fuera de rango");
        
        long desde = 2, hasta = 20_000_000;
        long paso = (hasta - desde) / n;
        long inicio = System.nanoTime();
        Thread[] hilos = new Thread[n];
        for (int i = 0; i < n; i++) {
            int trozo = i;
            long a = desde + i * paso, b = i == n - 1 ? hasta : a + paso;
            hilos[i] = new Thread(() -> {
                
                for (long x = a; x < b; x++) {
                    if (esPrimo(x)) { total++; }
                }
                
            }, "trozo-" + trozo);
        }
        for (Thread hilo : hilos) hilo.start();
        for (Thread hilo : hilos) hilo.join();
        
        System.out.printf("TOTAL %d hilos: %d ms total=%d%n", n, (System.nanoTime()-inicio)/1_000_000, total);
    }

    static boolean esPrimo(long x) {
        if (x < 2) return false;
        for (long d = 2; d * d <= x; d++) if (x % d == 0) return false;
        return true;
    }
}
