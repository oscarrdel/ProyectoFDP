import java.awt.Color;
import java.awt.Font;
import java.util.Scanner;
import javax.swing.JOptionPane;
import javax.swing.UIManager;

/**
 * Módulo de pantalla: es el ÚNICO módulo que muestra información y lee lo que
 * escribe el usuario. Los demás módulos solo llaman a sus métodos.
 *
 * Funciona en dos modos:
 *   - Consola: escribe con System.out y lee el teclado con Scanner.
 *   - Ventanas: usa los métodos estáticos de JOptionPane. El texto que se va
 *     escribiendo se junta en la variable "pantalla" (en formato HTML, que
 *     JOptionPane sabe mostrar con colores y tipos de letra) y se muestra
 *     dentro de la siguiente ventana (la que pide un dato o la de un menú).
 * Como todo pasa por aquí, cambiar de modo no obliga a cambiar los demás
 * módulos.
 *
 * Toda la entrada se lee como una línea de texto completa y se revisa
 * carácter por carácter ANTES de convertirla a número. Así el programa nunca
 * se detiene por un dato mal escrito: avisa del error y vuelve a preguntar
 * hasta recibir un valor correcto.
 */
public class Consola {

    /** Único lector del teclado para todo el programa (modo consola). */
    private static final Scanner teclado = new Scanner(System.in);

    /** true si el programa usa ventanas; false si usa la consola. */
    private static boolean modoVentanas = false;

    /** true si se eligió el modo web (lo atiende el módulo Servidor). */
    private static boolean modoWeb = false;

    /** Texto acumulado que se mostrará en la siguiente ventana (modo ventanas). */
    private static String pantalla = "";

    /** Título de todas las ventanas. */
    private static final String TITULO_VENTANA = "SIGIP - Cafetería universitaria";

    // Colores de las ventanas, en formato HTML (#rojo verde azul en hexadecimal)
    private static final String COLOR_PRINCIPAL = "#467886";   // azul de la portada
    private static final String COLOR_ERROR = "#C0392B";       // rojo
    private static final String COLOR_EXITO = "#1E8449";       // verde
    private static final String COLOR_LINEAS = "#A9BCC2";      // gris azulado

    /** Ancho en pixeles de la barra de título; hace que todas las ventanas midan parecido. */
    private static final int ANCHO_VENTANA = 600;

    /** Máximo de dígitos de un entero (evita números que no caben en un int). */
    private static final int MAX_DIGITOS_ENTERO = 9;

    /** Máximo de dígitos antes del punto en una cantidad con decimales. */
    private static final int MAX_DIGITOS_DECIMAL = 12;

    /** Máximo de decimales permitidos (centavos). */
    private static final int MAX_DECIMALES = 2;

    /** Ancho de las líneas separadoras. */
    private static final int ANCHO = 76;

    // ------------------------------------------------------------------
    // Modo de trabajo
    // ------------------------------------------------------------------

    /**
     * Pregunta con una ventana si el programa se usará con ventanas, con la
     * consola o en el navegador (web). Si se cierra la ventana sin elegir, se
     * usa la consola.
     */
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

    /**
     * Indica si se eligió el modo web.
     *
     * @return true si el sistema se usará en el navegador
     */
    public static boolean esModoWeb() {
        return modoWeb;
    }

    /**
     * Ajusta la apariencia de las ventanas. Debe llamarse antes de mostrar la
     * primera ventana.
     *
     * Usa el estilo "Nimbus", que ya viene incluido en Java, y cambia algunos
     * valores con UIManager.put(nombre, valor): el color base de los botones,
     * el color de fondo, el tipo de letra y los textos de los botones.
     */
    private static void configurarEstilo() {
        // Le indica a Java qué estilo usar (debe ir antes de cualquier otro ajuste)
        System.setProperty("swing.defaultlaf", "javax.swing.plaf.nimbus.NimbusLookAndFeel");

        UIManager.put("nimbusBase", new Color(70, 120, 134));       // azul de la portada
        UIManager.put("control", new Color(244, 247, 248));         // fondo de las ventanas
        UIManager.put("Button.font", new Font("SansSerif", Font.BOLD, 14));
        UIManager.put("TextField.font", new Font("Monospaced", Font.PLAIN, 16));

        // Textos en español para los botones estándar
        UIManager.put("OptionPane.yesButtonText", "Sí");
        UIManager.put("OptionPane.noButtonText", "No");
        UIManager.put("OptionPane.okButtonText", "Aceptar");
        UIManager.put("OptionPane.cancelButtonText", "Cancelar");
    }

    // ------------------------------------------------------------------
    // Lectura de datos
    // ------------------------------------------------------------------

