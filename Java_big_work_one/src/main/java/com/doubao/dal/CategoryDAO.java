package com.doubao.dal;

import com.doubao.model.Category;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CategoryDAO extends BaseDAO {
    private static final String INSERT_SQL = "INSERT INTO categories (name, type) VALUES (?, ?)";
    private static final String SELECT_BY_ID_SQL = "SELECT * FROM categories WHERE id = ?";
    private static final String SELECT_ALL_SQL = "SELECT * FROM categories";
    private static final String UPDATE_SQL = "UPDATE categories SET name = ?, type = ? WHERE id = ?";
    private static final String DELETE_SQL = "DELETE FROM categories WHERE id = ?";
    
    // 子类别相关SQL
    private static final String INSERT_SUBCATEGORY_SQL = "INSERT INTO subcategories (name, category_id) VALUES (?, ?)";
    private static final String SELECT_SUBCATEGORY_BY_NAME_AND_CATEGORY_SQL = "SELECT * FROM subcategories WHERE name = ? AND category_id = ?";
    private static final String SELECT_SUBCATEGORIES_BY_CATEGORY_ID_SQL = "SELECT * FROM subcategories WHERE category_id = ?";
    private static final String SELECT_SUBCATEGORY_BY_ID_SQL = "SELECT * FROM subcategories WHERE id = ?";

    public void saveCategory(Category category) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;

        try {
            conn = getConnection();
            pstmt = conn.prepareStatement(INSERT_SQL);
            pstmt.setString(1, category.getName());
            pstmt.setString(2, category.getType());
            pstmt.executeUpdate();
        } finally {
            closeResources(conn, pstmt);
        }
    }

    public Category getCategoryById(int id) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = getConnection();
            pstmt = conn.prepareStatement(SELECT_BY_ID_SQL);
            pstmt.setInt(1, id);
            rs = pstmt.executeQuery();

            if (rs.next()) {
                Category category = new Category();
                category.setId(rs.getInt("id"));
                category.setName(rs.getString("name"));
                category.setType(rs.getString("type"));
                category.setCreatedAt(rs.getTimestamp("created_at"));
                category.setUpdatedAt(rs.getTimestamp("updated_at"));
                return category;
            }
        } finally {
            closeResources(conn, pstmt, rs);
        }

        return null;
    }

    public List<Category> getCategoriesByUserId(Integer userId) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        List<Category> categories = new ArrayList<>();

        try {
            conn = getConnection();
            pstmt = conn.prepareStatement(SELECT_ALL_SQL);
            rs = pstmt.executeQuery();

            while (rs.next()) {
                Category category = new Category();
                category.setId(rs.getInt("id"));
                category.setName(rs.getString("name"));
                category.setType(rs.getString("type"));
                category.setCreatedAt(rs.getTimestamp("created_at"));
                category.setUpdatedAt(rs.getTimestamp("updated_at"));
                categories.add(category);
            }
        } finally {
            closeResources(conn, pstmt, rs);
        }

        return categories;
    }

    public void updateCategory(Category category) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;

        try {
            conn = getConnection();
            pstmt = conn.prepareStatement(UPDATE_SQL);
            pstmt.setString(1, category.getName());
            pstmt.setString(2, category.getType());
            pstmt.setInt(3, category.getId());
            pstmt.executeUpdate();
        } finally {
            closeResources(conn, pstmt);
        }
    }

    public void deleteCategory(int id) throws SQLException {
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

    // 查找或创建子类别
    public int findOrCreateSubcategory(String subcategoryName, int categoryId, Integer userId) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = getConnection();
            
            // 先查找是否存在该子类别
            pstmt = conn.prepareStatement(SELECT_SUBCATEGORY_BY_NAME_AND_CATEGORY_SQL);
            pstmt.setString(1, subcategoryName);
            pstmt.setInt(2, categoryId);
            rs = pstmt.executeQuery();

            if (rs.next()) {
                return rs.getInt("id");
            }

            // 如果不存在，创建新子类别
            closeResources(null, pstmt, rs);
            pstmt = null;
            rs = null;
            
            pstmt = conn.prepareStatement(INSERT_SUBCATEGORY_SQL, PreparedStatement.RETURN_GENERATED_KEYS);
            pstmt.setString(1, subcategoryName);
            pstmt.setInt(2, categoryId);
            pstmt.executeUpdate();

            rs = pstmt.getGeneratedKeys();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } finally {
            closeResources(conn, pstmt, rs);
        }

        return -1;
    }

    // 根据类别ID获取子类别列表
    public List<String> getSubcategoriesByCategoryId(int categoryId) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        List<String> subcategories = new ArrayList<>();

        try {
            conn = getConnection();
            pstmt = conn.prepareStatement(SELECT_SUBCATEGORIES_BY_CATEGORY_ID_SQL);
            pstmt.setInt(1, categoryId);
            rs = pstmt.executeQuery();

            while (rs.next()) {
                subcategories.add(rs.getString("name"));
            }
        } finally {
            closeResources(conn, pstmt, rs);
        }

        return subcategories;
    }

    // 根据ID获取子类别
    public String getSubcategoryById(int subcategoryId) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = getConnection();
            pstmt = conn.prepareStatement(SELECT_SUBCATEGORY_BY_ID_SQL);
            pstmt.setInt(1, subcategoryId);
            rs = pstmt.executeQuery();

            if (rs.next()) {
                return rs.getString("name");
            }
        } finally {
            closeResources(conn, pstmt, rs);
        }

        return null;
    }
}
