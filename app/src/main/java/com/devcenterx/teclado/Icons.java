package com.devcenterx.teclado;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;
import java.util.ArrayList;
import java.util.List;

/**
 * Iconos Phosphor Fill (phosphor-icons/core, licencia MIT; ver
 * LICENSE-PHOSPHOR.txt y Acerca de): paths EXACTOS de la librería
 * (caja 256x256), rellenos profesionales, distintos a Gboard pero con
 * la misma familiaridad. Escala óptica uniforme y tamaño grande en
 * barra, teclas, menú y ajustes: nada de "patillas".
 * Nunca emojis ni glifos como icono.
 * El LOGO es marca propia DevCenterX, no de Phosphor.
 */
final class Icons {
    enum Kind { GRID, CLIPBOARD, TRANSLATE, CURSOR, MIC, SHIFT, SHIFT_ON, CAPS, DELETE, EMOJI, ENTER, RETURN, PIN, TRASH, CLOSE, CHECK, SETTINGS, HIDE, GLOBE, CHEVRON_LEFT, CHEVRON_UP, CHEVRON_DOWN, CHEVRON_RIGHT, HOME_CURSOR, END_CURSOR, FLOATING, RESIZE, PALETTE, GIF, STICKER, PLUS, MAP_PIN, LOCK, COPY, CUT, PASTE, SELECT_ALL, ARROW_LEFT, ARROW_RIGHT, ARROW_UP, ARROW_DOWN, KEYBOARD, SHIELD, SPARKLE, SEARCH, HAND, SOUND, BACK, PENCIL, LINK, SWAP, TOGGLE_ON, TOGGLE_OFF, PHONE, MAIL, SHARE, UNDO, CHEVRONS_DOWN, LOGO }

