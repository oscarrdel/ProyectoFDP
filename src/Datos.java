import java.util.ArrayList;

/*
 * Datos.java
 * Aquí guardamos todos los datos del programa y las reglas del negocio
 * (IVA, descuento y límites). Los demás archivos usan estos datos.
 *
 * Para los productos usamos listas paralelas: cada producto está en la
 * misma posición en todas las listas. Por ejemplo, el producto 2 tiene su
 * nombre en nombres.get(2), su precio en precios.get(2) y sus existencias
 * en existencias.get(2).
 *
 * El código que ve el usuario es la posición + 1 (el primer producto es el
 * código 1). Como no se borran productos, el código nunca cambia.
 */
public class Datos {

    // ===== Reglas del negocio =====

    // IVA del 16%
    public static final double IVA = 0.16;

    // descuento del 10% por compras grandes
    public static final double PORCENTAJE_DESCUENTO = 0.10;

    // a partir de este subtotal se hace el descuento
    public static final double UMBRAL_DESCUENTO = 500.00;

    // si un producto tiene 5 piezas o menos se marca como "BAJO"
    public static final int EXISTENCIA_BAJA = 5;

    // ===== Límites para revisar lo que escribe el usuario =====

    // largo máximo del nombre (para que quepa en las tablas)
    public static final int MAX_NOMBRE = 20;

    // precio mínimo, así no se aceptan precios de 0 o negativos
    public static final double PRECIO_MINIMO = 0.01;

    // precio máximo de un producto
    public static final double PRECIO_MAXIMO = 9999.99;

    // máximo de piezas que puede tener un producto
    public static final int EXISTENCIA_MAXIMA = 9999;

    // máximo de cambio que puede dar la caja
    public static final double CAMBIO_MAXIMO = 10000.00;

    // ===== Días de la semana =====

    // la posición 0 es lunes y la 4 es viernes
    public static final String[] DIAS = {"Lunes", "Martes", "Miércoles", "Jueves", "Viernes"};

    // cuántos días se registran (lunes a viernes)
    public static final int NUM_DIAS = DIAS.length;

    // ===== Catálogo de productos (listas paralelas) =====

    // nombre de cada producto
    public static final ArrayList<String> nombres = new ArrayList<>();

    // precio de cada producto (sin IVA)
    public static final ArrayList<Double> precios = new ArrayList<>();

    // piezas que hay de cada producto
    public static final ArrayList<Integer> existencias = new ArrayList<>();

    // ===== Ventas de la semana por producto =====

    /*
     * Piezas vendidas de cada producto en cada día. Cada producto tiene un
     * arreglo de 5 casillas (una por día). unidadesVendidas.get(p)[d] son las
     * piezas del producto p que se vendieron el día d. Todo junto funciona
     * como una matriz de productos x días.
     */
    public static final ArrayList<int[]> unidadesVendidas = new ArrayList<>();

    /*
     * Lo que se vendió en dinero de cada producto en cada día (precio x
     * piezas, sin descuento ni IVA). Lo guardamos aparte porque si el precio
     * cambia a mitad de semana, el reporte tiene que respetar el precio con
     * el que se vendió.
     */
    public static final ArrayList<double[]> importesVendidos = new ArrayList<>();

    // ===== Resumen de la caja por día (una casilla por día) =====

    // cuántas ventas (tickets) se cobraron cada día
    public static final int[] ticketsDia = new int[NUM_DIAS];

    // suma de los subtotales de cada día
    public static final double[] subtotalDia = new double[NUM_DIAS];

    // suma de los descuentos que se dieron cada día
    public static final double[] descuentoDia = new double[NUM_DIAS];

    // suma del IVA cobrado cada día
    public static final double[] ivaDia = new double[NUM_DIAS];

    // total cobrado cada día (ya con descuento e IVA)
    public static final double[] totalDia = new double[NUM_DIAS];

    // ===== Control de la semana =====

    // día en el que se están registrando las ventas (0 = lunes ... 4 = viernes)
    public static int diaActual = 0;

    // se vuelve true cuando se cierra el viernes, y ya no se puede vender
    public static boolean semanaCerrada = false;

    // ===== Métodos =====

    // regresa cuántos productos hay en el catálogo
    public static int totalProductos() {
        return nombres.size();
    }

    // agrega un producto nuevo al final de todas las listas
    // (también le crea sus arreglos de ventas en ceros)
    public static void agregarProducto(String nombre, double precio, int existencia) {
        nombres.add(nombre);
        precios.add(precio);
        existencias.add(existencia);
        unidadesVendidas.add(new int[NUM_DIAS]);
        importesVendidos.add(new double[NUM_DIAS]);
    }

    // busca un producto por su nombre sin importar mayúsculas
    // regresa su posición, o -1 si no existe
    public static int buscarPorNombre(String nombre) {
        for (int i = 0; i < nombres.size(); i++) {
            if (nombres.get(i).equalsIgnoreCase(nombre)) {
                return i;
            }
        }
        return -1;
    }

    // regresa el nombre del día actual, o "Semana cerrada" si ya se cerró
    public static String textoDiaActual() {
        if (semanaCerrada) {
            return "Semana cerrada";
        }
        return DIAS[diaActual];
    }

    // carga unos productos de ejemplo de la cafetería para no capturar todo a mano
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
