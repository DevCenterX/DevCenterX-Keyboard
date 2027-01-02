<p align="center">
  <img src="capturas/logo.png" alt="Logo Teclado DevCenterX" width="160">
</p>

<h1 align="center">Teclado DevCenterX 5.0.0</h1>

<p align="center">
  Teclado Android en español e inglés, estilo Matrix verde, con altura fija:
  nada se mueve al presionar ni cuando aparecen sugerencias o paneles.<br>
  <b>Todo local: sin permiso de internet, sin cuenta y sin anuncios.</b>
</p>

<p align="center">
  <a href="https://github.com/DevCenterX/DevCenterX-Keyboard/releases/latest"><b>Descargar APK (última versión)</b></a>
</p>

## Capturas

| Teclado | Sugerencias | Menú |
|---|---|---|
| ![Teclado Matrix](capturas/v5-teclado.png) | ![Sugerencias](capturas/v5-sugerencias.png) | ![Menú](capturas/v5-menu.png) |

| Portapapeles | Traductor | Emojis | Configuración |
|---|---|---|---|
| ![Portapapeles](capturas/v5-portapapeles.png) | ![Traductor](capturas/v5-traductor.png) | ![Emojis](capturas/v5-emojis.png) | ![Configuración](capturas/v5-configuracion.png) |

## Novedades 5.0.0

- Traductor y emojis/GIF/pegatinas crecen como Gboard con transición suave
  de 160 ms; ninguna fila se aplasta ni se corta el texto de ayuda.
- Paneles con entrada suave, sin teclas fantasma encimadas; desplazamiento
  de emojis y portapapeles sin rebote.
- Icono de mayúsculas por estado: contorno en minúsculas, relleno en una
  mayúscula y relleno con raya en bloqueo.
- Menú página 2 con etiquetas completas: Una mano, Compartir, Cambiar
  tamaño, Deshacer, Autocompletar, Siguiente idioma; Pegatina completa.
- GIF locales animados con categorías; emojis con categorías arriba;
  kaomoji Clásicos/Sonrisas/Amor/Abrazos.
- Símbolos sin emojis recientes encimados en la barra.

## Funciones

- Sugerencias que aprenden en el teléfono y autocorrección (español/inglés).
- Deslizar para escribir, borrar palabra deslizando y mover el cursor
  deslizando en la barra espaciadora.
- Acentos con toque largo, fila de números y símbolos estilo Gboard.
- Portapapeles completo: recientes y fijados, tarjetas, seleccionar,
  papelera, pin y notas fijadas. Los datos quedan solo en el teléfono.
- Traductor local estilo Gboard: píldoras Español ⇄ Inglés, traducción en
  vivo al escribir y ✓ para insertar.
- Emojis con buscador y categorías, GIF y pegatinas locales, kaomoji.
- Dictado por voz es-MX, editar texto, una mano, teclado flotante.
- Temas Matrix, Matrix suave y Claro, con el fondo Matrix oficial
  (lluvia binaria 0/1) incrustado en la app.
- Configuración por secciones: apariencia, escritura, funciones,
  sonido y vibración, privacidad y ajustes.
- Iconos Phosphor Fill (MIT, ver `LICENSE-PHOSPHOR.txt`).

## Privacidad

- **Sin permiso de internet**: el manifiesto no declara `INTERNET`.
  Sugerencias, portapapeles y traductor funcionan en el teléfono.
- Sin cuenta, sin anuncios y sin rastreo.
- El portapapeles no se guarda en campos de contraseña.

## Instalar

1. Descarga `DevCenterX-Teclado.apk` desde la
   [última versión](https://github.com/DevCenterX/DevCenterX-Keyboard/releases/latest).
2. Instala el APK y abre la app.
3. Sigue **Activar → Elegir teclado** y selecciona Teclado DevCenterX.

Si Android no deja actualizar sobre una instalación anterior (firma
distinta), desinstala la anterior e instala esta.

## Compilar desde el código

Requisitos: JDK 17 y Android SDK con `platforms;android-36` y
`build-tools;35.0.0`. Con `ANDROID_SDK_ROOT` (o `ANDROID_HOME`) y
`JAVA_HOME` definidos:

```bash
bash build-manual.sh
```

Genera `DevCenterX-Teclado.apk` firmado con una clave debug local
(`debug.keystore`, no se publica). El fondo Matrix y las capturas se
guardan en el repo como `.b64` y el script/workflow los materializa.

## Licencias

Iconos Phosphor: MIT (`LICENSE-PHOSPHOR.txt`).
