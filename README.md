# EXCELFACIL

Aplicación Android (Kotlin + Jetpack Compose) y versión web independiente (`index.html`, HTML + CSS + JavaScript) estilo **Excel 2016** para crear formularios dinámicos enlazados en tiempo real con tablas editables y exportación a Excel.

## Características principales

- **Diseñador dinámico de tablas y columnas**: Configura la cantidad de tablas (hojas en Excel) y la cantidad de cuadros/columnas con sus títulos y tipos de dato (`Texto`, `Número`, `Decimal`, `Fecha`, `Correo`).
- **Formulario compacto y paso a paso**: Cuadrícula compacta con referencia de celda (`A2`, `B2`, etc.), omisión automática de campos vacíos al pulsar **Agregar** y limpieza automática para el siguiente registro.
- **Tabla editable estilo Excel 2016**: Fondo blanco, texto negro, acentos en verde Excel, edición directa de celdas y encabezados, alineación (`Izquierda`, `Centrado`, `Derecha`), ajuste de texto, búsqueda, ordenamiento y detección de duplicados.
- **Exportación a Excel (`.xlsx`, `.xls` y `.csv`)**:
  - Encabezados en **negrita** y **MAYÚSCULAS** automáticas.
  - Bordes completos únicamente en las celdas que contienen texto.
  - Ajuste automático de ancho de columna con ajuste de línea automático para textos largos.

## Uso directo en GitHub Pages (Versión Web)

El archivo `index.html` en la raíz del repositorio contiene la aplicación web completa lista para funcionar:

1. Sube el proyecto a GitHub desde el menú de configuración (**Push to GitHub**).
2. En tu repositorio de GitHub entra a **Settings → Pages**.
3. En **Source**, elige **Deploy from a branch**, selecciona la rama `main` y la carpeta **`/(root)`**, y guarda.
4. GitHub publicará la URL donde podrás abrir **EXCELFACIL Web** directamente desde cualquier navegador.

## Compilación de la app Android fuera de AI Studio

Si clonas el repositorio en tu PC o Android Studio:

1. Genera el `debug.keystore` local a partir del archivo incluido (en Linux/macOS):
   ```bash
   base64 -d debug.keystore.base64 > debug.keystore
   ```
   En Windows (PowerShell):
   ```powershell
   [IO.File]::WriteAllBytes("debug.keystore", [Convert]::FromBase64String((Get-Content debug.keystore.base64 -Raw)))
   ```
2. Compila y ejecuta las pruebas con Gradle:
   ```bash
   gradle assembleDebug
   gradle :app:testDebugUnitTest
   ```

---

**Desarrollado por Alfredo Belandria**
