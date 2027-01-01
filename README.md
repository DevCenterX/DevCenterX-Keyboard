# Teclado DevCenterX

<p align="center"><img src="capturas/logo-v2.png" alt="Logo Teclado DevCenterX" width="128"></p>

Teclado Android en español, gratis y de código abierto, remodelado en la
**v2.0.0 Matrix**: fondo verde oscuro con lluvia binaria, teclas translúcidas
muy redondeadas, iconos vectoriales propios y enter azul en píldora. Todo
funciona en el teléfono: sin cuenta, sin anuncios y **sin permiso de
internet**.

## Descargar

APK en [Releases](https://github.com/DevCenterX/DevCenterX-Keyboard/releases):
`DevCenterX-Teclado.apk` (v2.0.0).

1. Instala el APK.
2. Abre «Teclado DevCenterX» y toca **1 · Activar teclado**.
3. Toca **2 · Elegir teclado** y elige Teclado DevCenterX.
4. Permite el micrófono solo si quieres dictado por voz.

Si Android no deja actualizar sobre una instalación anterior, desinstala la
anterior e instala esta.

## Capturas

| Matrix | Sugerencias | Ajustes |
|---|---|---|
| ![Teclado Matrix](capturas/teclado-matrix.png) | ![Sugerencias](capturas/teclado-sugerencias.png) | ![Ajustes](capturas/ajustes-matrix.png) |

| Portapapeles | Traductor | Emojis |
|---|---|---|
| ![Portapapeles](capturas/portapapeles-matrix.png) | ![Traductor](capturas/traductor-matrix.png) | ![Emojis](capturas/emojis-matrix.png) |

Vistas previas fieles al diseño, generadas con `capturas/generar_v2.py`.

## Funciones

- Español con ñ, fila de números, símbolos en 2 páginas y acentos con toque largo.
- Barra superior con iconos vectoriales: menú, portapapeles, traductor,
  editar texto (cursor, seleccionar, cortar, copiar, pegar) y micrófono.
- Sugerencias locales que aprenden tus palabras en el teléfono y
  autocorrección segura; solo aparecen mientras escribes.
- Portapapeles local: historial, fijar, borrar y pegar con un toque. No
  guarda códigos de 4 a 8 dígitos ni clips sensibles.
- Traductor local ES→EN/PT/FR y EN→ES, sin internet. Es un diccionario
  propio de frases y palabras frecuentes, no un traductor en la nube.
- Dictado por voz es-MX con el reconocimiento del teléfono.
- Emojis por categorías y recientes.
- Tema Matrix principal y Claro opcional, bloqueo de mayúsculas visible y
  animación sutil al presionar.
- Logo nuevo: X de DevCenterX sobre teclado Matrix con enter azul.

## Privacidad

- Sin permiso `INTERNET`, sin cuenta y sin anuncios.
- Solo pide `VIBRATE` y `RECORD_AUDIO` para el dictado.
- En campos de contraseña se apagan sugerencias, aprendizaje, voz y traductor.
- `allowBackup=false`: tus palabras y portapapeles no salen en copias de seguridad.

## Compilar

Requiere JDK 17 y Android SDK con plataforma 36 y build-tools 35.0.0.

```
export ANDROID_HOME=/ruta/a/android-sdk
./build-manual.sh
```

Genera `DevCenterX-Teclado.apk` firmado con una clave debug local. También se
puede abrir el proyecto con Gradle/Android Studio.

Paquete `com.devcenterx.teclado` · minSdk 26 · targetSdk 35 · versión 2.0.0.

## Licencia

MIT. Ver [LICENSE](LICENSE).
