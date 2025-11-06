import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;
import java.util.Scanner;

/**
 * ChatBotConsole.java
 *
 * Versión final en castellano, con:
 * - Menú inicial para elegir rol
 * - Comentarios explicativos orientados a principiantes
 * - Colores ANSI y estética "futurista profesional"
 * - Historial, configuración en tiempo real, guardado a fichero
 *
 * IMPORTANTE: NUNCA guardar la clave API en el código.
 * Define la variable de entorno OPENAI_API_KEY antes de ejecutar.
 *
 * Compilar:
 * javac ChatBotConsole.java
 * Ejecutar:
 * java ChatBotConsole
 */
public class ChatBotConsole {

    // ---------------------------
    // Configuración inicial
    // ---------------------------
    // Modelo por defecto (puedes cambiarlo con /config)
    private static String MODEL = "gpt-3.5-turbo";

    // Rol de sistema por defecto (esto da "personalidad" al modelo)
    private static String SYSTEM_ROLE = "Eres un asistente amable y útil. Responde de forma clara y conversacional.";

    // Temperatura controla creatividad (0.0 = determinista, 1.0 = creativo)
    private static double TEMPERATURE = 0.7;

    // Historial en memoria: cada entrada es un Message(role, content)
    private static final List<Message> history = new ArrayList<>();

    // Contador de interacciones (solo informativo)
    private static int messageCount = 0;

    // ---------------------------
    // Colores ANSI para consola
    // ---------------------------
    // Nota: en algunas consolas Windows antiguas los colores pueden no verse.
    private static final String RESET = "\u001B[0m";
    private static final String YELOW = "\u001B[33m";
    private static final String DARK_ORANGE = "\u001B[38;5;214m";
    private static final String SOFT_ORANGE = "\u001B[38;5;208m";
    private static final String GREEN = "\u001B[32m";
    private static final String SKY_BLUE = "\u001B[38;5;117m";
    private static final String GREY = "\u001B[38;5;244m";
    private static final String WHITE = "\u001B[97m";
    private static final String MAGENTA = "\u001B[35m";
    private static final String PINK = "\u001B[38;5;213m";
    private static final String BOLD = "\u001B[1m";
    private static final String DIM = "\u001B[2m";

    // Cliente HTTP (Java 11+). Usamos un timeout razonable.
    private static final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    // Nombre del bot (estética)
    private static final String BOT_NAME = "AURA";

    // ---------------------------
    // Roles predefinidos (texto que se enviará como "system" a la API)
    // Explicación breve: el mensaje con role "system" guía la forma en que el
    // modelo responde.
    // ---------------------------
    private static final String ROLE_ASSISTANT = "Eres un asistente servicial y claro. Responde con ejemplos sencillos cuando sea útil.";
    private static final String ROLE_PROFESSOR = "Eres un profesor paciente: explica paso a paso y ofrece ejemplos didácticos.";
    private static final String ROLE_TECH = "Eres un técnico de soporte: directo, diagnóstico y orientado a soluciones prácticas.";
    private static final String ROLE_FUN = "Eres alegre y simpático: tono cercano, usa emojis y humor suave cuando convenga.";
    private static final String ROLE_WISE = "Eres sabio y tranquilo: respuestas serenas, reflexivas y bien articuladas.";

    // ---------------------------
    // Estructura simple para guardar mensajes en memoria
    // role: "system" | "user" | "assistant"
    // content: texto del mensaje
    // ---------------------------
    private static class Message {
        String role;
        String content;

        Message(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }

