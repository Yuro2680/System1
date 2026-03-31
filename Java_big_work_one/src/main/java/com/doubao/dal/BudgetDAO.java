package com.doubao.dal;

import com.doubao.model.Budget;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class BudgetDAO {
    private static final String INSERT_SQL = "INSERT INTO budgets (user_id, category_id, subcategory_id, amount, start_date, end_date, budget_type, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String SELECT_BY_ID_SQL = "SELECT * FROM budgets WHERE id = ?";
    private static final String SELECT_BY_USER_ID_SQL = "SELECT * FROM budgets WHERE user_id = ?";
    private static final String SELECT_BY_CATEGORY_ID_SQL = "SELECT * FROM budgets WHERE user_id = ? AND category_id = ?";
    private static final String SELECT_BY_SUBCATEGORY_ID_SQL = "SELECT * FROM budgets WHERE user_id = ? AND subcategory_id = ?";
    private static final String UPDATE_SQL = "UPDATE budgets SET category_id = ?, subcategory_id = ?, amount = ?, start_date = ?, end_date = ?, budget_type = ?, status = ? WHERE id = ?";
    private static final String DELETE_SQL = "DELETE FROM budgets WHERE id = ?";

    public void saveBudget(Budget budget) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;

        try {
            conn = DBUtils.getConnection();
            pstmt = conn.prepareStatement(INSERT_SQL);
            pstmt.setInt(1, budget.getUserId());
            pstmt.setObject(2, budget.getCategoryId());
            pstmt.setObject(3, budget.getSubcategoryId());
            pstmt.setDouble(4, budget.getAmount());
            pstmt.setDate(5, new java.sql.Date(budget.getStartDate().getTime()));
            pstmt.setDate(6, new java.sql.Date(budget.getEndDate().getTime()));
            pstmt.setString(7, budget.getBudgetType() != null ? budget.getBudgetType() : "monthly");
            pstmt.setString(8, budget.getStatus() != null ? budget.getStatus() : "active");
            pstmt.executeUpdate();
        } finally {
            if (pstmt != null) {
                try {
                    pstmt.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            DBUtils.closeConnection(conn);
        }
    }

    public Budget getBudgetById(int id) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = DBUtils.getConnection();
            pstmt = conn.prepareStatement(SELECT_BY_ID_SQL);
            pstmt.setInt(1, id);
            rs = pstmt.executeQuery();

            if (rs.next()) {
                Budget budget = new Budget();
                budget.setId(rs.getInt("id"));
                budget.setUserId(rs.getInt("user_id"));
                Integer categoryId = rs.getObject("category_id") != null ? rs.getInt("category_id") : null;
                budget.setCategoryId(categoryId);
                Integer subcategoryId = rs.getObject("subcategory_id") != null ? rs.getInt("subcategory_id") : null;
                budget.setSubcategoryId(subcategoryId);
                budget.setAmount(rs.getDouble("amount"));
                budget.setStartDate(rs.getDate("start_date"));
                budget.setEndDate(rs.getDate("end_date"));
                budget.setBudgetType(rs.getString("budget_type"));
                budget.setStatus(rs.getString("status"));
                budget.setCreatedAt(rs.getTimestamp("created_at"));
                budget.setUpdatedAt(rs.getTimestamp("updated_at"));
                return budget;
            }
        } finally {
            if (rs != null) {
                try {
                    rs.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            if (pstmt != null) {
                try {
                    pstmt.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            DBUtils.closeConnection(conn);
        }

        return null;
    }

    public List<Budget> getBudgetsByUserId(int userId) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        List<Budget> budgets = new ArrayList<>();

        try {
            conn = DBUtils.getConnection();
            pstmt = conn.prepareStatement(SELECT_BY_USER_ID_SQL);
            pstmt.setInt(1, userId);
            rs = pstmt.executeQuery();

            while (rs.next()) {
                Budget budget = new Budget();
                budget.setId(rs.getInt("id"));
                budget.setUserId(rs.getInt("user_id"));
                Integer categoryId = rs.getObject("category_id") != null ? rs.getInt("category_id") : null;
                budget.setCategoryId(categoryId);
                Integer subcategoryId = rs.getObject("subcategory_id") != null ? rs.getInt("subcategory_id") : null;
                budget.setSubcategoryId(subcategoryId);
                budget.setAmount(rs.getDouble("amount"));
                budget.setStartDate(rs.getDate("start_date"));
                budget.setEndDate(rs.getDate("end_date"));
                budget.setBudgetType(rs.getString("budget_type"));
                budget.setStatus(rs.getString("status"));
                budget.setCreatedAt(rs.getTimestamp("created_at"));
                budget.setUpdatedAt(rs.getTimestamp("updated_at"));
                budgets.add(budget);
            }
        } finally {
            if (rs != null) {
                try {
                    rs.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            if (pstmt != null) {
                try {
                    pstmt.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            DBUtils.closeConnection(conn);
        }

        return budgets;
    }

    public List<Budget> getBudgetsByCategoryId(int userId, int categoryId) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        List<Budget> budgets = new ArrayList<>();

        try {
            conn = DBUtils.getConnection();
            pstmt = conn.prepareStatement(SELECT_BY_CATEGORY_ID_SQL);
            pstmt.setInt(1, userId);
            pstmt.setInt(2, categoryId);
            rs = pstmt.executeQuery();

            while (rs.next()) {
                Budget budget = new Budget();
                budget.setId(rs.getInt("id"));
                budget.setUserId(rs.getInt("user_id"));
                budget.setCategoryId(rs.getInt("category_id"));
                Integer subcategoryId = rs.getObject("subcategory_id") != null ? rs.getInt("subcategory_id") : null;
                budget.setSubcategoryId(subcategoryId);
                budget.setAmount(rs.getDouble("amount"));
                budget.setStartDate(rs.getDate("start_date"));
                budget.setEndDate(rs.getDate("end_date"));
                budget.setBudgetType(rs.getString("budget_type"));
                budget.setStatus(rs.getString("status"));
                budget.setCreatedAt(rs.getTimestamp("created_at"));
                budget.setUpdatedAt(rs.getTimestamp("updated_at"));
                budgets.add(budget);
            }
        } finally {
            if (rs != null) {
                try {
                    rs.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            if (pstmt != null) {
                try {
                    pstmt.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            DBUtils.closeConnection(conn);
        }

        return budgets;
    }

    public List<Budget> getBudgetsBySubcategoryId(int userId, int subcategoryId) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        List<Budget> budgets = new ArrayList<>();

        try {
            conn = DBUtils.getConnection();
            pstmt = conn.prepareStatement(SELECT_BY_SUBCATEGORY_ID_SQL);
            pstmt.setInt(1, userId);
            pstmt.setInt(2, subcategoryId);
            rs = pstmt.executeQuery();

            while (rs.next()) {
                Budget budget = new Budget();
                budget.setId(rs.getInt("id"));
                budget.setUserId(rs.getInt("user_id"));
                Integer categoryId = rs.getObject("category_id") != null ? rs.getInt("category_id") : null;
                budget.setCategoryId(categoryId);
                budget.setSubcategoryId(rs.getInt("subcategory_id"));
                budget.setAmount(rs.getDouble("amount"));
                budget.setStartDate(rs.getDate("start_date"));
                budget.setEndDate(rs.getDate("end_date"));
                budget.setBudgetType(rs.getString("budget_type"));
                budget.setStatus(rs.getString("status"));
                budget.setCreatedAt(rs.getTimestamp("created_at"));
                budget.setUpdatedAt(rs.getTimestamp("updated_at"));
                budgets.add(budget);
            }
        } finally {
            if (rs != null) {
                try {
                    rs.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            if (pstmt != null) {
                try {
                    pstmt.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            DBUtils.closeConnection(conn);
        }

        return budgets;
    }

    public void updateBudget(Budget budget) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;

        try {
            conn = DBUtils.getConnection();
            pstmt = conn.prepareStatement(UPDATE_SQL);
            if (budget.getCategoryId() == null) {
                pstmt.setNull(1, java.sql.Types.INTEGER);
            } else {
                pstmt.setInt(1, budget.getCategoryId());
            }
            if (budget.getSubcategoryId() == null) {
                pstmt.setNull(2, java.sql.Types.INTEGER);
            } else {
                pstmt.setInt(2, budget.getSubcategoryId());
            }
            pstmt.setDouble(3, budget.getAmount());
            pstmt.setDate(4, new java.sql.Date(budget.getStartDate().getTime()));
            pstmt.setDate(5, new java.sql.Date(budget.getEndDate().getTime()));
            pstmt.setString(6, budget.getBudgetType() != null ? budget.getBudgetType() : "monthly");
            pstmt.setString(7, budget.getStatus() != null ? budget.getStatus() : "active");
            pstmt.setInt(8, budget.getId());
            pstmt.executeUpdate();
        } finally {
            if (pstmt != null) {
                try {
                    pstmt.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            DBUtils.closeConnection(conn);
        }
    }

    public void deleteBudget(int id) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;

        try {
            conn = DBUtils.getConnection();
            pstmt = conn.prepareStatement(DELETE_SQL);
            pstmt.setInt(1, id);
            pstmt.executeUpdate();
        } finally {
            if (pstmt != null) {
                try {
                    pstmt.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            DBUtils.closeConnection(conn);
        }
    }
}
