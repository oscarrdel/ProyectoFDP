import java.awt.Color;
import java.awt.Font;
import java.util.Scanner;
import javax.swing.JOptionPane;
import javax.swing.UIManager;

/*
 * Consola.java
 * Este es el único archivo que muestra cosas en pantalla y lee lo que
 * escribe el usuario. Los demás archivos solo llaman a sus métodos.
 *
 * Funciona de dos formas:
 *   - Consola: escribe con System.out y lee el teclado con Scanner.
 *   - Ventanas: usa JOptionPane. Lo que se va escribiendo se junta en la
 *     variable "pantalla" (en HTML, para poder usar colores) y se muestra
 *     en la siguiente ventana que aparezca.
 * Como todo pasa por aquí, los demás archivos no tienen que saber en qué
 * modo estamos.
 *
 * Todo lo que escribe el usuario se lee como texto y se revisa letra por
 * letra antes de pasarlo a número. Así el programa nunca se traba por un
 * dato mal escrito: avisa del error y vuelve a preguntar.
 */
public class Consola {

    // el lector del teclado (se usa en modo consola)
    public static Scanner teclado = new Scanner(System.in);

    // true si se usan ventanas, false si se usa la consola
    public static boolean modoVentanas = false;

    // true si se escogió la versión web (de esa se encarga Servidor)
    public static boolean modoWeb = false;

    // aquí se junta el texto que se va a mostrar en la siguiente ventana
    public static String pantalla = "";

    // título que llevan todas las ventanas
    public static final String TITULO_VENTANA = "SIGIP - Cafetería universitaria";

    // colores de las ventanas en formato HTML (#rojo verde azul)
    public static final String COLOR_PRINCIPAL = "#467886";   // azul de la portada
    public static final String COLOR_ERROR = "#C0392B";       // rojo
    public static final String COLOR_EXITO = "#1E8449";       // verde
    public static final String COLOR_LINEAS = "#A9BCC2";      // gris azulado

    // ancho en pixeles de la barra de título (para que las ventanas midan parecido)
    public static final int ANCHO_VENTANA = 600;

    // máximo de dígitos de un entero (para que el número quepa en un int)
    public static final int MAX_DIGITOS_ENTERO = 9;

    // máximo de dígitos antes del punto en una cantidad con decimales
    public static final int MAX_DIGITOS_DECIMAL = 12;

    // máximo de decimales (centavos)
    public static final int MAX_DECIMALES = 2;

    // largo de las líneas separadoras
    public static final int ANCHO = 76;

    // ===== Modo de trabajo =====

    // pregunta con una ventana si se quiere usar ventanas, consola o web
    // si cierran la ventana sin escoger, se usa la consola
    public static void elegirModo() {
        configurarEstilo();
        String[] modos = {"Ventanas", "Consola", "Web"};
        String mensaje = "<html>" + encabezado("SIGIP")
                + "<br>Sistema de Gestión de Inventario y Punto de Venta"
                + "<br><br><b>¿Cómo quieres usar el sistema?</b></html>";
        int eleccion = JOptionPane.showOptionDialog(null, mensaje, TITULO_VENTANA,
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, modos, modos[0]);
        modoVentanas = (eleccion == 0);
        modoWeb = (eleccion == 2);
    }

    // regresa true si se escogió la versión web
    public static boolean esModoWeb() {
        return modoWeb;
    }

    /*
     * Cambia cómo se ven las ventanas. Usamos el estilo "Nimbus" que ya trae
     * Java y con UIManager.put(nombre, valor) cambiamos el color de los
     * botones, el fondo, la letra y los textos de los botones.
     * Se tiene que llamar antes de mostrar la primera ventana.
     */
    public static void configurarEstilo() {
        // le decimos a Java qué estilo usar (tiene que ir primero)
        System.setProperty("swing.defaultlaf", "javax.swing.plaf.nimbus.NimbusLookAndFeel");

        UIManager.put("nimbusBase", new Color(70, 120, 134));       // azul de la portada
        UIManager.put("control", new Color(244, 247, 248));         // fondo de las ventanas
        UIManager.put("Button.font", new Font("SansSerif", Font.BOLD, 14));
        UIManager.put("TextField.font", new Font("Monospaced", Font.PLAIN, 16));

        // los botones en español
        UIManager.put("OptionPane.yesButtonText", "Sí");
        UIManager.put("OptionPane.noButtonText", "No");
        UIManager.put("OptionPane.okButtonText", "Aceptar");
        UIManager.put("OptionPane.cancelButtonText", "Cancelar");
    }

