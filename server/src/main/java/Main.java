import com.fastcgi.FCGIInterface;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.logging.Logger;

public class Main {

    private static final Logger logger = Logger.getLogger(Main.class.getName());
    private static final String RESPONSE_TEMPLATE = """
        HTTP/1.1 200 OK\r
        Content-Type: application/json\r
        Access-Control-Allow-Origin: *\r
        Access-Control-Allow-Methods: POST\r
        Access-Control-Allow-Headers: Content-Type\r
        Content-Length: %d\r
        \r
        %s""";

    public static void main(String[] args) {
        try {
            FCGIInterface fcgi = new FCGIInterface();
            logger.info("=== Java FastCGI Server Starting ===");

            while (true) {
                logger.info("Request accepted, processing...");
                if (fcgi.FCGIaccept() >= 0) {
                    long startTime = System.nanoTime();
                    processRequest(startTime);
                    logger.info("Request processed successfully");
                }
            }
        } catch (Throwable t) {
            System.err.println("=== FATAL ERROR ===");
            System.err.println("Error: " + t.getMessage());
            t.printStackTrace();
            System.err.println("=== SERVER STOPPED ===");
        }
    }

    private static void processRequest(long startTime) {
        try {
            String body = readRequestBody();

            logger.info("Processing request: POST, body: " + body);

            if (body.isEmpty()) {
                sendError("Empty request body");
                return;
            }

            HashMap<String, String> params = parseJson(body);

            if (!params.containsKey("x") || !params.containsKey("y") || !params.containsKey("r")) {
                sendError("Missing necessary parameters: x, y, r");
                return;
            }

            float x = Float.parseFloat(params.get("x"));
            float y = Float.parseFloat(params.get("y"));
            float r = Float.parseFloat(params.get("r"));

            if (validateX(x) && validateY(y) && validateR(r)) {
                boolean isInside = checkHit(x, y, r);
                long endTime = System.nanoTime();
                String response = buildResponse(x, y, r, isInside, startTime, endTime);
                sendJson(response);
                logger.info(String.format("Request processed: x=" + x + ", y=" + y + ", r=" + r + ", result=" + isInside));
            } else {
                sendError("Invalid parameter values");
            }

        } catch (NumberFormatException e) {
            System.err.println("Number format error: " + e.getMessage());
            sendError("Parameters must be valid numbers");
        } catch (Exception e) {
            System.err.println("Server error in processRequest: " + e.getMessage());
            sendError("Server error: " + e.getMessage());
        }
    }

    private static String readRequestBody(){
        try {
            if (FCGIInterface.request == null || FCGIInterface.request.inStream == null) {
                return "";
            }

            FCGIInterface.request.inStream.fill();
            int contentLength = FCGIInterface.request.inStream.available();

            if (contentLength <= 0) {
                return "";
            }

            byte[] buffer = new byte[contentLength];
            int readBytes = FCGIInterface.request.inStream.read(buffer, 0, contentLength);
            return new String(buffer, 0, readBytes, StandardCharsets.UTF_8);

        } catch (Exception e) {
            System.err.println("Error reading request body: " + e.getMessage());
            return "";
        }
    }

    private static HashMap<String, String> parseJson(String jsonString) {
        HashMap<String, String> map = new HashMap<>();

        if (jsonString == null || jsonString.isEmpty()) {
            return map;
        }

        String trimmedJson = jsonString.trim();
        if (!trimmedJson.startsWith("{") || !trimmedJson.endsWith("}")) {
            return map;
        }

        try {
            String cleanJson = trimmedJson.substring(1, trimmedJson.length() - 1).trim();
            if (cleanJson.isEmpty()) {
                return map;
            }

            String[] pairs = cleanJson.split(",");
            for (String pair : pairs) {
                String[] keyValue = pair.split(":", 2);
                if (keyValue.length == 2) {
                    String key = keyValue[0].trim().replaceAll("^\"|\"$", "");
                    String value = keyValue[1].trim().replaceAll("^\"|\"$", "");
                    map.put(key, value);
                }
            }
        } catch (Exception e) {
            System.err.println("parseJson error: " + e.getMessage());
        }

        return map;
    }

    private static String buildResponse(float x, float y, float r, boolean result,
                                        long startTime, long endTime) {
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");
        String currentTime = dtf.format(LocalDateTime.now());
        double executionTime = (endTime - startTime)/1000000.0;
        String formattedExecutionTime = String.format(Locale.US, "%.3f", executionTime);

        return new StringBuilder()
                .append("{")
                .append("\"x\":").append(x).append(",")
                .append("\"y\":").append(y).append(",")
                .append("\"r\":").append(r).append(",")
                .append("\"result\":").append(result).append(",")
                .append("\"currentTime\":\"").append(currentTime).append("\",")
                .append("\"executionTime\":\"").append(formattedExecutionTime).append(" ms\"")
                .append("}")
                .toString();
    }



    private static void sendJson(String json) {
        try {
            logger.info("Sending JSON: " + json);

            byte[] jsonBytes = json.getBytes(StandardCharsets.UTF_8);
            String headers = String.format(RESPONSE_TEMPLATE, jsonBytes.length, json);
            System.out.write(headers.getBytes(StandardCharsets.UTF_8));//
            System.out.flush();

            logger.info("Response sent successfully, length: " + jsonBytes.length);
        } catch (IOException e) {
            System.err.println("Error sending response: " + e.getMessage());
        }
    }

    private static void sendError(String message) {
        String escapedMessage = message.replace("\"", "\\\"");
        String errorJson = "{\"error\": \"" + escapedMessage + "\"}";
        sendJson(errorJson);
    }

    private static boolean checkHit(float x, float y, float r) {
        if (x >= 0 && y >= 0) {
            return (x * x + y * y) <= (r * r);
        }
        else if (x >= 0 && y <= 0) {
            return (x <= r) && (y >= -r/2);
        }
        else if (x <= 0 && y <= 0) {
            return (y >= -x - r);
        }
        return false;
    }

    public static boolean validateX(float x) {
        if (x < -3 || x > 5) {
            return false;
        }

        float multiplied = x * 2;
        return Math.abs(multiplied - Math.round(multiplied)) < 0.0001f; //
    }

    public static boolean validateY(float y) {
        return y >= -3 && y <= 3;
    }

    public static boolean validateR(float r) {
        return r == 1 || r == 2 || r == 3 || r == 4 || r == 5;
    }
}