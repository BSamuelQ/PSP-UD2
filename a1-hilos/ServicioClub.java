/*
 * java ServicioClub.java
 * Caso base del anexo A, con estado compartido sin proteger.
 * Operación | Tipo | Hilo
 * Consultar hueco | instantánea, memoria | no: delegar añade planificación sin espera útil.
 * Limpieza | espera al reloj | sí: ejecución periódica en segundo plano.
 * Correo | espera a servidor | sí: evita bloquear la respuesta de la reserva.
 * Primos | CPU | sí: trocear permite aprovechar varios núcleos.
 * Formatear fecha | instantánea, CPU breve | no: cruzar hilos cuesta más que formatear.
 * Registro | espera al disco | sí: un escritor de fondo puede agrupar escrituras.
 * Consultar aparte permitiría solapar la lectura con otro trabajo. Leer una
 * posición tarda muy poco. Esperar el resultado añadiría coordinación.
 * Formatear aparte podría liberar al solicitante unos instantes. El resultado
 * se necesita para presentar la reserva. La coordinación supera ese ahorro.



 */
import java.util.Date;

public class ServicioClub {
    static final int FRANJAS = 6;
    static final String[] franja = new String[FRANJAS + 1];
    static final long[] caduca = new long[FRANJAS + 1];
    
    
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
        
        if (franja[id] != null) return false;
        if (ceder) Thread.yield();
        franja[id] = quien;
        caduca[id] = vencimiento;
        return true;
        
        // SECCIÓN CRÍTICA: acaba aquí.
    }

    static void cancelar(int id) {
        
        franja[id] = null;
        caduca[id] = 0;
        
    }

    static boolean estaLibre(int id) {
        
        return franja[id] == null;
        
    }

    static int informeDelDia() {
        
        int ocupadas = 0;
        for (int i = 1; i <= FRANJAS; i++) if (franja[i] != null) ocupadas++;
        return ocupadas;
        
    }

    static String liberarSiCaducada(int id, long ahora) {
        
        String quien = franja[id];
        if (quien == null || ahora <= caduca[id]) return null;
        franja[id] = null;
        caduca[id] = 0;
        return quien;
        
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
    
}
