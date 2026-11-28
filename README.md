# Moto Radar 5.0 — probado en emuladores Android 15 y 16

Calculadora Android nativa con burbuja R$, panel compacto, movimiento, tamaño, minimizar y cierre.

**Pruebas aprobadas el 28 de noviembre de 2026: 47 comprobaciones matemáticas y 54 comprobaciones de interfaz en cada emulador (Android 15 y Android 16).**

[Ejecución completa con registros y capturas](https://github.com/Roiniel123/mi-negocio/actions/runs/46162507371). Se verificaron apertura, permiso, servicio, burbuja, movimiento, teclado y escritura real, semáforo, ajustes, tamaños, minimizar, paso de toques a la otra app, rotación, persistencia, letra grande y cierre por botón y notificación.

APK firmado: `dist/MotoRadar-5.0.apk`. SHA-256 del archivo probado:

`6a6b6d169bde4af1a932ae9fac37b2e668c6378e22908d31c12207b80e8682af`

## Cambios

- Barra fija: mover, reducir, ampliar, minimizar y cerrar accesibles fuera del contenido desplazable.
- Burbuja ajustable entre 40 y 88 dp; panel ajustable y limitado a la pantalla; posiciones independientes y rotación.
- Permiso de superposición, servicio en primer plano especial, cierre por panel, pantalla principal y notificación.
- Entrada numérica con coma o punto, teclado Android y liberación de foco al tocar otra app.
- Ajustes persistentes, costes de gasolina y mantenimiento, metas por hora/km y porcentaje amarillo configurable.
- Validación de entradas, desbordamientos y estados verde/amarillo/rojo.

## Cálculos

Distancia = recogida + entrega + regreso sin cobrar. Minutos = todos los trayectos y espera.

Gasolina = distancia / consumo × precio. Mantenimiento = distancia × coste/km.
Ganancia = pago − gasolina − mantenimiento. R$/hora = ganancia × 60 / minutos.
R$/km = ganancia / distancia. Verde exige ambas metas; amarillo exige ganancia positiva y ambas métricas al porcentaje configurado (80% inicial); rojo en los demás casos.

No descuenta impuestos, seguro, financiación ni otros gastos fijos. Los valores iniciales son estimaciones editables, no datos en vivo.

## Compilación y pruebas

JDK 17, Gradle Wrapper 8.9, AGP 8.7.3, Android SDK 35; mínimo Android 8.0.

```sh
./gradlew :app:assembleRelease :qa:assembleDebug :app:lintRelease
mkdir -p /tmp/math
javac -d /tmp/math app/src/main/java/com/motoganancias/flotante/RadarCalculator.java tests/RadarCalculatorTest.java
java -cp /tmp/math RadarCalculatorTest evidence/math
python3 scripts/smoke_emulator.py --apk dist/MotoRadar-5.0.apk --qa qa/build/outputs/apk/debug/qa-debug.apk
```

El módulo `qa` instala una app independiente bajo la ventana y usa Instrumentation/UiAutomation para interacciones reales, medidas de posición/tamaño, teclado, cálculos, persistencia, rotación, permiso y cierre. No se integra en Moto Radar. Cada ejecución produce JSON, capturas y logcat, vinculados al SHA-256 del APK probado. El flujo GitHub Actions compila una sola vez y prueba esos mismos bytes en API 35 y 36; solo publica `MotoRadar-APK-PROBADO` si ambas pasan.

El APK de dist usa una clave privada de publicación. La compilación local firmada se compara con una reconstrucción release en CI; se comprueban todos los recursos y código, excluyendo metadatos de firma y procedencia. Las claves privadas no se incluyen en GitHub. Para recompilar con la misma firma se necesitan RADAR_KEYSTORE y RADAR_STORE_PASSWORD (alias motoradar). Sin esas variables el release queda sin firmar.

No se ha probado directamente con iFood/99Food ni en un Galaxy A55 físico. Las pantallas de seguridad de otras apps pueden ocultar superposiciones; no se intenta eludir esa restricción. La app no lee ofertas, no acepta pedidos, no usa accesibilidad, Internet ni ubicación. Úsala estacionado.

## Instalación

Instalar APK, abrir Moto Radar, permitir Mostrar encima de otras apps, volver y activar burbuja. Permitir notificaciones para conservar el cierre desde la notificación. Abrir app de entregas y tocar R$. Si una versión antigua tiene otra firma, se necesita desinstalarla primero y se pierden sus ajustes.

El ZIP original recibido se conserva como entrada histórica. El código actual está descomprimido en la raíz de la rama main. MotoRadar-5.0-proyecto.zip es el paquete usado para importarlo; para obtener también los cambios posteriores de pruebas y documentación, clona la rama main.
