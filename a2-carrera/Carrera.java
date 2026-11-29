/*
 * java Carrera.java
 * Predicción de referencia previa: más de 500 dobles con yield y menos sin él.
 * Con yield: 973
 * Sin yield: 940
 * Reserva sin contención: 0.042 us de media
 * yield amplía la ventana entre la comprobación y la asignación. Cero casos
 * observados en una tanda no otorgaría atomicidad a la operación.
 */
import java.util.concurrent.CountDownLatch;
public class Carrera {
    static String franja;
    static volatile boolean salida;

    static boolean reservar(String quien, boolean ceder) {
        if (franja != null) return false;
        if (ceder) Thread.yield();
        franja = quien;
        return true;
    }

    static int probar(boolean ceder) throws InterruptedException {
        int dobles = 0;
        for (int i = 0; i < 1000; i++) {
            franja = null;
            salida = false;
            boolean[] resultado = new boolean[2];
            CountDownLatch listos = new CountDownLatch(2);
            Thread a = new Thread(() -> correr(0, "ana", ceder, resultado, listos));
            Thread b = new Thread(() -> correr(1, "bruno", ceder, resultado, listos));
            a.start(); b.start();
            listos.await();
            salida = true;
            a.join(); b.join();
            if (resultado[0] && resultado[1]) dobles++;
        }
        return dobles;
    }

    static void correr(int i, String quien, boolean ceder, boolean[] resultado, CountDownLatch listos) {
        listos.countDown();
        while (!salida) Thread.onSpinWait();
        resultado[i] = reservar(quien, ceder);
    }

    public static void main(String[] args) throws InterruptedException {
        System.out.println("Con yield: " + probar(true));
        System.out.println("Sin yield: " + probar(false));
        long suma = 0;
        for (int i = 0; i < 100_000; i++) {
            franja = null;
            long t = System.nanoTime();
            reservar("ana", false);
            suma += System.nanoTime() - t;
        }
        System.out.printf(java.util.Locale.ROOT, "Reserva sin contención: %.3f us de media%n", suma / 100_000_000.0);
    }
}
