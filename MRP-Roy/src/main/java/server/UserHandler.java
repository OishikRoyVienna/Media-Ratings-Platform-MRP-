package server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import service.UserService;
import model.User;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class UserHandler implements HttpHandler {
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();

        if ("POST".equals(method) && path.equals("/api/users/register")) {
            handleRegister(exchange);
        } else if ("POST".equals(method) && path.equals("/api/users/login")) {
            handleLogin(exchange);
        } else if ("GET".equals(method) && path.matches("/api/users/[^/]+/profile")) {
            handleProfile(exchange);
        } else {
            sendResponse(exchange, 404, "{\"error\":\"Not Found\"}");
        }
    }

    private void handleRegister(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<?, ?> req = mapper.readValue(body, Map.class);
        String username = (String) req.get("username");
        String password = (String) req.get("password");

        if (username == null || password == null) {
            sendResponse(exchange, 400, "{\"error\":\"Username and password required\"}");
            return;
        }

        try {
            new UserService().register(username, password);
            sendResponse(exchange, 201, "{\"message\":\"User registered\"}");
        } catch (IllegalArgumentException e) {
            sendResponse(exchange, 409, "{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

    private void handleLogin(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<?, ?> req = mapper.readValue(body, Map.class);
        String username = (String) req.get("username");
        String password = (String) req.get("password");

        String token = new UserService().login(username, password);
        if (token == null) {
            sendResponse(exchange, 401, "{\"error\":\"Invalid credentials\"}");
        } else {
            sendResponse(exchange, 200, "{\"token\":\"" + token + "\"}");
        }
    }

    private void handleProfile(HttpExchange exchange) throws IOException {
        String auth = exchange.getRequestHeaders().getFirst("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            sendResponse(exchange, 401, "{\"error\":\"Missing or invalid token\"}");
            return;
        }
        String token = auth.substring(7);
        String username = UserService.getUsernameByToken(token);
        if (username == null) {
            sendResponse(exchange, 401, "{\"error\":\"Invalid token\"}");
            return;
        }

        String targetUser = exchange.getRequestURI().getPath().split("/")[3];
        if (!username.equals(targetUser)) {
            sendResponse(exchange, 403, "{\"error\":\"Access denied\"}");
            return;
        }

        User user = new UserService().getProfile(username);
        if (user == null) {
            sendResponse(exchange, 404, "{\"error\":\"User not found\"}");
            return;
        }

        String json = mapper.writeValueAsString(user);
        sendJsonResponse(exchange, 200, json);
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