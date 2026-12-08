# MURMUR

App Android de comentarios anónimos: un muro público y una caja de texto. Sin registro, sin perfiles, sin chat.

Stack: Kotlin, Jetpack Compose, Material 3, Cloud Firestore y Firebase Anonymous Authentication.

## Origen y licencia

Derivada de `andyfriedl/murmur-android` (reutiliza el tema Compose, la tipografía Lexend, `LoadingOverlay` y los recursos del icono). **Ese repositorio no incluye archivo de licencia.** Antes de publicar esta app obtén permiso del autor o sustituye esos archivos. El código de datos, ViewModel, pantalla, reglas y workflow es nuevo.

## 1. Configurar Firebase (obligatorio)

1. En la consola de Firebase crea un proyecto.
2. Authentication > Sign-in method > activa **Anónimo**.
3. Firestore Database > crea la base de datos (modo producción).
4. Añade una app Android con el paquete `com.murmur.app` y descarga `google-services.json`.
5. Coloca el archivo en `app/google-services.json` (está en `.gitignore`; no lo subas al repo).
6. Despliega reglas e índices:
   ```
   npm install -g firebase-tools
   firebase login
   firebase use --add
   firebase deploy --only firestore:rules,firestore:indexes
   ```
   El índice compuesto (`status` + `createdAt`) tarda unos minutos en crearse.

## 2. Compilar en local

Requiere Android Studio reciente, JDK 17 y Gradle 8.9. El proyecto no incluye `gradlew`; el workflow lo genera y lo publica en el artefacto `gradle-wrapper-files`. Descárgalo y súbelo al repo (`gradlew`, `gradlew.bat`, `gradle/wrapper/`), o ejecuta `gradle wrapper --gradle-version 8.9` una vez.

```
gradle :app:assembleDebug
```
APK: `app/build/outputs/apk/debug/app-debug.apk`.

## 3. Compilar con GitHub Actions

1. Sube el proyecto a GitHub (rama `main`).
2. Settings > Secrets and variables > Actions > New repository secret: `GOOGLE_SERVICES_JSON` con el contenido completo de tu `google-services.json`.
3. Ejecuta Actions > Android CI > Run workflow (o haz push a `main`).
4. Descarga el APK desde el artefacto `murmur-debug-apk` (al final de la página de la ejecución, sección Artifacts). Si falla, descarga `murmur-logs`.

## 4. Parámetros

En `gradle.properties`: `murmur.maxCommentLength` (500) y `murmur.postCooldownSeconds` (30). Deben coincidir con `maxLen()` y `cooldownSeconds()` de `firestore.rules`; si los cambias, vuelve a desplegar las reglas.

## 5. Seguridad implementada

- Reglas: solo `content`, `createdAt` y `status`; longitud 1..500; sin contenido solo-espacios; `createdAt` = hora del servidor; `status` inicial `visible`.
- Límite de frecuencia en servidor: cada publicación escribe en lote `rateLimits/{uid}`; las reglas exigen 30 s entre publicaciones por sesión.
- El público solo lee comentarios `visible`. Editar y borrar requiere el claim `admin`.
- Ninguna credencial administrativa está en el APK.

**Límite conocido:** la autenticación anónima permite crear sesiones nuevas, así que el límite por usuario puede eludirse reinstalando la app o con scripts. Mitigación recomendada y no incluida: activar Firebase App Check (Play Integrity) con aplicación forzada en Firestore y Auth.

## 6. Administración (arquitectura)

El panel será una app independiente (por ejemplo web) que inicia sesión con una cuenta no anónima. Para otorgarle privilegios, ejecuta una vez `admin/set-admin-claim.js` desde un entorno de confianza (ver el encabezado del script). Con el claim `admin`, el panel puede, según las reglas:

- Leer todos los comentarios, incluidos `hidden`, con su `createdAt`.
- Ocultar: actualizar `status` a `hidden` (o volver a `visible`).
- Eliminar comentarios.

El panel no está implementado en este proyecto.