    // ===== Leer datos =====

    /*
     * Muestra un mensaje y lee lo que escribe el usuario (sin espacios a los
     * lados).
     * En ventanas abre una ventana con una caja para escribir. Si presionan
     * Cancelar o cierran la ventana, cuenta como si no escribieran nada y la
     * validación vuelve a preguntar.
     * En consola, si ya no hay nada que leer (por ejemplo, se cerró la
     * consola), el programa termina.
     */
    public static String leerLinea(String mensaje) {
        if (modoVentanas) {
            String respuesta = JOptionPane.showInputDialog(null, armarVentana(mensaje),
                    TITULO_VENTANA, JOptionPane.PLAIN_MESSAGE);
            pantalla = "";
            if (respuesta == null) {
                return "";
            }
            return respuesta.trim();
        }

        System.out.print(mensaje);
        if (!teclado.hasNextLine()) {
            System.out.println();
            System.out.println("No hay más datos de entrada. El programa terminará.");
            System.exit(0);
        }
        return teclado.nextLine().trim();
    }

    // lee un texto que no puede quedar vacío ni pasarse del largo máximo
    public static String leerTexto(String mensaje, int longitudMaxima) {
        String texto;
        boolean valido;
        do {
            texto = leerLinea(mensaje);
            valido = false;
            if (texto.length() == 0) {
                mostrarError("El dato no puede quedar vacío.");
            } else if (texto.length() > longitudMaxima) {
                mostrarError("Escribe máximo " + longitudMaxima + " caracteres.");
            } else {
                valido = true;
            }
        } while (!valido);
        return texto;
    }

    // lee un número entero entre minimo y maximo
    // vuelve a preguntar hasta que el número sea correcto
    public static int leerEntero(String mensaje, int minimo, int maximo) {
        int valor = 0;
        boolean valido = false;
        do {
            String texto = leerLinea(mensaje);
            if (!esEntero(texto)) {
                mostrarError("Escribe un número entero, sin letras, espacios ni decimales.");
            } else {
                valor = Integer.parseInt(texto);
                if (valor < minimo || valor > maximo) {
                    mostrarError("El valor debe estar entre " + minimo + " y " + maximo + ".");
                } else {
                    valido = true;
                }
            }
        } while (!valido);
        return valor;
    }

    // lee una cantidad de dinero (máximo 2 decimales) entre minimo y maximo
    // acepta punto o coma para los decimales
    public static double leerDecimal(String mensaje, double minimo, double maximo) {
        double valor = 0;
        boolean valido = false;
        do {
            String texto = leerLinea(mensaje).replace(',', '.');
            if (!esDecimal(texto)) {
                mostrarError("Escribe una cantidad como 25 o 25.50 (positiva y con máximo 2 decimales).");
            } else {
                valor = Double.parseDouble(texto);
                if (valor < minimo || valor > maximo) {
                    mostrarError("La cantidad debe estar entre " + dinero(minimo) + " y " + dinero(maximo) + ".");
                } else {
                    valido = true;
                }
            }
        } while (!valido);
        return valor;
    }