    // ---------------------------
    // Punto de entrada
    // ---------------------------
    public static void main(String[] args) {
        // 1) Leer la API key desde variable de entorno (por seguridad)
        String apiKey = System.getenv("OPENAI_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            // Mensaje claro para principiantes: cómo establecerla en Windows/macOS/Linux
            System.out.println(WHITE + "ERROR: Falta la variable de entorno OPENAI_API_KEY." + RESET);
            System.out.println("Windows (CMD):  setx OPENAI_API_KEY \"TU_NUEVA_CLAVE\"  (abre una consola nueva)");
            System.out.println("PowerShell (temporal sesión):  $env:OPENAI_API_KEY=\"TU_NUEVA_CLAVE\"");
            System.out.println("macOS / Linux:   export OPENAI_API_KEY=\"TU_NUEVA_CLAVE\"");
            return;
        }

        // 2) Mostrar menú inicial para elegir rol (más fácil para el usuario)
        System.out.println(DARK_ORANGE + "╔════════════════════════════════════════╗" + RESET);
        System.out.println(DARK_ORANGE + "║  " + RESET + BOLD + " AURA — Chatbot (elige rol inicial)" + RESET
                + DARK_ORANGE + "   ║" + RESET);
        System.out.println(DARK_ORANGE + "╠════════════════════════════════════════╣" + RESET);
        System.out.println(" 1) Asistente profesional");
        System.out.println(" 2) Profesor paciente");
        System.out.println(" 3) Técnico de soporte");
        System.out.println(" 4) Amigable y divertida");
        System.out.println(" 5) Sabia y tranquila");
        System.out.print(" Escribe el número del rol y pulsa Enter (o pulsa Enter para mantener el rol por defecto).");
        System.out.print(YELOW + "→ " + RESET);

        Scanner sc = new Scanner(System.in);
        String choice = "";
        try {
            if (sc.hasNextLine())
                choice = sc.nextLine().trim();
        } catch (Exception ignored) {
        }

        // Seleccionar rol según la elección del usuario
        switch (choice) {
            case "1":
                SYSTEM_ROLE = ROLE_ASSISTANT;
                break;
            case "2":
                SYSTEM_ROLE = ROLE_PROFESSOR;
                break;
            case "3":
                SYSTEM_ROLE = ROLE_TECH;
                break;
            case "4":
                SYSTEM_ROLE = ROLE_FUN;
                break;
            case "5":
                SYSTEM_ROLE = ROLE_WISE;
                break;
            default:
                // mantener rol por defecto (ya está en SYSTEM_ROLE)
                break;
        }

        // 3) Añadimos el mensaje "system" al historial para que la API tenga contexto
        // Esto es importante: la API utiliza este mensaje para orientar el
        // comportamiento del modelo.
        history.add(new Message("system", SYSTEM_ROLE));

        // 4) Mostrar cabecera con datos del bot (estética)
        imprimirCabecera();

        // 5) Bucle principal: leer entrada del usuario, enviar a API, mostrar respuesta
        while (true) {
            // Prompt sencillo y claro
            System.out.print(YELOW + "→ " + RESET + BOLD + "Tú: " + RESET);
            String input;
            try {
                if (!sc.hasNextLine())
                    break;
                input = sc.nextLine().trim();
            } catch (Exception e) {
                System.out.println();
                System.out.println(GREEN + "Sesión finalizada." + RESET);
                break;
            }

            // Si la entrada está vacía, seguir esperando
            if (input.isEmpty())
                continue;

            // COMANDOS: permiten controlar el programa sin llamar al API
            if (input.equalsIgnoreCase("/exit") || input.equalsIgnoreCase("salir")) {
                System.out.println(GREEN + "Sesión finalizada. ¡Hasta luego!" + RESET);
                break;
            }
            if (input.equalsIgnoreCase("/help")) {
                imprimirAyuda();
                continue; // volver al prompt
            }
            if (input.equalsIgnoreCase("/history")) {
                imprimirHistorial();
                continue;
            }
            if (input.startsWith("/save")) {
                // Guardar historial a fichero: /save nombre_fichero.txt
                String[] parts = input.split("\\s+", 2);
                String fname = (parts.length > 1) ? parts[1].trim() : "history.txt";
                try {
                    guardarHistorial(fname);
                    System.out.println(GREEN + "Historial guardado en: " + fname + RESET);
                } catch (IOException ioe) {
                    System.out.println(WHITE + "Error guardando historial: " + ioe.getMessage() + RESET);
                }
                continue;
            }
            if (input.equalsIgnoreCase("/clear")) {
                // Reiniciamos el historial manteniendo el primer system (si existe)
                OptionalInt idx = findFirstSystem();
                Message sys = idx.isPresent() ? history.get(idx.getAsInt()) : new Message("system", SYSTEM_ROLE);
                history.clear();
                history.add(sys);
                messageCount = 0;
                System.out.println(GREEN + "Historial reiniciado." + RESET);
                continue;
            }
            if (input.equalsIgnoreCase("/config")) {
                // Configuración en tiempo real: permite cambiar rol texto libre, modelo,
                // temperatura
                configurar(sc);
                imprimirCabecera();
                continue;
            }
            if (input.equalsIgnoreCase("/role")) {
                // Menú interactivo para elegir rol (otro modo)
                elegirRolInteractivo(sc);
                imprimirCabecera();
                continue;
            }

            // Si no es un comando, es mensaje normal: lo añadimos al historial
            history.add(new Message("user", input));
            messageCount++;

            // Mostrar un pequeño feedback tipo "procesando..." para UX
            mostrarProcesandoBreve();

            try {
                // Llamada a la API (envía todo el historial como mensajes)
                String respuesta = llamarAPI(apiKey);

                // Si la respuesta está vacía, mostramos un fallback
                if (respuesta == null || respuesta.isBlank())
                    respuesta = "(Sin respuesta)";

                // Mostrar respuesta por pantalla (con formato)
                imprimirRespuesta(respuesta);

                // Guardar respuesta en el historial
                history.add(new Message("assistant", respuesta));
            } catch (IOException ioe) {
                // Manejo de errores comunes: 401 -> clave inválida
                String msg = ioe.getMessage();
                if (msg != null && msg.contains("HTTP 401")) {
                    System.out.println(
                            WHITE + "ERROR 401: Clave API inválida o sin permisos. Revisa OPENAI_API_KEY." + RESET);
                } else {
                    System.out.println(WHITE + "Error de comunicación: " + msg + RESET);
                }
                System.out.println(WHITE + "Comprueba conexión / clave y vuelve a intentarlo." + RESET);
            } catch (InterruptedException ie) {
                // Si la llamada se interrumpe, restauramos el estado de interrupción
                System.out.println(WHITE + "Operación interrumpida." + RESET);
                Thread.currentThread().interrupt();
            } catch (Exception ex) {
                // Captura genérica para errores inesperados (útil para depuración)
                System.out.println(WHITE + "Error inesperado: " + ex.getMessage() + RESET);
            }
        }

        // Guardar historial automáticamente al salir
        // try {
        //     String nombreArchivo = "historial_" + System.currentTimeMillis() + ".txt";
        //     guardarHistorial(nombreArchivo);
        //     System.out.println(GREEN + "\nHistorial guardado automáticamente en: " + nombreArchivo + RESET);
        // } catch (IOException ioe) {
        //     System.out.println(WHITE + "No se pudo guardar el historial automáticamente: " + ioe.getMessage() + RESET);
        // }

        // Cerramos recursos (Scanner)
        sc.close();
    }

