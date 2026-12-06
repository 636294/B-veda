# Bóveda

Gestor de contraseñas para Android, **implementación original** escrita desde
cero, publicado bajo la licencia **Apache 2.0** (ver `LICENSE`).

Bóveda guarda tus accesos, tarjetas y notas en una bóveda local cifrada con
tu contraseña maestra. No tiene cuentas, no tiene servidores y no sale a la
red: la app **no declara el permiso INTERNET**, no incluye ningún SDK de
analítica, telemetría ni publicidad, y funciona por completo sin conexión.

## Características (v1)

- Crear y desbloquear la bóveda con contraseña maestra.
- Cifrado: PBKDF2-HMAC-SHA256 (210 000 iteraciones, sal aleatoria de 16 bytes)
  para derivar la clave y AES-256-GCM para cifrar el contenido.
- Tres tipos de elemento: accesos (usuario, contraseña, URL, TOTP), tarjetas
  y notas seguras, con crear / ver / editar / eliminar.
- Códigos TOTP en vivo (RFC 6238) con cuenta atrás de 30 segundos.
- Generador de contraseñas con `SecureRandom` (longitud y conjuntos a elegir).
- Búsqueda rápida por nombre y usuario.
- Autobloqueo al pasar la app a segundo plano y `FLAG_SECURE` contra
  capturas de pantalla.
- Interfaz Material 3 / Material You: color dinámico en Android 12+,
  tema claro/oscuro según el sistema y componentes Material 3.

## Lo que v1 NO incluye (fases futuras)

- Sincronización con servidores Bitwarden ni archivos KeePass (KDBX).
- Autorrelleno de Android, passkeys y desbloqueo biométrico.
- Watchtower (contraseñas filtradas o reutilizadas).

## Compilar

Requisitos: JDK 17+, Android SDK 35 y Gradle 8.9 (wrapper incluido).

```bash
./gradlew assembleDebug
# APK resultante: app/build/outputs/apk/debug/app-debug.apk
```

## Licencia

Copyright 2026 Joshua

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.

> Nota: si falta `gradle/wrapper/gradle-wrapper.jar` en el clon, regenéralo
> con cualquier Gradle 8.9 ejecutando `gradle wrapper --gradle-version 8.9`.
