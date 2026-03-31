package com.doubao.dal;

import com.doubao.model.Level;
import com.doubao.model.UserLevel;
import com.doubao.model.LevelPrivilege;
import com.doubao.model.UserAchievement;
import com.doubao.model.UserDailyStat;
import com.doubao.model.UserMonthlyStat;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Date;

public class LevelDAO {
    private static final String INSERT_USER_LEVEL_SQL = "INSERT INTO user_levels (user_id, level_id, experience, last_login_date, consecutive_days, total_logins, total_records) VALUES (?, ?, ?, ?, ?, ?, ?)";
    private static final String SELECT_USER_LEVEL_SQL = "SELECT * FROM user_levels WHERE user_id = ?";
    private static final String UPDATE_USER_LEVEL_SQL = "UPDATE user_levels SET level_id = ?, experience = ?, last_login_date = ?, consecutive_days = ?, total_logins = ?, total_records = ? WHERE user_id = ?";
    private static final String SELECT_LEVEL_BY_EXPERIENCE_SQL = "SELECT * FROM levels WHERE min_experience <= ? AND (max_experience IS NULL OR max_experience >= ?)";
    private static final String SELECT_LEVEL_PRIVILEGES_SQL = "SELECT * FROM level_privileges WHERE level_id = ?";
    private static final String INSERT_USER_ACHIEVEMENT_SQL = "INSERT INTO user_achievements (user_id, achievement_type, current_value, target_value, is_completed) VALUES (?, ?, ?, ?, ?)";
    private static final String SELECT_USER_ACHIEVEMENTS_SQL = "SELECT * FROM user_achievements WHERE user_id = ?";
    private static final String UPDATE_USER_ACHIEVEMENT_SQL = "UPDATE user_achievements SET current_value = ?, is_completed = ?, completed_date = ? WHERE id = ?";
    private static final String INSERT_USER_DAILY_STAT_SQL = "INSERT INTO user_daily_stats (user_id, date, login_count, record_count, experience_gained) VALUES (?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE login_count = ?, record_count = ?, experience_gained = ?";
    private static final String SELECT_USER_DAILY_STAT_SQL = "SELECT * FROM user_daily_stats WHERE user_id = ? AND date = ?";
    private static final String INSERT_USER_MONTHLY_STAT_SQL = "INSERT INTO user_monthly_stats (user_id, year, month, budget_count, experience_gained) VALUES (?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE budget_count = ?, experience_gained = ?";
    private static final String SELECT_USER_MONTHLY_STAT_SQL = "SELECT * FROM user_monthly_stats WHERE user_id = ? AND year = ? AND month = ?";

    public void initializeUserLevel(int userId) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = DBUtils.getConnection();
            pstmt = conn.prepareStatement(INSERT_USER_LEVEL_SQL);
            pstmt.setInt(1, userId);
            pstmt.setInt(2, 1); // 初始等级为1
            pstmt.setInt(3, 0); // 初始经验为0
            pstmt.setDate(4, new java.sql.Date(new Date().getTime()));
            pstmt.setInt(5, 1); // 连续登录天数为1
            pstmt.setInt(6, 1); // 总登录次数为1
            pstmt.setInt(7, 0); // 总记账次数为0
            pstmt.executeUpdate();

