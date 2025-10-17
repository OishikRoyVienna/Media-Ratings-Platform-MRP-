package Main;

import com.sun.net.httpserver.HttpServer;
import db.DatabaseManager;
import server.MediaHandler;
import server.UserHandler;

import java.net.InetSocketAddress;

public class Main {
    public static void main(String[] args) throws Exception {
        DatabaseManager.initializeDatabase();

        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/api/users", new UserHandler());
        server.createContext("/api/media", new MediaHandler());
        server.setExecutor(null);
        server.start();
        System.out.println("MRP Server running on http://localhost:8080");
    }
}