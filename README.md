# Teclado DevCenterX

<p align="center"><img src="capturas/logo.png" alt="Logo Teclado DevCenterX" width="128"></p>

Teclado Android en español, gratis y de código abierto. La **v3.2.0** es
exacta a la captura de referencia Matrix —fondo verde oscuro con lluvia
binaria, teclas translúcidas muy redondeadas, iconos vectoriales propios y
enter azul en píldora— con el **tamaño fijo** medido de esa captura
(926×681): nada se mueve ni salta al presionar teclas ni cuando aparecen
sugerencias o paneles. Todo funciona en el teléfono: sin cuenta, sin
anuncios y **sin permiso de internet**.

## Descargar

APK en [Releases](https://github.com/DevCenterX/DevCenterX-Keyboard/releases):
`DevCenterX-Teclado.apk` (v3.2.0).

1. Instala el APK.
2. Abre «Teclado DevCenterX» y toca **1 · Activar teclado**.
3. Toca **2 · Elegir teclado** y elige Teclado DevCenterX.
4. Permite el micrófono solo si quieres dictado por voz.

Si Android no deja actualizar sobre una instalación anterior, desinstala la
anterior e instala esta.

## Capturas

Todas con el mismo tamaño de teclado (926×681), en reposo y escribiendo:

| Exacto a la captura | Escribiendo (sugerencias) | Menú |
|---|---|---|
| ![Teclado exacto](capturas/teclado-exacto.png) | ![Escribiendo](capturas/teclado-escribiendo.png) | ![Menú](capturas/teclado-menu.png) |

| Portapapeles | Traductor | Emojis |
|---|---|---|
| ![Portapapeles](capturas/teclado-portapapeles.png) | ![Traductor](capturas/teclado-traductor.png) | ![Emojis](capturas/teclado-emojis.png) |

| Configuración | Logo detallado |
|---|---|
| ![Configuración](capturas/configuracion.png) | ![Logo](capturas/logo.png) |

Vistas previas fieles al diseño, generadas con `capturas/generar_v3.py`.
La v3.2.0 trae logo detallado (teclado completo en miniatura, X central
verde, enter azul y lluvia binaria) y pantalla de configuración por
secciones con iconos vectoriales y poco texto.

## Funciones (tipo Gboard, locales)

- Español con ñ, fila de números, símbolos en 2 páginas y acentos con
  toque largo.
- Sugerencias 3 en la fila superior (mismo hueco que los iconos, sin
  desplazar nada), autocorrección conservadora, siguiente palabra y
  aprendizaje local; olvida una palabra con toque largo en su sugerencia.
- Deslizar para escribir (glide) con diccionario local, deslizar en borrar
  para borrar palabra, deslizar en espacio para mover el cursor y doble
  espacio = punto.
- Mayúsculas: shift, doble toque para bloqueo y autocapitalizar.
- Barra superior con iconos vectoriales: menú, portapapeles, traductor,
  editar texto (cursor, seleccionar, cortar, copiar, pegar) y micrófono.
- Portapapeles local estilo Gboard: tarjetas en 2 columnas, interruptor
  de historial, modo editar con lápiz, fijar/borrar, icono de enlace en
  URL y pegar con un toque. No guarda códigos sensibles.
- Traductor local con píldoras de idioma y campo propio: ES→EN/PT/FR y
  EN→ES, traducción en vivo y ✓ para insertar. Sin internet: es un
  diccionario propio de frases y palabras frecuentes, no nube.
- Dictado por voz es-MX con el reconocimiento del teléfono.
- Emojis por categorías, recientes, kaomoji y buscador. Sin GIFs: exigen
  servidor y este teclado no usa internet.
- Fila inferior contextual como Gboard: `/` + enter `→` en URL/búsqueda,
  `,` + enter `⏎` en texto, `@` en email, siempre con los mismos anchos.
- Ajustes: vibración, sonido, autocorrección, sugerencias, fila de
  números, tema Matrix/Claro, altura pequeña/exacta/grande (exacta por
  defecto) y modo una mano.
- Logo DevCenterX: X verde/blanca sobre teclado Matrix con enter azul.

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

Paquete `com.devcenterx.teclado` · minSdk 26 · targetSdk 35 · versión 3.2.0.

## Licencia

MIT. Ver [LICENSE](LICENSE).