    // hace una pregunta de sí o no; regresa true si contestan que sí
    public static boolean leerSiNo(String mensaje) {
        if (modoVentanas) {
            // ventana con botones Sí y No (si la cierran cuenta como "no")
            // el "(s/n)" solo sirve en consola, por eso se lo quitamos
            String pregunta = mensaje.replace(" (s/n)", "");
            int boton = JOptionPane.showConfirmDialog(null, armarVentana(pregunta),
                    TITULO_VENTANA, JOptionPane.YES_NO_OPTION, JOptionPane.PLAIN_MESSAGE);
            pantalla = "";
            return boton == JOptionPane.YES_OPTION;
        }

        String respuesta;
        boolean valida;
        do {
            respuesta = leerLinea(mensaje).toLowerCase();
            valida = respuesta.equals("s") || respuesta.equals("si") || respuesta.equals("sí")
                    || respuesta.equals("n") || respuesta.equals("no");
            if (!valida) {
                mostrarError("Responde s (sí) o n (no).");
            }
        } while (!valida);
        return respuesta.charAt(0) == 's';
    }

    /*
     * Muestra un menú y regresa el número de la opción que se escogió.
     * El arreglo trae las opciones en orden: opciones[0] es la opción 1,
     * opciones[1] es la opción 2, etc. La ÚLTIMA del arreglo siempre es la
     * opción 0 (Regresar o Salir).
     * En consola se muestran con números y se lee el número.
     * En ventanas cada opción es un botón.
     */
    public static int elegirOpcion(String[] opciones) {
        int ultima = opciones.length - 1;

        if (modoVentanas) {
            int boton = JOptionPane.showOptionDialog(null, armarVentana(""), TITULO_VENTANA,
                    JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, opciones, opciones[0]);
            pantalla = "";
            // showOptionDialog regresa la posición del botón, o -1 si cerraron la ventana
            if (boton == -1 || boton == ultima) {
                return 0;
            }
            return boton + 1;
        }

        for (int i = 0; i < ultima; i++) {
            escribir("  " + (i + 1) + ". " + opciones[i]);
        }
        escribir("  0. " + opciones[ultima]);
        return leerEntero("\nElige una opción: ", 0, ultima);
    }

    // espera a que el usuario presione Enter (o Aceptar en ventanas)
    public static void pausa() {
        if (modoVentanas) {
            JOptionPane.showMessageDialog(null, armarVentana(""), TITULO_VENTANA,
                    JOptionPane.PLAIN_MESSAGE);
            pantalla = "";
        } else {
            leerLinea("\nPresiona Enter para continuar...");
        }
    }

    // en ventanas muestra lo que quedó pendiente (por ejemplo la despedida)
    // en consola no hace nada porque ya se mostró
    public static void mostrarPendiente() {
        if (modoVentanas && pantalla.length() > 0) {
            JOptionPane.showMessageDialog(null, armarVentana(""), TITULO_VENTANA,
                    JOptionPane.PLAIN_MESSAGE);
            pantalla = "";
        }
    }

    // ===== Revisar si un texto es número =====

    // revisa si el texto es un número entero (puede llevar signo menos al inicio)
    public static boolean esEntero(String texto) {
        int inicio = 0;
        if (texto.length() > 0 && texto.charAt(0) == '-') {
            inicio = 1;
        }
        int digitos = texto.length() - inicio;
        if (digitos < 1 || digitos > MAX_DIGITOS_ENTERO) {
            return false;
        }
        for (int i = inicio; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }

    // revisa si el texto es una cantidad positiva con un solo punto y
    // máximo 2 decimales. Ejemplos que sí sirven: "25", "25.5", "25.50"
    public static boolean esDecimal(String texto) {
        int digitosEnteros = 0;
        int digitosDecimales = 0;
        boolean hayPunto = false;
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (c == '.') {
                if (hayPunto) {
                    return false;           // dos puntos: "2.5.0"
                }
                hayPunto = true;
            } else if (c >= '0' && c <= '9') {
                if (hayPunto) {
                    digitosDecimales++;
                } else {
                    digitosEnteros++;
                }
            } else {
                return false;               // letra, signo u otro símbolo
            }
        }
        boolean enterosOk = digitosEnteros >= 1 && digitosEnteros <= MAX_DIGITOS_DECIMAL;
        boolean decimalesOk = digitosDecimales <= MAX_DECIMALES && !(hayPunto && digitosDecimales == 0);
        return enterosOk && decimalesOk;
    }

    // ===== Mostrar en pantalla =====