    private static String phosphorPath(Kind kind) {
        switch (kind) {
            case GRID: return "M120,56v48a16,16,0,0,1-16,16H56a16,16,0,0,1-16-16V56A16,16,0,0,1,56,40h48A16,16,0,0,1,120,56Zm80-16H152a16,16,0,0,0-16,16v48a16,16,0,0,0,16,16h48a16,16,0,0,0,16-16V56A16,16,0,0,0,200,40Zm-96,96H56a16,16,0,0,0-16,16v48a16,16,0,0,0,16,16h48a16,16,0,0,0,16-16V152A16,16,0,0,0,104,136Zm96,0H152a16,16,0,0,0-16,16v48a16,16,0,0,0,16,16h48a16,16,0,0,0,16-16V152A16,16,0,0,0,200,136Z"; // phosphor:squares-four
            case CLIPBOARD: return "M200,32H163.74a47.92,47.92,0,0,0-71.48,0H56A16,16,0,0,0,40,48V216a16,16,0,0,0,16,16H200a16,16,0,0,0,16-16V48A16,16,0,0,0,200,32Zm-72,0a32,32,0,0,1,32,32H96A32,32,0,0,1,128,32Zm32,128H96a8,8,0,0,1,0-16h64a8,8,0,0,1,0,16Zm0-32H96a8,8,0,0,1,0-16h64a8,8,0,0,1,0,16Z"; // phosphor:clipboard-text
            case TRANSLATE: return "M160,129.89,175.06,160H144.94l6.36-12.7v0ZM224,48V208a16,16,0,0,1-16,16H48a16,16,0,0,1-16-16V48A16,16,0,0,1,48,32H208A16,16,0,0,1,224,48ZM207.16,188.42l-40-80a8,8,0,0,0-14.32,0L139.66,134.8a62.31,62.31,0,0,1-23.61-10A79.61,79.61,0,0,0,135.6,80H152a8,8,0,0,0,0-16H112V56a8,8,0,0,0-16,0v8H56a8,8,0,0,0,0,16h63.48a63.73,63.73,0,0,1-15.3,34.05,65.93,65.93,0,0,1-9-13.61,8,8,0,0,0-14.32,7.12,81.75,81.75,0,0,0,11.4,17.15A63.62,63.62,0,0,1,56,136a8,8,0,0,0,0,16,79.56,79.56,0,0,0,48.11-16.13,78.33,78.33,0,0,0,28.18,13.66l-19.45,38.89a8,8,0,0,0,14.32,7.16L136.94,176h46.12l9.78,19.58a8,8,0,1,0,14.32-7.16Z"; // phosphor:translate
            case CURSOR: return "M208,32H48A16,16,0,0,0,32,48V208a16,16,0,0,0,16,16H208a16,16,0,0,0,16-16V48A16,16,0,0,0,208,32Zm-64,88a8,8,0,0,1,0,16h-8v24a16,16,0,0,0,16,16h8a8,8,0,0,1,0,16h-8a31.92,31.92,0,0,1-24-10.87A31.92,31.92,0,0,1,104,192H96a8,8,0,0,1,0-16h8a16,16,0,0,0,16-16V136h-8a8,8,0,0,1,0-16h8V96a16,16,0,0,0-16-16H96a8,8,0,0,1,0-16h8a31.92,31.92,0,0,1,24,10.87A31.92,31.92,0,0,1,152,64h8a8,8,0,0,1,0,16h-8a16,16,0,0,0-16,16v24Z"; // phosphor:cursor-text
            case MIC: return "M80,128V64a48,48,0,0,1,96,0v64a48,48,0,0,1-96,0Zm128,0a8,8,0,0,0-16,0,64,64,0,0,1-128,0,8,8,0,0,0-16,0,80.11,80.11,0,0,0,72,79.6V240a8,8,0,0,0,16,0V207.6A80.11,80.11,0,0,0,208,128Z"; // phosphor:microphone
            case SHIFT: return "M231.39,123.06A8,8,0,0,1,224,128H184v80a16,16,0,0,1-16,16H88a16,16,0,0,1-16-16V128H32a8,8,0,0,1-5.66-13.66l96-96a8,8,0,0,1,11.32,0l96,96A8,8,0,0,1,231.39,123.06Z"; // phosphor:arrow-fat-up
            case SHIFT_ON: return "M231.39,123.06A8,8,0,0,1,224,128H184v80a16,16,0,0,1-16,16H88a16,16,0,0,1-16-16V128H32a8,8,0,0,1-5.66-13.66l96-96a8,8,0,0,1,11.32,0l96,96A8,8,0,0,1,231.39,123.06Z"; // phosphor:arrow-fat-up
            case CAPS: return "M184,216a8,8,0,0,1-8,8H80a8,8,0,0,1,0-16h96A8,8,0,0,1,184,216Zm45.66-101.66-96-96a8,8,0,0,0-11.32,0l-96,96A8,8,0,0,0,32,128H72v24a8,8,0,0,0,8,8h96a8,8,0,0,0,8-8V128h40a8,8,0,0,0,5.66-13.66ZM176,176H80a8,8,0,0,0,0,16h96a8,8,0,0,0,0-16Z"; // phosphor:arrow-fat-lines-up
            case DELETE: return "M216,40H68.53a16.12,16.12,0,0,0-13.72,7.77L9.14,123.88a8,8,0,0,0,0,8.24l45.67,76.11h0A16.11,16.11,0,0,0,68.53,216H216a16,16,0,0,0,16-16V56A16,16,0,0,0,216,40ZM165.66,146.34a8,8,0,0,1-11.32,11.32L136,139.31l-18.35,18.35a8,8,0,0,1-11.31-11.32L124.69,128l-18.35-18.34a8,8,0,1,1,11.31-11.32L136,116.69l18.34-18.35a8,8,0,0,1,11.32,11.32L147.31,128Z"; // phosphor:backspace
            case EMOJI: return "M128,24A104,104,0,1,0,232,128,104.11,104.11,0,0,0,128,24Zm0,192a88,88,0,1,1,88-88A88.1,88.1,0,0,1,128,216ZM80,108a12,12,0,1,1,12,12A12,12,0,0,1,80,108Zm96,0a12,12,0,1,1-12-12A12,12,0,0,1,176,108Zm-1.07,48c-10.29,17.79-27.4,28-46.93,28s-36.63-10.2-46.92-28a8,8,0,1,1,13.84-8c7.47,12.91,19.21,20,33.08,20s25.61-7.1,33.07-20a8,8,0,0,1,13.86,8Z"; // phosphor:smiley-regular
            case ENTER: return "M221.66,133.66l-72,72A8,8,0,0,1,136,200V136H40a8,8,0,0,1,0-16h96V56a8,8,0,0,1,13.66-5.66l72,72A8,8,0,0,1,221.66,133.66Z"; // phosphor:arrow-right
            case RETURN: return "M200,32V176a8,8,0,0,1-8,8H104v40a8,8,0,0,1-13.66,5.66l-48-48a8,8,0,0,1,0-11.32l48-48A8,8,0,0,1,104,128v40h80V32a8,8,0,0,1,16,0Z"; // phosphor:arrow-elbow-down-left
            case PIN: return "M235.33,104l-53.47,53.65c4.56,12.67,6.45,33.89-13.19,60A15.93,15.93,0,0,1,157,224c-.38,0-.75,0-1.13,0a16,16,0,0,1-11.32-4.69L96.29,171,53.66,213.66a8,8,0,0,1-11.32-11.32L85,159.71l-48.3-48.3A16,16,0,0,1,38,87.63c25.42-20.51,49.75-16.48,60.4-13.14L152,20.7a16,16,0,0,1,22.63,0l60.69,60.68A16,16,0,0,1,235.33,104Z"; // phosphor:push-pin
            case TRASH: return "M216,48H176V40a24,24,0,0,0-24-24H104A24,24,0,0,0,80,40v8H40a8,8,0,0,0,0,16h8V208a16,16,0,0,0,16,16H192a16,16,0,0,0,16-16V64h8a8,8,0,0,0,0-16ZM112,168a8,8,0,0,1-16,0V104a8,8,0,0,1,16,0Zm48,0a8,8,0,0,1-16,0V104a8,8,0,0,1,16,0Zm0-120H96V40a8,8,0,0,1,8-8h48a8,8,0,0,1,8,8Z"; // phosphor:trash
            case CLOSE: return "M64,32L128,96L192,32L224,64L160,128L224,192L192,224L128,160L64,224L32,192L96,128L32,64Z"; // X limpia como captura (sin cuadrado)
            case CHECK: return "M216,40H40A16,16,0,0,0,24,56V200a16,16,0,0,0,16,16H216a16,16,0,0,0,16-16V56A16,16,0,0,0,216,40ZM205.66,85.66l-96,96a8,8,0,0,1-11.32,0l-40-40a8,8,0,0,1,11.32-11.32L104,164.69l90.34-90.35a8,8,0,0,1,11.32,11.32Z"; // phosphor:check
            case SETTINGS: return "M216,130.16q.06-2.16,0-4.32l14.92-18.64a8,8,0,0,0,1.48-7.06,107.6,107.6,0,0,0-10.88-26.25,8,8,0,0,0-6-3.93l-23.72-2.64q-1.48-1.56-3-3L186,40.54a8,8,0,0,0-3.94-6,107.29,107.29,0,0,0-26.25-10.86,8,8,0,0,0-7.06,1.48L130.16,40Q128,40,125.84,40L107.2,25.11a8,8,0,0,0-7.06-1.48A107.6,107.6,0,0,0,73.89,34.51a8,8,0,0,0-3.93,6L67.32,64.27q-1.56,1.49-3,3L40.54,70a8,8,0,0,0-6,3.94,107.71,107.71,0,0,0-10.87,26.25,8,8,0,0,0,1.49,7.06L40,125.84Q40,128,40,130.16L25.11,148.8a8,8,0,0,0-1.48,7.06,107.6,107.6,0,0,0,10.88,26.25,8,8,0,0,0,6,3.93l23.72,2.64q1.49,1.56,3,3L70,215.46a8,8,0,0,0,3.94,6,107.71,107.71,0,0,0,26.25,10.87,8,8,0,0,0,7.06-1.49L125.84,216q2.16.06,4.32,0l18.64,14.92a8,8,0,0,0,7.06,1.48,107.21,107.21,0,0,0,26.25-10.88,8,8,0,0,0,3.93-6l2.64-23.72q1.56-1.48,3-3L215.46,186a8,8,0,0,0,6-3.94,107.71,107.71,0,0,0,10.87-26.25,8,8,0,0,0-1.49-7.06ZM128,168a40,40,0,1,1,40-40A40,40,0,0,1,128,168Z"; // phosphor:gear
            case HIDE: return "M213.66,101.66l-80,80a8,8,0,0,1-11.32,0l-80-80A8,8,0,0,1,48,88H208a8,8,0,0,1,5.66,13.66Z"; // phosphor:caret-down
            case GLOBE: return "M128,24h0A104,104,0,1,0,232,128,104.12,104.12,0,0,0,128,24Zm78.36,64H170.71a135.28,135.28,0,0,0-22.3-45.6A88.29,88.29,0,0,1,206.37,88ZM216,128a87.61,87.61,0,0,1-3.33,24H174.16a157.44,157.44,0,0,0,0-48h38.51A87.61,87.61,0,0,1,216,128ZM128,43a115.27,115.27,0,0,1,26,45H102A115.11,115.11,0,0,1,128,43ZM102,168H154a115.11,115.11,0,0,1-26,45A115.27,115.27,0,0,1,102,168Zm-3.9-16a140.84,140.84,0,0,1,0-48h59.88a140.84,140.84,0,0,1,0,48Zm50.35,61.6a135.28,135.28,0,0,0,22.3-45.6h35.66A88.29,88.29,0,0,1,148.41,213.6Z"; // phosphor:globe
            case CHEVRON_LEFT: return "M168,48V208a8,8,0,0,1-13.66,5.66l-80-80a8,8,0,0,1,0-11.32l80-80A8,8,0,0,1,168,48Z"; // phosphor:caret-left
            case CHEVRON_UP: return "M215.39,163.06A8,8,0,0,1,208,168H48a8,8,0,0,1-5.66-13.66l80-80a8,8,0,0,1,11.32,0l80,80A8,8,0,0,1,215.39,163.06Z"; // phosphor:caret-up
            case CHEVRON_DOWN: return "M213.66,101.66l-80,80a8,8,0,0,1-11.32,0l-80-80A8,8,0,0,1,48,88H208a8,8,0,0,1,5.66,13.66Z"; // phosphor:caret-down
            case CHEVRON_RIGHT: return "M181.66,133.66l-80,80A8,8,0,0,1,88,208V48a8,8,0,0,1,13.66-5.66l80,80A8,8,0,0,1,181.66,133.66Z"; // phosphor:caret-right
            case HOME_CURSOR: return "M48,40V216a8,8,0,0,1-16,0V40a8,8,0,0,1,16,0Zm176,80H152V56a8,8,0,0,0-13.66-5.66l-72,72a8,8,0,0,0,0,11.32l72,72A8,8,0,0,0,152,200V136h72a8,8,0,0,0,0-16Z"; // phosphor:arrow-line-left
            case END_CURSOR: return "M224,40V216a8,8,0,0,1-16,0V40a8,8,0,0,1,16,0ZM117.66,50.34A8,8,0,0,0,104,56v64H32a8,8,0,0,0,0,16h72v64a8,8,0,0,0,13.66,5.66l72-72a8,8,0,0,0,0-11.32Z"; // phosphor:arrow-line-right
            case FLOATING: return "M216,48H40A16,16,0,0,0,24,64V192a16,16,0,0,0,16,16H216a16,16,0,0,0,16-16V64A16,16,0,0,0,216,48Zm0,144H136V128h80v64Z"; // phosphor:picture-in-picture
            case RESIZE: return "M144,120v88a8,8,0,0,1-8,8H48a8,8,0,0,1-8-8V120a8,8,0,0,1,8-8h88A8,8,0,0,1,144,120Zm64,56a8,8,0,0,0-8,8v16H176a8,8,0,0,0,0,16h24a16,16,0,0,0,16-16V184A8,8,0,0,0,208,176Zm0-72a8,8,0,0,0-8,8v32a8,8,0,0,0,16,0V112A8,8,0,0,0,208,104Zm-8-64H184a8,8,0,0,0,0,16h16V72a8,8,0,0,0,16,0V56A16,16,0,0,0,200,40Zm-56,0H112a8,8,0,0,0,0,16h32a8,8,0,0,0,0-16ZM48,88a8,8,0,0,0,8-8V56H72a8,8,0,0,0,0-16H56A16,16,0,0,0,40,56V80A8,8,0,0,0,48,88Z"; // phosphor:resize
            case PALETTE: return "M200.77,53.89A103.27,103.27,0,0,0,128,24h-1.07A104,104,0,0,0,24,128c0,43,26.58,79.06,69.36,94.17A32,32,0,0,0,136,192a16,16,0,0,1,16-16h46.21a31.81,31.81,0,0,0,31.2-24.88,104.43,104.43,0,0,0,2.59-24A103.28,103.28,0,0,0,200.77,53.89ZM84,168a12,12,0,1,1,12-12A12,12,0,0,1,84,168Zm0-56a12,12,0,1,1,12-12A12,12,0,0,1,84,112Zm44-24a12,12,0,1,1,12-12A12,12,0,0,1,128,88Zm44,24a12,12,0,1,1,12-12A12,12,0,0,1,172,112Z"; // phosphor:palette
            case GIF: return "M216,40H40A16,16,0,0,0,24,56V200a16,16,0,0,0,16,16H216a16,16,0,0,0,16-16V56A16,16,0,0,0,216,40ZM112,144a32,32,0,0,1-64,0V112a32,32,0,0,1,55.85-21.33,8,8,0,1,1-11.92,10.66A16,16,0,0,0,64,112v32a16,16,0,0,0,32,0v-8H88a8,8,0,0,1,0-16h16a8,8,0,0,1,8,8Zm32,24a8,8,0,0,1-16,0V88a8,8,0,0,1,16,0Zm60-72H176v24h20a8,8,0,0,1,0,16H176v32a8,8,0,0,1-16,0V88a8,8,0,0,1,8-8h36a8,8,0,0,1,0,16Z"; // phosphor:gif
            case STICKER: return "M168,32H88A56.06,56.06,0,0,0,32,88v80a56.06,56.06,0,0,0,56,56h48a8.07,8.07,0,0,0,2.53-.41c26.23-8.75,76.31-58.83,85.06-85.06A8.07,8.07,0,0,0,224,136V88A56.06,56.06,0,0,0,168,32ZM136,207.42V176a40,40,0,0,1,40-40h31.42C198.16,157.55,157.55,198.16,136,207.42Z"; // phosphor:sticker
            case PLUS: return "M208,32H48A16,16,0,0,0,32,48V208a16,16,0,0,0,16,16H208a16,16,0,0,0,16-16V48A16,16,0,0,0,208,32ZM184,136H136v48a8,8,0,0,1-16,0V136H72a8,8,0,0,1,0-16h48V72a8,8,0,0,1,16,0v48h48a8,8,0,0,1,0,16Z"; // phosphor:plus
            case MAP_PIN: return "M128,16a88.1,88.1,0,0,0-88,88c0,75.3,80,132.17,83.41,134.55a8,8,0,0,0,9.18,0C136,236.17,216,179.3,216,104A88.1,88.1,0,0,0,128,16Zm0,56a32,32,0,1,1-32,32A32,32,0,0,1,128,72Z"; // phosphor:map-pin
            case LOCK: return "M208,80H176V56a48,48,0,0,0-96,0V80H48A16,16,0,0,0,32,96V208a16,16,0,0,0,16,16H208a16,16,0,0,0,16-16V96A16,16,0,0,0,208,80Zm-80,84a12,12,0,1,1,12-12A12,12,0,0,1,128,164Zm32-84H96V56a32,32,0,0,1,64,0Z"; // phosphor:lock
            case COPY: return "M216,32H88a8,8,0,0,0-8,8V80H40a8,8,0,0,0-8,8V216a8,8,0,0,0,8,8H168a8,8,0,0,0,8-8V176h40a8,8,0,0,0,8-8V40A8,8,0,0,0,216,32Zm-8,128H176V88a8,8,0,0,0-8-8H96V48H208Z"; // phosphor:copy
            case CUT: return "M236.52,187.09l-143-97.87a36,36,0,1,0-14.38,17.27l21.39,21.69L79.15,149.54l0,0a35.91,35.91,0,1,0,14.38,17.27l26.91-18.41L170,198.64a32.26,32.26,0,0,0,22.7,9.37,31.52,31.52,0,0,0,4.11-.27l.28,0,36.27-6.11a8,8,0,0,0,3.19-14.5Zm-162.38-97A20,20,0,1,1,80,76,20,20,0,0,1,74.14,90.13Zm0,104A20,20,0,1,1,80,180,20,20,0,0,1,74.14,194.15Zm61-101.5L169.94,57.4a32.19,32.19,0,0,1,26.84-9.14l.28,0,36,6.07a8.21,8.21,0,0,1,6.09,4.42,8,8,0,0,1-2.67,10.12l-69.93,47.85a4,4,0,0,1-4.51,0l-26.31-18A4,4,0,0,1,135.18,92.65Z"; // phosphor:scissors
            case PASTE: return "M200,32H163.74a47.92,47.92,0,0,0-71.48,0H56A16,16,0,0,0,40,48V216a16,16,0,0,0,16,16H200a16,16,0,0,0,16-16V48A16,16,0,0,0,200,32Zm-72,0a32,32,0,0,1,32,32H96A32,32,0,0,1,128,32Z"; // phosphor:clipboard
            case SELECT_ALL: return "M104,40a8,8,0,0,1,8-8h32a8,8,0,0,1,0,16H112A8,8,0,0,1,104,40Zm40,168H112a8,8,0,0,0,0,16h32a8,8,0,0,0,0-16ZM208,32H184a8,8,0,0,0,0,16h24V72a8,8,0,0,0,16,0V48A16,16,0,0,0,208,32Zm8,72a8,8,0,0,0-8,8v32a8,8,0,0,0,16,0V112A8,8,0,0,0,216,104Zm0,72a8,8,0,0,0-8,8v24H184a8,8,0,0,0,0,16h24a16,16,0,0,0,16-16V184A8,8,0,0,0,216,176ZM40,152a8,8,0,0,0,8-8V112a8,8,0,0,0-16,0v32A8,8,0,0,0,40,152Zm32,56H48V184a8,8,0,0,0-16,0v24a16,16,0,0,0,16,16H72a8,8,0,0,0,0-16ZM40,80a8,8,0,0,0,8-8V48H72a8,8,0,0,0,0-16H48A16,16,0,0,0,32,48V72A8,8,0,0,0,40,80Zm144,96V80a8,8,0,0,0-8-8H80a8,8,0,0,0-8,8v96a8,8,0,0,0,8,8h96A8,8,0,0,0,184,176Z"; // phosphor:selection-all
            case ARROW_LEFT: return "M224,128a8,8,0,0,1-8,8H120v64a8,8,0,0,1-13.66,5.66l-72-72a8,8,0,0,1,0-11.32l72-72A8,8,0,0,1,120,56v64h96A8,8,0,0,1,224,128Z"; // phosphor:arrow-left
            case ARROW_RIGHT: return "M221.66,133.66l-72,72A8,8,0,0,1,136,200V136H40a8,8,0,0,1,0-16h96V56a8,8,0,0,1,13.66-5.66l72,72A8,8,0,0,1,221.66,133.66Z"; // phosphor:arrow-right
            case ARROW_UP: return "M207.39,115.06A8,8,0,0,1,200,120H136v96a8,8,0,0,1-16,0V120H56a8,8,0,0,1-5.66-13.66l72-72a8,8,0,0,1,11.32,0l72,72A8,8,0,0,1,207.39,115.06Z"; // phosphor:arrow-up
            case ARROW_DOWN: return "M205.66,149.66l-72,72a8,8,0,0,1-11.32,0l-72-72A8,8,0,0,1,56,136h64V40a8,8,0,0,1,16,0v96h64a8,8,0,0,1,5.66,13.66Z"; // phosphor:arrow-down
            case KEYBOARD: return "M224,48H32A16,16,0,0,0,16,64V192a16,16,0,0,0,16,16H224a16,16,0,0,0,16-16V64A16,16,0,0,0,224,48ZM64,168H48a8,8,0,0,1,0-16H64a8,8,0,0,1,0,16Zm96,0H96a8,8,0,0,1,0-16h64a8,8,0,0,1,0,16Zm48,0H192a8,8,0,0,1,0-16h16a8,8,0,0,1,0,16Zm0-32H48a8,8,0,0,1,0-16H208a8,8,0,0,1,0,16Zm0-32H48a8,8,0,0,1,0-16H208a8,8,0,0,1,0,16Z"; // phosphor:keyboard
            case SHIELD: return "M208,40H48A16,16,0,0,0,32,56v56c0,52.72,25.52,84.67,46.93,102.19,23.06,18.86,46,25.26,47,25.53a8,8,0,0,0,4.2,0c1-.27,23.91-6.67,47-25.53C198.48,196.67,224,164.72,224,112V56A16,16,0,0,0,208,40Zm-34.32,69.66-56,56a8,8,0,0,1-11.32,0l-24-24a8,8,0,0,1,11.32-11.32L112,148.69l50.34-50.35a8,8,0,0,1,11.32,11.32Z"; // phosphor:shield-check
            case SPARKLE: return "M208,144a15.78,15.78,0,0,1-10.42,14.94L146,178l-19,51.62a15.92,15.92,0,0,1-29.88,0L78,178l-51.62-19a15.92,15.92,0,0,1,0-29.88L78,110l19-51.62a15.92,15.92,0,0,1,29.88,0L146,110l51.62,19A15.78,15.78,0,0,1,208,144ZM152,48h16V64a8,8,0,0,0,16,0V48h16a8,8,0,0,0,0-16H184V16a8,8,0,0,0-16,0V32H152a8,8,0,0,0,0,16Zm88,32h-8V72a8,8,0,0,0-16,0v8h-8a8,8,0,0,0,0,16h8v8a8,8,0,0,0,16,0V96h8a8,8,0,0,0,0-16Z"; // phosphor:sparkle
            case SEARCH: return "M168,112a56,56,0,1,1-56-56A56,56,0,0,1,168,112Zm61.66,117.66a8,8,0,0,1-11.32,0l-50.06-50.07a88,88,0,1,1,11.32-11.31l50.06,50.06A8,8,0,0,1,229.66,229.66ZM112,184a72,72,0,1,0-72-72A72.08,72.08,0,0,0,112,184Z"; // phosphor:magnifying-glass
            case HAND: return "M216,64v90.93c0,46.2-36.85,84.55-83,85.06A83.71,83.71,0,0,1,72.6,215.4C50.79,192.33,26.15,136,26.15,136a16,16,0,0,1,6.53-22.23c7.66-4,17.1-.84,21.4,6.62l21,36.44a6.09,6.09,0,0,0,6,3.09l.12,0A8.19,8.19,0,0,0,88,151.74V48a16,16,0,0,1,16.77-16c8.61.4,15.23,7.82,15.23,16.43V112a8,8,0,0,0,8.53,8,8.17,8.17,0,0,0,7.47-8.25V32a16,16,0,0,1,16.77-16c8.61.4,15.23,7.82,15.23,16.43V120a8,8,0,0,0,8.53,8,8.17,8.17,0,0,0,7.47-8.25V64.45c0-8.61,6.62-16,15.23-16.43A16,16,0,0,1,216,64Z"; // phosphor:hand
            case SOUND: return "M160,32.25V223.69a8.29,8.29,0,0,1-3.91,7.18,8,8,0,0,1-9-.56l-65.57-51A4,4,0,0,1,80,176.16V79.84a4,4,0,0,1,1.55-3.15l65.57-51a8,8,0,0,1,10,.16A8.27,8.27,0,0,1,160,32.25ZM60,80H32A16,16,0,0,0,16,96v64a16,16,0,0,0,16,16H60a4,4,0,0,0,4-4V84A4,4,0,0,0,60,80Zm126.77,20.84a8,8,0,0,0-.72,11.3,24,24,0,0,1,0,31.72,8,8,0,1,0,12,10.58,40,40,0,0,0,0-52.88A8,8,0,0,0,186.74,100.84Zm40.89-26.17a8,8,0,1,0-11.92,10.66,64,64,0,0,1,0,85.34,8,8,0,1,0,11.92,10.66,80,80,0,0,0,0-106.66Z"; // phosphor:speaker-high
            case BACK: return "M224,128a8,8,0,0,1-8,8H120v64a8,8,0,0,1-13.66,5.66l-72-72a8,8,0,0,1,0-11.32l72-72A8,8,0,0,1,120,56v64h96A8,8,0,0,1,224,128Z"; // phosphor:arrow-left
            case PENCIL: return "M227.31,73.37,182.63,28.68a16,16,0,0,0-22.63,0L36.69,152A15.86,15.86,0,0,0,32,163.31V208a16,16,0,0,0,16,16H92.69A15.86,15.86,0,0,0,104,219.31L227.31,96a16,16,0,0,0,0-22.63ZM192,108.68,147.31,64l24-24L216,84.68Z"; // phosphor:pencil-simple
            case LINK: return "M208,32H48A16,16,0,0,0,32,48V208a16,16,0,0,0,16,16H208a16,16,0,0,0,16-16V48A16,16,0,0,0,208,32ZM115.7,192.49a43.31,43.31,0,0,1-55-66.43l25.37-25.37a43.35,43.35,0,0,1,61.25,0,42.9,42.9,0,0,1,9.95,15.43,8,8,0,1,1-15,5.6A27.33,27.33,0,0,0,97.37,112L72,137.37a27.32,27.32,0,0,0,34.68,41.91,8,8,0,1,1,9,13.21Zm79.61-62.55-25.37,25.37A43,43,0,0,1,139.32,168h0a43.35,43.35,0,0,1-40.53-28.12,8,8,0,1,1,15-5.6A27.35,27.35,0,0,0,139.28,152h0a27.14,27.14,0,0,0,19.32-8L184,118.63a27.32,27.32,0,0,0-34.68-41.91,8,8,0,1,1-9-13.21,43.32,43.32,0,0,1,55,66.43Z"; // phosphor:link
            case SWAP: return "M42.34,85.66a8,8,0,0,1,0-11.32l32-32A8,8,0,0,1,88,48V72H208a8,8,0,0,1,0,16H88v24a8,8,0,0,1-13.66,5.66Zm171.32,84.68-32-32A8,8,0,0,0,168,144v24H48a8,8,0,0,0,0,16H168v24a8,8,0,0,0,13.66,5.66l32-32A8,8,0,0,0,213.66,170.34Z"; // phosphor:arrows-left-right
            case TOGGLE_ON: return "M176,56H80a72,72,0,0,0,0,144h96a72,72,0,0,0,0-144Zm0,112a40,40,0,1,1,40-40A40,40,0,0,1,176,168Z"; // phosphor:toggle-right
            case TOGGLE_OFF: return "M176,56H80a72,72,0,0,0,0,144h96a72,72,0,0,0,0-144ZM80,168a40,40,0,1,1,40-40A40,40,0,0,1,80,168Z"; // phosphor:toggle-left
            case PHONE: return "M231.88,175.08A56.26,56.26,0,0,1,176,224C96.6,224,32,159.4,32,80A56.26,56.26,0,0,1,80.92,24.12a16,16,0,0,1,16.62,9.52l21.12,47.15,0,.12A16,16,0,0,1,117.39,96c-.18.27-.37.52-.57.77L96,121.45c7.49,15.22,23.41,31,38.83,38.51l24.34-20.71a8.12,8.12,0,0,1,.75-.56,16,16,0,0,1,15.17-1.4l.13.06,47.11,21.11A16,16,0,0,1,231.88,175.08Z"; // phosphor:phone
            case MAIL: return "M224,48H32a8,8,0,0,0-8,8V192a16,16,0,0,0,16,16H216a16,16,0,0,0,16-16V56A8,8,0,0,0,224,48ZM98.71,128,40,181.81V74.19Zm11.84,10.85,12,11.05a8,8,0,0,0,10.82,0l12-11.05,58,53.15H52.57ZM157.29,128,216,74.18V181.82Z"; // phosphor:envelope
            case SHARE: return "M216,112v96a16,16,0,0,1-16,16H56a16,16,0,0,1-16-16V112A16,16,0,0,1,56,96h64v48a8,8,0,0,0,16,0V96h64A16,16,0,0,1,216,112ZM136,43.31l26.34,26.35a8,8,0,0,0,11.32-11.32l-40-40a8,8,0,0,0-11.32,0l-40,40A8,8,0,0,0,93.66,69.66L120,43.31V96h16Z"; // phosphor:export
            case UNDO: return "M224,128a96,96,0,0,1-94.71,96H128A95.38,95.38,0,0,1,62.1,197.8a8,8,0,0,1,11-11.63A80,80,0,1,0,71.43,71.39a3.07,3.07,0,0,1-.26.25L60.63,81.29l17,17A8,8,0,0,1,72,112H24a8,8,0,0,1-8-8V56A8,8,0,0,1,29.66,50.3L49.31,70,60.25,60A96,96,0,0,1,224,128Z"; // phosphor:arrow-counter-clockwise
            case CHEVRONS_DOWN: return "M215.39,132.94a8,8,0,0,1-1.73,8.72l-80,80a8,8,0,0,1-11.32,0l-80-80A8,8,0,0,1,48,128h60.69L42.34,61.66A8,8,0,0,1,48,48H208a8,8,0,0,1,5.66,13.66L147.31,128H208A8,8,0,0,1,215.39,132.94Z"; // phosphor:caret-double-down
            default: return "";
        }
    }