    // ---------------------------
    // Visual / UX helpers
    // ---------------------------
    // Imprime una cabecera con información del bot y comandos
    private static void imprimirCabecera() {
        System.out.println(DARK_ORANGE + "╔════════════════════════════════════════════════════════════╗" + RESET);
        System.out.println(DARK_ORANGE + "║" + RESET + BOLD + "   " + BOT_NAME + " — CHATBOT (Futurista Profesional)   "
                + RESET + DARK_ORANGE + "║" + RESET);
        System.out.println(DARK_ORANGE + "╠════════════════════════════════════════════════════════════╣" + RESET);
        System.out.println(DARK_ORANGE + "║ " + RESET + "Modelo: " + YELOW + MODEL + RESET + "   |   Rol: " + YELOW
                + SYSTEM_ROLE + RESET);
        System.out.println(DARK_ORANGE + "║ " + RESET + "Temperatura: " + YELOW + TEMPERATURE + RESET
                + "   |   Interacciones: " + YELOW + messageCount + RESET);
        System.out.println(DARK_ORANGE + "║ " + RESET + "Comandos: " + GREY + "/help" + RESET + " " + GREY + "/config"
                + RESET + " " + GREY + "/role" + RESET + " " + GREY + "/save" + RESET);
        System.out.println(DARK_ORANGE + "╚════════════════════════════════════════════════════════════╝" + RESET);
    }

