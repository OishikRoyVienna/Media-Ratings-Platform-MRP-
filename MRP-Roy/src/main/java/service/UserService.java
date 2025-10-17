package service;

import db.UserDao;
import model.User;
import java.util.concurrent.ConcurrentHashMap;

public class UserService {
    private final UserDao userDao = new UserDao();
    private static final ConcurrentHashMap<String, String> tokenToUser = new ConcurrentHashMap<>();

    public void register(String username, String password) {
        if (username == null || password == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("Invalid username or password");
        }
        if (userDao.exists(username)) {
            throw new IllegalArgumentException("Username already exists");
        }
        userDao.insert(new User(username, password));
    }

    public String login(String username, String password) {
        User user = userDao.findByUsername(username);
        if (user != null && password.equals(user.getPasswordHash())) {
            String token = username + "-mrpToken";
            tokenToUser.put(token, username);
            return token;
        }
        return null;
    }

    public User getProfile(String username) {
        return userDao.findByUsername(username);
    }

    public static String getUsernameByToken(String token) {
        return tokenToUser.get(token);
    }
}