    /**
     * Muestra un mensaje y lee una línea completa, sin espacios a los lados.
     *
     * En modo ventanas abre una ventana con el texto acumulado y una caja para
     * escribir. Si el usuario presiona Cancelar o cierra la ventana se toma
     * como si no hubiera escrito nada (y la validación vuelve a preguntar).
     *
     * En modo consola, si ya no hay entrada disponible (por ejemplo, se cerró
     * la consola), termina el programa de forma ordenada.
     *
     * @param mensaje texto que se muestra antes de leer
     * @return la línea escrita por el usuario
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

    /**
     * Lee un texto que no puede quedar vacío ni pasar de cierto largo.
     *
     * @param mensaje        texto que se muestra antes de leer
     * @param longitudMaxima número máximo de caracteres
     * @return el texto válido
     */
    public static String leerTexto(String mensaje, int longitudMaxima) {
        String texto;
        boolean valido;
        do {
            texto = leerLinea(mensaje);
            valido = false;
            if (texto.isEmpty()) {
                mostrarError("El dato no puede quedar vacío.");
            } else if (texto.length() > longitudMaxima) {
                mostrarError("Escribe máximo " + longitudMaxima + " caracteres.");
            } else {
                valido = true;
            }
        } while (!valido);
        return texto;
    }

    /**
     * Lee un número entero dentro de un rango. Repite la pregunta mientras el
     * dato no sea un entero o esté fuera del rango.
     *
     * @param mensaje texto que se muestra antes de leer
     * @param minimo  valor mínimo aceptado
     * @param maximo  valor máximo aceptado
     * @return el entero válido
     */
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

    /**
     * Lee una cantidad de dinero (máximo 2 decimales) dentro de un rango.
     * Acepta punto o coma como separador decimal.
     *
     * @param mensaje texto que se muestra antes de leer
     * @param minimo  valor mínimo aceptado
     * @param maximo  valor máximo aceptado
     * @return la cantidad válida
     */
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

