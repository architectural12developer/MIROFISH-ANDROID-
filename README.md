# MIROFISH AI ANDROID

Aplicación Android nativa para controlar un backend MiroFish (Python/Flask). El APK Android no sustituye el motor de simulación: necesita un servidor MiroFish accesible y configurado.

## Estado de esta rama

Esta rama contiene correcciones de seguridad y persistencia:

- Migración Room 1 → 2 que añade los identificadores remotos sin eliminar proyectos ni registros locales.
- Eliminación de la migración destructiva automática.
- La importación ya no envía un archivo ficticio vacío cuando no se selecciona un documento.
- Validación de que exista un identificador remoto antes de construir un grafo o crear una simulación.
- La aplicación comprueba que la preparación de una simulación haya respondido correctamente antes de iniciarla.
- El cliente HTTP no registra los cuerpos completos de las peticiones, para evitar que documentos y prompts aparezcan en los logs.
- Se amplió el timeout de lectura para operaciones largas.
- Se añadió un workflow de GitHub Actions para ejecutar pruebas unitarias y construir el APK debug.

**No se declara que la app esté terminada ni que compile** hasta que el workflow de esta rama finalice correctamente. Las rutas y los DTO deben contrastarse con el backend Flask original; ese backend no está incluido en este repositorio Android.

## Requisitos

- Android Studio compatible con el Android Gradle Plugin configurado.
- JDK 17.
- Android SDK correspondiente al `compileSdk` configurado.
- Gradle 9.3.1 (versión indicada por `gradle/wrapper/gradle-wrapper.properties`).

## Compilar localmente

El repositorio actualmente no contiene el script `gradlew` ni `gradle-wrapper.jar`. Si tienes Gradle 9.3.1 instalado, desde la raíz ejecuta:

```bash
gradle testDebugUnitTest assembleDebug
```

Para generar los archivos del wrapper en tu copia local:

```bash
gradle wrapper --gradle-version 9.3.1 --distribution-type bin
./gradlew testDebugUnitTest assembleDebug
```

El APK debug, si la compilación termina correctamente, queda en:

`app/build/outputs/apk/debug/app-debug.apk`

## Obtener el APK desde GitHub

1. Abre la pestaña **Actions** del repositorio.
2. Selecciona el workflow **Android APK**.
3. Abre la ejecución correspondiente a la rama que quieres probar.
4. Espera a que termine correctamente el trabajo **build-debug**.
5. Descarga el artefacto **MIROFISH-AI-Android-debug**.

El artefacto solo se publica si las pruebas y la compilación terminan correctamente.

## Configurar el backend

En Ajustes de la aplicación configura la URL base de un servidor Flask accesible desde el teléfono. Para un dispositivo físico normalmente se requiere una URL HTTPS pública. `10.0.2.2` solo sirve para acceder al host desde el emulador Android.

No guardes claves de proveedores LLM, Zep ni credenciales privadas dentro del APK.

## Pendiente de validar

- Comparar métodos, cuerpos JSON y estructuras de respuesta con `backend/app/api/graph.py`, `simulation.py` y `report.py` del backend original.
- Implementar y probar selección real de documentos Android mediante SAF/Activity Result API.
- Completar seguimiento de tareas, progreso, estado de simulación y persistencia del historial de conversación.
- Añadir pruebas automatizadas para migración Room, parseo HTTP y flujo de proyecto/grafo/simulación/informe.
- Ejecutar el workflow y corregir cualquier error de compilación que reporte.