    static final class IconView extends View {
        private final Kind kind;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int color;
        private int accent;

        IconView(Context ctx, Kind kind, int color) {
            super(ctx);
            this.kind = kind;
            this.color = color;
            this.accent = color;
            fill.setStyle(Paint.Style.FILL);
            stroke.setStyle(Paint.Style.STROKE);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            stroke.setStrokeJoin(Paint.Join.ROUND);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }

        void setColors(int color, int accent) {
            this.color = color;
            this.accent = accent;
            invalidate();
        }

        @Override protected void onDraw(Canvas cv) {
            if (kind == Kind.LOGO) {
                float s = Math.min(getWidth(), getHeight()) / 24f;
                cv.save();
                cv.translate((getWidth() - 24f * s) / 2f,
                        (getHeight() - 24f * s) / 2f);
                cv.scale(s, s);
                drawLogo(cv);
                cv.restore();
                return;
            }
            float s = Math.min(getWidth(), getHeight()) / 256f;
            cv.save();
            cv.translate((getWidth() - 256f * s) / 2f,
                    (getHeight() - 256f * s) / 2f);
            cv.scale(s, s);
            float opt = optical(kind);
            cv.translate(128, 128); cv.scale(opt, opt); cv.translate(-128, -128);
            fill.setColor(kind == Kind.TOGGLE_ON ? accent : color);
            fill.setAlpha(255);
            Path p = SvgPath.parse(phosphorPath(kind));
            p.setFillType(Path.FillType.EVEN_ODD);
            if (kind == Kind.SHIFT) {
                // Minúsculas: flecha SOLO contorno (como Gboard).
                stroke.setColor(color);
                stroke.setAlpha(235);
                stroke.setStrokeWidth(17f);
                cv.drawPath(p, stroke);
            } else {
                // Una mayúscula: rellena. Bloqueo: rellena con raya debajo.
                cv.drawPath(p, fill);
            }
            cv.restore();
        }