    // Imprime la ayuda con todos los comandos disponibles
    private static void imprimirAyuda() {
        System.out.println(YELOW + "\nComandos disponibles:" + RESET);
        System.out.println(
                GREY + "/config" + RESET + "   - Cambiar rol (texto libre), modelo y temperatura en tiempo real");
        System.out.println(
                GREY + "/role" + RESET + "     - Elegir rol predefinido (asistente/profesor/técnico/alegre/sabio)");
        System.out.println(GREY + "/history" + RESET + "  - Mostrar historial (en memoria)");
        System.out.println(
                GREY + "/save <archivo>" + RESET + " - Guardar historial en un fichero (ej: /save charla.txt)");
        System.out.println(GREY + "/clear" + RESET + "    - Reiniciar historial (mantiene mensaje system)");
        System.out.println(GREY + "/help" + RESET + "     - Mostrar ayuda");
        System.out.println(GREY + "/exit" + RESET + "     - Salir\n");
    }

    // Muestra el historial en memoria con etiquetas (Sistema / Tú / Bot)
    private static void imprimirHistorial() {
        System.out.println(YELOW + "\n=== HISTORIAL ===" + RESET);
        for (Message m : history) {
            String label;
            if (m.role.equals("system"))
                label = MAGENTA + "[Sistema]" + RESET;
            else if (m.role.equals("user"))
                label = BOLD + "Tú:" + RESET;
            else
                label = DARK_ORANGE + BOT_NAME + ":" + RESET;
            System.out.println(label + " " + m.content);
        }
        System.out.println();
    }

    // Imprime la respuesta del assistant con color según el rol actual
    private static void imprimirRespuesta(String respuesta) {
        // Elegir color por rol actual para dar sensación estética
        String color = YELOW;
        if (SYSTEM_ROLE.equals(ROLE_PROFESSOR))
            color = SOFT_ORANGE;
        else if (SYSTEM_ROLE.equals(ROLE_FUN))
            color = PINK;
        else if (SYSTEM_ROLE.equals(ROLE_TECH))
            color = GREY;
        else if (SYSTEM_ROLE.equals(ROLE_WISE))
            color = SKY_BLUE;

        System.out.println(BOLD + BOT_NAME + " (IA):" + RESET);
        String[] lines = respuesta.split("\\r?\\n");
        for (String l : lines) {
            System.out.println("  " + color + l + RESET);
        }
        System.out.println();
    }

