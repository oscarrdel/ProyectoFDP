import java.util.ArrayList;

/*
 * Caja.java
 * Aquí se hacen las ventas: se arma el ticket del cliente, se cobra con
 * descuento e IVA, se descuentan las existencias y se controlan los días.
 *
 * Así se calcula una venta:
 *   1. subtotal  = suma de (precio x cantidad) de cada producto
 *   2. descuento = 10% del subtotal, solo si el subtotal es de $500.00 o más
 *   3. IVA       = 16% de (subtotal - descuento)
 *   4. total     = subtotal - descuento + IVA
 * Todo se redondea a centavos para que el ticket y los reportes den lo mismo.
 */
public class Caja {

    // muestra el menú de la caja hasta que el usuario escoja regresar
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

    // ===== Venta =====

    /*
     * Atiende a un cliente. El ticket se guarda en dos listas paralelas:
     * qué producto es (su posición) y cuántas piezas lleva.
     * El inventario NO cambia hasta que se cobra; si se cancela no pasa nada.
     */
    public static void nuevaVenta() {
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

    // agrega un producto al ticket sin dejar pedir más piezas de las que hay
    // (también cuenta las que ya están en el ticket)
    public static void agregarAlTicket(ArrayList<Integer> productos, ArrayList<Integer> cantidades) {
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

        // si el producto ya estaba en el ticket, nada más se le suman las piezas
        int renglon = buscarRenglon(indice, productos);
        if (renglon == -1) {
            productos.add(indice);
            cantidades.add(cantidad);
        } else {
            cantidades.set(renglon, cantidades.get(renglon) + cantidad);
        }
    }

    // quita un renglón completo del ticket
    public static void quitarDelTicket(ArrayList<Integer> productos, ArrayList<Integer> cantidades) {
        if (productos.size() == 0) {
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

    // pregunta si se quiere cancelar la venta; regresa true si se canceló
    public static boolean cancelarVenta(ArrayList<Integer> productos) {
        if (productos.size() == 0) {
            return true;
        }
        if (Consola.leerSiNo("¿Cancelar la venta? Se descartará el ticket (s/n): ")) {
            Consola.mostrarExito("Venta cancelada. El inventario no se modificó.");
            Consola.pausa();
            return true;
        }
        return false;
    }

    // calcula los totales, pide el pago, guarda la venta y muestra el ticket
    // regresa true si sí se cobró
    public static boolean cobrar(ArrayList<Integer> productos, ArrayList<Integer> cantidades) {
        if (productos.size() == 0) {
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

    // guarda una venta ya cobrada: resta las existencias y suma las piezas,
    // el dinero y los totales en el día actual
    public static void registrarVenta(ArrayList<Integer> productos, ArrayList<Integer> cantidades,
                                       double subtotal, double descuento, double iva, double total) {
        int dia = Datos.diaActual;
        for (int r = 0; r < productos.size(); r++) {
            int i = productos.get(r);
            int cantidad = cantidades.get(r);

            Datos.existencias.set(i, Datos.existencias.get(i) - cantidad);
            // get(i) nos da el arreglo de ventas del producto y [dia] es la casilla de hoy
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

    // ===== Cálculos =====

    // redondea una cantidad a centavos (2 decimales)
    public static double redondear(double cantidad) {
        return Math.round(cantidad * 100) / 100.0;
    }

    // importe de un renglón: precio x cantidad
    public static double calcularImporte(int indice, int cantidad) {
        return redondear(Datos.precios.get(indice) * cantidad);
    }

    // suma los importes de todos los renglones del ticket (sin descuento ni IVA)
    public static double calcularSubtotal(ArrayList<Integer> productos, ArrayList<Integer> cantidades) {
        double subtotal = 0;
        for (int r = 0; r < productos.size(); r++) {
            subtotal += calcularImporte(productos.get(r), cantidades.get(r));
        }
        return redondear(subtotal);
    }

    // descuento del 10% si el subtotal llega a $500.00; si no, es 0
    public static double calcularDescuento(double subtotal) {
        if (subtotal >= Datos.UMBRAL_DESCUENTO) {
            return redondear(subtotal * Datos.PORCENTAJE_DESCUENTO);
        }
        return 0;
    }

    // IVA del 16% sobre lo que queda después del descuento
    public static double calcularIva(double base) {
        return redondear(base * Datos.IVA);
    }

    // ===== Control de los días =====

    // muestra el corte (resumen) del día actual
    public static void verCorteDelDia() {
        if (Datos.semanaCerrada) {
            Consola.mostrarError("La semana está cerrada. Consulta los reportes semanales.");
        } else {
            imprimirCorte(Datos.diaActual);
        }
        Consola.pausa();
    }

    // cierra el día y pasa al siguiente
    // si se cierra el viernes, se cierra la semana y ya no se puede vender
    public static void cerrarDia() {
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

    // pasa al siguiente día; si el día que se cierra es el viernes,
    // en lugar de avanzar se cierra la semana
    // (lo usan la caja y el Servidor de la versión web)
    public static void avanzarDia() {
        if (Datos.diaActual < Datos.NUM_DIAS - 1) {
            Datos.diaActual++;
        } else {
            Datos.semanaCerrada = true;
        }
    }

    // escribe el resumen de ventas de un día (0 = lunes)
    public static void imprimirCorte(int dia) {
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

    // ===== Mostrar el ticket =====

    // busca en qué renglón del ticket está un producto
    // regresa el número de renglón, o -1 si el producto no está en el ticket
    public static int buscarRenglon(int indice, ArrayList<Integer> productos) {
        for (int r = 0; r < productos.size(); r++) {
            if (productos.get(r) == indice) {
                return r;
            }
        }
        return -1;
    }

    // cuántas piezas de un producto ya están en el ticket (0 si no está)
    public static int cantidadEnTicket(int indice, ArrayList<Integer> productos, ArrayList<Integer> cantidades) {
        int renglon = buscarRenglon(indice, productos);
        if (renglon == -1) {
            return 0;
        }
        return cantidades.get(renglon);
    }

    // muestra los productos con las piezas que todavía se pueden vender
    // (ya restando las que están en el ticket)
    public static void mostrarDisponibles(ArrayList<Integer> productos, ArrayList<Integer> cantidades) {
        Consola.escribir(String.format("  %-6s %-20s %12s %12s", "Código", "Producto", "Precio", "Disponibles"));
        Consola.linea();
        for (int i = 0; i < Datos.totalProductos(); i++) {
            int disponible = Datos.existencias.get(i) - cantidadEnTicket(i, productos, cantidades);
            String textoDisponible = "" + disponible;
            if (disponible == 0) {
                textoDisponible = "AGOTADO";
            }
            Consola.escribir(String.format("  %-6d %-20s %12s %12s", i + 1, Datos.nombres.get(i),
                    Consola.dinero(Datos.precios.get(i)), textoDisponible));
        }
    }

    // muestra lo que lleva el ticket y su subtotal
    public static void mostrarTicket(ArrayList<Integer> productos, ArrayList<Integer> cantidades) {
        if (productos.size() == 0) {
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

    // escribe la tabla con los productos del ticket
    public static void imprimirRenglonesTicket(ArrayList<Integer> productos, ArrayList<Integer> cantidades) {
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

    // escribe el subtotal, el descuento, el IVA y el total
    public static void mostrarTotales(double subtotal, double descuento, double iva, double total) {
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

    // escribe el ticket final de una venta que ya se cobró
    public static void imprimirTicketFinal(ArrayList<Integer> productos, ArrayList<Integer> cantidades,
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
