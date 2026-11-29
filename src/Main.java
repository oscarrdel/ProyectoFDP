/**
 * SIGIP - Sistema de Gestión de Inventario y Punto de Venta.
 *
 * Proyecto final integrador de Fundamentos de Programación.
 * Equipo: Ian Alfonso Garcia Rubio, Raul Emilio Mendez Mendez y
 * Oscar Gabriel Reyes Delgado.
 *
 * Punto de entrada del programa: muestra el menú principal y manda a cada
 * módulo según la opción elegida.
 *
 *   Main        -> menú principal
 *   Inventario  -> alta, consulta y actualización de productos
 *   Caja        -> ventas, cálculos de cobro y cierre de días
 *   Reportes    -> reporte de inventario y reportes semanales de ventas
 *   Consola     -> lectura y validación de datos, formato de pantalla
 *   Datos       -> datos en memoria y reglas del negocio
 */
public class Main {

    /**
     * Inicia el sistema.
     *
     * @param args no se usan
     */
    public static void main(String[] args) {
        Consola.titulo("SIGIP - Sistema de Gestión de Inventario y Punto de Venta");
        System.out.println("  Cafetería universitaria");
        System.out.println();
        if (Consola.leerSiNo("¿Deseas cargar productos de ejemplo? (s/n): ")) {
            Datos.cargarProductosDeEjemplo();
            Consola.mostrarExito("Se cargaron " + Datos.totalProductos() + " productos de ejemplo.");
        }

        int opcion;
        do {
            Consola.titulo("MENÚ PRINCIPAL");
            System.out.println("  Día de trabajo: " + Datos.textoDiaActual());
            System.out.println();
            System.out.println("  1. Inventario");
            System.out.println("  2. Caja (punto de venta)");
            System.out.println("  3. Reportes");
            System.out.println("  0. Salir");
            opcion = Consola.leerEntero("\nElige una opción: ", 0, 3);

            switch (opcion) {
                case 1:
                    Inventario.menu();
                    break;
                case 2:
                    Caja.menu();
                    break;
                case 3:
                    Reportes.menu();
                    break;
                default:
                    // Se confirma porque los datos solo existen mientras el programa corre
                    if (!Consola.leerSiNo("¿Seguro que deseas salir? Los datos no se guardan (s/n): ")) {
                        opcion = -1;
                    }
                    break;
            }
        } while (opcion != 0);

        System.out.println("\n  Gracias por usar SIGIP. ¡Hasta luego!");
    }
}
