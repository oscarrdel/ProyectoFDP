import java.util.ArrayList;

/**
 * Módulo de caja (punto de venta): arma el ticket de cada cliente, cobra con
 * descuento e IVA, descuenta las existencias y lleva el control de los días.
 *
 * Orden de los cálculos de una venta:
 *   1. subtotal  = suma de (precio x cantidad) de cada producto
 *   2. descuento = 10 % del subtotal, solo si el subtotal es de $500.00 o más
 *   3. IVA       = 16 % de (subtotal - descuento)
 *   4. total     = subtotal - descuento + IVA
 * Cada cantidad se redondea a centavos para que el ticket y los reportes
 * sumen exactamente lo mismo.
 */
public class Caja {

    /** Muestra el menú de caja hasta que el usuario elija regresar. */
    public static void menu() {
        int opcion;
        do {
            Consola.titulo("CAJA - PUNTO DE VENTA");
            Consola.escribir("  Día de trabajo: " + Datos.textoDiaActual());
            Consola.escribir("");
            String[] opciones = {"Nueva venta", "Ver corte del día", "Cerrar el día", "Regresar"};
            opcion = Consola.elegirOpcion(opciones);

            switch (opcion) {
                case 1:
                    nuevaVenta();
                    break;
                case 2:
                    verCorteDelDia();
                    break;
                case 3:
                    cerrarDia();
                    break;
                default:
                    break;          // 0: regresar
            }
        } while (opcion != 0);
    }

    // ------------------------------------------------------------------
    // Venta
    // ------------------------------------------------------------------

    /**
     * Atiende a un cliente. El ticket se arma con dos listas paralelas:
     * qué producto (su posición) y cuántas piezas. El inventario NO se toca
     * hasta que la venta se cobra; si se cancela, no cambia nada.
     */
    private static void nuevaVenta() {
        if (Datos.semanaCerrada) {
            Consola.mostrarError("La semana ya está cerrada; no se pueden registrar más ventas.");
            Consola.pausa();
            return;
        }
        if (Datos.totalProductos() == 0) {
            Consola.mostrarError("No hay productos en el catálogo. Regístralos en el menú de inventario.");
            Consola.pausa();
            return;
        }

        ArrayList<Integer> productos = new ArrayList<>();
        ArrayList<Integer> cantidades = new ArrayList<>();
        boolean ventaTerminada = false;

        do {
            Consola.titulo("NUEVA VENTA - " + Datos.DIAS[Datos.diaActual]);
            mostrarTicket(productos, cantidades);
            Consola.escribir("");
            String[] opciones = {"Agregar producto", "Quitar producto", "Cobrar", "Cancelar venta"};
            int opcion = Consola.elegirOpcion(opciones);

            switch (opcion) {
                case 1:
                    agregarAlTicket(productos, cantidades);
                    break;
                case 2:
                    quitarDelTicket(productos, cantidades);
                    break;
                case 3:
                    ventaTerminada = cobrar(productos, cantidades);
                    break;
                default:
                    ventaTerminada = cancelarVenta(productos);
                    break;
            }
        } while (!ventaTerminada);
    }

