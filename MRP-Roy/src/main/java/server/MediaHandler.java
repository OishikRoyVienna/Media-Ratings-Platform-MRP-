package server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import service.MediaService;
import service.UserService;
import model.MediaEntry;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class MediaHandler implements HttpHandler {
    private final ObjectMapper mapper = new ObjectMapper(); // ✅ Korrekter Import
    private final MediaService mediaService = new MediaService();

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();

        if ("POST".equals(method) && path.equals("/api/media")) {
            handleCreate(exchange);
        } else if ("GET".equals(method) && path.matches("/api/media/\\d+")) {
            handleGet(exchange);
        } else if ("PUT".equals(method) && path.matches("/api/media/\\d+")) {
            handleUpdate(exchange);
        } else if ("DELETE".equals(method) && path.matches("/api/media/\\d+")) {
            handleDelete(exchange);
        } else if ("GET".equals(method) && path.equals("/api/media")) {
            handleList(exchange);
        } else {
            sendResponse(exchange, 404, "{\"error\":\"Not Found\"}");
        }
    }

    private void handleCreate(HttpExchange exchange) throws IOException {
        String token = extractToken(exchange);
        if (token == null) return;

        String username = UserService.getUsernameByToken(token);
        if (username == null) {
            sendResponse(exchange, 401, "{\"error\":\"Invalid token\"}");
            return;
        }

        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        MediaEntry entry = mapper.readValue(body, MediaEntry.class); // ✅ readValue mit richtiger Klasse
        entry.setCreatorUsername(username);

        MediaEntry saved = mediaService.create(entry);
        String json = mapper.writeValueAsString(saved); // ✅ writeValueAsString mit richtiger Klasse
        sendJsonResponse(exchange, 201, json);
    }

    private void handleGet(HttpExchange exchange) throws IOException {
        String idStr = exchange.getRequestURI().getPath().split("/")[3];
        try {
            int id = Integer.parseInt(idStr);
            MediaEntry entry = mediaService.getById(id);
            if (entry == null) {
                sendResponse(exchange, 404, "{\"error\":\"Media not found\"}");
            } else {
                String json = mapper.writeValueAsString(entry);
                sendJsonResponse(exchange, 200, json);
            }
        } catch (NumberFormatException e) {
            sendResponse(exchange, 400, "{\"error\":\"Invalid ID\"}");
        }
    }

    private void handleUpdate(HttpExchange exchange) throws IOException {
        String token = extractToken(exchange);
        if (token == null) return;

        String username = UserService.getUsernameByToken(token);
        if (username == null) {
            sendResponse(exchange, 401, "{\"error\":\"Invalid token\"}");
            return;
        }

        String idStr = exchange.getRequestURI().getPath().split("/")[3];
        int id = Integer.parseInt(idStr);
        MediaEntry existing = mediaService.getById(id);
        if (existing == null || !existing.getCreatorUsername().equals(username)) {
            sendResponse(exchange, 403, "{\"error\":\"Only creator can edit\"}");
            return;
        }

        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        MediaEntry update = mapper.readValue(body, MediaEntry.class); // ✅ readValue mit richtiger Klasse
        update.setId(id);
        update.setCreatorUsername(username);
        mediaService.update(update);
        sendResponse(exchange, 200, "{\"message\":\"Updated\"}");
    }

    private void handleDelete(HttpExchange exchange) throws IOException {
        String token = extractToken(exchange);
        if (token == null) return;

        String username = UserService.getUsernameByToken(token);
        if (username == null) {
            sendResponse(exchange, 401, "{\"error\":\"Invalid token\"}");
            return;
        }

        String idStr = exchange.getRequestURI().getPath().split("/")[3];
        int id = Integer.parseInt(idStr);
        MediaEntry existing = mediaService.getById(id);
        if (existing == null || !existing.getCreatorUsername().equals(username)) {
            sendResponse(exchange, 403, "{\"error\":\"Only creator can delete\"}");
            return;
        }

        mediaService.delete(id);
        sendResponse(exchange, 200, "{\"message\":\"Deleted\"}");
    }

    private void handleList(HttpExchange exchange) throws IOException {
        String query = exchange.getRequestURI().getQuery();
        String titleFilter = null;
        if (query != null && query.startsWith("title=")) {
            titleFilter = query.substring(6);
        }
        List<MediaEntry> entries = mediaService.list(titleFilter);
        String json = mapper.writeValueAsString(entries); // ✅ writeValueAsString mit Liste
        sendJsonResponse(exchange, 200, json);
    }

    private String extractToken(HttpExchange exchange) throws IOException {
        String auth = exchange.getRequestHeaders().getFirst("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            sendResponse(exchange, 401, "{\"error\":\"Missing or invalid token\"}");
            return null;
        }
        return auth.substring(7);
    }

    private void sendResponse(HttpExchange exchange, int code, String response) throws IOException {
        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void sendJsonResponse(HttpExchange exchange, int code, String json) throws IOException {
        sendResponse(exchange, code, json);
    }
}