    /**
     * Hace una pregunta de sí o no.
     *
     * @param mensaje la pregunta
     * @return true si el usuario respondió que sí
     */
    public static boolean leerSiNo(String mensaje) {
        if (modoVentanas) {
            // Ventana con botones Sí y No; cerrarla cuenta como "no".
            // El "(s/n)" solo sirve en consola, por eso se quita del mensaje.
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
        return respuesta.startsWith("s");
    }

    /**
     * Muestra un menú y regresa el número de la opción elegida.
     *
     * El arreglo trae las opciones en orden: opciones[0] es la opción 1,
     * opciones[1] la opción 2, etc. La ÚLTIMA del arreglo es la opción 0
     * (Regresar o Salir). En consola se muestran numeradas y se lee el número;
     * en ventanas cada opción es un botón.
     *
     * @param opciones textos de las opciones
     * @return número de la opción elegida (0 para la última)
     */
    public static int elegirOpcion(String[] opciones) {
        int ultima = opciones.length - 1;

        if (modoVentanas) {
            int boton = JOptionPane.showOptionDialog(null, armarVentana(""), TITULO_VENTANA,
                    JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, opciones, opciones[0]);
            pantalla = "";
            // showOptionDialog regresa la posición del botón, o -1 si se cerró la ventana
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

    /** Detiene la pantalla hasta que el usuario presione Enter (o Aceptar). */
    public static void pausa() {
        if (modoVentanas) {
            JOptionPane.showMessageDialog(null, armarVentana(""), TITULO_VENTANA,
                    JOptionPane.PLAIN_MESSAGE);
            pantalla = "";
        } else {
            leerLinea("\nPresiona Enter para continuar...");
        }
    }

    /**
     * En modo ventanas muestra el texto que quedó pendiente (por ejemplo, la
     * despedida al salir). En consola no hace nada porque ya se mostró.
     */
    public static void mostrarPendiente() {
        if (modoVentanas && !pantalla.isEmpty()) {
            JOptionPane.showMessageDialog(null, armarVentana(""), TITULO_VENTANA,
                    JOptionPane.PLAIN_MESSAGE);
            pantalla = "";
        }
    }

    // ------------------------------------------------------------------
    // Validación de texto
    // ------------------------------------------------------------------

    /**
     * Revisa si un texto es un número entero (puede empezar con signo menos).
     *
     * @param texto texto a revisar
     * @return true si todos sus caracteres son dígitos
     */
    public static boolean esEntero(String texto) {
        int inicio = 0;
        if (texto.startsWith("-")) {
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

    /**
     * Revisa si un texto es una cantidad positiva con máximo un punto decimal
     * y máximo 2 decimales. Ejemplos válidos: "25", "25.5", "25.50".
     *
     * @param texto texto a revisar
     * @return true si tiene el formato correcto
     */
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

    // ------------------------------------------------------------------
    // Salida en pantalla
    // ------------------------------------------------------------------

    /**
     * Da formato de dinero a una cantidad, por ejemplo 1234.5 -> "$1,234.50".
     *
     * @param cantidad cantidad a mostrar
     * @return texto con signo de pesos, comas y 2 decimales
     */
    public static String dinero(double cantidad) {
        return String.format("$%,.2f", cantidad);
    }

    /**
     * Escribe una línea de texto. En consola se imprime de inmediato; en
     * ventanas se guarda para mostrarse en la siguiente ventana.
     *
     * @param texto línea a mostrar
     */
    public static void escribir(String texto) {
        if (modoVentanas) {
            pantalla += aHtml(texto) + "<br>";
        } else {
            System.out.println(texto);
        }
    }

    /** Escribe una línea separadora. */
    public static void linea() {
        String separador = "  " + "-".repeat(ANCHO);
        if (modoVentanas) {
            pantalla += "<font color='" + COLOR_LINEAS + "'>" + aHtml(separador) + "</font><br>";
        } else {
            escribir(separador);
        }
    }

    /**
     * Escribe un título. En consola va enmarcado con líneas de "="; en
     * ventanas se muestra como una barra de color con letras blancas.
     *
     * @param texto título a mostrar
     */
    public static void titulo(String texto) {
        if (modoVentanas) {
            pantalla += encabezado(texto);
        } else {
            escribir("");
            escribir("  " + "=".repeat(ANCHO));
            escribir("   " + texto);
            escribir("  " + "=".repeat(ANCHO));
        }
    }

    /**
     * Muestra un mensaje de error (en ventanas, en rojo).
     *
     * @param mensaje descripción del error
     */
    public static void mostrarError(String mensaje) {
        if (modoVentanas) {
            // Los espacios del final dan margen: al medir texto en negritas, Java
            // a veces calcula el ancho un poco corto y recortaría la última letra.
            pantalla += "<font face='SansSerif' size='4' color='" + COLOR_ERROR + "'><b>"
                    + aHtml("  Error: " + mensaje + "      ") + "</b></font><br>";
        } else {
            escribir("  [ERROR] " + mensaje);
        }
    }

    /**
     * Muestra un mensaje de operación exitosa (en ventanas, en verde).
     *
     * @param mensaje descripción de lo que se hizo
     */
    public static void mostrarExito(String mensaje) {
        if (modoVentanas) {
            pantalla += "<font face='SansSerif' size='4' color='" + COLOR_EXITO + "'><b>"
                    + aHtml("  Listo: " + mensaje + "      ") + "</b></font><br>";
        } else {
            escribir("  [OK] " + mensaje);
        }
    }

    // ------------------------------------------------------------------
    // Armado de las ventanas (HTML)
    // ------------------------------------------------------------------

    /**
     * Convierte un texto normal a HTML para que se vea igual en la ventana:
     *   - &, < y > se cambian para que no se confundan con etiquetas.
     *   - Cada espacio se cambia por &nbsp; (espacio que HTML no junta), así
     *     las columnas de las tablas quedan alineadas.
     *   - Cada salto de línea se cambia por <br>. Esto es importante: si el
     *     mensaje llevara "\n", JOptionPane lo partiría en varios renglones y
     *     solo el primero se leería como HTML.
     *
     * @param texto texto normal
     * @return el mismo texto en HTML
     */
    private static String aHtml(String texto) {
        String html = texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        html = html.replace(" ", "&nbsp;");
        return html.replace("\n", "<br>");
    }

    /**
     * Arma la barra de título: una tabla HTML de una celda con fondo azul y
     * letras blancas.
     *
     * @param texto título
     * @return el HTML de la barra
     */
    private static String encabezado(String texto) {
        return "<table width='" + ANCHO_VENTANA + "' cellpadding='8' bgcolor='" + COLOR_PRINCIPAL + "'><tr><td>"
                + "<font face='SansSerif' size='5' color='white'><b>" + aHtml(texto) + "</b></font>"
                + "</td></tr></table>";
    }

    /**
     * Junta todo lo que se escribió en "pantalla" con la pregunta final (si la
     * hay) en un solo mensaje HTML para la ventana. El texto usa letra de
     * ancho fijo (Monospaced) para que las tablas se vean en columnas.
     *
     * @param pregunta texto que se pregunta al final ("" si no hay)
     * @return el mensaje completo para JOptionPane
     */
    private static String armarVentana(String pregunta) {
        String html = "<html><body style='font-family: Monospaced; font-size: 12pt'>" + pantalla;
        if (!pregunta.trim().isEmpty()) {
            html += "<br><font face='SansSerif' size='5' color='" + COLOR_PRINCIPAL + "'><b>"
                    + aHtml(pregunta.trim()) + "</b></font>";
        }
        return html + "</body></html>";
    }
}