    /**
     * Agrega un producto al ticket, sin permitir pedir más piezas de las que
     * hay en existencia (contando las que ya están en el ticket).
     *
     * @param productos  posiciones de los productos del ticket
     * @param cantidades piezas de cada producto del ticket
     */
    private static void agregarAlTicket(ArrayList<Integer> productos, ArrayList<Integer> cantidades) {
        Consola.escribir("");
        mostrarDisponibles(productos, cantidades);
        int indice = Inventario.seleccionarProducto();
        if (indice < 0) {
            return;
        }

        String nombre = Datos.nombres.get(indice);
        int disponible = Datos.existencias.get(indice) - cantidadEnTicket(indice, productos, cantidades);
        if (disponible == 0) {
            Consola.mostrarError("No hay existencias disponibles de " + nombre + ".");
            Consola.pausa();
            return;
        }

        int cantidad = Consola.leerEntero("Cantidad de " + nombre + " (0 para cancelar): ",
                0, Datos.EXISTENCIA_MAXIMA);
        while (cantidad > disponible) {
            Consola.mostrarError("Existencias insuficientes: solo hay " + disponible
                    + " pieza(s) disponible(s) de " + nombre + ".");
            cantidad = Consola.leerEntero("Cantidad de " + nombre + " (0 para cancelar): ",
                    0, Datos.EXISTENCIA_MAXIMA);
        }
        if (cantidad == 0) {
            return;
        }

        // Si el producto ya estaba en el ticket, se suma a su renglón.
        int renglon = productos.indexOf(indice);
        if (renglon == -1) {
            productos.add(indice);
            cantidades.add(cantidad);
        } else {
            cantidades.set(renglon, cantidades.get(renglon) + cantidad);
        }
    }

    /**
     * Quita un renglón completo del ticket.
     *
     * @param productos  posiciones de los productos del ticket
     * @param cantidades piezas de cada producto del ticket
     */
    private static void quitarDelTicket(ArrayList<Integer> productos, ArrayList<Integer> cantidades) {
        if (productos.isEmpty()) {
            Consola.mostrarError("El ticket está vacío.");
            Consola.pausa();
            return;
        }
        int renglon = Consola.leerEntero("Número de renglón a quitar (0 para cancelar): ", 0, productos.size());
        if (renglon == 0) {
            return;
        }
        String nombre = Datos.nombres.get(productos.get(renglon - 1));
        productos.remove(renglon - 1);      // remove(int) quita por posición
        cantidades.remove(renglon - 1);
        Consola.mostrarExito("Se quitó " + nombre + " del ticket.");
    }

    /**
     * Pregunta si se quiere cancelar la venta en curso.
     *
     * @param productos productos del ticket
     * @return true si la venta se canceló
     */
    private static boolean cancelarVenta(ArrayList<Integer> productos) {
        if (productos.isEmpty()) {
            return true;
        }
        if (Consola.leerSiNo("¿Cancelar la venta? Se descartará el ticket (s/n): ")) {
            Consola.mostrarExito("Venta cancelada. El inventario no se modificó.");
            Consola.pausa();
            return true;
        }
        return false;
    }

    /**
     * Calcula los importes, pide el pago, actualiza el inventario y los
     * registros de la semana, y muestra el ticket final.
     *
     * @param productos  posiciones de los productos del ticket
     * @param cantidades piezas de cada producto del ticket
     * @return true si la venta se cobró
     */
    private static boolean cobrar(ArrayList<Integer> productos, ArrayList<Integer> cantidades) {
        if (productos.isEmpty()) {
            Consola.mostrarError("Agrega al menos un producto antes de cobrar.");
            Consola.pausa();
            return false;
        }

        double subtotal = calcularSubtotal(productos, cantidades);
        double descuento = calcularDescuento(subtotal);
        double iva = calcularIva(subtotal - descuento);
        double total = redondear(subtotal - descuento + iva);

        Consola.titulo("COBRO");
        mostrarTotales(subtotal, descuento, iva, total);
        Consola.escribir("");
        if (!Consola.leerSiNo("¿Confirmar el cobro? (s/n): ")) {
            Consola.escribir("  Cobro no realizado. Puedes seguir editando el ticket.");
            Consola.pausa();
            return false;
        }

        double pago = Consola.leerDecimal("Pago recibido del cliente: $", total,
                redondear(total + Datos.CAMBIO_MAXIMO));
        double cambio = redondear(pago - total);

        registrarVenta(productos, cantidades, subtotal, descuento, iva, total);
        imprimirTicketFinal(productos, cantidades, subtotal, descuento, iva, total, pago, cambio);
        Consola.pausa();
        return true;
    }

