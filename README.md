# EXCELFACIL

Aplicación Android (Kotlin + Jetpack Compose) y diseñador web independiente (HTML + CSS + JavaScript) estilo **Excel 2016** para crear formularios dinámicos enlazados en tiempo real con tablas editables y exportación a Excel.

## Características principales

- **Diseñador dinámico de tablas y columnas**: Configura la cantidad de tablas (hojas en Excel) y la cantidad de cuadros/columnas con sus nombres y tipos de dato (`Texto`, `Número`, `Decimal`, `Fecha`, `Correo`).
- **Formulario de registro compacto y paso a paso**: Muestra la cuadrícula compacta de cuadros con referencia de celda (`A2`, `B2`, etc.), ignora automáticamente los campos vacíos al pulsar **Agregar** y limpia el formulario al instante para el siguiente registro.
- **Tabla editable estilo Excel 2016**: Fondo blanco, texto negro, acentos en verde Excel, edición directa de celdas y encabezados, selección de alineación (`Izquierda`, `Centrado`, `Derecha`), ajuste de texto, búsqueda, ordenamiento por columna y detección de duplicados en la primera columna.
- **Exportación profesional a Excel (`.xlsx` y `.csv`)**:
  - Encabezados en **negrita** y **MAYÚSCULAS** automáticas.
  - Bordes completos únicamente en las celdas que contienen texto.
  - Ajuste automático de ancho de columna (adaptado a correos) con ajuste de línea automático para textos largos.
- **Versión Web HTML incluida**: Archivo autónomo listo para abrir en cualquier navegador en `app/src/main/assets/web_designer.html` (también visible, copiable y descargable desde la pestaña **Web HTML** de la app).

## Estructura del proyecto

- `app/src/main/java/com/example/` — Código fuente Kotlin, arquitectura MVVM con Room, Compose Material 3 y generador OOXML `.xlsx`.
- `app/src/main/assets/web_designer.html` — Página web HTML + CSS + JavaScript enlazada en vivo con almacenamiento local y exportación a Excel.
- `app/src/test/java/com/example/` — Pruebas unitarias y Robolectric (`ExcelExporterTest`, `ExampleRobolectricTest`).

## Compilación y pruebas

```bash
gradle assembleDebug
gradle :app:testDebugUnitTest
```

## Subir a GitHub desde Google AI Studio

Desde el menú de configuración de la plataforma puedes usar directamente la opción **Push to GitHub** para crear o actualizar tu repositorio con estos archivos ya configurados (`.gitignore` excluye artefactos de compilación, `.env` y llaves locales).

---

**Desarrollado por Alfredo Belandria**
