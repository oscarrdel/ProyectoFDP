/**
 * Módulo de reportes: inventario actual y ventas de la semana, tanto por
 * producto como por día.
 */
public class Reportes {

    /** Muestra el menú de reportes hasta que el usuario elija regresar. */
    public static void menu() {
        int opcion;
        do {
            Consola.titulo("REPORTES");
            System.out.println("  1. Reporte de inventario");
            System.out.println("  2. Ventas de la semana por producto");
            System.out.println("  3. Ventas de la semana por día");
            System.out.println("  0. Regresar al menú principal");
            opcion = Consola.leerEntero("\nElige una opción: ", 0, 3);

            switch (opcion) {
                case 1:
                    reporteInventario();
                    Consola.pausa();
                    break;
                case 2:
                    reporteVentasPorProducto();
                    Consola.pausa();
                    break;
                case 3:
                    reporteVentasPorDia();
                    Consola.pausa();
                    break;
                default:
                    break;          // 0: regresar
            }
        } while (opcion != 0);
    }

    // ------------------------------------------------------------------
    // Inventario
    // ------------------------------------------------------------------

    /**
     * Muestra cada producto con sus existencias, su valor y su estado
     * (OK, BAJO o AGOTADO), además de los totales del inventario.
     */
    public static void reporteInventario() {
        Consola.titulo("REPORTE DE INVENTARIO");
        if (Datos.totalProductos() == 0) {
            System.out.println("  El catálogo está vacío.");
            return;
        }

        System.out.printf("  %-6s %-20s %11s %7s %14s  %-8s%n",
                "Código", "Producto", "Precio", "Exist.", "Valor", "Estado");
        Consola.linea();

        int totalPiezas = 0;
        double valorTotal = 0;
        int agotados = 0;
        int bajos = 0;

        for (int i = 0; i < Datos.totalProductos(); i++) {
            int existencia = Datos.existencias.get(i);
            double valor = Caja.redondear(Datos.precios.get(i) * existencia);
            String estado = estadoExistencia(existencia);

            System.out.printf("  %-6d %-20s %11s %7d %14s  %-8s%n", i + 1, Datos.nombres.get(i),
                    Consola.dinero(Datos.precios.get(i)), existencia, Consola.dinero(valor), estado);

            totalPiezas += existencia;
            valorTotal += valor;
            if (existencia == 0) {
                agotados++;
            } else if (existencia <= Datos.EXISTENCIA_BAJA) {
                bajos++;
            }
        }
        Consola.linea();

        System.out.printf("  %-42s %10d%n", "Productos en catálogo:", Datos.totalProductos());
        System.out.printf("  %-42s %10d%n", "Piezas en existencia:", totalPiezas);
        System.out.printf("  %-42s %10s%n", "Valor del inventario (precio sin IVA):",
                Consola.dinero(Caja.redondear(valorTotal)));
        System.out.printf("  %-42s %10d%n", "Productos agotados:", agotados);
        System.out.printf("  %-42s %10d%n", "Productos con existencia baja (" + Datos.EXISTENCIA_BAJA + " o menos):", bajos);
    }

    /**
     * Clasifica las existencias de un producto.
     *
     * @param existencia piezas disponibles
     * @return "AGOTADO", "BAJO" u "OK"
     */
    private static String estadoExistencia(int existencia) {
        if (existencia == 0) {
            return "AGOTADO";
        } else if (existencia <= Datos.EXISTENCIA_BAJA) {
            return "BAJO";
        }
        return "OK";
    }

    // ------------------------------------------------------------------
    // Ventas por producto
    // ------------------------------------------------------------------