    /**
     * Guarda una venta cobrada: descuenta existencias y acumula las piezas,
     * importes y totales en el día actual. Es público porque el módulo
     * Servidor (modo web) también lo usa para registrar sus ventas.
     */
    public static void registrarVenta(ArrayList<Integer> productos, ArrayList<Integer> cantidades,
                                       double subtotal, double descuento, double iva, double total) {
        int dia = Datos.diaActual;
        for (int r = 0; r < productos.size(); r++) {
            int i = productos.get(r);
            int cantidad = cantidades.get(r);

            Datos.existencias.set(i, Datos.existencias.get(i) - cantidad);
            // get(i) devuelve el arreglo de ventas del producto; [dia] es la casilla de hoy
            Datos.unidadesVendidas.get(i)[dia] += cantidad;
            Datos.importesVendidos.get(i)[dia] = redondear(Datos.importesVendidos.get(i)[dia]
                    + calcularImporte(i, cantidad));
        }
        Datos.ticketsDia[dia]++;
        Datos.subtotalDia[dia] = redondear(Datos.subtotalDia[dia] + subtotal);
        Datos.descuentoDia[dia] = redondear(Datos.descuentoDia[dia] + descuento);
        Datos.ivaDia[dia] = redondear(Datos.ivaDia[dia] + iva);
        Datos.totalDia[dia] = redondear(Datos.totalDia[dia] + total);
    }

    // ------------------------------------------------------------------
    // Cálculos comerciales
    // ------------------------------------------------------------------

    /**
     * Redondea una cantidad a centavos (2 decimales).
     *
     * @param cantidad cantidad a redondear
     * @return la cantidad redondeada
     */
    public static double redondear(double cantidad) {
        return Math.round(cantidad * 100) / 100.0;
    }

    /**
     * Importe de un renglón: precio actual x cantidad.
     *
     * @param indice   posición del producto
     * @param cantidad piezas
     * @return importe redondeado a centavos
     */
    public static double calcularImporte(int indice, int cantidad) {
        return redondear(Datos.precios.get(indice) * cantidad);
    }

    /**
     * Suma los importes de todos los renglones del ticket.
     *
     * @param productos  posiciones de los productos del ticket
     * @param cantidades piezas de cada producto del ticket
     * @return subtotal antes de descuento e IVA
     */
    public static double calcularSubtotal(ArrayList<Integer> productos, ArrayList<Integer> cantidades) {
        double subtotal = 0;
        for (int r = 0; r < productos.size(); r++) {
            subtotal += calcularImporte(productos.get(r), cantidades.get(r));
        }
        return redondear(subtotal);
    }

    /**
     * Descuento por volumen: 10 % si el subtotal llega a $500.00.
     *
     * @param subtotal subtotal de la compra
     * @return descuento a aplicar (0 si no alcanza el umbral)
     */
    public static double calcularDescuento(double subtotal) {
        if (subtotal >= Datos.UMBRAL_DESCUENTO) {
            return redondear(subtotal * Datos.PORCENTAJE_DESCUENTO);
        }
        return 0;
    }

    /**
     * IVA del 16 % sobre la cantidad ya con descuento.
     *
     * @param base subtotal menos descuento
     * @return IVA redondeado a centavos
     */
    public static double calcularIva(double base) {
        return redondear(base * Datos.IVA);
    }

    // ------------------------------------------------------------------
    // Control de días
    // ------------------------------------------------------------------

    /** Muestra el corte (resumen) del día en curso. */
    private static void verCorteDelDia() {
        if (Datos.semanaCerrada) {
            Consola.mostrarError("La semana está cerrada. Consulta los reportes semanales.");
        } else {
            imprimirCorte(Datos.diaActual);
        }
        Consola.pausa();
    }

