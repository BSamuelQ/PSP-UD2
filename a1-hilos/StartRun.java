/*
 * java StartRun.java start | run | join (elige un modo).
 * start: «hilo-trabajador va por 1» y «main va por 1» pertenecen a dos flujos.
 * run: las tres vueltas del trabajador dicen «main» porque es una llamada directa.
 * join: «main: todos unidos» queda al final, después de los tres trabajadores.
 */
public class StartRun {
    public static void main(String[] args) throws InterruptedException {
        Runnable tarea = () -> {
            for (int i = 1; i <= 3; i++) {
                System.out.println(Thread.currentThread().getName() + " va por " + i);
                try { Thread.sleep(200); }
                catch (InterruptedException e) { Thread.currentThread().interrupt(); return; }
            }
        };
        switch (args.length == 0 ? "start" : args[0]) {
            case "run" -> new Thread(tarea, "hilo-trabajador").run();
            case "start" -> {
                Thread t = new Thread(tarea, "hilo-trabajador");
                t.start();
                tarea.run();
                t.join();
            }
            case "join" -> {
                Thread[] hilos = { new Thread(tarea, "ana"), new Thread(tarea, "bruno"), new Thread(tarea, "carla") };
                for (Thread t : hilos) t.start();
                for (Thread t : hilos) t.join();
                System.out.println("main: todos unidos");
            }
            default -> throw new IllegalArgumentException("Elige start, run o join");
        }
    }
}
