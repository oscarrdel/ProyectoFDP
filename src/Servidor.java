import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.awt.Desktop;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import javax.swing.JOptionPane;

/**
 * Módulo servidor (modo web): convierte al SIGIP en un pequeño servidor web
 * para que la página web/index.html se use desde el navegador.
 *
 * Cómo funciona:
 *   1. La página le hace una PETICIÓN a una dirección, por ejemplo
 *      http://localhost:8080/api/catalogo.
 *   2. Cada dirección (ruta) la atiende un método static de esta clase,
 *      registrado con createContext("/api/catalogo", Servidor::catalogo).
 *   3. El método usa los MISMOS datos (Datos) y los MISMOS cálculos (Caja)
 *      que la consola, y contesta con texto en formato JSON, que la página
 *      sabe leer. El JSON se arma a mano con StringBuilder.
 *
 * Las reglas del negocio NO están aquí: el subtotal, el descuento, el IVA,
 * el redondeo y el registro de la venta los hace el módulo Caja. Este módulo
 * solo recibe los datos, los valida igual que la Tabla 1 del documento
 * técnico (con Consola.esEntero y Consola.esDecimal) y contesta.
 *
 * Los datos que manda la página llegan como texto "nombre=valor&nombre=valor"
 * (el formato normal de los formularios web).
 */
public class Servidor {

    /** Puerto donde escucha el servidor: la página queda en http://localhost:8080 */
    public static final int PUERTO = 8080;

    /** Archivo de la página web (relativo a la carpeta del proyecto). */
    private static final Path PAGINA = Path.of("web", "index.html");

    // ------------------------------------------------------------------
    // Arranque
    // ------------------------------------------------------------------