    /**
     * Cierra el día actual y avanza al siguiente. Al cerrar el viernes se
     * cierra la semana y ya no se permiten ventas.
     */
    private static void cerrarDia() {
        if (Datos.semanaCerrada) {
            Consola.mostrarError("La semana ya está cerrada.");
            Consola.pausa();
            return;
        }
        int dia = Datos.diaActual;
        imprimirCorte(dia);
        Consola.escribir("");
        if (Consola.leerSiNo("¿Cerrar el " + Datos.DIAS[dia] + "? Ya no se podrán registrar ventas en ese día (s/n): ")) {
            avanzarDia();
            if (Datos.semanaCerrada) {
                Consola.mostrarExito("Se cerró el viernes y terminó la semana. Consulta los reportes semanales.");
            } else {
                Consola.mostrarExito("Día cerrado. Las ventas ahora se registran en "
                        + Datos.DIAS[Datos.diaActual] + ".");
            }
        }
        Consola.pausa();
    }

    /**
     * Pasa al siguiente día hábil. Si el día que se cierra es el viernes, en
     * lugar de avanzar se cierra la semana. Lo usan la caja y el Servidor.
     */
    public static void avanzarDia() {
        if (Datos.diaActual < Datos.NUM_DIAS - 1) {
            Datos.diaActual++;
        } else {
            Datos.semanaCerrada = true;
        }
    }

    /**
     * Imprime el resumen de ventas de un día.
     *
     * @param dia posición del día (0 = lunes)
     */
    private static void imprimirCorte(int dia) {
        Consola.titulo("CORTE DEL DÍA - " + Datos.DIAS[dia]);
        Consola.escribir(String.format("  %-28s %15d", "Ventas (tickets):", Datos.ticketsDia[dia]));
        Consola.escribir(String.format("  %-28s %15s", "Subtotal:", Consola.dinero(Datos.subtotalDia[dia])));
        Consola.escribir(String.format("  %-28s %15s", "Descuentos otorgados:", Consola.dinero(Datos.descuentoDia[dia])));
        Consola.escribir(String.format("  %-28s %15s", "IVA cobrado:", Consola.dinero(Datos.ivaDia[dia])));
        Consola.escribir(String.format("  %-28s %15s", "TOTAL COBRADO:", Consola.dinero(Datos.totalDia[dia])));

        Consola.escribir("\n  Productos vendidos en el día:");
        boolean huboVentas = false;
        for (int i = 0; i < Datos.totalProductos(); i++) {
            int piezas = Datos.unidadesVendidas.get(i)[dia];
            if (piezas > 0) {
                Consola.escribir(String.format("    %-20s %6d pzas %15s", Datos.nombres.get(i), piezas,
                        Consola.dinero(Datos.importesVendidos.get(i)[dia])));
                huboVentas = true;
            }
        }
        if (!huboVentas) {
            Consola.escribir("    (Aún no hay ventas en este día)");
        }
    }

    // ------------------------------------------------------------------
    // Impresión del ticket
    // ------------------------------------------------------------------

    /**
     * Cuántas piezas de un producto ya están en el ticket.
     *
     * @return piezas en el ticket (0 si no está)
     */
    private static int cantidadEnTicket(int indice, ArrayList<Integer> productos, ArrayList<Integer> cantidades) {
        int renglon = productos.indexOf(indice);
        if (renglon == -1) {
            return 0;
        }
        return cantidades.get(renglon);
    }

    /**
     * Lista los productos con las piezas que todavía se pueden vender,
     * descontando las que ya están en el ticket.
     */
    private static void mostrarDisponibles(ArrayList<Integer> productos, ArrayList<Integer> cantidades) {
        Consola.escribir(String.format("  %-6s %-20s %12s %12s", "Código", "Producto", "Precio", "Disponibles"));
        Consola.linea();
        for (int i = 0; i < Datos.totalProductos(); i++) {
            int disponible = Datos.existencias.get(i) - cantidadEnTicket(i, productos, cantidades);
            String textoDisponible = String.valueOf(disponible);
            if (disponible == 0) {
                textoDisponible = "AGOTADO";
            }
            Consola.escribir(String.format("  %-6d %-20s %12s %12s", i + 1, Datos.nombres.get(i),
                    Consola.dinero(Datos.precios.get(i)), textoDisponible));
        }
    }

