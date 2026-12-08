# Auditoría del repositorio original (andyfriedl/murmur-android)

Realizada leyendo el ZIP completo antes de modificar nada. Todo lo que aparece aquí fue comprobado en los archivos; lo que no se pudo comprobar está marcado.

## 1. Estructura

El ZIP contiene un único módulo Android "aplanado" (sin carpeta `app/`). Faltan `settings.gradle`, `gradlew`, `gradle.properties` y `libs.versions.toml`, por lo que el repositorio **no compila por sí solo**. Tampoco hay archivo `LICENSE`.

## 2. Puntos de entrada

- `MainActivity` (único LAUNCHER). Inicia sesión anónima en `onCreate` (línea 82) y aloja `StartScreen`/`AppNavHost`.
- `QRScannerActivity` (CameraX + ML Kit).
- Deep link `murmur://join` y filtro `text/plain` (NFC) en `MainActivity`.

## 3. Arquitectura

Compose de una sola Activity. Capa de datos con **Firebase Realtime Database** (`streams/{id}/members|creator|lastActive|nuked|deleted` y `murmurrelay/rooms/{id}/messages`). Mensajes cifrados mediante el módulo local `:murmurrelay_core` (ausente en el ZIP). Auth anónima. Dos flavors (`dev`/`prod`) con proyectos Firebase distintos.

## 4. Dependencias (build.gradle.kts del módulo)

| Dependencia | Uso | Decisión |
|---|---|---|
| `:murmurrelay_core` | cifrado/transporte del chat | eliminar (ausente y sin uso en MURMUR) |
| CameraX 1.2.3, ML Kit barcode 17.2.0, ZXing 3.5.2 | QR | eliminar |
| Lottie 6.4.0 | animación de carga | eliminar |
| firebase-database-ktx 20.3.0 | chat | sustituir por Firestore |
| firebase-auth-ktx | auth anónima | conservar (módulo `firebase-auth`) |
| navigation-compose 2.7.7, fragment-ktx | navegación multipantalla | eliminar (una sola pantalla) |
| Compose 1.6.5 fijado + BOM | UI | sustituir por BOM único |
| material-icons-extended, ui-text-google-fonts | iconos, fuentes remotas | eliminar |

Versiones de Gradle/AGP/Kotlin: **desconocidas** (estaban en el catálogo ausente). Solo se sabe: `compileSdk` 35, `minSdk` 26, Java 11 y plugin `kotlin.compose` (implica Kotlin 2.x).

## 5. Archivos

| Archivo | Decisión | Motivo |
|---|---|---|
| `ui/theme/Color.kt`, `Type.kt` | reutilizar | sin dependencias de código eliminado |
| `ui/theme/Theme.kt` | reutilizar simplificado | solo se conserva el esquema oscuro |
| `ui/theme/ExtraColors.kt` | eliminar | colores "pro" sin uso |
| `LoadingOverlay.kt` | reutilizar | sin dependencias |
| `res/` iconos, fuente Lexend | reutilizar | |
| `MainActivity.kt`, `AppNavHost.kt`, `Stream*.kt`, `QR*.kt`, `DeepLinkUtil.kt`, `FirebaseMurmurRelayTransport.kt`, `MurmurRelayChatClient.kt`, `ui/Dialogs.kt`, `ui/UiPrefs.kt` | eliminar | chat, salas, QR, relay. Dependencias cruzadas comprobadas: solo se referencian entre sí y con `murmurrelay` |
| `src/main/java/com/murmur/{firebase.json,.firebaserc,public/}` | eliminar | hosting del proyecto del autor |
| `google-services.json` ×3 | eliminar | proyectos Firebase del autor (`murmur-06660`, `murmur-dev-a4686`) |
| `*.aab` ×2 (~22 MB) | eliminar | binarios de release dentro del repo |
| tests de ejemplo | eliminar | plantillas vacías |

## 6. Seguridad del original

- No hay claves, contraseñas ni keystores en el código ni en los Gradle.
- Los `google-services.json` son configuración de cliente (identifican proyectos del autor).
- **Las reglas de Realtime Database no están en el repositorio**: no se puede auditar el acceso de la base original.
- `allowBackup="true"`, permiso `BILLING` sin uso visible y `CAMERA` solo para el QR.

## 7. Limitaciones de esta auditoría

No se ejecutó compilación ni pruebas: el sandbox no tiene Gradle, kotlinc, `javac` ni Android SDK, y no tiene acceso a red (comprobado). Las comprobaciones hechas fueron estáticas.
