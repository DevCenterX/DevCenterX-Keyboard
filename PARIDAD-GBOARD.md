# Paridad Gboard — Teclado DevCenterX v6.0.0 (interno, honesto)

Regla: sin permiso INTERNET. Lo que en Google es servidor no se finge:
equivalente local real o declarado aquí y en Ajustes/README.

## Hecho (local, probado en JVM o en código)

### Escritura
- Glide (deslizar) ES/EN/PT/FR con corrección de trayectoria, contexto y
  aprendizaje; estela luminosa Matrix.
- Sugerencias (3), autocorrección (acentos, vecinas, transposiciones,
  pegadas, repetidas, contracciones EN), predicción siguiente palabra
  (bigramas/trigramas + personal), niveles suave/normal/fuerte.
- Aprendizaje que se entrena solo: palabra confirmada, corrección
  aceptada (sube confianza) / deshecha (baja y no se repite; 2 rechazos
  bloquean), glide aceptado/rechazado, emoji por contexto, frase
  repetida, uso de atajo. Pesos frecuencia × recencia (decaimiento
  ~30 días) × contexto, límites y limpieza, umbral adaptativo por
  aciertos/errores, panel Inteligencia con conteos y precisión.
- Diccionario personal editable y atajos/expansiones editables
  (Ajustes → Diccionario y atajos; menú página 3 → Diccionario).
- Mayúsculas automáticas, doble espacio = punto, puntuación inteligente
  (espacio antes/después de signos), borrar palabra/frase deslizando,
  cursor deslizando en espacio, selección y edición de texto completa,
  deshacer en pila (20 acciones).
- Idiomas: ES/EN completos; PT (QWERTY+ç) y FR (AZERTY) con layout,
  sugerencias y traductor básicos. Cambio de idioma: menú, espacio
  (toque largo) y Ajustes. Espacio muestra el idioma.
- Campos: numérico, teléfono, correo (@ y dominios), URL (/ y dominios),
  fecha (/ -), contraseñas sin aprendizaje ni sugerencias.
- Símbolos 2 páginas, acentos y variantes con toque largo, fila de
  números opcional, burbuja de tecla (popup) opcional.
- Placer al escribir: tecla que se hunde y regresa con muelle corto,
  háptica fina por niveles, sonido agradable por niveles, sugerencia
  central con micro-animación, enter/check con pulso confirmatorio,
  transiciones suaves. Todo ajustable/apagable en Ajustes.
  Nota: "144 Hz" depende de la pantalla del teléfono; las animaciones
  usan el vsync del sistema (ValueAnimator), sin trabajo pesado por frame.

### Paneles y funciones
- Menú 3 páginas (píldoras, puntos, deslizar, lápiz para editar barra).
- Portapapeles completo: historial, fijados, selección múltiple, borrar,
  fijar, nota fijada, interruptor, chip de copia fresca, sin guardar
  códigos sensibles ni en incógnito/contraseñas.
- Traductor local ES⇄EN, ES⇄PT, ES⇄FR (miles de entradas ES-EN con
  formas conjugadas; PT/FR básico). Cabecera alta sin aplastar filas.
- Emojis: buscador por palabra, categorías completas por rangos Unicode
  (1.237), recientes, fusión (combinaciones + crear con dos toques),
  emoji sugerido y aprendido.
- GIF locales animados generados en el teléfono (48, 6 categorías),
  pegatinas locales (36), kaomoji (116, 6 categorías).
- Edición de texto: cursor, seleccionar, todo, copiar, cortar, pegar,
  inicio/fin, borrar.
- Voz ES (es-ES) / US (en-US) con el reconocedor del teléfono; lo
  dictado también entrena (si no es incógnito/contraseña).
- Una mano (izq./der.), flotante compacto, tamaño/altura en 5 niveles,
  temas Matrix / Matrix suave / Claro, fondo Matrix real, Phosphor.
- Incógnito manual (menú/Ajustes) + respeto a
  IME_FLAG_NO_PERSONALIZED_LEARNING: no aprende ni guarda copias.
- Vibración y sonido ajustables/apagables, altura ajustable.
- Compartir el teclado (menú → Compartir).
- Importar/exportar diccionario + atajos + ajustes + aprendizaje a un
  archivo local elegido por el usuario (SAF); respaldo local sin nube
  y sin portapapeles. Importación corrupta no toca nada.

### Datos locales (conteos medidos en JVM)
- Formas ES 34.563 y EN 10.585 (vocabulario propio + morfología
  generada por reglas; sin listas de terceros). PT 340 / FR 335 básicos.
- Bigramas/trigramas: 30.688 pares por plantillas gramaticales
  (listas compartidas en memoria) + los aprendidos del usuario.
- Traducción ES-EN 28.338 entradas (base + conjugadas/plurales/género);
  ES-PT 491 y ES-FR 491 (básico, ida y vuelta).
- Emojis 1.237 codepoints Unicode; kaomoji 116; pegatinas 36; GIF 48.
- APK ~253 KB (<2 MB), permisos solo VIBRATE + RECORD_AUDIO.

### Estabilidad
- Diccionarios se calientan en segundo plano; al teclear no se parsea
  nada (modelo en caché) y el guardado va en segundo plano con debounce.
- Índices por letra (sugerir/corregir) y por primera+última (glide);
  DP con corte temprano y filas reutilizables.
- Datos corruptos: líneas malas se saltan; respaldo corrupto se guarda
  aparte y se empieza limpio sin tumbar el teclado.
- Aprendizaje con límites duros y poda; panel que falle cae a letras.
- Altura/posiciones estables: nada salta al presionar ni al aparecer
  sugerencias/paneles; traductor crece la ventana, no aplasta filas.

## Falta / no se finge (servidor Google o fuera de alcance local)
- GIF/pegatinas de catálogo en la nube (Tenor/Gboard): aquí son locales
  generados; se insertan como texto/emoji, no como archivo GIF real
  adjunto (muchas apps no aceptan GIF desde teclado sin red).
- Traducción neuronal y detección automática de idioma: diccionario
  local palabra/frase; PT/FR solo básico, sin otros idiomas.
- Sincronización entre dispositivos y copia en la nube del aprendizaje:
  solo archivo local exportable.
- Escritura a mano, teclado dividido (split), modo zurdo por arrastre
  libre del flotante (el flotante es compacto centrado, no arrastrable
  libre), temas con foto propia, sonidos personalizados.
- Corrección gramatical de frase completa y reescritura con IA.
- Búsqueda web integrada, asistente, portapapeles entre dispositivos.
- Dictado: depende del reconocedor instalado en el teléfono (puede ser
  del sistema); el teclado no envía audio por su cuenta (sin INTERNET).
- Emoji Kitchen real de Google: fusión local de dos emojis como texto.
- Predicción de emoji/pegatina contextual avanzada y sugerencias de
  respuestas (Smart Reply): solo emoji por palabra/aprendido.
- Accesibilidad avanzada tipo Gboard (acceso por interruptor, etc.):
  descripciones de contenido sí; modos especiales no.

## Licencias/origen de datos
- Vocabulario ES/EN/PT/FR y pares de traducción: escritos para
  DevCenterX en Dict.java/Lexicon.java + morfología por reglas en
  código. Sin listas descargadas de terceros.
- Iconos Phosphor Fill (MIT, LICENSE-PHOSPHOR.txt).
- Emojis: codepoints Unicode estándar renderizados por el sistema.
- Fondo Matrix: imagen oficial DevCenterX incrustada (sin EXIF).
