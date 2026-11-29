import java.util.Scanner;

/**
 * Módulo de consola: lee y valida todo lo que escribe el usuario, y tiene
 * utilidades para mostrar información en pantalla.
 *
 * Toda la entrada se lee como una línea de texto completa y se revisa
 * carácter por carácter ANTES de convertirla a número. Así el programa nunca
 * se detiene por un dato mal escrito: avisa del error y vuelve a preguntar
 * hasta recibir un valor correcto.
 */
public class Consola {

    /** Único lector del teclado para todo el programa. */
    private static final Scanner teclado = new Scanner(System.in);

    /** Máximo de dígitos de un entero (evita números que no caben en un int). */
    private static final int MAX_DIGITOS_ENTERO = 9;

    /** Máximo de dígitos antes del punto en una cantidad con decimales. */
    private static final int MAX_DIGITOS_DECIMAL = 12;

    /** Máximo de decimales permitidos (centavos). */
    private static final int MAX_DECIMALES = 2;

    /** Ancho de las líneas separadoras. */
    private static final int ANCHO = 76;

    // ------------------------------------------------------------------
    // Lectura de datos
    // ------------------------------------------------------------------

    /**
     * Muestra un mensaje y lee una línea completa, sin espacios a los lados.
     * Si ya no hay entrada disponible (por ejemplo, se cerró la consola),
     * termina el programa de forma ordenada en lugar de quedarse trabado.
     *
     * @param mensaje texto que se muestra antes de leer
     * @return la línea escrita por el usuario
     */
    public static String leerLinea(String mensaje) {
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

    /** Detiene la pantalla hasta que el usuario presione Enter. */
    public static void pausa() {
        leerLinea("\nPresiona Enter para continuar...");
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

    /** Imprime una línea separadora. */
    public static void linea() {
        System.out.println("  " + "-".repeat(ANCHO));
    }

    /**
     * Imprime un título enmarcado.
     *
     * @param texto título a mostrar
     */
    public static void titulo(String texto) {
        System.out.println();
        System.out.println("  " + "=".repeat(ANCHO));
        System.out.println("   " + texto);
        System.out.println("  " + "=".repeat(ANCHO));
    }

    /**
     * Muestra un mensaje de error.
     *
     * @param mensaje descripción del error
     */
    public static void mostrarError(String mensaje) {
        System.out.println("  [ERROR] " + mensaje);
    }

    /**
     * Muestra un mensaje de operación exitosa.
     *
     * @param mensaje descripción de lo que se hizo
     */
    public static void mostrarExito(String mensaje) {
        System.out.println("  [OK] " + mensaje);
    }
}
