/*
 * Inventario.java
 * Aquí se registran, se consultan y se modifican los productos y sus
 * existencias.
 */
public class Inventario {

    // muestra el menú de inventario hasta que el usuario escoja regresar
    public static void menu() {
        int opcion;
        do {
            Consola.titulo("INVENTARIO");
            String[] opciones = {"Registrar producto", "Ver catálogo", "Buscar producto",
                "Entrada de mercancía", "Modificar producto", "Regresar"};
            opcion = Consola.elegirOpcion(opciones);

            switch (opcion) {
                case 1:
                    registrarProducto();
                    break;
                case 2:
                    Consola.titulo("CATÁLOGO DE PRODUCTOS");
                    mostrarCatalogo();
                    Consola.pausa();
                    break;
                case 3:
                    buscarProducto();
                    break;
                case 4:
                    registrarEntrada();
                    break;
                case 5:
                    modificarProducto();
                    break;
                default:
                    break;          // 0: regresar
            }
        } while (opcion != 0);
    }

    // ===== Opciones del menú =====

    // pide los datos de un producto nuevo, los revisa y lo agrega
    private static void registrarProducto() {
        Consola.titulo("REGISTRAR PRODUCTO NUEVO");
        String nombre = Consola.leerTexto("Nombre del producto: ", Datos.MAX_NOMBRE);
        if (Datos.buscarPorNombre(nombre) != -1) {
            Consola.mostrarError("Ya existe un producto llamado \"" + nombre + "\".");
            Consola.pausa();
            return;
        }
        double precio = Consola.leerDecimal("Precio unitario sin IVA: $",
                Datos.PRECIO_MINIMO, Datos.PRECIO_MAXIMO);
        int existencia = Consola.leerEntero("Existencia inicial (piezas): ", 0, Datos.EXISTENCIA_MAXIMA);

        Datos.agregarProducto(nombre, precio, existencia);
        Consola.mostrarExito("Producto registrado con el código " + Datos.totalProductos() + ".");
        Consola.pausa();
    }

    // muestra todos los productos en una tabla
    // (también lo usan otros menús para que se vean los códigos)
    public static void mostrarCatalogo() {
        if (Datos.totalProductos() == 0) {
            Consola.escribir("  El catálogo está vacío. Registra productos en el menú de inventario.");
            return;
        }
        imprimirEncabezado();
        for (int i = 0; i < Datos.totalProductos(); i++) {
            imprimirRenglon(i);
        }
    }

    // busca productos: si escriben un número busca por código,
    // si escriben texto busca los nombres que lo tengan
    private static void buscarProducto() {
        Consola.titulo("BUSCAR PRODUCTO");
        if (avisarSiCatalogoVacio()) {
            return;
        }
        String criterio = Consola.leerTexto("Escribe el código o parte del nombre: ", Datos.MAX_NOMBRE);

        if (Consola.esEntero(criterio)) {
            int codigo = Integer.parseInt(criterio);
            if (codigo >= 1 && codigo <= Datos.totalProductos()) {
                imprimirEncabezado();
                imprimirRenglon(codigo - 1);
            } else {
                Consola.mostrarError("No existe un producto con el código " + codigo + ".");
            }
        } else {
            String buscado = criterio.toLowerCase();
            int encontrados = 0;
            for (int i = 0; i < Datos.totalProductos(); i++) {
                if (Datos.nombres.get(i).toLowerCase().contains(buscado)) {
                    if (encontrados == 0) {
                        imprimirEncabezado();
                    }
                    imprimirRenglon(i);
                    encontrados++;
                }
            }
            if (encontrados == 0) {
                Consola.mostrarError("Ningún producto contiene \"" + criterio + "\" en su nombre.");
            } else {
                Consola.escribir("\n  Productos encontrados: " + encontrados);
            }
        }
        Consola.pausa();
    }

