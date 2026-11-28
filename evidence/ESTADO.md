# Moto Radar 6.0 — validación en curso

Cambios: controles de tamaño eliminados; lectura local opcional de ofertas mediante Accesibilidad, con consentimiento y desactivación; borrado de datos incompletos/ambiguos y al salir de la app objetivo; cierre impide que la lectura reactive el servicio.

47 comprobaciones matemáticas y 23 del parser aprobadas localmente. Debe completarse la nueva ejecución de emuladores API 35/36 contra los bytes firmados de 6.0. No usar la evidencia de 5.0 como prueba de esta versión.

Las pruebas automáticas de lectura usan pantallas simuladas. Falta validación con ofertas reales de iFood/99Food y en el Samsung A55 físico. Sin ejemplos de las pantallas reales no se puede asegurar que sus formatos sean reconocidos. La app muestra revisión manual si no puede leer datos fiables.
