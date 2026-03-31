package com.doubao.dal;

import com.doubao.model.LedgerRecord;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class LedgerDAO extends BaseDAO {
    private static final String INSERT_SQL = "INSERT INTO records (user_id, category_id, subcategory_id, account_id, amount, note, raw_text, transaction_date) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String UPDATE_SQL = "UPDATE records SET category_id = ?, subcategory_id = ?, account_id = ?, amount = ?, note = ?, raw_text = ?, transaction_date = ? WHERE id = ? AND user_id = ?";
    private static final String DELETE_SQL = "DELETE FROM records WHERE id = ? AND user_id = ?";
    private static final String FIND_BY_USER_SQL = "SELECT id, amount FROM records WHERE user_id = ? AND note = ? AND DATE(transaction_date) = DATE(?) ORDER BY transaction_date DESC LIMIT 1";

    public void saveRecord(LedgerRecord record) throws SQLException {
        String action = record.getAction() != null ? record.getAction() : "add";
        
        switch (action) {
            case "add":
                insertRecord(record);
                break;
            case "update":
                updateRecord(record);
                break;
            case "delete":
                deleteRecord(record);
                break;
            default:
                insertRecord(record);
                break;
        }
    }

    private void insertRecord(LedgerRecord record) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;

        try {
            conn = getConnection();
            pstmt = conn.prepareStatement(INSERT_SQL);
            pstmt.setInt(1, record.getUserId());
            pstmt.setObject(2, record.getCategoryId());
            pstmt.setObject(3, record.getSubcategoryId());
            pstmt.setObject(4, record.getAccountId());
            pstmt.setDouble(5, record.getAmount());
            pstmt.setString(6, record.getNote());
            pstmt.setString(7, record.getRawText());
            pstmt.setDate(8, new java.sql.Date(record.getTransactionDate().getTime()));
            pstmt.executeUpdate();
        } finally {
            closeResources(conn, pstmt);
        }
    }

    private void updateRecord(LedgerRecord record) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        PreparedStatement getAmountStmt = null;
        PreparedStatement findStmt = null;
        java.sql.ResultSet rs = null;

        try {
            conn = getConnection();
            
            if (record.getTargetId() != null) {
                // 使用指定的targetId更新
                // 检查金额是否为0.0，如果是则保留原金额
                double amount = record.getAmount();
                if (amount == 0.0) {
                    // 查询原记录的金额
                    String getAmountSql = "SELECT amount FROM records WHERE id = ? AND user_id = ?";
                    getAmountStmt = conn.prepareStatement(getAmountSql);
                    getAmountStmt.setInt(1, record.getTargetId());
                    getAmountStmt.setInt(2, record.getUserId());
                    rs = getAmountStmt.executeQuery();
                    if (rs.next()) {
                        amount = rs.getDouble("amount");
                    }
                    closeResources(null, getAmountStmt, rs);
                    getAmountStmt = null;
                    rs = null;
                }
                
                pstmt = conn.prepareStatement(UPDATE_SQL);
                pstmt.setObject(1, record.getCategoryId());
                pstmt.setObject(2, record.getSubcategoryId());
                pstmt.setObject(3, record.getAccountId());
                pstmt.setDouble(4, amount);
                pstmt.setString(5, record.getNote());
                pstmt.setString(6, record.getRawText());
                pstmt.setDate(7, new java.sql.Date(record.getTransactionDate().getTime()));
                pstmt.setInt(8, record.getTargetId());
                pstmt.setInt(9, record.getUserId());
                pstmt.executeUpdate();
            } else {
                // 自动查找匹配的记录进行更新
                // 根据用户ID、备注和日期查找最近的记录
                findStmt = conn.prepareStatement(FIND_BY_USER_SQL);
                findStmt.setInt(1, record.getUserId());
                findStmt.setString(2, record.getNote());
                findStmt.setDate(3, new java.sql.Date(record.getTransactionDate().getTime()));
                
                rs = findStmt.executeQuery();
                if (rs.next()) {
                    int foundId = rs.getInt("id");
                    double originalAmount = rs.getDouble("amount");
                    closeResources(null, findStmt, rs);
                    findStmt = null;
                    rs = null;
                    
                    // 检查金额是否为0.0，如果是则使用原金额
                    double amount = record.getAmount();
                    if (amount == 0.0) {
                        amount = originalAmount;
                    }
                    
                    // 使用找到的ID进行更新
                    pstmt = conn.prepareStatement(UPDATE_SQL);
                    pstmt.setObject(1, record.getCategoryId());
                    pstmt.setObject(2, record.getSubcategoryId());
                    pstmt.setObject(3, record.getAccountId());
                    pstmt.setDouble(4, amount);
                    pstmt.setString(5, record.getNote());
                    pstmt.setString(6, record.getRawText());
                    pstmt.setDate(7, new java.sql.Date(record.getTransactionDate().getTime()));
                    pstmt.setInt(8, foundId);
                    pstmt.setInt(9, record.getUserId());
                    pstmt.executeUpdate();
                } else {
                    closeResources(null, findStmt, rs);
                    throw new SQLException("未找到匹配的记录进行更新");
                }
            }
        } finally {
            closeResources(null, getAmountStmt);
            closeResources(null, findStmt);
            closeResources(conn, pstmt, rs);
        }
    }

    private void deleteRecord(LedgerRecord record) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        PreparedStatement findStmt = null;
        java.sql.ResultSet rs = null;

        try {
            conn = getConnection();
            
            if (record.getTargetId() != null) {
                // 使用指定的targetId删除
                pstmt = conn.prepareStatement(DELETE_SQL);
                pstmt.setInt(1, record.getTargetId());
                pstmt.setInt(2, record.getUserId());
                pstmt.executeUpdate();
            } else {
                // 自动查找匹配的记录进行删除
                // 根据用户ID、备注和日期查找最近的记录
                findStmt = conn.prepareStatement(FIND_BY_USER_SQL);
                findStmt.setInt(1, record.getUserId());
                findStmt.setString(2, record.getNote());
                findStmt.setDate(3, new java.sql.Date(record.getTransactionDate().getTime()));
                
                rs = findStmt.executeQuery();
                if (rs.next()) {
                    int foundId = rs.getInt("id");
                    closeResources(null, findStmt, rs);
                    findStmt = null;
                    rs = null;
                    
                    // 使用找到的ID进行删除
                    pstmt = conn.prepareStatement(DELETE_SQL);
                    pstmt.setInt(1, foundId);
                    pstmt.setInt(2, record.getUserId());
                    pstmt.executeUpdate();
                } else {
                    closeResources(null, findStmt, rs);
                    throw new SQLException("未找到匹配的记录进行删除");
                }
            }
        } finally {
            closeResources(null, findStmt);
            closeResources(conn, pstmt, rs);
        }
    }
}
