# Mi calendario: app para Android y iPhone

Calendario moderno con tus planes y tus citas de **La Meva Salut** en un solo sitio. Lo escribes como hablas («médico mañana a las 10:30», «metge dimecres a les 11») y tienes agenda por días, vista de mes, un apartado de Salud con la cuenta atrás de tu próxima visita y recordatorios de medicación. Tus citas se guardan solo en tu móvil y funciona sin internet.

| | Android | iPhone |
|---|---|---|
| Cómo se instala | Archivo `.apk` | «Añadir a pantalla de inicio» desde Safari |
| Avisos antes de cada cita | Sí, con notificación del móvil | Envía la cita al Calendario del iPhone desde su ficha |
| Importar citas de La Meva Salut | Archivo .ics, enlace o «abrir con Mi calendario» | Archivo .ics o enlace |

## Paso 1: subir el proyecto a GitHub

1. En github.com pulsa **New** y crea un repositorio público llamado `mi-calendario`.
2. Pulsa **uploading an existing file** y sube **todo el contenido** de esta carpeta (descomprime el .zip primero). Comprueba que se suben también las carpetas `.github` y `web`.

> Si la carpeta `.github` no se sube desde el móvil, créala a mano: **Add file → Create new file**, escribe como nombre `.github/workflows/build-apk.yml` y pega su contenido. Repite con `web-iphone.yml`.

## Paso 2: Android

1. Ve a la pestaña **Actions**. «Compilar APK (Android)» arranca solo (tarda unos 3–5 minutos).
2. Cuando salga en verde, abre la página principal del repositorio → **Releases** → descarga `MiCalendario-1.0.apk` en el móvil.
3. Ábrelo. Android te pedirá permitir «instalar apps de fuentes desconocidas»: acéptalo para esa instalación.
4. Al abrir la app, acepta el permiso de **notificaciones**: así te avisa antes de cada cita (por defecto, 30 minutos antes; 1 hora antes en las citas de Salud).

**Con La Meva Salut en Android:** cuando en La Meva Salut uses la opción de añadir una cita al calendario, si Android te deja elegir la app, elige **Mi calendario** y se abrirá la cita ya rellenada para guardarla. Si descargas el archivo .ics, ábrelo con Mi calendario. También puedes compartir con Mi calendario un enlace de Google Calendar.

## Paso 3: iPhone

1. En el repositorio, ve a **Settings → Pages** y en «Source» elige **GitHub Actions**.
2. Ve a **Actions**, abre «Publicar web (iPhone)» y pulsa **Run workflow** (después se actualiza solo cada vez que cambies algo).
3. Cuando termine, tu app estará en `https://TU-USUARIO.github.io/mi-calendario/`.
4. Abre esa dirección en **Safari** en el iPhone → botón **Compartir** → **Añadir a pantalla de inicio**.

Se abre a pantalla completa con su propio icono y funciona sin conexión.

## Copia de seguridad

Si desinstalas la app o borras los datos de Safari, se pierden las citas. De vez en cuando usa **Ajustes → Guardar copia** y guárdala (por correo, WhatsApp, Drive…). Para recuperarla: **Ajustes → Restaurar copia**.

## Cambiar la versión

Si cambias algo y quieres un APK nuevo, sube el número en `app/build.gradle.kts` (`versionCode` y `versionName`), así se instala encima del anterior sin perder tus citas.

## Publicar en las tiendas

- **Google Play:** hay que firmar el APK con una clave propia (ahora va con una clave de pruebas) y tener cuenta de desarrollador de Google (pago único de 25 $).
- **App Store:** hace falta cuenta de Apple Developer (99 $/año) y un Mac con Xcode para empaquetarla. La versión de pantalla de inicio de Safari no necesita nada de eso.
