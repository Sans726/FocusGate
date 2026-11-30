# FocusGate

### Discipline by design.

**Your devices. Your rules.**

FocusGate explora una pregunta: **¿cómo cambia nuestra relación con una pantalla
cuando abrirla exige una decisión consciente?** Es un proyecto Android de
bienestar digital que combina reglas de acceso, pases temporales y una experiencia
visual que vuelve perceptible el cuidado de la atención.

La fricción deliberada es el material de diseño. La autonomía tecnológica es el
propósito: elegir las reglas de nuestros dispositivos y sostenerlas cuando la
intención inicial pierde fuerza.

<table>
  <tr>
    <td align="center"><img src="docs/images/schedule-washi.png" width="250" alt="Horario semanal vacío en el tema Sakura Washi, con paisaje y papel cálido" /></td>
    <td align="center"><img src="docs/images/schedule-editor.png" width="250" alt="Editor de una nueva franja, con ruedas de hora y categorías de acceso" /></td>
    <td align="center"><img src="docs/images/pass-keyring.png" width="250" alt="Pass Keyring listo para calibrar un pase de streaming" /></td>
  </tr>
  <tr>
    <td align="center">Definir un ritmo</td>
    <td align="center">Elegir los límites</td>
    <td align="center">Abrir con intención</td>
  </tr>
</table>

*Capturas reales existentes del proyecto. Se recortaron las barras del sistema;
el editor muestra un borrador sin guardar. No se generaron pantallas, sesiones
ni pases para esta presentación. [Procedencia visual](docs/visuals.md).*

## Del impulso a la decisión

Un límite que se desactiva con el mismo impulso que intenta contener resulta
frágil. FocusGate trabaja esa tensión con tres capas: una política explícita,
un acceso temporal acotado y una interfaz que invita a reconocer la decisión.

El recorrido comienza al clasificar aplicaciones. El Gate aplica las reglas;
el horario semanal define franjas permitidas; Pass Keyring permite solicitar
una apertura por categoría y duración. Al vencer la autorización, el perímetro
se cierra de nuevo. El estado remoto ambiguo o vencido conserva el cierre seguro.

| Experiencia | Implementación que se puede estudiar |
| --- | --- |
| Gate y reglas de aplicaciones | Servicio de Accesibilidad, política de acceso y almacenamiento local de reglas. |
| Pases temporales | Selección de categorías, cronógrafo, presupuesto de llaves y solicitudes idempotentes. |
| Horario semanal | Editor por día, revisiones de estado y autorizaciones limitadas a la franja vigente. |
| Seguridad y cuenta | Sesión cifrada en Android Keystore, segundo factor y gestión de sesiones en la API. |
| Perfil y Avatar Studio | Edición de perfil, carga de imagen, recorte y zoom. |
| Status y temas | Una Figura anónima expresa desgaste mediante postura, ambiente y lenguaje; paisajes y animación acompañan el estado. |

## Una experiencia artística con consecuencias técnicas

El papel washi, las ramas, los tonos naturales y la composición serena del tema
Sakura Washi aportan una pausa visual. La interfaz usa ilustración y movimiento
dibujados en Compose; la Figura de Status comparte esa intención narrativa.
El cuidado visual convive con decisiones verificables de acceso y tiempo.

La representación de integridad es una metáfora del producto. No constituye una
medición clínica ni demuestra una mejora del bienestar. Este caso de estudio
documenta ingeniería y diseño; no presenta resultados de un ensayo con usuarios.

## Cómo está construido

```mermaid
flowchart TD
    App[Android · Activities / Compose / ViewModels] --> Data[core:data · repositorios]
    App --> Domain[core:domain · políticas puras]
    Data --> Storage[core:storage · Keystore / reglas / snapshots]
    Data --> Network[core:network · contratos HTTP]
    Network --> API[Backend Python · contrato 2]
    API --> Engine[friction · política de pases y horarios]
    Engine --> DB[SQLite · estado y eventos]
    Engine --> Adapter[Integración de red · Pi-hole / temporizadores]
```

