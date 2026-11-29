/*
 * java ServicioClub.java
 * Cerrojo privado para reservar, cancelar, limpiar y consultar, con E/S fuera.


 * El bloqueo conserva ocupante y caducidad juntos y permite sumar un informe
 * consistente. Serializa breves operaciones entre franjas. Si creciera,
 * evaluaría bloquear por franja con orden global para operaciones de varias.

 */
import java.util.Date;

public class ServicioClub {
    static final int FRANJAS = 6;
    static final String[] franja = new String[FRANJAS + 1];
    static final long[] caduca = new long[FRANJAS + 1];
    private static final Object CERROJO = new Object();
    
    static Thread limpiador;

    static void traza(String msg) {
        System.out.printf("%tT.%<tL [%s] %s%n", new Date(), Thread.currentThread().getName(), msg);
    }

    static boolean reservar(int id, String quien) {
        return reservar(id, quien, false);
    }

    static boolean reservar(int id, String quien, boolean ceder) {
        java.util.Objects.requireNonNull(quien);
        if (id < 1 || id > FRANJAS) throw new IllegalArgumentException("Franja inválida");
        long vencimiento = System.currentTimeMillis() + 900_000;
        // SECCIÓN CRÍTICA: empieza aquí.
        synchronized (CERROJO) {
        if (franja[id] != null) return false;
        if (ceder) Thread.yield();
        franja[id] = quien;
        caduca[id] = vencimiento;
        return true;
        }
        // SECCIÓN CRÍTICA: acaba aquí.
    }

    static void cancelar(int id) {
        synchronized (CERROJO) {
        franja[id] = null;
        caduca[id] = 0;
        }
    }

    static boolean estaLibre(int id) {
        synchronized (CERROJO) {
        return franja[id] == null;
        }
    }

    static int informeDelDia() {
        synchronized (CERROJO) {
        int ocupadas = 0;
        for (int i = 1; i <= FRANJAS; i++) if (franja[i] != null) ocupadas++;
        return ocupadas;
        }
    }

    static String liberarSiCaducada(int id, long ahora) {
        synchronized (CERROJO) {
        String quien = franja[id];
        if (quien == null || ahora <= caduca[id]) return null;
        franja[id] = null;
        caduca[id] = 0;
        return quien;
        }
    }

    static void limpiar() {
        traza("vuelta de limpieza: empiezo");
        for (int i = 1; i <= FRANJAS; i++) {
            String quien = liberarSiCaducada(i, System.currentTimeMillis());
            if (quien != null) traza("franja " + i + " liberada (era de " + quien + ")");
            
            if (!Thread.currentThread().isInterrupted()) {
                try { Thread.sleep(200); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            }
        }
        traza("vuelta de limpieza: termino sin dejar nada a medias");
    }

    public static void main(String[] args) throws InterruptedException {
        if (args.length > 0 && args[0].equals("prueba")) {
            int dobles = 0;
            for (int i = 0; i < 1000; i++) {
                cancelar(2);
                var salida = new java.util.concurrent.CountDownLatch(1);
                boolean[] resultado = new boolean[2];
                Thread a = new Thread(() -> resultado[0] = intento(salida, "ana"));
                Thread b = new Thread(() -> resultado[1] = intento(salida, "bruno"));
                a.start(); b.start(); salida.countDown(); a.join(); b.join();
                if (resultado[0] && resultado[1]) dobles++;
                if (!resultado[0] && !resultado[1]) throw new AssertionError("Sin ganador");
            }
            System.out.println("Dobles en servicio protegido: " + dobles);
            if (dobles != 0) throw new AssertionError(dobles);
            return;
        }
        franja[2] = "ana"; caduca[2] = System.currentTimeMillis() + 100;
        franja[5] = "bruno"; caduca[5] = System.currentTimeMillis() + 100;
        limpiador = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                limpiar();
                if (Thread.currentThread().isInterrupted()) break;
                try { Thread.sleep(1000); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
            }
            traza("limpiador detenido. Interrumpido=" + Thread.currentThread().isInterrupted());
        }, "limpiador");
        limpiador.setDaemon(true);
        limpiador.setPriority(Thread.MIN_PRIORITY);
        
        limpiador.start();
        traza("servicio del club arrancado");
        
        Thread.sleep(3000);
        limpiador.interrupt();
        limpiador.join();
        traza("main: limpiador unido");
    }
    static boolean intento(java.util.concurrent.CountDownLatch salida, String quien) {
        try { salida.await(); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); return false; }
        return reservar(2, quien, true);
    }
}
