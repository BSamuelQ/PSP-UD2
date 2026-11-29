/*
 * java Virtuales.java
 * Predicción de referencia previa: en espera, virtuales alrededor de 10 veces más rápidos.
 * Trabajo | Plataforma 200 | Virtuales (ms, segunda pasada tras calentamiento)
 * espera | 5407 | 136
 * cpu | 116 | 117
 * En espera la prueba dio una mejora de 39.76×.
 * Windows, Ryzen 5 5600X, 12 lógicos, OpenJDK 21.0.13.1.
 * Dormir deja el portador disponible para otros virtuales. El grupo fijo
 * atiende 200 esperas por tanda. En CPU el techo son los núcleos disponibles.
 */
import java.util.concurrent.*;
import java.util.ArrayList;
public class Virtuales {
    public static void main(String[] args) throws Exception {
        for (boolean virtual : new boolean[]{false, true}) {
            for (boolean cpu : new boolean[]{false, true}) {
                medir(virtual, cpu, 0);
                medir(virtual, cpu, 1);
            }
        }
    }

    static void medir(boolean virtual, boolean cpu, int pasada) throws Exception {
        long inicio = System.nanoTime(), total = 0;
        try (ExecutorService ex = virtual ? Executors.newVirtualThreadPerTaskExecutor() : Executors.newFixedThreadPool(200)) {
            var resultados = new ArrayList<Future<Long>>(10_000);
            for (int i = 0; i < 10_000; i++) {
                resultados.add(ex.submit(() -> {
                    if (!cpu) {
                        try { Thread.sleep(100); }
                        catch (InterruptedException e) { Thread.currentThread().interrupt(); throw e; }
                        return 1L;
                    }
                    long primos = 0;
                    for (int x = 10_000; x < 12_500; x++) if (primo(x)) primos++;
                    return primos;
                }));
            }
            for (var f : resultados) total += f.get(30, TimeUnit.SECONDS);
        }
        System.out.printf("%s %s %d %d ms total=%d%n", cpu ? "cpu" : "espera",
            virtual ? "virtual" : "plataforma", pasada, (System.nanoTime()-inicio)/1_000_000, total);
    }

    static boolean primo(int x) {
        for (int d = 2; d * d <= x; d++) if (x % d == 0) return false;
        return true;
    }
}