El [contenedor de dependencias](app/src/main/java/com/cherry/focusgate/FocusGateContainer.kt)
mantiene el ensamblado explícito. El dominio decide sin depender de Android;
los repositorios separan presentación, transporte y persistencia.
El [backend incluido](backend/README.md) procede de la implementación productiva
versionada, con su API, motor, pruebas y código web disponible.

| Decisión | Razón y coste |
| --- | --- |
| Políticas puras en `core:domain` | Probar fronteras horarias y permisos sin iniciar Android. La integración con el sistema sigue requiriendo validación física. |
| Cierre ante estado vencido | Una pérdida de red no se convierte en autorización. Puede restringir acceso hasta recuperar un estado válido. |
| `request_id` y revisiones de horario | Reintentar una petición no debe consumir otra llave ni autorizar una franja futura. |
| Keystore y repositorios | Aislar datos sensibles y efectos de red; conservar contratos comprobables desde los ViewModels. |
| Narrativa y dibujo en Compose | Vincular estado, tema y movimiento. Algunos archivos de presentación siguen siendo grandes y mantienen deuda de modularidad. |

## Ejecutar las comprobaciones

Requisitos: JDK 17, Android SDK 35 con Build Tools 35.0.0 y Python 3.10 o posterior.
La primera ejecución de Gradle descarga las dependencias declaradas.
Configura `ANDROID_HOME` o `sdk.dir` en un `local.properties` local.

```sh
./tools/verify-quality.sh
python3 tools/check-publication.py
```

El primer comando ejecuta pruebas JVM, integración Python, Lint Debug y compilación
Debug. Las pruebas Python emplean SQLite temporal y sustituyen las integraciones
externas; no requieren cuentas, teléfono ni servicios activos. El segundo revisa
archivos versionados, patrones sensibles, exclusiones, configuración de ejemplo,
fuentes y enlaces locales.

**El APK académico usa `https://focusgate.invalid` y una clave de ejemplo.**
Compila sin credenciales y no puede conectarse por defecto a un servicio real.
Debug añade el sufijo de paquete `.academic`. Para un laboratorio propio, consulta
[local.properties.example](local.properties.example) y el [alcance del backend](backend/README.md).
Una clave embebida en un cliente móvil no debe considerarse un secreto de servidor.

## Evidencia y límites

Esta edición deriva de la versión **1.3.21**, base `550959e`, exportada sin
historial privado. Las cifras de 210 commits, 45,686 líneas, 268 pruebas Android
registradas y 64 pruebas Python corresponden a la auditoría previa del proyecto
original; no describen el historial ni una medición nueva de esta edición.
Los resultados reproducidos aquí se registran en [Validación](docs/validation.md).

Accesibilidad, defensas frente a desactivación y temporizadores dependen del
fabricante y de la versión de Android. Las pruebas unitarias no garantizan su
comportamiento en todos los dispositivos. No se realizó una nueva prueba física
ni una evaluación de eficacia de bienestar para esta edición.

El backend conserva contratos y lógica, pero la exportación no incluye datos,
cuentas, archivos operativos ni todos los recursos del shell web original.
No ofrece un despliegue externo listo para producción. El paquete académico
tampoco es una actualización firmada de una instalación existente.

## Alcance de esta edición

Se conservaron código Android, módulos, contratos, backend versionado, pruebas
y herramientas de calidad pertinentes. Se excluyeron historial, APK históricos,
firmas, credenciales, datos reales, cachés, scripts de despliegue y documentación
operativa privada. No se incorporó la copia experimental externa.

Sora y Syne se redistribuyen bajo **SIL OFL 1.1**, con binarios contrastados y
avisos incluidos también en el APK. Los demás componentes revisados se detallan
en [Avisos de terceros](THIRD_PARTY_NOTICES.md).
**El código y los recursos propios no tienen una licencia de reutilización
otorgada en esta edición.** La decisión corresponde a su titular.
