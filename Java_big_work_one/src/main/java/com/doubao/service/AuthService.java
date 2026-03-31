package com.doubao.service;

import com.doubao.dal.UserDAO;
import com.doubao.dal.AccountDAO;
import com.doubao.model.User;
import com.doubao.model.Account;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.SQLException;

public class AuthService {
    private UserDAO userDAO;
    private AccountDAO accountDAO;

    public AuthService() {
        this.userDAO = new UserDAO();
        this.accountDAO = new AccountDAO();
    }

    public User register(String username, String password, String email) throws SQLException {
        return register(username, password, email, "user", 0.0);
    }

    public User register(String username, String password, String email, String role) throws SQLException {
        return register(username, password, email, role, 0.0);
    }

    public User register(String username, String password, String email, String role, double initialBalance) throws SQLException {
        // 检查用户名是否已存在
        if (userDAO.getUserByUsername(username) != null) {
            throw new SQLException("用户名已存在");
        }

        // 验证密码格式（只允许数字和字母）
        if (!password.matches("^[a-zA-Z0-9]+$") || password.length() < 4) {
            throw new SQLException("密码格式错误，只能包含数字和字母，且长度至少4位");
        }

        // 验证邮箱格式
        if (!email.matches("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$")) {
            throw new SQLException("邮箱格式错误");
        }

        // 密码加密
        String encryptedPassword = encryptPassword(password);

        // 创建用户对象
        User user = new User(username, encryptedPassword, email);
        user.setRole(role);

        // 保存用户到数据库
        userDAO.saveUser(user);

        // 获取创建的用户（包含ID）
        user = userDAO.getUserByUsername(username);

        // 为新用户创建默认账户
        if (user != null) {
            Account defaultAccount = new Account(user.getId(), initialBalance);
            accountDAO.saveAccount(defaultAccount);
        }

        // 返回创建的用户
        return user;
    }

    public User login(String username, String password) throws SQLException {
        // 根据用户名查找用户
        User user = userDAO.getUserByUsername(username);

        if (user == null) {
            throw new SQLException("用户名或密码错误");
        }

        // 检查账户是否被冻结
        if (user.isFrozen()) {
            throw new SQLException("您的账户已被管理员冻结，请联系管理员解冻");
        }

        // 验证密码
        if (!verifyPassword(password, user.getPassword())) {
            throw new SQLException("用户名或密码错误");
        }

        return user;
    }

    public User getUserById(int id) throws SQLException {
        return userDAO.getUserById(id);
    }

    public void updateUser(User user) throws SQLException {
        // 如果更新密码，需要加密
        if (user.getPassword() != null && !user.getPassword().isEmpty()) {
            user.setPassword(encryptPassword(user.getPassword()));
        }
        userDAO.updateUser(user);
    }

    public void deleteUser(int id) throws SQLException {
        userDAO.deleteUser(id);
    }

    private String encryptPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("密码加密失败", e);
        }
    }

    private boolean verifyPassword(String password, String encryptedPassword) {
        return encryptPassword(password).equals(encryptedPassword);
    }
}
