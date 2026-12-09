# GESTIVA — Gestión de Inventario y Ventas Automatizada

Proyecto final integrador de **Fundamentos de Programación** (Ingeniería en Sistemas Computacionales, primer semestre).

Aplicación de consola en Java para una cafetería universitaria: administra el catálogo de productos, cobra ventas con IVA y descuento por volumen, y genera reportes semanales (lunes a viernes).

**Equipo:** Ian Alfonso Garcia Rubio · Raul Emilio Mendez Mendez · Oscar Gabriel Reyes Delgado

**Docente:** Nora Esmeralda Cancela Garcia

El documento técnico está en [docs/Documento_Tecnico_GESTIVA.docx](docs/Documento_Tecnico_GESTIVA.docx) y el manual de usuario en [docs/Manual_de_Usuario_GESTIVA.docx](docs/Manual_de_Usuario_GESTIVA.docx).

## Cómo compilar y ejecutar

Se necesita el JDK de Java instalado. Desde la carpeta del proyecto:

```powershell
javac -d out src/*.java
```

```powershell
java -cp out Main
```

Al iniciar, una ventana pregunta si se quiere usar el sistema con **ventanas** (cuadros de diálogo con botones, hechos con `JOptionPane`), con la **consola** o en la **web**. Para entrar directo en modo consola, sin la pregunta:

```powershell
java -cp out Main consola
```

También se puede abrir la carpeta `src` en cualquier IDE (NetBeans, IntelliJ, VS Code) y ejecutar `Main.java`.

### Modo web

Con la opción **Web**, Java levanta un servidor en `http://localhost:8080` y abre el navegador con la página `web/index.html`. Java hace todos los cálculos y la página solo los muestra. No necesita internet. Para apagar el servidor se presiona **Aceptar** en la ventana "Servidor web".

Para entrar directo en modo web, sin la pregunta (se apaga con `Ctrl+C`):

```powershell
java -cp out Main web
```

El programa debe ejecutarse **desde la carpeta del proyecto**, porque ahí busca `web/index.html`.

## Estructura del código

| Archivo | Responsabilidad |
|---|---|
| `src/Main.java` | Menú principal; manda a cada módulo |
| `src/Inventario.java` | Registrar, consultar, buscar y modificar productos; entradas de mercancía |
| `src/Caja.java` | Ventas (ticket, cobro, cambio), cálculo de descuento e IVA, corte y cierre del día |
| `src/Reportes.java` | Reporte de inventario y reportes de ventas por producto y por día |
| `src/Consola.java` | Único módulo que muestra y lee datos, en modo consola o ventanas; validación de lo que escribe el usuario |
| `src/Datos.java` | Datos en memoria (listas paralelas y arreglos) y reglas del negocio |
| `src/Servidor.java` | Modo web: servidor HTTP que valida, usa los cálculos de Caja y contesta en JSON |
| `web/index.html` | Página del modo web (HTML, CSS y JavaScript en un solo archivo, sin internet) |

## Reglas del negocio

- **IVA:** 16 % sobre el subtotal ya con descuento.
- **Descuento:** 10 % cuando el subtotal (antes de IVA) llega a $500.00.
- Los precios del catálogo se capturan **sin IVA**.
- No se aceptan precios ni cantidades no positivas, ni ventas mayores a las existencias.
- Las ventas se registran en el día de trabajo actual. Al cerrar el viernes se cierra la semana.

## Estructuras de datos

- **Catálogo:** listas paralelas `ArrayList` (`nombres`, `precios`, `existencias`). El producto en la posición `i` tiene sus datos en el índice `i` de cada lista; su código es `i + 1`.
- **Ventas por producto y día:** `ArrayList<int[]> unidadesVendidas` y `ArrayList<double[]> importesVendidos`. Cada producto tiene un arreglo de 5 casillas, una por día, y en conjunto forman una matriz productos × días.
- **Resumen por día:** arreglos de 5 posiciones (`ticketsDia`, `subtotalDia`, `descuentoDia`, `ivaDia`, `totalDia`).
- **Ticket en curso:** dos listas paralelas, una con los productos y otra con las cantidades.