    // Simula brevemente "procesando..." (solo UX)
    private static void mostrarProcesandoBreve() {
        try {
            System.out.print(DIM + YELOW + BOT_NAME + " procesando..." + RESET);
            Thread.sleep(300); // pequeña pausa
            System.out.print("\r");
            System.out.print("                                                        \r");
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }

    // ---------------------------
    // Roles / configuración
    // ---------------------------
    // Menú interactivo para elegir uno de los roles predefinidos
    private static void elegirRolInteractivo(Scanner sc) {
        System.out.println(YELOW + "\nRoles disponibles:" + RESET);
        System.out.println(" 1) Asistente (neutro, servicial)");
        System.out.println(" 2) Profesor (explicaciones paso a paso)");
        System.out.println(" 3) Técnico de soporte (directo y práctico)");
        System.out.println(" 4) Amigable y divertida (tono cercano)");
        System.out.println(" 5) Sabia y tranquila (tono pausado)");
        System.out.print("Elige número (enter para cancelar): ");
        String sel = sc.nextLine().trim();
        if (sel.isEmpty()) {
            System.out.println("Rol mantenido.");
            return;
        }
        switch (sel) {
            case "1":
                SYSTEM_ROLE = ROLE_ASSISTANT;
                break;
            case "2":
                SYSTEM_ROLE = ROLE_PROFESSOR;
                break;
            case "3":
                SYSTEM_ROLE = ROLE_TECH;
                break;
            case "4":
                SYSTEM_ROLE = ROLE_FUN;
                break;
            case "5":
                SYSTEM_ROLE = ROLE_WISE;
                break;
            default:
                System.out.println(WHITE + "Opción no válida. Se mantiene el rol actual." + RESET);
                return;
        }
        // Actualizar el primer mensaje "system" del historial para que la API tenga el
        // nuevo rol
        OptionalInt idx = findFirstSystem();
        if (idx.isPresent())
            history.set(idx.getAsInt(), new Message("system", SYSTEM_ROLE));
        else
            history.add(0, new Message("system", SYSTEM_ROLE));
        System.out.println(GREEN + "Rol actualizado: " + RESET + SYSTEM_ROLE);
    }

    // Configuración libre: el usuario puede escribir un rol personalizado,
    // cambiar el modelo y ajustar la temperatura
    private static void configurar(Scanner sc) {
        System.out.print("Nuevo rol (escribe texto libre o Enter para mantener): ");
        String nr = sc.nextLine().trim();
        if (!nr.isEmpty()) {
            SYSTEM_ROLE = nr;
            OptionalInt idx = findFirstSystem();
            if (idx.isPresent())
                history.set(idx.getAsInt(), new Message("system", SYSTEM_ROLE));
            else
                history.add(0, new Message("system", SYSTEM_ROLE));
            System.out.println(GREEN + "Rol actualizado." + RESET);
        }

        System.out.print("Nuevo modelo (ej. gpt-3.5-turbo) [Enter para mantener]: ");
        String nm = sc.nextLine().trim();
        if (!nm.isEmpty()) {
            MODEL = nm;
            System.out.println(GREEN + "Modelo → " + MODEL + RESET);
        }

        System.out.print("Nueva temperatura (0.0–1.0) [Enter para mantener]: ");
        String t = sc.nextLine().trim();
        if (!t.isEmpty()) {
            try {
                double val = Double.parseDouble(t);
                if (val < 0 || val > 1)
                    throw new IllegalArgumentException("fuera de rango");
                TEMPERATURE = val;
                System.out.println(GREEN + "Temperatura → " + TEMPERATURE + RESET);
            } catch (Exception e) {
                System.out.println(WHITE + "Valor no válido. Se mantiene " + TEMPERATURE + RESET);
            }
        }
    }

    // ---------------------------
    // Guardar historial en fichero (texto plano)
    // ---------------------------
    // Útil para entregar la práctica o revisar la conversación
    private static void guardarHistorial(String filename) throws IOException {
        try (PrintWriter pw = new PrintWriter(new FileWriter(filename, false), true)) {
            for (Message m : history) {
                String tag = m.role.toUpperCase();
                pw.println("[" + tag + "] " + m.content);
            }
        }
    }

    // ---------------------------
    // Comunicación con la API OpenAI (Chat Completions)
    // - Construye el JSON con 'messages' usando el historial
    // - Envía la petición y obtiene la respuesta como String
    // - Extrae de forma robusta el contenido textual devuelto por la API
    // ---------------------------
    private static String llamarAPI(String apiKey) throws IOException, InterruptedException {
        String endpoint = "https://api.openai.com/v1/chat/completions";
        String jsonBody = construirJSONCuerpo();

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                .build();

        // Enviamos la petición y esperamos la respuesta (bloqueante)
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

        int status = response.statusCode();
        if (status == 401) {
            // 401 indica clave inválida o sin permisos -> lanzamos IOException con mensaje
            // claro
            throw new IOException("HTTP 401 (Unauthorized)");
        }
        if (status < 200 || status >= 300) {
            // Otros errores HTTP: devolvemos el código y el body para depuración
            throw new IOException("HTTP " + status + " → " + response.body());
        }

        String body = response.body();

        // Intentamos extraer el texto de manera robusta:
        // - Buscamos "choices" -> "message" -> "content"
        // - Buscamos markers alternativos (formatos antiguos/nuevos)
        int idxChoices = body.indexOf("\"choices\"");
        if (idxChoices != -1) {
            int idxContent = body.indexOf("\"content\"", idxChoices);
            if (idxContent != -1) {
                int start = body.indexOf(':', idxContent);
                if (start != -1) {
                    int quote = body.indexOf('"', start);
                    if (quote != -1) {
                        int contentStart = quote + 1;
                        int contentEnd = buscarFinDeStringJSON(body, contentStart);
                        if (contentEnd != -1) {
                            String escaped = body.substring(contentStart, contentEnd);
                            return unescapeJson(escaped);
                        }
                    }
                }
            }
        }

        // Marker fallback: "text":"..."
        String marker = "\"text\":\"";
        int idx = body.indexOf(marker);
        if (idx != -1) {
            int start = idx + marker.length();
            int end = buscarFinDeStringJSON(body, start);
            if (end != -1) {
                String escaped = body.substring(start, end);
                return unescapeJson(escaped);
            }
        }

        // Otro formato posible (message->content->parts)
        marker = "\"message\":{\"role\":\"assistant\",\"content\":{\"type\":\"text\",\"parts\":[\"";
        idx = body.indexOf(marker);
        if (idx != -1) {
            int start = idx + marker.length();
            int end = buscarFinDeStringJSON(body, start);
            if (end != -1)
                return unescapeJson(body.substring(start, end));
        }

        // Si no encontramos un texto concreto, devolvemos todo el body como fallback
        return body;
    }

    // ---------------------------
    // Construye el JSON de la petición con el historial (campo 'messages')
    // Nota: construimos el JSON "a mano" para no requerir librerías externas.
    // ---------------------------
    private static String construirJSONCuerpo() {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"model\":\"").append(escapeJson(MODEL)).append("\",");
        sb.append("\"temperature\":").append(TEMPERATURE).append(",");
        sb.append("\"messages\":[");
        for (int i = 0; i < history.size(); i++) {
            Message m = history.get(i);
            sb.append("{");
            sb.append("\"role\":\"").append(escapeJson(m.role)).append("\",");
            sb.append("\"content\":\"").append(escapeJson(m.content)).append("\"");
            sb.append("}");
            if (i < history.size() - 1)
                sb.append(",");
        }
        sb.append("]}");
        return sb.toString();
    }

