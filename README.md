# Moto Radar 6.0 — lectura opcional de ofertas

**Pruebas aprobadas el 28/11/2026:** 47 comprobaciones matemáticas, 26 del parser y 67 de interfaz en cada emulador Android 15/16. Las ofertas usadas son simuladas; la compatibilidad con pantallas reales de iFood/99Food y con el A55 físico sigue pendiente. [Ejecución completa](https://github.com/Roiniel123/mi-negocio/actions/runs/46183207583). APK: `dist/MotoRadar-6.0.apk`; SHA-256: `360ff13da23f724152ac8b4e4b407e6eb4ccba9b5a47a908b2ac48925381dad6`.

Calculadora Android con burbuja R$, ventana compacta móvil, minimizar y cerrar. Se eliminaron los botones de tamaño +/− y B+/B−.

## Lectura automática

Activa el interruptor en la pantalla principal, lee la explicación y habilita **Moto Radar · Lectura de pedidos** en Accesibilidad de Android. La lectura solo se realiza mientras la burbuja está activa. Solo inspecciona texto visible en iFood para Entregadores (`br.com.ifood.driver.app`) y 99 Motorista e Entregador (`com.app99.driver`). No necesita Internet, no guarda direcciones ni imágenes y no realiza clics, gestos ni aceptación de pedidos.

Cuando reconoce inequívocamente una oferta, rellena pago, distancia total y tiempo, abre el panel y calcula el semáforo. No reabre el panel repetidamente para una misma oferta. Una pantalla incompleta, ambigua o de otra app borra el resultado anterior. Puedes editar los datos o apagar la lectura y usar la calculadora manual.

Los km de regreso son una estimación manual guardada; no pueden deducirse de la oferta. Al leer una nueva oferta, se suma al tiempo leído el regreso estimado a la velocidad configurable en Costes y objetivos (25 km/h inicial). Añade manualmente cualquier espera que no incluya el tiempo mostrado por la plataforma. La estimación descuenta gasolina y mantenimiento, no impuestos, financiación o seguro.

**Límite de compatibilidad:** no se dispone aquí de pantallas reales de ofertas ni de cuentas de reparto. El lector acepta formatos conservadores de texto y rechaza distancias parciales o varios pagos sin poder distinguirlos. No incluye OCR ni puede leer texto que la app no exponga a Accesibilidad. Hace falta comprobar y, si corresponde, adaptar los formatos reales del teléfono. Una captura de oferta de cada app permite orientar esa adaptación; un emulador con pantallas simuladas no acredita compatibilidad con las apps reales.

## Instalación

Actualizar desde el APK 5.0 de esta sesión conserva la firma y los ajustes. Permitir Mostrar sobre otras aplicaciones, activar la burbuja y, si quieres automatización, habilitar la lectura en Accesibilidad. Algunos instaladores exigen Información de la app → menú → Permitir ajustes restringidos antes de habilitar Accesibilidad. Moto Radar no puede concederse ese permiso. Desactiva la lectura con el interruptor; × y la acción Cerrar burbuja de la notificación detienen el servicio flotante y la lectura.

## Pruebas y compilación

Java 17, Gradle Wrapper 8.9, Android SDK 35. `./gradlew :app:assembleRelease :qa:assembleDebug :fixture:assembleDebug :app:lintRelease`. Firma privada estable mediante RADAR_KEYSTORE y RADAR_STORE_PASSWORD, alias motoradar. Sin estas variables se genera un release sin firma. Las claves no están en GitHub.

47 pruebas matemáticas y 26 del parser de texto. El flujo GitHub Actions verifica firma y coincidencia de código/recursos, instala el APK firmado exacto y ejecuta pruebas con interacción real en emuladores API 35 y 36. El artefacto APK-PROBADO solo se publica si ambas matrices pasan. La ejecución enlazada arriba aprobó ambas matrices contra esos mismos bytes del APK.

El módulo `fixture` contiene apps **solo de prueba** con los identificadores de los paquetes objetivo para ejercitar el lector de producción sin agregar rutas de prueba al APK. Se instalan únicamente en emuladores aislados; no son iFood ni 99 ni deben instalarse en un teléfono de reparto. La evidencia diferencia expresamente ofertas simuladas de compatibilidad real. El APK distribuido contiene solo `app`.

El código vigente está en la raíz de `main`; los ZIP de proyecto son instantáneas de importación. Se conserva el ZIP original. La versión 5.0 anterior aprobó el flujo https://github.com/Roiniel123/mi-negocio/actions/runs/46162507371; esas pruebas no se presentan como validación de 6.0.