    /**
     * Levanta el servidor, registra las rutas y abre el navegador.
     *
     * @param conVentana true si se eligió el modo web desde la ventana de
     *                   inicio: entonces se muestra una ventana para apagar el
     *                   servidor. false si se ejecutó como "java Main web":
     *                   el servidor se apaga con Ctrl+C en la terminal.
     */
    public static void iniciar(boolean conVentana) {
        HttpServer servidor;
        // try/catch: crear el servidor puede fallar si el puerto ya está ocupado
        try {
            servidor = HttpServer.create(new InetSocketAddress("localhost", PUERTO), 0);
        } catch (IOException e) {
            String aviso = "No se pudo abrir el puerto " + PUERTO
                    + ". Revisa que no haya otro SIGIP web abierto.";
            System.out.println(aviso);
            if (conVentana) {
                JOptionPane.showMessageDialog(null, aviso, "SIGIP", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
            return;
        }

        // Cada ruta se atiende con un método de esta clase (referencia a método)
        servidor.createContext("/", Servidor::pagina);
        servidor.createContext("/api/estado", Servidor::estado);
        servidor.createContext("/api/catalogo", Servidor::catalogo);
        servidor.createContext("/api/ejemplos", Servidor::cargarEjemplos);
        servidor.createContext("/api/productos", Servidor::registrarProducto);
        servidor.createContext("/api/buscar", Servidor::buscar);
        servidor.createContext("/api/modificar", Servidor::modificar);
        servidor.createContext("/api/entrada", Servidor::entrada);
        servidor.createContext("/api/ticket", Servidor::calcularTicket);
        servidor.createContext("/api/cobrar", Servidor::cobrar);
        servidor.createContext("/api/corte", Servidor::corte);
        servidor.createContext("/api/cerrarDia", Servidor::cerrarDia);
        servidor.createContext("/api/reportes/inventario", Servidor::reporteInventario);
        servidor.createContext("/api/reportes/productos", Servidor::reporteProductos);
        servidor.createContext("/api/reportes/dias", Servidor::reporteDias);

        // null = un solo hilo: las peticiones se atienden UNA POR UNA, así dos
        // ventas nunca modifican las listas de Datos al mismo tiempo
        servidor.setExecutor(null);
        servidor.start();

        String direccion = "http://localhost:" + PUERTO;
        System.out.println("SIGIP web activo en " + direccion + "  (Ctrl+C para apagar)");
        abrirNavegador(direccion);

        if (conVentana) {
            JOptionPane.showMessageDialog(null,
                    "<html><b>El SIGIP web está activo.</b><br><br>Abre en el navegador:<br><b>"
                            + direccion + "</b><br><br>Presiona Aceptar para apagar el servidor.</html>",
                    "SIGIP - Servidor web", JOptionPane.PLAIN_MESSAGE);
            System.exit(0);
        }
    }

    /**
     * Abre la página en el navegador predeterminado, si el sistema lo permite.
     *
     * @param direccion dirección de la página
     */
    private static void abrirNavegador(String direccion) {
        // Con "java -Dsigip.navegador=no ..." no se abre (sirve para hacer pruebas)
        if ("no".equals(System.getProperty("sigip.navegador"))) {
            return;
        }
        if (!Desktop.isDesktopSupported()
                || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            System.out.println("Abre manualmente: " + direccion);
            return;
        }
        try {
            Desktop.getDesktop().browse(new URI(direccion));
        } catch (Exception e) {
            System.out.println("No se pudo abrir el navegador. Abre manualmente: " + direccion);
        }
    }

    // ------------------------------------------------------------------
    // Página y estado
    // ------------------------------------------------------------------

    /** Entrega la página web/index.html. */
    private static void pagina(HttpExchange intercambio) throws IOException {
        String ruta = intercambio.getRequestURI().getPath();
        if (!ruta.equals("/") && !ruta.equals("/index.html")) {
            enviar(intercambio, 404, "text/plain; charset=utf-8", "No encontrado".getBytes(StandardCharsets.UTF_8));
            return;
        }
        if (!Files.exists(PAGINA)) {
            String aviso = "No se encontró web/index.html. Ejecuta el programa desde la carpeta del proyecto.";
            enviar(intercambio, 500, "text/plain; charset=utf-8", aviso.getBytes(StandardCharsets.UTF_8));
            return;
        }
        enviar(intercambio, 200, "text/html; charset=utf-8", Files.readAllBytes(PAGINA));
    }

    /** GET /api/estado: día de trabajo, si la semana está cerrada y las reglas del negocio. */
    private static void estado(HttpExchange intercambio) throws IOException {
        responderJson(intercambio, 200, "{\"ok\":true," + estadoJson() + "}");
    }

    // ------------------------------------------------------------------
    // Inventario
    // ------------------------------------------------------------------

    /** GET /api/catalogo: todos los productos. */
    private static void catalogo(HttpExchange intercambio) throws IOException {
        StringBuilder json = new StringBuilder("{\"ok\":true,\"productos\":[");
        for (int i = 0; i < Datos.totalProductos(); i++) {
            if (i > 0) {
                json.append(",");
            }
            json.append(productoJson(i));
        }
        json.append("]}");
        responderJson(intercambio, 200, json.toString());
    }

    /** POST /api/ejemplos: carga el catálogo de ejemplo (solo si está vacío). */
    private static void cargarEjemplos(HttpExchange intercambio) throws IOException {
        if (!esPost(intercambio)) {
            return;
        }
        if (Datos.totalProductos() > 0) {
            responderError(intercambio, "El catálogo ya tiene productos.");
            return;
        }
        Datos.cargarProductosDeEjemplo();
        responderOk(intercambio, "Se cargaron " + Datos.totalProductos() + " productos de ejemplo.", "");
    }

    /** POST /api/productos: registra un producto (nombre, precio, existencia). */
    private static void registrarProducto(HttpExchange intercambio) throws IOException {
        if (!esPost(intercambio)) {
            return;
        }
        HashMap<String, String> datos = leerParametros(intercambio);
        String nombre = parametro(datos, "nombre").trim();
        String precio = parametro(datos, "precio");
        String existencia = parametro(datos, "existencia");

        String error = validarNombre(nombre, -1);
        if (error == null) {
            error = validarDecimal(precio, Datos.PRECIO_MINIMO, Datos.PRECIO_MAXIMO, "El precio");
        }
        if (error == null) {
            error = validarEntero(existencia, 0, Datos.EXISTENCIA_MAXIMA, "La existencia inicial");
        }
        if (error != null) {
            responderError(intercambio, error);
            return;
        }

        Datos.agregarProducto(nombre, aDecimal(precio), Integer.parseInt(existencia.trim()));
        int indice = Datos.totalProductos() - 1;
        responderOk(intercambio, "Producto registrado con el código " + (indice + 1) + ".",
                "\"producto\":" + productoJson(indice));
    }

    /** GET /api/buscar?criterio=...: por código (si es número) o por parte del nombre. */
    private static void buscar(HttpExchange intercambio) throws IOException {
        String criterio = parametro(leerParametros(intercambio), "criterio").trim();
        if (criterio.isEmpty() || criterio.length() > Datos.MAX_NOMBRE) {
            responderError(intercambio, "Escribe un código o parte del nombre (máximo "
                    + Datos.MAX_NOMBRE + " caracteres).");
            return;
        }

        StringBuilder json = new StringBuilder("{\"ok\":true,\"productos\":[");
        int encontrados = 0;
        if (Consola.esEntero(criterio)) {
            int codigo = Integer.parseInt(criterio);
            if (codigo >= 1 && codigo <= Datos.totalProductos()) {
                json.append(productoJson(codigo - 1));
                encontrados = 1;
            }
        } else {
            String buscado = criterio.toLowerCase();
            for (int i = 0; i < Datos.totalProductos(); i++) {
                if (Datos.nombres.get(i).toLowerCase().contains(buscado)) {
                    if (encontrados > 0) {
                        json.append(",");
                    }
                    json.append(productoJson(i));
                    encontrados++;
                }
            }
        }
        json.append("],\"encontrados\":").append(encontrados).append("}");
        responderJson(intercambio, 200, json.toString());
    }

    /** POST /api/modificar: cambia el nombre, el precio o corrige las existencias. */
    private static void modificar(HttpExchange intercambio) throws IOException {
        if (!esPost(intercambio)) {
            return;
        }
        HashMap<String, String> datos = leerParametros(intercambio);
        String codigo = parametro(datos, "codigo");
        String campo = parametro(datos, "campo");
        String valor = parametro(datos, "valor");

        String error = validarCodigo(codigo);
        if (error != null) {
            responderError(intercambio, error);
            return;
        }
        int indice = Integer.parseInt(codigo.trim()) - 1;
        String mensaje;

        if (campo.equals("nombre")) {
            error = validarNombre(valor.trim(), indice);
            if (error == null) {
                Datos.nombres.set(indice, valor.trim());
            }
            mensaje = "Nombre actualizado.";
        } else if (campo.equals("precio")) {
            error = validarDecimal(valor, Datos.PRECIO_MINIMO, Datos.PRECIO_MAXIMO, "El precio");
            if (error == null) {
                Datos.precios.set(indice, aDecimal(valor));
            }
            mensaje = "Precio actualizado. Las ventas ya hechas conservan su precio original.";
        } else if (campo.equals("existencias")) {
            error = validarEntero(valor, 0, Datos.EXISTENCIA_MAXIMA, "La existencia real");
            if (error == null) {
                Datos.existencias.set(indice, Integer.parseInt(valor.trim()));
            }
            mensaje = "Existencias corregidas.";
        } else {
            error = "Elige qué quieres modificar: nombre, precio o existencias.";
            mensaje = "";
        }

        if (error != null) {
            responderError(intercambio, error);
            return;
        }
        responderOk(intercambio, mensaje, "\"producto\":" + productoJson(indice));
    }

    /** POST /api/entrada: suma piezas a un producto (llegó mercancía). */
    private static void entrada(HttpExchange intercambio) throws IOException {
        if (!esPost(intercambio)) {
            return;
        }
        HashMap<String, String> datos = leerParametros(intercambio);
        String codigo = parametro(datos, "codigo");
        String error = validarCodigo(codigo);
        if (error != null) {
            responderError(intercambio, error);
            return;
        }

        int indice = Integer.parseInt(codigo.trim()) - 1;
        String nombre = Datos.nombres.get(indice);
        int actual = Datos.existencias.get(indice);
        int espacio = Datos.EXISTENCIA_MAXIMA - actual;     // lo que aún cabe sin pasar el máximo
        if (espacio == 0) {
            responderError(intercambio, nombre + " ya tiene el máximo de " + Datos.EXISTENCIA_MAXIMA + " piezas.");
            return;
        }
        String cantidad = parametro(datos, "cantidad");
        error = validarEntero(cantidad, 1, espacio, "La cantidad recibida");
        if (error != null) {
            responderError(intercambio, error);
            return;
        }

        int nuevas = actual + Integer.parseInt(cantidad.trim());
        Datos.existencias.set(indice, nuevas);
        responderOk(intercambio, nombre + ": existencias de " + actual + " a " + nuevas + " piezas.",
                "\"producto\":" + productoJson(indice));
    }

    // ------------------------------------------------------------------
    // Caja
    // ------------------------------------------------------------------

    /**
     * POST /api/ticket: calcula el desglose de un ticket SIN cobrarlo. La
     * página lo llama cada vez que cambia el ticket, así los totales que se
     * ven siempre los calcula Java.
     */
    private static void calcularTicket(HttpExchange intercambio) throws IOException {
        if (!esPost(intercambio)) {
            return;
        }
        ArrayList<Integer> productos = new ArrayList<>();
        ArrayList<Integer> cantidades = new ArrayList<>();
        String error = leerTicket(parametro(leerParametros(intercambio), "items"), productos, cantidades);
        if (error != null) {
            responderError(intercambio, error);
            return;
        }
        responderJson(intercambio, 200, "{\"ok\":true," + desgloseJson(productos, cantidades) + "}");
    }

    /**
     * POST /api/cobrar: vuelve a revisar el ticket y las existencias, revisa
     * el pago y registra la venta con Caja.registrarVenta.
     */
    private static void cobrar(HttpExchange intercambio) throws IOException {
        if (!esPost(intercambio)) {
            return;
        }
        if (Datos.semanaCerrada) {
            responderError(intercambio, "La semana ya está cerrada; no se pueden registrar más ventas.");
            return;
        }
        HashMap<String, String> datos = leerParametros(intercambio);
        ArrayList<Integer> productos = new ArrayList<>();
        ArrayList<Integer> cantidades = new ArrayList<>();
        String error = leerTicket(parametro(datos, "items"), productos, cantidades);
        if (error != null) {
            responderError(intercambio, error);
            return;
        }

        // Los mismos cálculos y en el mismo orden que Caja.cobrar
        double subtotal = Caja.calcularSubtotal(productos, cantidades);
        double descuento = Caja.calcularDescuento(subtotal);
        double iva = Caja.calcularIva(subtotal - descuento);
        double total = Caja.redondear(subtotal - descuento + iva);

        String pago = parametro(datos, "pago");
        error = validarDecimal(pago, total, Caja.redondear(total + Datos.CAMBIO_MAXIMO), "El pago");
        if (error != null) {
            responderError(intercambio, error);
            return;
        }
        double pagoRecibido = aDecimal(pago);
        double cambio = Caja.redondear(pagoRecibido - total);

        // El desglose se arma ANTES de registrar, con los precios de este momento
        String desglose = desgloseJson(productos, cantidades);
        int dia = Datos.diaActual;
        Caja.registrarVenta(productos, cantidades, subtotal, descuento, iva, total);

        int folio = 0;
        for (int d = 0; d < Datos.NUM_DIAS; d++) {
            folio += Datos.ticketsDia[d];
        }
        StringBuilder json = new StringBuilder("{\"ok\":true,");
        json.append("\"mensaje\":").append(texto("Venta registrada. ¡Gracias por su compra!"));
        json.append(",\"folio\":").append(folio);
        json.append(",\"dia\":").append(texto(Datos.DIAS[dia]));
        json.append(",\"pago\":").append(pagoRecibido);
        json.append(",\"cambio\":").append(cambio);
        json.append(",").append(desglose).append("}");
        responderJson(intercambio, 200, json.toString());
    }

    /** GET /api/corte: resumen del día en curso. */
    private static void corte(HttpExchange intercambio) throws IOException {
        if (Datos.semanaCerrada) {
            responderError(intercambio, "La semana está cerrada. Consulta los reportes semanales.");
            return;
        }
        responderJson(intercambio, 200, "{\"ok\":true,\"corte\":" + corteJson(Datos.diaActual) + "}");
    }

    /** POST /api/cerrarDia: cierra el día actual con Caja.avanzarDia. */
    private static void cerrarDia(HttpExchange intercambio) throws IOException {
        if (!esPost(intercambio)) {
            return;
        }
        if (Datos.semanaCerrada) {
            responderError(intercambio, "La semana ya está cerrada.");
            return;
        }
        String corte = corteJson(Datos.diaActual);
        Caja.avanzarDia();

        String mensaje;
        if (Datos.semanaCerrada) {
            mensaje = "Se cerró el viernes y terminó la semana. Consulta los reportes semanales.";
        } else {
            mensaje = "Día cerrado. Las ventas ahora se registran en " + Datos.DIAS[Datos.diaActual] + ".";
        }
        responderOk(intercambio, mensaje, "\"corte\":" + corte + "," + estadoJson());
    }

    // ------------------------------------------------------------------
    // Reportes (mismos totales que el módulo Reportes)
    // ------------------------------------------------------------------

    /** GET /api/reportes/inventario: existencias, valor y estado de cada producto. */
    private static void reporteInventario(HttpExchange intercambio) throws IOException {
        StringBuilder json = new StringBuilder("{\"ok\":true,\"productos\":[");
        int totalPiezas = 0;
        double valorTotal = 0;
        int agotados = 0;
        int bajos = 0;

        for (int i = 0; i < Datos.totalProductos(); i++) {
            int existencia = Datos.existencias.get(i);
            double valor = Caja.redondear(Datos.precios.get(i) * existencia);
            if (i > 0) {
                json.append(",");
            }
            json.append("{\"codigo\":").append(i + 1)
                    .append(",\"nombre\":").append(texto(Datos.nombres.get(i)))
                    .append(",\"precio\":").append(Datos.precios.get(i))
                    .append(",\"existencias\":").append(existencia)
                    .append(",\"valor\":").append(valor)
                    .append(",\"estado\":").append(texto(Reportes.estadoExistencia(existencia)))
                    .append("}");

            totalPiezas += existencia;
            valorTotal += valor;
            if (existencia == 0) {
                agotados++;
            } else if (existencia <= Datos.EXISTENCIA_BAJA) {
                bajos++;
            }
        }
        json.append("],\"totalProductos\":").append(Datos.totalProductos());
        json.append(",\"totalPiezas\":").append(totalPiezas);
        json.append(",\"valorTotal\":").append(Caja.redondear(valorTotal));
        json.append(",\"agotados\":").append(agotados);
        json.append(",\"bajos\":").append(bajos).append("}");
        responderJson(intercambio, 200, json.toString());
    }

    /** GET /api/reportes/productos: la matriz de piezas por producto y por día. */
    private static void reporteProductos(HttpExchange intercambio) throws IOException {
        StringBuilder json = new StringBuilder("{\"ok\":true,\"dias\":" + listaTextos(Datos.DIAS) + ",\"productos\":[");
        int[] piezasPorDia = new int[Datos.NUM_DIAS];
        int piezasSemana = 0;
        double importeSemana = 0;
        int masVendido = -1;
        int maxPiezas = 0;
        int mayorImporte = -1;
        double maxImporte = 0;

        for (int i = 0; i < Datos.totalProductos(); i++) {
            int[] piezas = Datos.unidadesVendidas.get(i);
            double[] importes = Datos.importesVendidos.get(i);
            int piezasProducto = 0;
            double importeProducto = 0;

            if (i > 0) {
                json.append(",");
            }
            json.append("{\"codigo\":").append(i + 1)
                    .append(",\"nombre\":").append(texto(Datos.nombres.get(i)))
                    .append(",\"piezas\":[");
            for (int d = 0; d < Datos.NUM_DIAS; d++) {
                if (d > 0) {
                    json.append(",");
                }
                json.append(piezas[d]);
                piezasProducto += piezas[d];
                importeProducto += importes[d];
                piezasPorDia[d] += piezas[d];
            }
            importeProducto = Caja.redondear(importeProducto);
            json.append("],\"total\":").append(piezasProducto)
                    .append(",\"importe\":").append(importeProducto).append("}");

            piezasSemana += piezasProducto;
            importeSemana += importeProducto;
            if (piezasProducto > maxPiezas) {
                maxPiezas = piezasProducto;
                masVendido = i;
            }
            if (importeProducto > maxImporte) {
                maxImporte = importeProducto;
                mayorImporte = i;
            }
        }

        json.append("],\"piezasPorDia\":[");
        for (int d = 0; d < Datos.NUM_DIAS; d++) {
            if (d > 0) {
                json.append(",");
            }
            json.append(piezasPorDia[d]);
        }
        json.append("],\"piezasSemana\":").append(piezasSemana);
        json.append(",\"importeSemana\":").append(Caja.redondear(importeSemana));
        json.append(",\"masVendido\":").append(masVendido + 1);       // 0 = ninguno
        json.append(",\"mayorImporte\":").append(mayorImporte + 1);   // 0 = ninguno
        json.append("}");
        responderJson(intercambio, 200, json.toString());
    }

    /** GET /api/reportes/dias: ventas, subtotal, descuento, IVA y total de cada día. */
    private static void reporteDias(HttpExchange intercambio) throws IOException {
        StringBuilder json = new StringBuilder("{\"ok\":true,\"dias\":[");
        int ticketsSemana = 0;
        double subtotalSemana = 0;
        double descuentoSemana = 0;
        double ivaSemana = 0;
        double totalSemana = 0;
        int mejorDia = -1;
        double maxTotal = 0;

        for (int d = 0; d < Datos.NUM_DIAS; d++) {
            if (d > 0) {
                json.append(",");
            }
            boolean enCurso = !Datos.semanaCerrada && d == Datos.diaActual;
            json.append("{\"nombre\":").append(texto(Datos.DIAS[d]))
                    .append(",\"tickets\":").append(Datos.ticketsDia[d])
                    .append(",\"subtotal\":").append(Datos.subtotalDia[d])
                    .append(",\"descuento\":").append(Datos.descuentoDia[d])
                    .append(",\"iva\":").append(Datos.ivaDia[d])
                    .append(",\"total\":").append(Datos.totalDia[d])
                    .append(",\"enCurso\":").append(enCurso).append("}");

            ticketsSemana += Datos.ticketsDia[d];
            subtotalSemana += Datos.subtotalDia[d];
            descuentoSemana += Datos.descuentoDia[d];
            ivaSemana += Datos.ivaDia[d];
            totalSemana += Datos.totalDia[d];
            if (Datos.totalDia[d] > maxTotal) {
                maxTotal = Datos.totalDia[d];
                mejorDia = d;
            }
        }
        totalSemana = Caja.redondear(totalSemana);

        // Días transcurridos: los cerrados más el día en curso (igual que Reportes)
        int diasTranscurridos = Datos.diaActual + 1;
        if (Datos.semanaCerrada) {
            diasTranscurridos = Datos.NUM_DIAS;
        }
        double promedioDiario = 0;
        double ticketPromedio = 0;
        if (mejorDia != -1) {
            promedioDiario = Caja.redondear(totalSemana / diasTranscurridos);
            ticketPromedio = Caja.redondear(totalSemana / ticketsSemana);
        }

        json.append("],\"ticketsSemana\":").append(ticketsSemana);
        json.append(",\"subtotalSemana\":").append(Caja.redondear(subtotalSemana));
        json.append(",\"descuentoSemana\":").append(Caja.redondear(descuentoSemana));
        json.append(",\"ivaSemana\":").append(Caja.redondear(ivaSemana));
        json.append(",\"totalSemana\":").append(totalSemana);
        json.append(",\"mejorDia\":").append(mejorDia);               // -1 = ninguno
        json.append(",\"diasTranscurridos\":").append(diasTranscurridos);
        json.append(",\"promedioDiario\":").append(promedioDiario);
        json.append(",\"ticketPromedio\":").append(ticketPromedio).append("}");
        responderJson(intercambio, 200, json.toString());
    }

    // ------------------------------------------------------------------
    // Validaciones (las mismas reglas de la Tabla 1)
    // Cada método regresa el mensaje de error, o null si el dato es válido.
    // ------------------------------------------------------------------

    /**
     * Revisa un número entero dentro de un rango.
     *
     * @param texto  dato escrito por el usuario
     * @param minimo valor mínimo aceptado
     * @param maximo valor máximo aceptado
     * @param dato   nombre del dato para el mensaje, por ejemplo "La cantidad"
     * @return mensaje de error, o null si es válido
     */
    private static String validarEntero(String texto, int minimo, int maximo, String dato) {
        String limpio = texto.trim();
        if (!Consola.esEntero(limpio)) {
            return dato + " debe ser un número entero, sin letras, espacios ni decimales.";
        }
        int valor = Integer.parseInt(limpio);
        if (valor < minimo || valor > maximo) {
            return dato + " debe estar entre " + minimo + " y " + maximo + ".";
        }
        return null;
    }

    /**
     * Revisa una cantidad de dinero (máximo 2 decimales) dentro de un rango.
     * Acepta punto o coma como separador decimal.
     *
     * @return mensaje de error, o null si es válida
     */
    private static String validarDecimal(String texto, double minimo, double maximo, String dato) {
        String limpio = texto.trim().replace(',', '.');
        if (!Consola.esDecimal(limpio)) {
            return dato + " debe ser una cantidad como 25 o 25.50 (positiva y con máximo 2 decimales).";
        }
        double valor = Double.parseDouble(limpio);
        if (valor < minimo || valor > maximo) {
            return dato + " debe estar entre " + Consola.dinero(minimo) + " y " + Consola.dinero(maximo) + ".";
        }
        return null;
    }

    /**
     * Revisa el nombre de un producto: no vacío, máximo 20 caracteres y que
     * no lo tenga otro producto.
     *
     * @param nombre       nombre ya sin espacios a los lados
     * @param indicePropio posición del producto que se está modificando, o
     *                     -1 si es un producto nuevo
     * @return mensaje de error, o null si es válido
     */
    private static String validarNombre(String nombre, int indicePropio) {
        if (nombre.isEmpty()) {
            return "El nombre no puede quedar vacío.";
        }
        if (nombre.length() > Datos.MAX_NOMBRE) {
            return "El nombre debe tener máximo " + Datos.MAX_NOMBRE + " caracteres.";
        }
        int otro = Datos.buscarPorNombre(nombre);
        if (otro != -1 && indicePropio == -1) {
            return "Ya existe un producto llamado \"" + nombre + "\".";
        }
        if (otro != -1 && otro != indicePropio) {
            return "Ese nombre ya lo usa el producto con código " + (otro + 1) + ".";
        }
        return null;
    }

    /**
     * Revisa que un código corresponda a un producto del catálogo.
     *
     * @return mensaje de error, o null si es válido
     */
    private static String validarCodigo(String codigo) {
        if (Datos.totalProductos() == 0) {
            return "El catálogo está vacío. Primero registra un producto.";
        }
        return validarEntero(codigo, 1, Datos.totalProductos(), "El código del producto");
    }

    /**
     * Lee el ticket que manda la página, con el formato "codigo:cantidad"
     * separado por comas (por ejemplo "1:10,2:10"), y llena las mismas dos
     * listas paralelas que usa la Caja. Si un producto se repite, se suman
     * sus piezas. Al final revisa que haya existencias suficientes.
     *
     * @param items      texto del ticket
     * @param productos  lista donde se guardan las posiciones de los productos
     * @param cantidades lista donde se guardan las piezas
     * @return mensaje de error, o null si el ticket es válido
     */
    private static String leerTicket(String items, ArrayList<Integer> productos, ArrayList<Integer> cantidades) {
        if (items.trim().isEmpty()) {
            return "Agrega al menos un producto al ticket.";
        }
        String[] renglones = items.split(",");
        for (int r = 0; r < renglones.length; r++) {
            String[] partes = renglones[r].split(":");
            if (partes.length != 2) {
                return "El ticket tiene un renglón mal escrito.";
            }
            String error = validarCodigo(partes[0]);
            if (error == null) {
                error = validarEntero(partes[1], 1, Datos.EXISTENCIA_MAXIMA, "La cantidad");
            }
            if (error != null) {
                return error;
            }
            int indice = Integer.parseInt(partes[0].trim()) - 1;
            int cantidad = Integer.parseInt(partes[1].trim());
            int renglon = productos.indexOf(indice);
            if (renglon == -1) {
                productos.add(indice);
                cantidades.add(cantidad);
            } else {
                cantidades.set(renglon, cantidades.get(renglon) + cantidad);
            }
        }

        // Mismo control que la caja: no vender más de lo que hay
        for (int r = 0; r < productos.size(); r++) {
            int indice = productos.get(r);
            int disponible = Datos.existencias.get(indice);
            if (cantidades.get(r) > disponible) {
                return "Existencias insuficientes: solo hay " + disponible
                        + " pieza(s) disponible(s) de " + Datos.nombres.get(indice) + ".";
            }
        }
        return null;
    }

    /**
     * Convierte a número una cantidad que ya pasó por validarDecimal.
     *
     * @param texto cantidad escrita
     * @return la cantidad como double
     */
    private static double aDecimal(String texto) {
        return Double.parseDouble(texto.trim().replace(',', '.'));
    }

    // ------------------------------------------------------------------
    // Armado de JSON con StringBuilder
    // ------------------------------------------------------------------

    /** Parte del JSON con el día de trabajo y las reglas del negocio. */
    private static String estadoJson() {
        StringBuilder json = new StringBuilder();
        json.append("\"diaActual\":").append(Datos.diaActual);
        json.append(",\"dia\":").append(texto(Datos.textoDiaActual()));
        json.append(",\"semanaCerrada\":").append(Datos.semanaCerrada);
        json.append(",\"dias\":").append(listaTextos(Datos.DIAS));
        json.append(",\"totalProductos\":").append(Datos.totalProductos());
        json.append(",\"reglas\":{");
        json.append("\"iva\":").append(Datos.IVA);
        json.append(",\"porcentajeDescuento\":").append(Datos.PORCENTAJE_DESCUENTO);
        json.append(",\"umbralDescuento\":").append(Datos.UMBRAL_DESCUENTO);
        json.append(",\"existenciaBaja\":").append(Datos.EXISTENCIA_BAJA);
        json.append(",\"maxNombre\":").append(Datos.MAX_NOMBRE);
        json.append(",\"precioMinimo\":").append(Datos.PRECIO_MINIMO);
        json.append(",\"precioMaximo\":").append(Datos.PRECIO_MAXIMO);
        json.append(",\"existenciaMaxima\":").append(Datos.EXISTENCIA_MAXIMA);
        json.append(",\"cambioMaximo\":").append(Datos.CAMBIO_MAXIMO);
        json.append("}");
        return json.toString();
    }

    /** JSON de un producto del catálogo. */
    private static String productoJson(int i) {
        int existencia = Datos.existencias.get(i);
        StringBuilder json = new StringBuilder();
        json.append("{\"codigo\":").append(i + 1);
        json.append(",\"nombre\":").append(texto(Datos.nombres.get(i)));
        json.append(",\"precio\":").append(Datos.precios.get(i));
        json.append(",\"existencias\":").append(existencia);
        json.append(",\"estado\":").append(texto(Reportes.estadoExistencia(existencia)));
        json.append("}");
        return json.toString();
    }

    /**
     * Desglose de un ticket: renglones, subtotal, descuento, IVA, total y
     * cuánto falta para el descuento. Todo se calcula con los métodos de Caja.
     */
    private static String desgloseJson(ArrayList<Integer> productos, ArrayList<Integer> cantidades) {
        double subtotal = Caja.calcularSubtotal(productos, cantidades);
        double descuento = Caja.calcularDescuento(subtotal);
        double iva = Caja.calcularIva(subtotal - descuento);
        double total = Caja.redondear(subtotal - descuento + iva);
        double faltante = 0;
        if (subtotal < Datos.UMBRAL_DESCUENTO) {
            faltante = Caja.redondear(Datos.UMBRAL_DESCUENTO - subtotal);
        }

        StringBuilder json = new StringBuilder("\"renglones\":[");
        for (int r = 0; r < productos.size(); r++) {
            int i = productos.get(r);
            int cantidad = cantidades.get(r);
            if (r > 0) {
                json.append(",");
            }
            json.append("{\"codigo\":").append(i + 1)
                    .append(",\"nombre\":").append(texto(Datos.nombres.get(i)))
                    .append(",\"cantidad\":").append(cantidad)
                    .append(",\"precio\":").append(Datos.precios.get(i))
                    .append(",\"importe\":").append(Caja.calcularImporte(i, cantidad))
                    .append(",\"existencias\":").append(Datos.existencias.get(i))
                    .append("}");
        }
        json.append("],\"subtotal\":").append(subtotal);
        json.append(",\"descuento\":").append(descuento);
        json.append(",\"iva\":").append(iva);
        json.append(",\"total\":").append(total);
        json.append(",\"faltaParaDescuento\":").append(faltante);
        return json.toString();
    }

    /** JSON del corte de un día (igual que el corte de la Caja). */
    private static String corteJson(int dia) {
        StringBuilder json = new StringBuilder("{");
        json.append("\"dia\":").append(texto(Datos.DIAS[dia]));
        json.append(",\"tickets\":").append(Datos.ticketsDia[dia]);
        json.append(",\"subtotal\":").append(Datos.subtotalDia[dia]);
        json.append(",\"descuento\":").append(Datos.descuentoDia[dia]);
        json.append(",\"iva\":").append(Datos.ivaDia[dia]);
        json.append(",\"total\":").append(Datos.totalDia[dia]);
        json.append(",\"vendidos\":[");
        boolean primero = true;
        for (int i = 0; i < Datos.totalProductos(); i++) {
            int piezas = Datos.unidadesVendidas.get(i)[dia];
            if (piezas > 0) {
                if (!primero) {
                    json.append(",");
                }
                json.append("{\"nombre\":").append(texto(Datos.nombres.get(i)))
                        .append(",\"piezas\":").append(piezas)
                        .append(",\"importe\":").append(Datos.importesVendidos.get(i)[dia]).append("}");
                primero = false;
            }
        }
        json.append("]}");
        return json.toString();
    }

    /**
     * Convierte un texto a texto JSON: lo pone entre comillas y le pone "\"
     * antes de las comillas y diagonales que tenga adentro.
     *
     * @param valor texto normal
     * @return texto listo para JSON
     */
    private static String texto(String valor) {
        StringBuilder json = new StringBuilder("\"");
        for (int i = 0; i < valor.length(); i++) {
            char c = valor.charAt(i);
            if (c == '"' || c == '\\') {
                json.append('\\').append(c);
            } else if (c < ' ') {
                json.append(String.format("\\u%04x", (int) c));     // caracteres de control
            } else {
                json.append(c);
            }
        }
        return json.append("\"").toString();
    }

    /** Arreglo de textos en formato JSON, por ejemplo ["Lunes","Martes"]. */
    private static String listaTextos(String[] valores) {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < valores.length; i++) {
            if (i > 0) {
                json.append(",");
            }
            json.append(texto(valores[i]));
        }
        return json.append("]").toString();
    }

    // ------------------------------------------------------------------
    // Lectura de peticiones y envío de respuestas
    // ------------------------------------------------------------------

    /**
     * Revisa que la petición sea POST (las que cambian datos). Si no lo es,
     * contesta con un error.
     *
     * @return true si es POST
     */
    private static boolean esPost(HttpExchange intercambio) throws IOException {
        if (intercambio.getRequestMethod().equals("POST")) {
            return true;
        }
        responderJson(intercambio, 405, "{\"ok\":false,\"error\":" + texto("Esta ruta solo acepta POST.") + "}");
        return false;
    }

    /**
     * Lee los datos de la petición: los de la dirección (después del "?") y
     * los del cuerpo. Ambos vienen como "nombre=valor&nombre=valor".
     *
     * @return tabla con cada nombre y su valor
     */
    private static HashMap<String, String> leerParametros(HttpExchange intercambio) throws IOException {
        HashMap<String, String> parametros = new HashMap<>();
        agregarParametros(intercambio.getRequestURI().getRawQuery(), parametros);
        String cuerpo = new String(intercambio.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        agregarParametros(cuerpo, parametros);
        return parametros;
    }

    /** Separa un texto "a=1&b=2" y guarda cada par en la tabla. */
    private static void agregarParametros(String texto, HashMap<String, String> parametros) {
        if (texto == null || texto.isEmpty()) {
            return;
        }
        String[] pares = texto.split("&");
        for (int i = 0; i < pares.length; i++) {
            int igual = pares[i].indexOf('=');
            if (igual > 0) {
                String nombre = decodificar(pares[i].substring(0, igual));
                String valor = decodificar(pares[i].substring(igual + 1));
                parametros.put(nombre, valor);
            }
        }
    }

    /**
     * Decodifica un texto de la dirección (por ejemplo "%C3%A9" es "é"). Si el
     * texto viene mal formado se regresa vacío, y la validación lo rechaza.
     */
    private static String decodificar(String texto) {
        try {
            return URLDecoder.decode(texto, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return "";
        }
    }

    /** Valor de un parámetro, o "" si no vino. */
    private static String parametro(HashMap<String, String> parametros, String nombre) {
        String valor = parametros.get(nombre);
        if (valor == null) {
            return "";
        }
        return valor;
    }

    /** Contesta {"ok":true,"mensaje":"...", ...extra}. */
    private static void responderOk(HttpExchange intercambio, String mensaje, String extra) throws IOException {
        String json = "{\"ok\":true,\"mensaje\":" + texto(mensaje);
        if (!extra.isEmpty()) {
            json += "," + extra;
        }
        responderJson(intercambio, 200, json + "}");
    }

    /** Contesta un error de validación: {"ok":false,"error":"..."} con código 400. */
    private static void responderError(HttpExchange intercambio, String mensaje) throws IOException {
        responderJson(intercambio, 400, "{\"ok\":false,\"error\":" + texto(mensaje) + "}");
    }

    /** Contesta con texto JSON. */
    private static void responderJson(HttpExchange intercambio, int codigo, String json) throws IOException {
        enviar(intercambio, codigo, "application/json; charset=utf-8", json.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Envía la respuesta: el código (200 = bien, 400 = dato inválido,
     * 404 = no existe), el tipo de contenido y los bytes.
     */
    private static void enviar(HttpExchange intercambio, int codigo, String tipo, byte[] contenido) throws IOException {
        intercambio.getResponseHeaders().set("Content-Type", tipo);
        intercambio.getResponseHeaders().set("Cache-Control", "no-store");
        intercambio.sendResponseHeaders(codigo, contenido.length);
        OutputStream salida = intercambio.getResponseBody();
        salida.write(contenido);
        salida.close();
    }
}
