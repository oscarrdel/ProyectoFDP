import java.util.ArrayList;

/**
 * Módulo de datos del SIGIP (Sistema de Gestión de Inventario y Punto de Venta).
 *
 * Aquí viven TODOS los datos que el programa guarda en memoria y las reglas
 * del negocio (IVA, descuento, límites). Los demás módulos los consultan y
 * modifican a través de este archivo, así hay un solo lugar donde buscarlos.
 *
 * Organización del catálogo: se usan "listas paralelas". Cada producto ocupa
 * la MISMA posición (índice) en todas las listas. Por ejemplo, el producto en
 * la posición 2 tiene su nombre en nombres.get(2), su precio en
 * precios.get(2) y sus existencias en existencias.get(2).
 *
 * El código que ve el usuario es la posición + 1 (el primer producto es el
 * código 1). Como el sistema no elimina productos, el código nunca cambia.
 */
public class Datos {

    // ------------------------------------------------------------------
    // Reglas del negocio
    // ------------------------------------------------------------------

    /** Tasa de IVA vigente (16 %). */
    public static final double IVA = 0.16;

    /** Porcentaje de descuento por volumen (10 %). */
    public static final double PORCENTAJE_DESCUENTO = 0.10;

    /** Subtotal mínimo de una compra para recibir el descuento. */
    public static final double UMBRAL_DESCUENTO = 500.00;

    /** Con esta cantidad de piezas o menos, un producto se marca como "BAJO". */
    public static final int EXISTENCIA_BAJA = 5;

    // ------------------------------------------------------------------
    // Límites para validar los datos que escribe el usuario
    // ------------------------------------------------------------------

    /** Largo máximo del nombre de un producto (para que quepa en las tablas). */
    public static final int MAX_NOMBRE = 20;

    /** Precio mínimo de un producto: no se aceptan precios de cero o negativos. */
    public static final double PRECIO_MINIMO = 0.01;

    /** Precio máximo de un producto. */
    public static final double PRECIO_MAXIMO = 9999.99;

    /** Máximo de piezas que puede tener un producto en existencia. */
    public static final int EXISTENCIA_MAXIMA = 9999;

    /** Cambio máximo que puede entregar la caja en una venta. */
    public static final double CAMBIO_MAXIMO = 10000.00;

    // ------------------------------------------------------------------
    // Días hábiles de la semana
    // ------------------------------------------------------------------

    /** Nombres de los días hábiles. La posición 0 es lunes y la 4 es viernes. */
    public static final String[] DIAS = {"Lunes", "Martes", "Miércoles", "Jueves", "Viernes"};

    /** Cantidad de días hábiles que se registran (lunes a viernes). */
    public static final int NUM_DIAS = DIAS.length;

    // ------------------------------------------------------------------
    // Catálogo de productos (listas paralelas)
    // ------------------------------------------------------------------

    /** Nombre de cada producto. */
    public static final ArrayList<String> nombres = new ArrayList<>();

    /** Precio unitario de cada producto, sin IVA. */
    public static final ArrayList<Double> precios = new ArrayList<>();

    /** Piezas disponibles de cada producto. */
    public static final ArrayList<Integer> existencias = new ArrayList<>();

    // ------------------------------------------------------------------
    // Ventas de la semana por producto
    // ------------------------------------------------------------------

    /**
     * Piezas vendidas de cada producto por día. Cada elemento es un arreglo de
     * 5 posiciones (una por día). unidadesVendidas.get(p)[d] son las piezas
     * del producto p vendidas el día d. En conjunto funciona como una matriz
     * de productos x días que crece cuando se registra un producto nuevo.
     */
    public static final ArrayList<int[]> unidadesVendidas = new ArrayList<>();

    /**
     * Importe vendido de cada producto por día (precio x cantidad, antes de
     * descuento e IVA). Se guarda aparte porque el precio puede cambiar a
     * mitad de semana y el reporte debe respetar el precio con que se vendió.
     */
    public static final ArrayList<double[]> importesVendidos = new ArrayList<>();

    // ------------------------------------------------------------------
    // Resumen de la caja por día (una posición por día hábil)
    // ------------------------------------------------------------------

    /** Número de ventas (tickets) cobradas cada día. */
    public static final int[] ticketsDia = new int[NUM_DIAS];

    /** Suma de subtotales (antes de descuento e IVA) de cada día. */
    public static final double[] subtotalDia = new double[NUM_DIAS];

    /** Suma de descuentos otorgados cada día. */
    public static final double[] descuentoDia = new double[NUM_DIAS];

    /** Suma del IVA cobrado cada día. */
    public static final double[] ivaDia = new double[NUM_DIAS];

    /** Total cobrado a los clientes cada día (con descuento e IVA). */
    public static final double[] totalDia = new double[NUM_DIAS];

    // ------------------------------------------------------------------
    // Control de la semana
    // ------------------------------------------------------------------

    /** Día en el que se registran las ventas (0 = lunes ... 4 = viernes). */
    public static int diaActual = 0;

    /** Se vuelve true al cerrar el viernes; ya no se permiten más ventas. */
    public static boolean semanaCerrada = false;

    // ------------------------------------------------------------------
    // Métodos de apoyo
    // ------------------------------------------------------------------

    /**
     * Devuelve cuántos productos hay registrados en el catálogo.
     *
     * @return número de productos
     */
    public static int totalProductos() {
        return nombres.size();
    }

    /**
     * Registra un producto nuevo agregando sus datos al final de todas las
     * listas paralelas, incluyendo sus arreglos de ventas en cero.
     *
     * @param nombre     nombre del producto
     * @param precio     precio unitario sin IVA
     * @param existencia piezas iniciales
     */
    public static void agregarProducto(String nombre, double precio, int existencia) {
        nombres.add(nombre);
        precios.add(precio);
        existencias.add(existencia);
        unidadesVendidas.add(new int[NUM_DIAS]);
        importesVendidos.add(new double[NUM_DIAS]);
    }

    /**
     * Busca un producto por su nombre exacto, sin importar mayúsculas.
     *
     * @param nombre nombre a buscar
     * @return la posición del producto, o -1 si no existe
     */
    public static int buscarPorNombre(String nombre) {
        for (int i = 0; i < nombres.size(); i++) {
            if (nombres.get(i).equalsIgnoreCase(nombre)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Devuelve el nombre del día de trabajo actual, o un aviso si la semana
     * ya se cerró.
     *
     * @return texto para mostrar en los menús
     */
    public static String textoDiaActual() {
        if (semanaCerrada) {
            return "Semana cerrada";
        }
        return DIAS[diaActual];
    }

    /**
     * Carga un catálogo de ejemplo de una cafetería universitaria para poder
     * probar o presentar el sistema sin capturar todo a mano.
     */
    public static void cargarProductosDeEjemplo() {
        agregarProducto("Café americano", 25.00, 40);
        agregarProducto("Capuchino", 38.00, 30);
        agregarProducto("Té chai", 32.00, 20);
        agregarProducto("Sándwich de jamón", 45.00, 15);
        agregarProducto("Bagel con queso", 35.00, 12);
        agregarProducto("Galleta de avena", 15.00, 50);
        agregarProducto("Muffin de chocolate", 28.00, 4);
        agregarProducto("Agua natural", 18.00, 60);
        agregarProducto("Jugo de naranja", 30.00, 0);
    }
}
