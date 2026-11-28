# Moto Radar 5.0 — trabajo pendiente de prueba de interfaz

Calculadora Android nativa con burbuja R$, panel compacto, movimiento, tamaño, minimizar y cierre.

**No está certificada como funcional: las pruebas de interfaz están preparadas, pero todavía no se han ejecutado. El APK firmado en dist es un candidato de prueba; no considerarlo aprobado hasta que pasen ambas ejecuciones del emulador.**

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
./gradlew :app:assembleDebug :qa:assembleDebug :app:lintDebug
mkdir -p /tmp/math
javac -d /tmp/math app/src/main/java/com/motoganancias/flotante/RadarCalculator.java tests/RadarCalculatorTest.java
java -cp /tmp/math RadarCalculatorTest evidence/math
python3 scripts/smoke_emulator.py --apk app/build/outputs/apk/debug/app-debug.apk --qa qa/build/outputs/apk/debug/qa-debug.apk
```

El módulo `qa` instala una app independiente bajo la ventana y usa Instrumentation/UiAutomation para interacciones reales, medidas de posición/tamaño, teclado, cálculos, persistencia, rotación, permiso y cierre. No se integra en Moto Radar. Cada ejecución produce JSON, capturas y logcat, vinculados al SHA-256 del APK probado. El flujo GitHub Actions compila una sola vez y prueba esos mismos bytes en API 35 y 36; solo publica `MotoRadar-APK-PROBADO` si ambas pasan.

El candidato de dist usa una clave privada de publicación. La compilación local firmada se compara con una reconstrucción release en CI; se comprueban todos los recursos y código, excluyendo metadatos de firma y procedencia. Las claves privadas no se incluyen en GitHub. Para recompilar con la misma firma se necesitan RADAR_KEYSTORE y RADAR_STORE_PASSWORD (alias motoradar). Sin esas variables el release queda sin firmar.

No se ha probado directamente con iFood/99Food ni en un Galaxy A55 físico. Las pantallas de seguridad de otras apps pueden ocultar superposiciones; no se intenta eludir esa restricción. La app no lee ofertas, no acepta pedidos, no usa accesibilidad, Internet ni ubicación. Úsala estacionado.

## Instalación (cuando el APK esté probado)

Instalar APK, abrir Moto Radar, permitir Mostrar encima de otras apps, volver y activar burbuja. Permitir notificaciones para conservar el cierre desde la notificación. Abrir app de entregas y tocar R$. Si una versión antigua tiene otra firma, se necesita desinstalarla primero y se pierden sus ajustes.

El ZIP original recibido se conserva en el repositorio; el código corregido debe subirse descomprimido manteniendo sus rutas.
