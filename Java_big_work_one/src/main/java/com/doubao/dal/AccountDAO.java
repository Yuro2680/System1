package com.doubao.dal;

import com.doubao.model.Account;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class AccountDAO extends BaseDAO {
    private static final String INSERT_SQL = "INSERT INTO accounts (user_id, balance) VALUES (?, ?)";
    private static final String SELECT_BY_ID_SQL = "SELECT * FROM accounts WHERE id = ?";
    private static final String SELECT_BY_USER_ID_SQL = "SELECT * FROM accounts WHERE user_id = ?";
    private static final String UPDATE_SQL = "UPDATE accounts SET balance = ? WHERE id = ?";
    private static final String DELETE_SQL = "DELETE FROM accounts WHERE id = ?";

    public void saveAccount(Account account) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;

        try {
            conn = getConnection();
            pstmt = conn.prepareStatement(INSERT_SQL);
            pstmt.setInt(1, account.getUserId());
            pstmt.setDouble(2, account.getBalance());
            pstmt.executeUpdate();
        } finally {
            closeResources(conn, pstmt);
        }
    }

    public Account getAccountById(int id) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = getConnection();
            pstmt = conn.prepareStatement(SELECT_BY_ID_SQL);
            pstmt.setInt(1, id);
            rs = pstmt.executeQuery();

            if (rs.next()) {
                Account account = new Account();
                account.setId(rs.getInt("id"));
                account.setUserId(rs.getInt("user_id"));
                account.setBalance(rs.getDouble("balance"));
                account.setCreatedAt(rs.getTimestamp("created_at"));
                account.setUpdatedAt(rs.getTimestamp("updated_at"));
                return account;
            }
        } finally {
            closeResources(conn, pstmt, rs);
        }

        return null;
    }

    public List<Account> getAccountsByUserId(int userId) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        List<Account> accounts = new ArrayList<>();

        try {
            conn = getConnection();
            pstmt = conn.prepareStatement(SELECT_BY_USER_ID_SQL);
            pstmt.setInt(1, userId);
            rs = pstmt.executeQuery();

            while (rs.next()) {
                Account account = new Account();
                account.setId(rs.getInt("id"));
                account.setUserId(rs.getInt("user_id"));
                account.setBalance(rs.getDouble("balance"));
                account.setCreatedAt(rs.getTimestamp("created_at"));
                account.setUpdatedAt(rs.getTimestamp("updated_at"));
                accounts.add(account);
            }
        } finally {
            closeResources(conn, pstmt, rs);
        }

        return accounts;
    }

    public void updateAccount(Account account) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;

        try {
            conn = getConnection();
            pstmt = conn.prepareStatement(UPDATE_SQL);
            pstmt.setDouble(1, account.getBalance());
            pstmt.setInt(2, account.getId());
            pstmt.executeUpdate();
        } finally {
            closeResources(conn, pstmt);
        }
    }

    public void deleteAccount(int id) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;

        try {
            conn = getConnection();
            pstmt = conn.prepareStatement(DELETE_SQL);
            pstmt.setInt(1, id);
            pstmt.executeUpdate();
        } finally {
            closeResources(conn, pstmt);
        }
    }

    public void updateBalance(int accountId, double amount) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;

        try {
            conn = getConnection();
            String sql = "UPDATE accounts SET balance = balance + ? WHERE id = ?";
            pstmt = conn.prepareStatement(sql);
            pstmt.setDouble(1, amount);
            pstmt.setInt(2, accountId);
            pstmt.executeUpdate();
        } finally {
            closeResources(conn, pstmt);
        }
    }
}