        /** Escala óptica: glifos naturalmente chicos, un poco mayores. */
        private float optical(Kind k) {
            switch (k) {
                case DELETE: case RETURN: case ENTER: return 1.05f;
                case CHECK: case CLOSE: case PLUS:
                case CHEVRON_LEFT: case CHEVRON_RIGHT:
                case CHEVRON_UP: case CHEVRON_DOWN: case HIDE:
                    return 1.04f;
                default: return 1f;
            }
        }

        private void line(Canvas cv, float x1, float y1, float x2, float y2) {
            cv.drawLine(x1, y1, x2, y2, stroke);
        }

        private void rrect(Canvas cv, float l, float t, float r, float b,
                           float rad, boolean filled) {
            cv.drawRoundRect(new RectF(l, t, r, b), rad, rad,
                    filled ? fill : stroke);
        }

        private void drawLogo(Canvas cv) {
                    // Logo v3.2 detallado, igual al launcher (caja 108 / 4.5):
                    // teclado miniatura, X verde central, espacio, enter azul
                    // con flecha, binario sutil y resplandor arriba.
                    fill.setColor(0xff2ee66b); fill.setAlpha(36);
                    cv.drawOval(new RectF(4, 3.78f, 20, 11.33f), fill);
                    fill.setAlpha(30);
                    cv.drawCircle(12, 12.44f, 3.78f, fill);
                    stroke.setColor(0xff7dff9e); stroke.setAlpha(102);
                    stroke.setStrokeWidth(0.34f);
                    float[][] ceros = {{7.78f, 2.89f}, {5.33f, 5.56f}, {16.22f, 2.89f}};
                    for (float[] c : ceros)
                        cv.drawOval(new RectF(c[0]-0.42f, c[1]-0.64f, c[0]+0.42f, c[1]+0.64f), stroke);
                    float[][] unos = {{5.33f, 3.56f}, {18.67f, 3.56f}, {18.67f, 5.56f}};
                    for (float[] c : unos) {
                        Path uno = new Path();
                        uno.moveTo(c[0]-0.33f, c[1]-0.31f);
                        uno.lineTo(c[0], c[1]-0.64f); uno.lineTo(c[0], c[1]+0.64f);
                        cv.drawPath(uno, stroke);
                    }
                    fill.setColor(0xff0b3d20); fill.setAlpha(255);
                    rrect(cv, 3.56f, 7.11f, 20.44f, 19.11f, 2.44f, true);
                    stroke.setColor(0xff2ee66b); stroke.setAlpha(140);
                    stroke.setStrokeWidth(0.29f);
                    rrect(cv, 3.56f, 7.11f, 20.44f, 19.11f, 2.44f, false);
                    for (int i = 0; i < 6; i++) {
                        float x = 4.67f + i * 2.52f;
                        fill.setColor(0xff8fb996); fill.setAlpha(140);
                        rrect(cv, x, 8.22f, x + 2.04f, 10.22f, 0.58f, true);
                        fill.setColor(0xffdceee2); fill.setAlpha(217);
                        cv.drawCircle(x + 1.02f, 9.22f, 0.24f, fill);
                    }
                    float[] laterales = {4.67f, 7.33f, 14.44f, 17.11f};
                    for (float x : laterales) {
                        fill.setColor(0xff8fb996); fill.setAlpha(176);
                        rrect(cv, x, 10.89f, x + 2.22f, 14.22f, 0.67f, true);
                        stroke.setColor(0xffdceee2); stroke.setAlpha(204);
                        stroke.setStrokeWidth(0.42f);
                        line(cv, x + 0.67f, 12.56f, x + 1.56f, 12.56f);
                    }
                    fill.setColor(0xff2ee66b); fill.setAlpha(255);
                    rrect(cv, 10, 10.89f, 14, 14.22f, 0.76f, true);
                    stroke.setColor(0xffffffff); stroke.setAlpha(255);
                    stroke.setStrokeWidth(1.11f);
                    line(cv, 11.11f, 11.78f, 12.89f, 13.33f);
                    line(cv, 12.89f, 11.78f, 11.11f, 13.33f);
                    fill.setColor(0xff8fb996); fill.setAlpha(176);
                    rrect(cv, 4.67f, 14.89f, 6.89f, 17.56f, 0.67f, true);
                    rrect(cv, 7.33f, 14.89f, 14.44f, 17.56f, 0.67f, true);
                    fill.setColor(0xffdceee2); fill.setAlpha(217);
                    cv.drawCircle(5.78f, 16.22f, 0.29f, fill);
                    stroke.setColor(0xffffffff); stroke.setAlpha(171);
                    stroke.setStrokeWidth(0.49f);
                    line(cv, 9.78f, 16.22f, 12, 16.22f);
                    fill.setColor(0xff4a90f5); fill.setAlpha(255);
                    rrect(cv, 14.89f, 14.89f, 19.33f, 17.56f, 0.67f, true);
                    stroke.setAlpha(255); stroke.setStrokeWidth(0.51f);
                    line(cv, 16.11f, 16.22f, 18, 16.22f);
                    Path flecha = new Path();
                    flecha.moveTo(17.22f, 15.44f); flecha.lineTo(18.22f, 16.22f);
                    flecha.lineTo(17.22f, 17f);
                    cv.drawPath(flecha, stroke);
                    fill.setAlpha(255); stroke.setAlpha(255);

        }
    }

