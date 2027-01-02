# Teclado DevCenterX 6.1.0

Teclado Android en español e inglés, estilo Matrix verde, familiar como
Gboard y **100% local**: sin permiso de internet, sin cuenta y sin anuncios.

<p align="center"><img src="capturas/logo.png" alt="Logo Teclado DevCenterX" width="140"></p>

| Teclado | Traductor | Menú |
|---|---|---|
| ![Teclado](capturas/v61-teclado.png) | ![Traductor](capturas/v61-traductor.png) | ![Menú](capturas/v61-menu.png) |

| Portapapeles | Emojis | Tableta | Horizontal |
|---|---|---|---|
| ![Portapapeles](capturas/v61-portapapeles.png) | ![Emojis](capturas/v61-emojis.png) | ![Tableta](capturas/v61-tableta.png) | ![Horizontal](capturas/v61-horizontal.png) |

**Descargar:** [última release](https://github.com/DevCenterX/DevCenterX-Keyboard/releases/latest)

## Instalar
1. Descarga `DevCenterX-Teclado.apk` de la última release.
2. Instálalo y abre la app.
3. Sigue **Activar → Elegir teclado** y elige Teclado DevCenterX.
Si Android no deja actualizar sobre una instalación anterior, desinstala
la anterior e instala esta.

## Funciones
- Sugerencias, autocorrección profesional y predicción que **se entrenan
  solas en tu teléfono** (si deshaces una corrección, deja de insistir).
- Deslizar para escribir, borrar palabra/frase deslizando, cursor en el
  espacio, acentos con toque largo, deshacer.
- Portapapeles estilo Gboard: recientes, fijados, seleccionar, papelera.
- Traductor local Español ⇄ Inglés (y PT/FR básico) con ✓ para insertar.
- Emojis con buscador y fusión, GIF y pegatinas locales, kaomoji.
- Dictado por voz, editar texto, una mano, flotante, temas y alturas.
- Diccionario personal y atajos, incógnito que no aprende.
- Responsive: teléfonos chicos/grandes, plegables, tabletas, horizontal
  y pantalla partida, sin nada aplastado ni cortado.

## Privacidad
Sin permiso `INTERNET`. Solo `VIBRATE` y micrófono (para dictado).
Lo aprendido vive en tu teléfono, se puede ver, exportar y borrar en
Ajustes → Inteligencia. Nunca aprende en contraseñas.

## Paridad honesta
Lo que en Gboard depende de servidores de Google (GIF en la nube,
traducción neuronal, sincronización) no se finge: hay equivalente local
o está declarado en [PARIDAD-GBOARD.md](PARIDAD-GBOARD.md).

## Desarrollo
```bash
bash build-manual.sh   # compila y firma el APK (clave debug local)
```
Pruebas JVM (miles de aserciones, matriz de tamaños incluida):
ver [tests/](tests/) — `BrainTest`, `V6Test` y `MegaTest`.

## Comunidad
- [CONTRIBUTING.md](CONTRIBUTING.md) — cómo ayudar
- [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) — normas de convivencia
- [CHANGELOG.md](CHANGELOG.md) — historial de versiones

## Licencia
Código bajo licencia MIT (ver [LICENSE](LICENSE)).
Iconos [Phosphor](https://phosphoricons.com) (MIT, ver
`LICENSE-PHOSPHOR.txt`). El fondo Matrix y el logo son de DevCenterX.