    /** Muestra los renglones del ticket en curso y su subtotal. */
    private static void mostrarTicket(ArrayList<Integer> productos, ArrayList<Integer> cantidades) {
        if (productos.isEmpty()) {
            Consola.escribir("  (El ticket está vacío)");
            return;
        }
        imprimirRenglonesTicket(productos, cantidades);
        double subtotal = calcularSubtotal(productos, cantidades);
        Consola.escribir(String.format("  %59s %15s", "Subtotal:", Consola.dinero(subtotal)));
        if (subtotal < Datos.UMBRAL_DESCUENTO) {
            Consola.escribir("  Faltan " + Consola.dinero(redondear(Datos.UMBRAL_DESCUENTO - subtotal))
                    + " para el 10% de descuento.");
        } else {
            Consola.escribir("  Esta compra ya tiene 10% de descuento.");
        }
    }

    /** Imprime la tabla con los productos del ticket. */
    private static void imprimirRenglonesTicket(ArrayList<Integer> productos, ArrayList<Integer> cantidades) {
        Consola.escribir(String.format("  %-3s %-20s %8s %12s %12s %15s", "#", "Producto", "Cód.", "Cantidad", "P. unit.", "Importe"));
        Consola.linea();
        for (int r = 0; r < productos.size(); r++) {
            int i = productos.get(r);
            int cantidad = cantidades.get(r);
            Consola.escribir(String.format("  %-3d %-20s %8d %12d %12s %15s", r + 1, Datos.nombres.get(i), i + 1, cantidad,
                    Consola.dinero(Datos.precios.get(i)), Consola.dinero(calcularImporte(i, cantidad))));
        }
        Consola.linea();
    }

    /** Imprime el desglose de subtotal, descuento, IVA y total. */
    private static void mostrarTotales(double subtotal, double descuento, double iva, double total) {
        Consola.escribir(String.format("  %-28s %15s", "Subtotal:", Consola.dinero(subtotal)));
        if (descuento > 0) {
            Consola.escribir(String.format("  %-28s %15s", "Descuento (10%):", "-" + Consola.dinero(descuento)));
        } else {
            Consola.escribir(String.format("  %-28s %15s   (aplica desde %s)", "Descuento:", Consola.dinero(0),
                    Consola.dinero(Datos.UMBRAL_DESCUENTO)));
        }
        Consola.escribir(String.format("  %-28s %15s", "IVA (16%):", Consola.dinero(iva)));
        Consola.escribir(String.format("  %-28s %15s", "TOTAL A PAGAR:", Consola.dinero(total)));
    }

    /** Imprime el ticket final de una venta ya cobrada. */
    private static void imprimirTicketFinal(ArrayList<Integer> productos, ArrayList<Integer> cantidades,
                                            double subtotal, double descuento, double iva, double total,
                                            double pago, double cambio) {
        int folio = 0;
        for (int d = 0; d < Datos.NUM_DIAS; d++) {
            folio += Datos.ticketsDia[d];
        }
        Consola.titulo("TICKET DE VENTA   Folio: " + folio + "   Día: " + Datos.DIAS[Datos.diaActual]);
        imprimirRenglonesTicket(productos, cantidades);
        mostrarTotales(subtotal, descuento, iva, total);
        Consola.escribir(String.format("  %-28s %15s", "Pago recibido:", Consola.dinero(pago)));
        Consola.escribir(String.format("  %-28s %15s", "Cambio:", Consola.dinero(cambio)));
        Consola.escribir("");
        Consola.mostrarExito("Venta registrada. ¡Gracias por su compra!");
    }
}
