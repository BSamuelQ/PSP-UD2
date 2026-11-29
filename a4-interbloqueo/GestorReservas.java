/*
 * java GestorReservas.java
 * Reproducción de referencia basada en el esquema del cuaderno.
 * El material original del aula se distribuye por separado.
 * Cada hilo retiene el cerrojo de origen, duerme 50 ms y pide el de destino.
 * Código 1 si los trabajadores siguen bloqueados después del plazo.
 */
public class GestorReservas {
    public static void main(String[] args) throws InterruptedException {
        Franja primera = new Franja(1, "ana"), segunda = new Franja(2, "bruno");
        Thread a = hilo("hilo-ana", primera, segunda), b = hilo("hilo-bruno", segunda, primera);
        a.start(); b.start();
        a.join(350); b.join(350);
        if (a.isAlive() || b.isAlive()) {
            imprimirInterbloqueo();
            System.exit(1);
        }
        System.out.println("Ambos intercambios terminaron");
    }

    static final class Franja {
        final int id;
        private final Object cerrojo = new Object();
        String titular;
        Franja(int id, String titular) { this.id = id; this.titular = titular; }
    }

    static void intercambiar(Franja origen, Franja destino) {
        Franja primera = origen;
        Franja segunda = destino;
        synchronized (primera.cerrojo) {
            System.out.println(Thread.currentThread().getName() + " toma Franja#" + primera.id);
            pausa(50);
            synchronized (segunda.cerrojo) {
                String titular = origen.titular;
                origen.titular = destino.titular;
                destino.titular = titular;
            }
        }
    }

    static void pausa(long ms) {
        try { Thread.sleep(ms); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    static Thread hilo(String name, Franja a, Franja b) {
        Thread t = new Thread(() -> intercambiar(a, b), name);
        t.setDaemon(true);
        return t;
    }

    static void imprimirInterbloqueo() {
        var bean = java.lang.management.ManagementFactory.getThreadMXBean();
        long[] ids = bean.findDeadlockedThreads();
        if (ids == null) { System.out.println("Vigilante: no detectó ciclos"); return; }
        System.out.println("INTERBLOQUEO detectado entre " + ids.length + " hilos:");
        for (var info : bean.getThreadInfo(ids, 12)) {
            System.out.println(info.getThreadName() + " espera " + info.getLockName() + " que tiene " + info.getLockOwnerName());
            System.out.println("se quedó en " + info.getStackTrace()[0]);
        }
    }
}