    /** Parser SVG mínimo: M L H V C S A Z absolutos y relativos (Phosphor Fill). */
    static final class SvgPath {
        static Path parse(String d) {
            List<Object> tok = new ArrayList<>();
            int i = 0;
            while (i < d.length()) {
                char c = d.charAt(i);
                if (Character.isLetter(c)) { tok.add(c); i++; }
                else if (c == '-' || c == '+' || c == '.' || Character.isDigit(c)) {
                    int j = i + 1; boolean dot = c == '.';
                    while (j < d.length()) {
                        char e = d.charAt(j);
                        if (Character.isDigit(e)) j++;
                        else if (e == '.' && !dot) { dot = true; j++; }
                        else if ((e == 'e' || e == 'E') && j + 1 < d.length()) j += 2;
                        else break;
                    }
                    tok.add(Float.parseFloat(d.substring(i, j)));
                    i = j;
                } else i++;
            }
            Path p = new Path();
            float x = 0, y = 0, sx = 0, sy = 0, pcx = 0, pcy = 0, qcx = 0, qcy = 0;
            char cmd = 0; int k = 0;
            while (k < tok.size()) {
                if (tok.get(k) instanceof Character) cmd = (Character) tok.get(k++);
                boolean rel = Character.isLowerCase(cmd);
                char up = Character.toUpperCase(cmd);
                if (up == 'Z') { p.close(); x = sx; y = sy; cmd = 0; continue; }
                if (k >= tok.size()) break;
                switch (up) {
                    case 'M': {
                        float nx = num(tok, k++), ny = num(tok, k++);
                        if (rel) { nx += x; ny += y; }
                        p.moveTo(nx, ny); x = sx = nx; y = sy = ny;
                        cmd = rel ? 'l' : 'L';
                        break;
                    }
                    case 'L': {
                        float nx = num(tok, k++), ny = num(tok, k++);
                        if (rel) { nx += x; ny += y; }
                        p.lineTo(nx, ny); x = nx; y = ny;
                        break;
                    }
                    case 'H': {
                        float nx = num(tok, k++); if (rel) nx += x;
                        p.lineTo(nx, y); x = nx;
                        break;
                    }
                    case 'V': {
                        float ny = num(tok, k++); if (rel) ny += y;
                        p.lineTo(x, ny); y = ny;
                        break;
                    }
                    case 'C': {
                        float x1 = num(tok, k++), y1 = num(tok, k++);
                        float x2 = num(tok, k++), y2 = num(tok, k++);
                        float nx = num(tok, k++), ny = num(tok, k++);
                        if (rel) { x1 += x; y1 += y; x2 += x; y2 += y; nx += x; ny += y; }
                        p.cubicTo(x1, y1, x2, y2, nx, ny);
                        pcx = x2; pcy = y2; x = nx; y = ny;
                        break;
                    }
                    case 'S': {
                        float x2 = num(tok, k++), y2 = num(tok, k++);
                        float nx = num(tok, k++), ny = num(tok, k++);
                        if (rel) { x2 += x; y2 += y; nx += x; ny += y; }
                        p.cubicTo(2 * x - pcx, 2 * y - pcy, x2, y2, nx, ny);
                        pcx = x2; pcy = y2; x = nx; y = ny;
                        break;
                    }
                    case 'A': {
                        float rx = num(tok, k++), ry = num(tok, k++);
                        num(tok, k++); // rotación x (Phosphor: 0)
                        boolean large = num(tok, k++) != 0;
                        boolean sweep = num(tok, k++) != 0;
                        float nx = num(tok, k++), ny = num(tok, k++);
                        if (rel) { nx += x; ny += y; }
                        arc(p, x, y, rx, ry, large, sweep, nx, ny);
                        x = nx; y = ny;
                        break;
                    }
                    case 'Q': {
                        float x1 = num(tok, k++), y1 = num(tok, k++);
                        float nx = num(tok, k++), ny = num(tok, k++);
                        if (rel) { x1 += x; y1 += y; nx += x; ny += y; }
                        p.quadTo(x1, y1, nx, ny);
                        qcx = x1; qcy = y1; x = nx; y = ny;
                        break;
                    }
                    case 'T': {
                        float nx = num(tok, k++), ny = num(tok, k++);
                        if (rel) { nx += x; ny += y; }
                        float x1 = 2 * x - qcx, y1 = 2 * y - qcy;
                        p.quadTo(x1, y1, nx, ny);
                        qcx = x1; qcy = y1; x = nx; y = ny;
                        break;
                    }
                    default: k = tok.size(); break;
                }
                if (up != 'C' && up != 'S') { pcx = x; pcy = y; }
            }
            return p;
        }