    // le da formato de dinero a una cantidad, por ejemplo 1234.5 -> "$1,234.50"
    public static String dinero(double cantidad) {
        return String.format("$%,.2f", cantidad);
    }

    // escribe una línea: en consola se imprime luego luego,
    // en ventanas se guarda para la siguiente ventana
    public static void escribir(String texto) {
        if (modoVentanas) {
            pantalla += aHtml(texto) + "<br>";
        } else {
            System.out.println(texto);
        }
    }

    // arma un texto con el mismo símbolo repetido varias veces
    // por ejemplo repetir("-", 5) regresa "-----"
    public static String repetir(String simbolo, int veces) {
        String resultado = "";
        for (int i = 0; i < veces; i++) {
            resultado += simbolo;
        }
        return resultado;
    }

    // escribe una línea separadora
    public static void linea() {
        String separador = "  " + repetir("-", ANCHO);
        if (modoVentanas) {
            pantalla += "<font color='" + COLOR_LINEAS + "'>" + aHtml(separador) + "</font><br>";
        } else {
            escribir(separador);
        }
    }

    // escribe un título: en consola entre líneas de "=",
    // en ventanas como una barra azul con letras blancas
    public static void titulo(String texto) {
        if (modoVentanas) {
            pantalla += encabezado(texto);
        } else {
            escribir("");
            escribir("  " + repetir("=", ANCHO));
            escribir("   " + texto);
            escribir("  " + repetir("=", ANCHO));
        }
    }

    // muestra un mensaje de error (en ventanas sale en rojo)
    public static void mostrarError(String mensaje) {
        if (modoVentanas) {
            // los espacios del final son para que Java no corte la última letra
            // (a veces calcula el ancho del texto en negritas un poco corto)
            pantalla += "<font face='SansSerif' size='4' color='" + COLOR_ERROR + "'><b>"
                    + aHtml("  Error: " + mensaje + "      ") + "</b></font><br>";
        } else {
            escribir("  [ERROR] " + mensaje);
        }
    }

    // muestra un mensaje de que algo salió bien (en ventanas sale en verde)
    public static void mostrarExito(String mensaje) {
        if (modoVentanas) {
            pantalla += "<font face='SansSerif' size='4' color='" + COLOR_EXITO + "'><b>"
                    + aHtml("  Listo: " + mensaje + "      ") + "</b></font><br>";
        } else {
            escribir("  [OK] " + mensaje);
        }
    }

    // ===== Armar las ventanas (HTML) =====

    /*
     * Pasa un texto normal a HTML para que se vea igual en la ventana:
     *  - cambia &, < y > para que no se confundan con etiquetas
     *  - cambia cada espacio por &nbsp; (así HTML no junta los espacios y
     *    las columnas de las tablas quedan derechas)
     *  - cambia cada salto de línea por <br>. Esto es importante porque si
     *    el mensaje llevara "\n", JOptionPane lo partiría en renglones y
     *    solo el primero se vería como HTML.
     */
    public static String aHtml(String texto) {
        String html = texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        html = html.replace(" ", "&nbsp;");
        return html.replace("\n", "<br>");
    }

    // arma la barra del título: una tabla de una sola celda con fondo azul
    public static String encabezado(String texto) {
        return "<table width='" + ANCHO_VENTANA + "' cellpadding='8' bgcolor='" + COLOR_PRINCIPAL + "'><tr><td>"
                + "<font face='SansSerif' size='5' color='white'><b>" + aHtml(texto) + "</b></font>"
                + "</td></tr></table>";
    }

    // junta todo lo que hay en "pantalla" más la pregunta del final (si hay)
    // en un solo mensaje para la ventana. Usa letra de ancho fijo para que
    // las tablas se vean en columnas.
    public static String armarVentana(String pregunta) {
        String html = "<html><body style='font-family: Monospaced; font-size: 12pt'>" + pantalla;
        if (pregunta.trim().length() > 0) {
            html += "<br><font face='SansSerif' size='5' color='" + COLOR_PRINCIPAL + "'><b>"
                    + aHtml(pregunta.trim()) + "</b></font>";
        }
        return html + "</body></html>";
    }
}