    // suma piezas a un producto (cuando llega mercancía)
    private static void registrarEntrada() {
        Consola.titulo("ENTRADA DE MERCANCÍA");
        if (avisarSiCatalogoVacio()) {
            return;
        }
        mostrarCatalogo();
        int indice = seleccionarProducto();
        if (indice < 0) {
            return;
        }

        String nombre = Datos.nombres.get(indice);
        int actual = Datos.existencias.get(indice);
        int espacio = Datos.EXISTENCIA_MAXIMA - actual;   // lo que todavía cabe sin pasarse del máximo
        if (espacio == 0) {
            Consola.mostrarError(nombre + " ya tiene el máximo de " + Datos.EXISTENCIA_MAXIMA + " piezas.");
            Consola.pausa();
            return;
        }

        int cantidad = Consola.leerEntero("Piezas recibidas de " + nombre + ": ", 1, espacio);
        Datos.existencias.set(indice, actual + cantidad);
        Consola.mostrarExito(nombre + ": existencias de " + actual + " a " + (actual + cantidad) + " piezas.");
        Consola.pausa();
    }

    // deja cambiar el nombre, el precio o corregir las existencias
    private static void modificarProducto() {
        Consola.titulo("MODIFICAR PRODUCTO");
        if (avisarSiCatalogoVacio()) {
            return;
        }
        mostrarCatalogo();
        int indice = seleccionarProducto();
        if (indice < 0) {
            return;
        }

        int opcion;
        do {
            Consola.titulo("MODIFICAR PRODUCTO " + (indice + 1));
            imprimirEncabezado();
            imprimirRenglon(indice);
            Consola.escribir("");
            String[] opciones = {"Cambiar nombre", "Cambiar precio", "Corregir existencias", "Terminar"};
            opcion = Consola.elegirOpcion(opciones);

            switch (opcion) {
                case 1:
                    cambiarNombre(indice);
                    break;
                case 2:
                    double precio = Consola.leerDecimal("Nuevo precio sin IVA: $",
                            Datos.PRECIO_MINIMO, Datos.PRECIO_MAXIMO);
                    Datos.precios.set(indice, precio);
                    Consola.mostrarExito("Precio actualizado. Las ventas ya hechas conservan su precio original.");
                    break;
                case 3:
                    int cantidad = Consola.leerEntero("Existencias reales (piezas): ", 0, Datos.EXISTENCIA_MAXIMA);
                    Datos.existencias.set(indice, cantidad);
                    Consola.mostrarExito("Existencias corregidas.");
                    break;
                default:
                    break;          // 0: terminar
            }
        } while (opcion != 0);
    }

    // cambia el nombre de un producto, cuidando que no lo tenga otro producto
    private static void cambiarNombre(int indice) {
        String nuevo = Consola.leerTexto("Nuevo nombre: ", Datos.MAX_NOMBRE);
        int otro = Datos.buscarPorNombre(nuevo);
        if (otro != -1 && otro != indice) {
            Consola.mostrarError("Ese nombre ya lo usa el producto con código " + (otro + 1) + ".");
        } else {
            Datos.nombres.set(indice, nuevo);
            Consola.mostrarExito("Nombre actualizado.");
        }
    }

    // ===== Métodos de apoyo (algunos también los usa la caja) =====

    // pide el código de un producto (el 0 es para cancelar)
    // regresa la posición del producto en las listas, o -1 si se canceló
    public static int seleccionarProducto() {
        int codigo = Consola.leerEntero("\nCódigo del producto (0 para cancelar): ", 0, Datos.totalProductos());
        return codigo - 1;
    }

    // si no hay productos avisa y regresa true
    private static boolean avisarSiCatalogoVacio() {
        if (Datos.totalProductos() == 0) {
            Consola.mostrarError("El catálogo está vacío. Primero registra un producto.");
            Consola.pausa();
            return true;
        }
        return false;
    }

    // escribe los títulos de las columnas de la tabla de productos
    private static void imprimirEncabezado() {
        Consola.escribir(String.format("  %-6s %-20s %12s %12s", "Código", "Producto", "Precio", "Existencias"));
        Consola.linea();
    }

    // escribe un renglón de la tabla con el producto de la posición i
    private static void imprimirRenglon(int i) {
        Consola.escribir(String.format("  %-6d %-20s %12s %12d", i + 1, Datos.nombres.get(i),
                Consola.dinero(Datos.precios.get(i)), Datos.existencias.get(i)));
    }
}
