# INFORME — Bóveda v1 (2026-12-06)

## Resultado
- **BUILD SUCCESSFUL** con `./gradlew assembleDebug` (3 min 35 s, a la primera).
- APK: `~/muse/proyectos/boveda/Boveda-v1-debug.apk`
  (copia de `app/build/outputs/apk/debug/app-debug.apk`)
- Tamaño: 16 400 304 bytes (~15,6 MB)
- SHA-256: 0d3186edd8e007508f0c06a909839bff4b7509e346a6e6781feb1763737ad9ce
- Badging: paquete `app.boveda`, versionName `1.0.0`, versionCode 1,
  minSdk 26, targetSdk 35, etiqueta «Bóveda».
- Permisos del APK (aapt dump permissions): SOLO
  app.boveda.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION (permiso interno de
  protección que genera AndroidX). **No hay permiso INTERNET** ni ningún otro.

## Qué es
Gestor de contraseñas Android de **código 100 % original** (sin copiar código,
recursos ni textos de ningún otro proyecto; solo la idea general de funciones:
bóveda, búsqueda, generador, TOTP, estética Material You). Licencia Apache 2.0
(archivo LICENSE en la raíz del proyecto). Sin telemetría, sin anuncios, sin red.

## Arquitectura
- Kotlin + Jetpack Compose (Material 3), actividad única, navegación por
  estado (sin librería de navegación). Dependencias mínimas: Compose BOM
  2024.12.01, material3, material-icons-extended, activity-compose, core-ktx.
- AGP 8.7.3, Kotlin 2.0.21, Gradle 8.9, compileSdk/targetSdk 35, minSdk 26.
- Tema Material You: color dinámico (dynamicDarkColorScheme /
  dynamicLightColorScheme) en Android 12+, con paleta propia de respaldo;
  sigue el tema claro/oscuro del sistema; componentes Material 3 en toda la
  UI (cards, FAB, botones segmentados, búsqueda, switches, slider).

## Diseño criptográfico
- Contraseña maestra → PBKDF2-HMAC-SHA256, 210 000 iteraciones, sal aleatoria
  de 16 bytes → clave AES-256.
- Contenido de la bóveda (JSON) cifrado con AES-256-GCM, IV aleatorio de
  12 bytes en cada guardado. Contraseña incorrecta = la etiqueta GCM no
  verifica y el desbloqueo falla sin filtrar datos.
- Un único archivo `boveda_vault.json` en filesDir (almacenamiento privado):
  { version, kdf { salt, iterations }, ciphertext }.
- TOTP: RFC 6238, HMAC-SHA1, 30 s, 6 dígitos, decodificador Base32 propio.
- Generador: SecureRandom, garantiza un carácter por conjunto activado y
  mezcla Fisher-Yates.
- Extras: FLAG_SECURE (sin capturas ni miniatura en recientes); autobloqueo
  al pasar la app a segundo plano (onStop de la actividad) — elección simple
  y documentada; allowBackup=false; portapapeles marcado como sensible en
  Android 13+ para contraseñas y códigos.

## Pantallas
Crear bóveda, Desbloquear, Lista (búsqueda + FAB + bloquear + generador),
Detalle (copiar campos, TOTP en vivo con cuenta atrás), Editor (3 tipos:
acceso / tarjeta / nota, con generador integrado) y Generador independiente.

## Cómo instalar el APK
1. Copiar `Boveda-v1-debug.apk` al teléfono.
2. Abrirlo y permitir «instalar apps desconocidas» para el gestor de archivos.
3. Es una build de depuración (firmada con la clave debug de este PC).

## Lo que v1 NO incluye (fases futuras)
- Sincronización con Bitwarden / Vaultwarden.
- Importación KeePass (KDBX).
- Autorrelleno de Android, passkeys.
- Desbloqueo biométrico.
- Watchtower (contraseñas filtradas/reutilizadas).
- Build release firmada con clave propia.

## Cadena de herramientas (en este PC, ~/muse/herramientas)
- JDK: OpenJDK 17 (Temurin, ya presente; suficiente para AGP 8.7).
- Android SDK en `~/muse/herramientas/android-sdk` (cmdline-tools 11076708,
  platform-tools, platforms;android-35, build-tools;35.0.0).
- Gradle 8.9 en `~/muse/herramientas/gradle-8.9` + wrapper en el proyecto.
- Recompilar: `cd ~/muse/proyectos/boveda`, exportar
  ANDROID_HOME=~/muse/herramientas/android-sdk y `./gradlew assembleDebug`.
  Registro de la compilación: build.log en la raíz del proyecto.

- Corrección (2026-12-06): en las pantallas de bienvenida y desbloqueo el título y el texto explicativo se veían negros sobre el fondo oscuro; ahora usan los colores del tema (onSurface / onSurfaceVariant). Sin cambio de versión (sigue 1.0.0).
