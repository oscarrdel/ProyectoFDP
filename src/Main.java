/*
 * SIGIP - Sistema de Gestión de Inventario y Punto de Venta
 * Proyecto final de Fundamentos de Programación
 * Equipo: Ian Alfonso Garcia Rubio, Raul Emilio Mendez Mendez y
 * Oscar Gabriel Reyes Delgado
 *
 * Main.java
 * Aquí empieza el programa. Muestra el menú principal y según la opción
 * llama al módulo que toca:
 *   Main        -> menú principal
 *   Inventario  -> registrar, buscar y modificar productos
 *   Caja        -> ventas, cobro y cierre de días
 *   Reportes    -> reporte de inventario y reportes de la semana
 *   Consola     -> todo lo que se muestra y se lee en pantalla
 *   Datos       -> los datos guardados y las reglas del negocio
 */
public class Main {

    // si se ejecuta como "java Main consola" se salta la pregunta del modo
    // y se usa la consola directamente
    public static void main(String[] args) {
        if (args.length == 0 || !args[0].equals("consola")) {
            Consola.elegirModo();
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
                    // preguntamos antes de salir porque los datos se pierden al cerrar
                    if (!Consola.leerSiNo("¿Seguro que deseas salir? Los datos no se guardan (s/n): ")) {
                        opcion = -1;
                    }
                    break;
            }
        } while (opcion != 0);

        Consola.escribir("\n  Gracias por usar SIGIP. ¡Hasta luego!");
        Consola.mostrarPendiente();
        System.exit(0);     // cierra todo, también las ventanas si se usaron
    }
}
