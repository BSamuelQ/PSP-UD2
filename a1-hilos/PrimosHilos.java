/*
 * java PrimosHilos.java 8
 * Demostración del acumulador compartido sin protección.
 * Windows, Ryzen 5 5600X (6 núcleos, 12 lógicos), OpenJDK 21.0.13.1.
 * Una pasada de calentamiento descartada y cinco medidas en ms.
 * Sesiones separadas en el mismo equipo. La carga de fondo no se controló.
 * N | Cinco pasadas con hilos | Mediana hilos | Mediana procesos UD1 | Total asociado a la mediana
 * 1 | 8109, 7984, 8048, 8617, 8871 | 8109 | 8313 | 1270607
 * 2 | 5241, 5362, 5239, 5219, 5326 | 5241 | 5698 | 1269208
 * 4 | 3332, 3776, 3243, 3242, 3219 | 3243 | 3853 | 1269371
 * 8 | 1990, 2055, 2123, 2061, 2041 | 2055 | 3613 | 1269410
 * Los hilos evitan arrancar una JVM por trozo. Esta medida incluye creación
 * y cómputo, así que no aísla el tiempo de arranque. De 1 a 8, la mejora fue
 * 3.95× con hilos y 2.30× con procesos.
 * Los candidatos grandes necesitan más divisiones hasta su raíz.
 * Aviso: comparar tiempos no valida la suma en las pasadas de varios hilos.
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
