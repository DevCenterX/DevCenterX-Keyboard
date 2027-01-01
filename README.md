# Teclado DevCenterX

Teclado Android en español, gratis y de código abierto, con estilo Material You de DevCenterX. Todo funciona en el teléfono: sin cuenta, sin anuncios y **sin permiso de internet**.

## Descargar

APK en [Releases](https://github.com/DevCenterX/DevCenterX-Keyboard/releases): `DevCenterX-Teclado.apk`.

1. Instala el APK.
2. Abre «Teclado DevCenterX» y toca **1 · Activar teclado**.
3. Toca **2 · Elegir teclado** y elige Teclado DevCenterX.
4. Permite el micrófono solo si quieres dictado por voz.

## Capturas

| Oscuro | Claro | Ajustes |
|---|---|---|
| ![Teclado oscuro](capturas/teclado-oscuro.png) | ![Teclado claro](capturas/teclado-claro.png) | ![Ajustes](capturas/ajustes-oscuro.png) |

| Portapapeles | Traductor |
|---|---|
| ![Portapapeles](capturas/portapapeles-oscuro.png) | ![Traductor](capturas/traductor-oscuro.png) |

Vistas previas fieles al diseño, generadas con `capturas/generar.py`.

## Funciones

- Español con ñ, fila de números, símbolos y acentos con toque largo.
- Sugerencias locales que aprenden tus palabras en el teléfono y autocorrección segura.
- Portapapeles local: historial de 30, fijar, borrar y pegar con un toque. No guarda códigos de 4 a 8 dígitos ni clips sensibles.
- Traductor local ES→EN/PT/FR y EN→ES, sin internet. Es un diccionario propio de frases y palabras frecuentes, no un traductor en la nube.
- Dictado por voz es-MX con el reconocimiento del teléfono.
- Emojis por categorías y recientes.
- Tema Auto, Claro u Oscuro, teclas redondeadas y botones píldora.
- Deslizar sobre la barra espaciadora mueve el cursor; doble espacio escribe un punto.

## Privacidad

- Sin permiso `INTERNET`, sin cuenta y sin anuncios.
- Solo pide `VIBRATE` y `RECORD_AUDIO` para el dictado.
- En campos de contraseña se apagan sugerencias, aprendizaje, voz y traductor.
- `allowBackup=false`: tus palabras y portapapeles no salen en copias de seguridad.

## Compilar

Requiere JDK 17 y Android SDK con plataforma 36 y build-tools 35.0.0.

```bash
export ANDROID_HOME=/ruta/a/android-sdk
./build-manual.sh
```

Genera `DevCenterX-Teclado.apk` firmado con una clave debug local. También se puede abrir el proyecto con Gradle/Android Studio.

Paquete `com.devcenterx.teclado` · minSdk 26 · targetSdk 35 · versión 1.0.0.

## Licencia

MIT. Ver [LICENSE](LICENSE).
