# Registro de asistencia y auditoría

Solicitud original tras adjuntar el cuaderno de PSP-UD2: «este», en el
contexto de preparar la práctica. El código de referencia, sus
predicciones y las pruebas se prepararon con IA. La revisión personal
que pide el cuaderno corresponde al estudiante.

## Pregunta utilizada como guía de revisión

«Revisa los puntos de entrada de las cinco actividades buscando carreras,
pérdidas de actualizaciones, bloqueos, uso incorrecto de interrupciones y
esperas sin límite. Distingue los fallos sembrados de las correcciones».

## Registro

- Se comprobó por ejecución que dos llamadas que confirmen una franja
  se detectan con dos resultados independientes. Un contador sin proteger
  podía perder justo el incremento que revelaba el fallo.
- Una colección concurrente protege llamadas individuales. En la prueba,
  get seguido de put está presente solo como demostración negativa.
- No se aceptó como defecto que después de join se lean resultados
  escritos por hilos distintos. Cada hilo tiene su posición y join
  publica su escritura al hilo principal.
- Límite pendiente de la prueba: los tiempos reflejan este equipo y la
  carga de fondo de esa sesión. La prueba de dos competidores no
  certifica transacciones que abarcan varias franjas.
- El diagnóstico de la actividad 4 se refiere al ejemplo reconstruido
  cuando no está disponible la pareja de archivos original del aula.
