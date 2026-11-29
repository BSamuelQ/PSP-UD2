/*
 * java Contador.java
 * Predicción de referencia anterior a la prueba: puede perder incrementos y quedar por debajo de 2.000.000.
 * Cinco pasadas observadas: 1023822, 1894339, 1671656, 1673696, 1969216.
 * n++ lee, suma uno y escribe. Si A y B leen 5, ambos calculan 6 y ambos guardan 6.
 * Dos escrituras con valor 6 equivalen a un solo incremento en el resultado.
 */
public class Contador {
    static int n;
    static volatile boolean salida;
    public static void main(String[] args) throws Exception {
        for (int i = 0; i < 5; i++) {
            n = 0; salida = false;
            Runnable sumar = () -> {
                while (!salida) Thread.onSpinWait();
                for (int j = 0; j < 1_000_000; j++) n++;
            };
            Thread a = new Thread(sumar), b = new Thread(sumar);
            a.start(); b.start(); salida = true; a.join(); b.join();
            System.out.println("Obtenido: " + n + " esperado: 2000000");
        }
    }
}