            // 初始化用户成就
            initializeUserAchievements(conn, userId);
        } finally {
            if (pstmt != null) pstmt.close();
            if (conn != null) conn.close();
        }
    }

    private void initializeUserAchievements(Connection conn, int userId) throws SQLException {
        String[] achievementTypes = {"consecutive_logins", "consecutive_logins_30", "total_records_50", "total_records_100"};
        int[] targetValues = {7, 30, 50, 100};

        for (int i = 0; i < achievementTypes.length; i++) {
            PreparedStatement pstmt = null;
            try {
                pstmt = conn.prepareStatement(INSERT_USER_ACHIEVEMENT_SQL);
                pstmt.setInt(1, userId);
                pstmt.setString(2, achievementTypes[i]);
                pstmt.setInt(3, 0);
                pstmt.setInt(4, targetValues[i]);
                pstmt.setBoolean(5, false);
                pstmt.executeUpdate();
            } finally {
                if (pstmt != null) pstmt.close();
            }
        }
    }

    public UserLevel getUserLevel(int userId) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtils.getConnection();
            pstmt = conn.prepareStatement(SELECT_USER_LEVEL_SQL);
            pstmt.setInt(1, userId);
            rs = pstmt.executeQuery();
            if (rs.next()) {
                UserLevel userLevel = new UserLevel();
                userLevel.setUserId(rs.getInt("user_id"));
                userLevel.setLevelId(rs.getInt("level_id"));
                userLevel.setExperience(rs.getInt("experience"));
                userLevel.setLastLoginDate(rs.getDate("last_login_date"));
                userLevel.setConsecutiveDays(rs.getInt("consecutive_days"));
                userLevel.setTotalLogins(rs.getInt("total_logins"));
                userLevel.setTotalRecords(rs.getInt("total_records"));
                return userLevel;
            }
        } finally {
            if (rs != null) rs.close();
            if (pstmt != null) pstmt.close();
            if (conn != null) conn.close();
        }
        return null;
    }

    public void updateUserLevel(UserLevel userLevel) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = DBUtils.getConnection();
            pstmt = conn.prepareStatement(UPDATE_USER_LEVEL_SQL);
            pstmt.setInt(1, userLevel.getLevelId());
            pstmt.setInt(2, userLevel.getExperience());
            pstmt.setDate(3, new java.sql.Date(userLevel.getLastLoginDate().getTime()));
            pstmt.setInt(4, userLevel.getConsecutiveDays());
            pstmt.setInt(5, userLevel.getTotalLogins());
            pstmt.setInt(6, userLevel.getTotalRecords());
            pstmt.setInt(7, userLevel.getUserId());
            pstmt.executeUpdate();
        } finally {
            if (pstmt != null) pstmt.close();
            if (conn != null) conn.close();
        }
    }

    public Level getLevelByExperience(int experience) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtils.getConnection();
            pstmt = conn.prepareStatement(SELECT_LEVEL_BY_EXPERIENCE_SQL);
            pstmt.setInt(1, experience);
            pstmt.setInt(2, experience);
            rs = pstmt.executeQuery();
            if (rs.next()) {
                Level level = new Level();
                level.setId(rs.getInt("id"));
                level.setName(rs.getString("name"));
                level.setMinExperience(rs.getInt("min_experience"));
                level.setMaxExperience(rs.getInt("max_experience"));
                level.setDescription(rs.getString("description"));
                return level;
            }
        } finally {
            if (rs != null) rs.close();
            if (pstmt != null) pstmt.close();
            if (conn != null) conn.close();
        }
        return null;
    }

    public List<LevelPrivilege> getLevelPrivileges(int levelId) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        List<LevelPrivilege> privileges = new ArrayList<>();
        try {
            conn = DBUtils.getConnection();
            pstmt = conn.prepareStatement(SELECT_LEVEL_PRIVILEGES_SQL);
            pstmt.setInt(1, levelId);
            rs = pstmt.executeQuery();
            while (rs.next()) {
                LevelPrivilege privilege = new LevelPrivilege();
                privilege.setId(rs.getInt("id"));
                privilege.setLevelId(rs.getInt("level_id"));
                privilege.setPrivilegeType(rs.getString("privilege_type"));
                privilege.setPrivilegeValue(rs.getString("privilege_value"));
                privilege.setDescription(rs.getString("description"));
                privileges.add(privilege);
            }
        } finally {
            if (rs != null) rs.close();
            if (pstmt != null) pstmt.close();
            if (conn != null) conn.close();
        }
        return privileges;
    }

    public List<UserAchievement> getUserAchievements(int userId) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        List<UserAchievement> achievements = new ArrayList<>();
        try {
            conn = DBUtils.getConnection();
            pstmt = conn.prepareStatement(SELECT_USER_ACHIEVEMENTS_SQL);
            pstmt.setInt(1, userId);
            rs = pstmt.executeQuery();
            while (rs.next()) {
                UserAchievement achievement = new UserAchievement();
                achievement.setId(rs.getInt("id"));
                achievement.setUserId(rs.getInt("user_id"));
                achievement.setAchievementType(rs.getString("achievement_type"));
                achievement.setCurrentValue(rs.getInt("current_value"));
                achievement.setTargetValue(rs.getInt("target_value"));
                achievement.setCompleted(rs.getBoolean("is_completed"));
                achievement.setCompletedDate(rs.getDate("completed_date"));
                achievements.add(achievement);
            }
        } finally {
            if (rs != null) rs.close();
            if (pstmt != null) pstmt.close();
            if (conn != null) conn.close();
        }
        return achievements;
    }

    public void updateUserAchievement(UserAchievement achievement) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = DBUtils.getConnection();
            pstmt = conn.prepareStatement(UPDATE_USER_ACHIEVEMENT_SQL);
            pstmt.setInt(1, achievement.getCurrentValue());
            pstmt.setBoolean(2, achievement.isCompleted());
            pstmt.setDate(3, achievement.getCompletedDate() != null ? new java.sql.Date(achievement.getCompletedDate().getTime()) : null);
            pstmt.setInt(4, achievement.getId());
            pstmt.executeUpdate();
        } finally {
            if (pstmt != null) pstmt.close();
            if (conn != null) conn.close();
        }
    }

    public UserDailyStat getUserDailyStat(int userId, Date date) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtils.getConnection();
            pstmt = conn.prepareStatement(SELECT_USER_DAILY_STAT_SQL);
            pstmt.setInt(1, userId);
            pstmt.setDate(2, new java.sql.Date(date.getTime()));
            rs = pstmt.executeQuery();
            if (rs.next()) {
                UserDailyStat stat = new UserDailyStat();
                stat.setId(rs.getInt("id"));
                stat.setUserId(rs.getInt("user_id"));
                stat.setDate(rs.getDate("date"));
                stat.setLoginCount(rs.getInt("login_count"));
                stat.setRecordCount(rs.getInt("record_count"));
                stat.setExperienceGained(rs.getInt("experience_gained"));
                return stat;
            }
        } finally {
            if (rs != null) rs.close();
            if (pstmt != null) pstmt.close();
            if (conn != null) conn.close();
        }
        return null;
    }

    public void updateUserDailyStat(UserDailyStat stat) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = DBUtils.getConnection();
            pstmt = conn.prepareStatement(INSERT_USER_DAILY_STAT_SQL);
            pstmt.setInt(1, stat.getUserId());
            pstmt.setDate(2, new java.sql.Date(stat.getDate().getTime()));
            pstmt.setInt(3, stat.getLoginCount());
            pstmt.setInt(4, stat.getRecordCount());
            pstmt.setInt(5, stat.getExperienceGained());
            pstmt.setInt(6, stat.getLoginCount());
            pstmt.setInt(7, stat.getRecordCount());
            pstmt.setInt(8, stat.getExperienceGained());
            pstmt.executeUpdate();
        } finally {
            if (pstmt != null) pstmt.close();
            if (conn != null) conn.close();
        }
    }

    public UserMonthlyStat getUserMonthlyStat(int userId, int year, int month) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        try {
            conn = DBUtils.getConnection();
            pstmt = conn.prepareStatement(SELECT_USER_MONTHLY_STAT_SQL);
            pstmt.setInt(1, userId);
            pstmt.setInt(2, year);
            pstmt.setInt(3, month);
            rs = pstmt.executeQuery();
            if (rs.next()) {
                UserMonthlyStat stat = new UserMonthlyStat();
                stat.setId(rs.getInt("id"));
                stat.setUserId(rs.getInt("user_id"));
                stat.setYear(rs.getInt("year"));
                stat.setMonth(rs.getInt("month"));
                stat.setBudgetCount(rs.getInt("budget_count"));
                stat.setExperienceGained(rs.getInt("experience_gained"));
                return stat;
            }
        } finally {
            if (rs != null) rs.close();
            if (pstmt != null) pstmt.close();
            if (conn != null) conn.close();
        }
        return null;
    }

    public void updateUserMonthlyStat(UserMonthlyStat stat) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = DBUtils.getConnection();
            pstmt = conn.prepareStatement(INSERT_USER_MONTHLY_STAT_SQL);
            pstmt.setInt(1, stat.getUserId());
            pstmt.setInt(2, stat.getYear());
            pstmt.setInt(3, stat.getMonth());
            pstmt.setInt(4, stat.getBudgetCount());
            pstmt.setInt(5, stat.getExperienceGained());
            pstmt.setInt(6, stat.getBudgetCount());
            pstmt.setInt(7, stat.getExperienceGained());
            pstmt.executeUpdate();
        } finally {
            if (pstmt != null) pstmt.close();
            if (conn != null) conn.close();
        }
    }
}