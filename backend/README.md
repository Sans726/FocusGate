# Backend incluido

Este directorio conserva la API Python, el almacén de cuentas, el motor `friction`,
las pruebas y los dos archivos web que estaban versionados con Android 1.3.21.
No procede de la copia experimental externa. Las rutas personales se sustituyeron
por rutas locales; no se incluyen usuarios, sesiones, perfiles, bases de datos,
archivos de configuración activos ni herramientas de despliegue.

## Contrato conservado

- Android se identifica mediante `client_app: "focusgate"`.
- Estado y respuestas móviles declaran `api_contract_version: 2`.
- Los pases usan categorías exactas: `social`, `nsfw`, `streaming`, `gaming`,
  `shopping`; una selección parcial no se convierte en apertura total.
- `duration_minutes` y `until_cutoff` son excluyentes. `request_id` permite
  reintentar sin consumir una segunda llave.
- El horario semanal tiene revisión, borrador y autorización acotada a la franja
  vigente. Ampliar permisos requiere un pase activo.
- La zona de política es `America/Mexico_City`; las solicitudes manuales y sus
  fronteras horarias se conservan en el motor y se comprueban en las pruebas.

La etiqueta adicional `compass` permanece en el contrato y sus pruebas de
aislamiento de sesiones. Es compatibilidad de código; no implica conexión con
otra aplicación, cuenta o sistema.

## Validación local

Desde la raíz del repositorio:

```sh
python3 -m unittest discover -s backend/tests -v
python3 tools/test-pass-policy.py
```

Las pruebas utilizan directorios temporales, HTTP en loopback y SQLite temporal.
Sustituyen Gravity, notificaciones y temporizadores externos. No ejecutar el
motor contra servicios reales para reproducir estos resultados.

## Configuración y límites

`FOCUSGATE_BASE` permite cambiar el directorio base; su valor predeterminado es
este directorio. `FOCUSGATE_CONFIG` y `FOCUSGATE_MOBILE_ENV` permiten elegir los
archivos locales de configuración; por defecto son `config.env` y `mobile.env`.
La API llama al motor versionado en `server/friction`. `FOCUSGATE_LOCK` permite
cambiar la ubicación del lock local del motor.

[config.env.example](config.env.example) y [mobile.env.example](mobile.env.example)
son ejemplos inertes. No contienen rutas de un servicio activo ni credenciales.
Los ficheros `.env` y los datos generados quedan fuera de Git.

La API enlaza por defecto a `127.0.0.1:8765`. El shell web completo (HTML, CSS,
manifest y recursos de avatar) no estaba en la base versionada y no se reconstruye
aquí. El motor conserva dependencias de integración de red y del sistema;
este repositorio permite estudiar y probar su lógica, pero no incluye un
procedimiento de instalación ni garantiza un despliegue externo.
