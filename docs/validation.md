# Validación de la edición académica

Base: Android 1.3.21 (`550959e`). Comprobación local: 30 de noviembre de 2026.
El historial privado no se importó. La edición pública tiene su propio origen Git.

## Compilación Debug

PASS. `assembleDebug` desde la copia independiente, con JDK 17, SDK 35 y
Gradle 8.10.2. Versión 1.3.21, `versionCode=13031`, paquete Debug
`com.cherry.focusgate.academic`. No se utilizó firma de distribución.
El quality gate terminó con `BUILD SUCCESSFUL`; 201 tareas ejecutadas.

## Pruebas

PASS. **268 pruebas JVM**, cero fallos, errores u omisiones:

| Módulo | Pruebas |
| --- | ---: |
| app | 110 |
| core:domain | 92 |
| core:data | 29 |
| core:network | 29 |
| core:storage | 8 |

PASS. **64 pruebas Python**: 55 en `backend/tests` y 9 en
`tools/test-pass-policy.py`. La prueba ligada al despliegue privado se adaptó
para comprobar la activación del horario a través del CLI versionado y consultar
su estado, manteniendo la comprobación de no consumir pases. No se incluye ni
se ejecuta la herramienta de despliegue original.

## Lint

PASS. `lintDebug` terminó sin errores. La app registra 12 advertencias y 5 avisos
informativos; los módulos Android core:data, core:network y core:storage no
registran incidencias. No se presentan estas comprobaciones como un Lint sin
advertencias. Los identificadores, severidades y mensajes coinciden exactamente
con el informe local existente de la base original.

## Seguridad y privacidad

Se exportaron únicamente archivos pertinentes de la base versionada, sin `.git`.
Se excluyeron APK históricos, credenciales, firmas, datos, cachés, herramientas de
administración/despliegue y documentación operativa. Se sustituyeron el endpoint
Android, rutas personales, nombres de fixtures y etiquetas de listas de red.
Las claves de ejemplo son literales reconocibles sin valor de autenticación real.

`tools/check-publication.py` revisa los archivos versionados con patrones y reglas
de exclusión, sin imprimir valores coincidentes. No sustituye a un análisis
exhaustivo de seguridad de la aplicación ni demuestra ausencia absoluta de secretos.

PASS sobre 248 archivos versionados. La comparación específica con los valores
privados del cliente original no encontró la URL ni la clave en la edición
versionada. La revisión de literales de alta entropía en el código de ejecución
no produjo candidatos. Los fixtures usan identidades de ejemplo; el secreto TOTP
fijo de prueba está identificado como tal y no corresponde a una cuenta real.

PASS también sobre el APK final: URL y clave privadas ausentes; endpoint `.invalid`
y clave de ejemplo presentes. Se comprobó que contiene los seis archivos de
licencia y atribución de fuentes e iconos. Se reconstruyó el empaquetado tras
añadir el último aviso; el APK y los informes generados permanecen excluidos de Git.

PASS en enlaces locales, ocho enlaces HTTPS de documentación y licencias
(HTTP 200) y estructura YAML del workflow. El escaneo no envía contenido a
un servicio externo.

Se verificaron Sora y Syne contra binarios upstream y se conservaron las licencias
y avisos, también dentro de los assets de Android. Se revisaron visualmente las
tres capturas recortadas para descartar notificaciones, cuentas o datos personales.

## GitHub Actions y publicación

El pipeline conserva las tareas de calidad del flujo anterior y añade revisión
de publicación, Python explícito, permisos de lectura y reportes de CI.
No compila una distribución firmada ni despliega el backend.

En la primera ejecución remota, `setup-android@v3` intentó instalar su paquete
predeterminado obsoleto `tools`. El workflow solicita ahora sólo `platform-tools`
en esa acción y conserva la instalación explícita de Android 35 y Build Tools
35.0.0. Las comprobaciones del proyecto se mantienen completas.

El 30 de noviembre de 2026 se publicó la edición preparada en
[Sans726/FocusGate](https://github.com/Sans726/FocusGate) como repositorio privado,
con descripción y topics académicos. El commit inicial `c2c25c0` se conserva.
GitHub CLI ya estaba instalado y autenticado al retomar la publicación; no se
instalaron herramientas ni se cambiaron credenciales.

El estado remoto de las comprobaciones se consulta en
[GitHub Actions](https://github.com/Sans726/FocusGate/actions/workflows/quality.yml).
La visibilidad pública requiere aprobación explícita del titular, al igual que
una licencia para el código propio.

## Límites de la evidencia

No se utilizó teléfono, emulador, sesión real ni prueba gráfica. La evidencia
visual procede de capturas existentes; no certifica una ejecución nueva.
Los resultados JVM y Python no prueban la compatibilidad física de Accesibilidad
en todos los fabricantes. No se repitió la auditoría general del proyecto original.
