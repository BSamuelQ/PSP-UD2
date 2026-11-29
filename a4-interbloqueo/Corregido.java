/*
 * java Corregido.java
 * Predicción de referencia previa: 10 de 10 se bloquearán con orden inverso.
 * Cuelgues en 10 ejecuciones: 10
 * Cuelgues en 100 ejecuciones: 0
 * El gestor reconstruido retiene el primer monitor en la línea 31 y reclama el segundo en la 34.
 * La traza de los hilos y sus monitores está en trazas/vigilante.log.
 * El ejemplo original de esta carpeta es una reconstrucción del esquema.
 * Dentro de intercambiar, synchronized da exclusión a cada Franja.
 * Ana retiene Franja#1 y pide Franja#2. Bruno retiene #2 y pide #1.
 * La JVM libera el monitor al salir de su bloque. Otro hilo no lo expropia.
 * Ambos dependen del otro y cierran un ciclo. La pausa de 50 ms se mantiene.
 * La corrección ordena por ID, de modo que nadie retiene #2 mientras pide #1.
 * Se esperan hasta 5 s por hilo como margen frente a dos pausas de 50 ms.
 */
public class Corregido {
    public static void main(String[] args) throws InterruptedException {
        int cuelgues = 0;
        for (int i = 0; i < 100; i++) {
            Franja primera = new Franja(1, "ana"), segunda = new Franja(2, "bruno");
            Thread a = hilo("hilo-ana", primera, segunda), b = hilo("hilo-bruno", segunda, primera);
            a.start(); b.start();
            a.join(5000); b.join(5000);
            if (a.isAlive() || b.isAlive()) cuelgues++;
            else if (!primera.titular.equals("ana") || !segunda.titular.equals("bruno"))
                throw new AssertionError("Dos intercambios deben dejar el estado inicial");
        }
        System.out.println("Cuelgues en 100 ejecuciones: " + cuelgues);
        if (cuelgues != 0) throw new AssertionError(cuelgues);
    }

    static final class Franja {
        final int id;
        private final Object cerrojo = new Object();
        String titular;
        Franja(int id, String titular) { this.id = id; this.titular = titular; }
    }

    static void intercambiar(Franja origen, Franja destino) {
        Franja primera = origen.id < destino.id ? origen : destino;
        Franja segunda = origen.id < destino.id ? destino : origen;
        synchronized (primera.cerrojo) {
            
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
}
