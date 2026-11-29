/*
 * Fragmento de diagnóstico reutilizable. En el ejemplo ejecutable se
 * incluye el mismo método para poder lanzar GestorReservas.java en Java 21.
 */
public class Vigilante {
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
