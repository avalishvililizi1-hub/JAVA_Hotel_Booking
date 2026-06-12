package hotel.web.handler;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.*;
import java.util.logging.Logger;

/**
 * Serves static files (index.html, style.css, app.js) from the web/ resource directory.
 */
public class StaticFileHandler implements HttpHandler {

    private static final Logger LOGGER = Logger.getLogger(StaticFileHandler.class.getName());

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();

        // Skip — API requests are handled by their own contexts
        if (path.startsWith("/api/")) {
            exchange.sendResponseHeaders(404, -1);
            return;
        }

        // Map "/" to index.html
        if (path.equals("/") || path.isEmpty()) path = "/index.html";

        String resourcePath = "web" + path;
        InputStream in = getClass().getClassLoader().getResourceAsStream(resourcePath);

        if (in == null) {
            // Fallback: serve index.html for SPA deep-links
            in = getClass().getClassLoader().getResourceAsStream("web/index.html");
            if (in == null) {
                String body = "404 Not Found";
                exchange.sendResponseHeaders(404, body.length());
                exchange.getResponseBody().write(body.getBytes());
                exchange.getResponseBody().close();
                return;
            }
            path = "/index.html";
        }

        String contentType = getContentType(path);
        byte[] bytes = in.readAllBytes();
        in.close();

        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(200, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.getResponseBody().close();
    }

    private String getContentType(String path) {
        if (path.endsWith(".html")) return "text/html; charset=utf-8";
        if (path.endsWith(".css"))  return "text/css; charset=utf-8";
        if (path.endsWith(".js"))   return "application/javascript; charset=utf-8";
        if (path.endsWith(".json")) return "application/json";
        return "application/octet-stream";
    }
}