        private static float num(List<Object> tok, int k) {
            return (Float) tok.get(k);
        }

        private static void arc(Path p, float x1, float y1, float rx, float ry,
                                boolean large, boolean sweep, float x2, float y2) {
            if (rx == 0 || ry == 0) { p.lineTo(x2, y2); return; }
            rx = Math.abs(rx); ry = Math.abs(ry);
            double dx = (x1 - x2) / 2.0, dy = (y1 - y2) / 2.0;
            double lam = dx * dx / (rx * rx) + dy * dy / (ry * ry);
            if (lam > 1) { double s = Math.sqrt(lam); rx *= s; ry *= s; }
            double num = rx * rx * ry * ry - rx * rx * dy * dy - ry * ry * dx * dx;
            double den = rx * rx * dy * dy + ry * ry * dx * dx;
            double co = Math.sqrt(Math.max(0, num / den));
            if (large == sweep) co = -co;
            double cx = co * rx * dy / ry + (x1 + x2) / 2.0;
            double cy = -co * ry * dx / rx + (y1 + y2) / 2.0;
            double a1 = Math.atan2((y1 - cy) / ry, (x1 - cx) / rx);
            double a2 = Math.atan2((y2 - cy) / ry, (x2 - cx) / rx);
            double sweepAng = a2 - a1;
            if (sweep && sweepAng < 0) sweepAng += 2 * Math.PI;
            if (!sweep && sweepAng > 0) sweepAng -= 2 * Math.PI;
            RectF oval = new RectF((float) (cx - rx), (float) (cy - ry),
                    (float) (cx + rx), (float) (cy + ry));
            p.arcTo(oval, (float) Math.toDegrees(a1), (float) Math.toDegrees(sweepAng), false);
        }
    }
}
