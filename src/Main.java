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
 *   Servidor    -> modo web: atiende a la página web/index.html
 */
public class Main {

    /**
     * Inicia el sistema.
     *
     * @param args "consola" usa la consola directamente y "web" levanta el
     *             servidor web directamente, sin preguntar el modo
     */
    public static void main(String[] args) {
        String modo = "";
        if (args.length > 0) {
            modo = args[0];
        }

        if (modo.equals("web")) {
            Servidor.iniciar(false);
            return;
        }
        if (!modo.equals("consola")) {
            Consola.elegirModo();
            if (Consola.esModoWeb()) {
                Servidor.iniciar(true);
                return;
            }
        }

        Consola.titulo("SIGIP - Sistema de Gestión de Inventario y Punto de Venta");
        Consola.escribir("  Cafetería universitaria");
        Consola.escribir("");
        if (Consola.leerSiNo("¿Deseas cargar productos de ejemplo? (s/n): ")) {
            Datos.cargarProductosDeEjemplo();
            Consola.mostrarExito("Se cargaron " + Datos.totalProductos() + " productos de ejemplo.");
        }

        int opcion;
        do {
            Consola.titulo("MENÚ PRINCIPAL");
            Consola.escribir("  Día de trabajo: " + Datos.textoDiaActual());
            Consola.escribir("");
            String[] opciones = {"Inventario", "Caja (punto de venta)", "Reportes", "Salir"};
            opcion = Consola.elegirOpcion(opciones);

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

        Consola.escribir("\n  Gracias por usar SIGIP. ¡Hasta luego!");
        Consola.mostrarPendiente();
        System.exit(0);     // cierra también las ventanas si se usaron
    }
}
