/*
 * java CarreraVirtual.java
 * La exclusión se necesita también cuando los dos competidores son virtuales.
 * A: 0 dobles en 1000
 * sin: 971 dobles en 1000

 */
public class CarreraVirtual {
    public static void main(String[] args) throws InterruptedException {
        for (String modo : new String[] {"A", "sin"}) {
            int n = probar(modo);
            System.out.printf("%s: %d dobles en 1000%n", modo, n);
            if ((modo.equals("sin") || modo.equals("MAL")) ? n == 0 : n != 0)
                throw new AssertionError("Control inesperado: " + modo);
        }
    }
    static int probar(String modo) throws InterruptedException {
        int dobles = 0;
        for (int i = 0; i < 1000; i++) {
            Estado estado = new Estado();
            var juntos = new java.util.concurrent.CountDownLatch(1);
            var listos = new java.util.concurrent.CountDownLatch(2);
            boolean[] resultado = new boolean[2];
            Thread[] hilos = new Thread[2];
            for (int j = 0; j < hilos.length; j++) {
                int id = j;
                Runnable tarea = () -> {
                    listos.countDown();
                    try { juntos.await(); }
                    catch (InterruptedException e) { Thread.currentThread().interrupt(); return; }
                    resultado[id] = estado.reservar(modo, 0, "usuario-" + id, true);
                };
                hilos[j] = Thread.ofVirtual().unstarted(tarea);
                hilos[j].start();
            }
            listos.await();
            juntos.countDown();
            for (Thread hilo : hilos) hilo.join();
            if (resultado[0] && resultado[1]) dobles++;
            if (!resultado[0] && !resultado[1]) throw new AssertionError("Sin ganador");
        }
        return dobles;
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