    // ---------------------------
    // Helpers JSON: buscar fin de string (respetando escapes)
    // ---------------------------
    private static int buscarFinDeStringJSON(String s, int start) {
        boolean escape = false;
        for (int i = start; i < s.length(); i++) {
            char c = s.charAt(i);
            if (escape)
                escape = false;
            else if (c == '\\')
                escape = true;
            else if (c == '"')
                return i;
        }
        return -1;
    }

    // Escapar caracteres especiales para JSON (comillas, saltos de línea, etc.)
    private static String escapeJson(String t) {
        if (t == null)
            return "";
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            switch (c) {
                case '"':
                    out.append("\\\"");
                    break;
                case '\\':
                    out.append("\\\\");
                    break;
                case '\b':
                    out.append("\\b");
                    break;
                case '\f':
                    out.append("\\f");
                    break;
                case '\n':
                    out.append("\\n");
                    break;
                case '\r':
                    out.append("\\r");
                    break;
                case '\t':
                    out.append("\\t");
                    break;
                default:
                    if (c < 0x20)
                        out.append(String.format("\\u%04x", (int) c));
                    else
                        out.append(c);
            }
        }
        return out.toString();
    }

    // Des-escapar cadenas JSON simples (reemplaza \n, \" y \\)
    private static String unescapeJson(String t) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < t.length(); i++) {
            char c = t.charAt(i);
            if (c == '\\' && i + 1 < t.length()) {
                char n = t.charAt(i + 1);
                switch (n) {
                    case '"':
                        out.append('"');
                        i++;
                        break;
                    case '\\':
                        out.append('\\');
                        i++;
                        break;
                    case '/':
                        out.append('/');
                        i++;
                        break;
                    case 'b':
                        out.append('\b');
                        i++;
                        break;
                    case 'f':
                        out.append('\f');
                        i++;
                        break;
                    case 'n':
                        out.append('\n');
                        i++;
                        break;
                    case 'r':
                        out.append('\r');
                        i++;
                        break;
                    case 't':
                        out.append('\t');
                        i++;
                        break;
                    case 'u':
                        if (i + 5 < t.length()) {
                            String hex = t.substring(i + 2, i + 6);
                            try {
                                int code = Integer.parseInt(hex, 16);
                                out.append((char) code);
                                i += 5;
                            } catch (NumberFormatException e) {
                                out.append("\\u").append(hex);
                                i += 5;
                            }
                        } else {
                            out.append("\\u");
                            i += 1;
                        }
                        break;
                    default:
                        out.append(n);
                        i++;
                }
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    // ---------------------------
    // Buscar primer mensaje "system" en el historial y devolver su índice
    // (útil para actualizar el rol cuando el usuario lo cambia)
    // ---------------------------
    private static OptionalInt findFirstSystem() {
        for (int i = 0; i < history.size(); i++) {
            if ("system".equals(history.get(i).role))
                return OptionalInt.of(i);
        }
        return OptionalInt.empty();
    }
}