    /**
     * Muestra la "matriz" de piezas vendidas por producto (renglones) y por
     * día (columnas), con el total de piezas e importe de cada producto, el
     * total de cada día y el producto más vendido.
     */
    public static void reporteVentasPorProducto() {
        Consola.titulo("VENTAS DE LA SEMANA POR PRODUCTO (piezas)");
        if (Datos.totalProductos() == 0) {
            System.out.println("  El catálogo está vacío.");
            return;
        }

        // Encabezado: nombre de producto, 3 letras de cada día, totales
        System.out.printf("  %-20s", "Producto");
        for (int d = 0; d < Datos.NUM_DIAS; d++) {
            System.out.printf(" %5s", Datos.DIAS[d].substring(0, 3));
        }
        System.out.printf(" %7s %14s%n", "Total", "Importe");
        Consola.linea();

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

            System.out.printf("  %-20s", Datos.nombres.get(i));
            for (int d = 0; d < Datos.NUM_DIAS; d++) {
                System.out.printf(" %5d", piezas[d]);
                piezasProducto += piezas[d];
                importeProducto += importes[d];
                piezasPorDia[d] += piezas[d];
            }
            importeProducto = Caja.redondear(importeProducto);
            System.out.printf(" %7d %14s%n", piezasProducto, Consola.dinero(importeProducto));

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
        Consola.linea();

        System.out.printf("  %-20s", "TOTAL");
        for (int d = 0; d < Datos.NUM_DIAS; d++) {
            System.out.printf(" %5d", piezasPorDia[d]);
        }
        System.out.printf(" %7d %14s%n", piezasSemana, Consola.dinero(Caja.redondear(importeSemana)));
        System.out.println("  Importe = precio x piezas, antes de descuentos e IVA.");
        System.out.println();

        if (masVendido == -1) {
            System.out.println("  Aún no hay ventas registradas en la semana.");
            return;
        }
        System.out.println("  Producto más vendido:       " + Datos.nombres.get(masVendido)
                + " (" + maxPiezas + " piezas)");
        System.out.println("  Producto con mayor importe: " + Datos.nombres.get(mayorImporte)
                + " (" + Consola.dinero(maxImporte) + ")");

        String sinVentas = "";
        for (int i = 0; i < Datos.totalProductos(); i++) {
            int piezasProducto = 0;
            for (int d = 0; d < Datos.NUM_DIAS; d++) {
                piezasProducto += Datos.unidadesVendidas.get(i)[d];
            }
            if (piezasProducto == 0) {
                if (!sinVentas.isEmpty()) {
                    sinVentas += ", ";
                }
                sinVentas += Datos.nombres.get(i);
            }
        }
        if (!sinVentas.isEmpty()) {
            System.out.println("  Productos sin ventas:       " + sinVentas);
        }
    }

    // ------------------------------------------------------------------
    // Ventas por día
    // ------------------------------------------------------------------

    /**
     * Muestra por cada día: número de ventas, subtotal, descuentos, IVA y
     * total cobrado; además los totales de la semana, el mejor día y los
     * promedios.
     */
    public static void reporteVentasPorDia() {
        Consola.titulo("VENTAS DE LA SEMANA POR DÍA");
        System.out.printf("  %-11s %7s %13s %12s %12s %14s%n",
                "Día", "Tickets", "Subtotal", "Descuento", "IVA", "Total");
        Consola.linea();

        int ticketsSemana = 0;
        double subtotalSemana = 0;
        double descuentoSemana = 0;
        double ivaSemana = 0;
        double totalSemana = 0;
        int mejorDia = -1;
        double maxTotal = 0;

        for (int d = 0; d < Datos.NUM_DIAS; d++) {
            String dia = Datos.DIAS[d];
            if (!Datos.semanaCerrada && d == Datos.diaActual) {
                dia += "*";
            }
            System.out.printf("  %-11s %7d %13s %12s %12s %14s%n", dia, Datos.ticketsDia[d],
                    Consola.dinero(Datos.subtotalDia[d]), Consola.dinero(Datos.descuentoDia[d]),
                    Consola.dinero(Datos.ivaDia[d]), Consola.dinero(Datos.totalDia[d]));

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
        Consola.linea();
        totalSemana = Caja.redondear(totalSemana);
        System.out.printf("  %-11s %7d %13s %12s %12s %14s%n", "SEMANA", ticketsSemana,
                Consola.dinero(Caja.redondear(subtotalSemana)), Consola.dinero(Caja.redondear(descuentoSemana)),
                Consola.dinero(Caja.redondear(ivaSemana)), Consola.dinero(totalSemana));
        if (!Datos.semanaCerrada) {
            System.out.println("  * Día en curso");
        }
        System.out.println();

        if (mejorDia == -1) {
            System.out.println("  Aún no hay ventas registradas en la semana.");
            return;
        }

        // Días transcurridos: los cerrados más el día en curso
        int diasTranscurridos = Datos.diaActual + 1;
        if (Datos.semanaCerrada) {
            diasTranscurridos = Datos.NUM_DIAS;
        }
        double promedioDiario = Caja.redondear(totalSemana / diasTranscurridos);
        double ticketPromedio = Caja.redondear(totalSemana / ticketsSemana);

        System.out.println("  Día con más ventas:     " + Datos.DIAS[mejorDia] + " (" + Consola.dinero(maxTotal) + ")");
        System.out.println("  Promedio por día:       " + Consola.dinero(promedioDiario)
                + " (" + diasTranscurridos + " día(s) transcurrido(s))");
        System.out.println("  Promedio por ticket:    " + Consola.dinero(ticketPromedio));
    }
}
