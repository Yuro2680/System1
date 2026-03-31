package com.doubao.service;

import com.doubao.dal.LevelDAO;
import com.doubao.model.Level;
import com.doubao.model.UserLevel;
import com.doubao.model.LevelPrivilege;
import com.doubao.model.UserAchievement;
import com.doubao.model.UserDailyStat;
import com.doubao.model.UserMonthlyStat;
import java.sql.SQLException;
import java.util.Date;
import java.util.Calendar;
import java.util.List;

public class LevelService {
    private LevelDAO levelDAO;

    public LevelService() {
        this.levelDAO = new LevelDAO();
    }

    public void handleUserLogin(int userId) throws SQLException {
        UserLevel userLevel = levelDAO.getUserLevel(userId);
        Date today = new Date();
        Calendar cal = Calendar.getInstance();
        cal.setTime(today);
        int year = cal.get(Calendar.YEAR);
        int month = cal.get(Calendar.MONTH) + 1;

        if (userLevel == null) {
            // 新用户，初始化等级
            levelDAO.initializeUserLevel(userId);
            userLevel = levelDAO.getUserLevel(userId);

            // 初始化每日统计
            UserDailyStat dailyStat = new UserDailyStat();
            dailyStat.setUserId(userId);
            dailyStat.setDate(today);
            dailyStat.setLoginCount(1);
            dailyStat.setRecordCount(0);
            dailyStat.setExperienceGained(5); // 每日首次登录+5经验
            levelDAO.updateUserDailyStat(dailyStat);

            // 初始化每月统计
            UserMonthlyStat monthlyStat = new UserMonthlyStat();
            monthlyStat.setUserId(userId);
            monthlyStat.setYear(year);
            monthlyStat.setMonth(month);
            monthlyStat.setBudgetCount(0);
            monthlyStat.setExperienceGained(5);
            levelDAO.updateUserMonthlyStat(monthlyStat);

            // 增加经验值
            userLevel.setExperience(userLevel.getExperience() + 5);
            userLevel.setLastLoginDate(today);
            userLevel.setConsecutiveDays(1);
            userLevel.setTotalLogins(1);
        } else {
            // 检查是否是今天首次登录
            UserDailyStat dailyStat = levelDAO.getUserDailyStat(userId, today);
            if (dailyStat == null) {
                // 今天首次登录
                dailyStat = new UserDailyStat();
                dailyStat.setUserId(userId);
                dailyStat.setDate(today);
                dailyStat.setLoginCount(1);
                dailyStat.setRecordCount(0);
                dailyStat.setExperienceGained(5);
                levelDAO.updateUserDailyStat(dailyStat);

                // 检查连续登录天数
                Calendar lastLoginCal = Calendar.getInstance();
                lastLoginCal.setTime(userLevel.getLastLoginDate());
                lastLoginCal.add(Calendar.DAY_OF_YEAR, 1);
                if (lastLoginCal.getTime().equals(today)) {
                    // 连续登录
                    userLevel.setConsecutiveDays(userLevel.getConsecutiveDays() + 1);
                } else {
                    // 中断，重置为1
                    userLevel.setConsecutiveDays(1);
                }

                // 增加经验值
                userLevel.setExperience(userLevel.getExperience() + 5);
                userLevel.setLastLoginDate(today);
                userLevel.setTotalLogins(userLevel.getTotalLogins() + 1);

                // 检查每月统计
                UserMonthlyStat monthlyStat = levelDAO.getUserMonthlyStat(userId, year, month);
                if (monthlyStat == null) {
                    monthlyStat = new UserMonthlyStat();
                    monthlyStat.setUserId(userId);
                    monthlyStat.setYear(year);
                    monthlyStat.setMonth(month);
                    monthlyStat.setBudgetCount(0);
                    monthlyStat.setExperienceGained(5);
                } else {
                    monthlyStat.setExperienceGained(monthlyStat.getExperienceGained() + 5);
                }
                levelDAO.updateUserMonthlyStat(monthlyStat);
            }
        }

        // 检查等级是否需要更新
        updateUserLevel(userLevel);

        // 检查连续登录成就
        checkConsecutiveLoginAchievements(userId, userLevel.getConsecutiveDays());

        levelDAO.updateUserLevel(userLevel);
    }

    public void handleUserRecord(int userId) throws SQLException {
        Date today = new Date();
        Calendar cal = Calendar.getInstance();
        cal.setTime(today);
        int year = cal.get(Calendar.YEAR);
        int month = cal.get(Calendar.MONTH) + 1;

        // 获取每日统计
        UserDailyStat dailyStat = levelDAO.getUserDailyStat(userId, today);
        int experienceToAdd = 0;
        
        if (dailyStat == null) {
            dailyStat = new UserDailyStat();
            dailyStat.setUserId(userId);
            dailyStat.setDate(today);
            dailyStat.setLoginCount(0);
            dailyStat.setRecordCount(1);
            dailyStat.setExperienceGained(2); // 每次记账+2经验
            experienceToAdd = 2;
        } else {
            // 检查每日记账经验上限（10经验）
            if (dailyStat.getExperienceGained() < 10) {
                int remaining = 10 - dailyStat.getExperienceGained();
                experienceToAdd = Math.min(2, remaining);
                dailyStat.setExperienceGained(dailyStat.getExperienceGained() + experienceToAdd);
            }
            dailyStat.setRecordCount(dailyStat.getRecordCount() + 1);
        }
        levelDAO.updateUserDailyStat(dailyStat);

        // 获取每月统计
        UserMonthlyStat monthlyStat = levelDAO.getUserMonthlyStat(userId, year, month);
        if (monthlyStat != null && experienceToAdd > 0) {
            monthlyStat.setExperienceGained(monthlyStat.getExperienceGained() + experienceToAdd);
            levelDAO.updateUserMonthlyStat(monthlyStat);
        }

        // 更新用户等级
        UserLevel userLevel = levelDAO.getUserLevel(userId);
        userLevel.setTotalRecords(userLevel.getTotalRecords() + 1);
        userLevel.setExperience(userLevel.getExperience() + experienceToAdd);

        // 检查等级是否需要更新
        updateUserLevel(userLevel);

        // 检查记账成就
        checkRecordAchievements(userId, userLevel.getTotalRecords());

        levelDAO.updateUserLevel(userLevel);
    }

    public void handleUserBudget(int userId) throws SQLException {
        Date today = new Date();
        Calendar cal = Calendar.getInstance();
        cal.setTime(today);
        int year = cal.get(Calendar.YEAR);
        int month = cal.get(Calendar.MONTH) + 1;

        // 获取每月统计
        UserMonthlyStat monthlyStat = levelDAO.getUserMonthlyStat(userId, year, month);
        int experienceToAdd = 0;
        
        if (monthlyStat == null) {
            monthlyStat = new UserMonthlyStat();
            monthlyStat.setUserId(userId);
            monthlyStat.setYear(year);
            monthlyStat.setMonth(month);
            monthlyStat.setBudgetCount(1);
            monthlyStat.setExperienceGained(3); // 设置预算+3经验
            experienceToAdd = 3;
        } else {
            // 检查每月预算经验上限（15经验）
            if (monthlyStat.getExperienceGained() < 15) {
                int remaining = 15 - monthlyStat.getExperienceGained();
                experienceToAdd = Math.min(3, remaining);
                monthlyStat.setExperienceGained(monthlyStat.getExperienceGained() + experienceToAdd);
            }
            monthlyStat.setBudgetCount(monthlyStat.getBudgetCount() + 1);
        }
        levelDAO.updateUserMonthlyStat(monthlyStat);

        // 更新用户等级
        if (experienceToAdd > 0) {
            UserLevel userLevel = levelDAO.getUserLevel(userId);
            userLevel.setExperience(userLevel.getExperience() + experienceToAdd);

            // 检查等级是否需要更新
            updateUserLevel(userLevel);

            levelDAO.updateUserLevel(userLevel);
        }
    }

    public void handleFinancialAnalysis(int userId) throws SQLException {
        // 更新用户等级
        UserLevel userLevel = levelDAO.getUserLevel(userId);
        userLevel.setExperience(userLevel.getExperience() + 5); // 使用财务分析+5经验

        // 检查等级是否需要更新
        updateUserLevel(userLevel);

        levelDAO.updateUserLevel(userLevel);
    }

    public void handleRecharge(int userId, double amount) throws SQLException {
        // 每充值10元+1经验
        int experience = (int) (amount / 10);

        // 更新用户等级
        UserLevel userLevel = levelDAO.getUserLevel(userId);
        userLevel.setExperience(userLevel.getExperience() + experience);

        // 检查等级是否需要更新
        updateUserLevel(userLevel);

        levelDAO.updateUserLevel(userLevel);
    }

    private void updateUserLevel(UserLevel userLevel) throws SQLException {
        Level level = levelDAO.getLevelByExperience(userLevel.getExperience());
        if (level != null && level.getId() != userLevel.getLevelId()) {
            userLevel.setLevelId(level.getId());
            System.out.println("恭喜您升级到 " + level.getName() + " 等级！");
        }
    }

    private void checkConsecutiveLoginAchievements(int userId, int consecutiveDays) throws SQLException {
        List<UserAchievement> achievements = levelDAO.getUserAchievements(userId);
        for (UserAchievement achievement : achievements) {
            if (achievement.getAchievementType().equals("consecutive_logins") && consecutiveDays >= 7 && !achievement.isCompleted()) {
                achievement.setCurrentValue(7);
                achievement.setCompleted(true);
                achievement.setCompletedDate(new Date());
                levelDAO.updateUserAchievement(achievement);
                UserLevel userLevel = levelDAO.getUserLevel(userId);
                userLevel.setExperience(userLevel.getExperience() + 20); // 连续登录7天+20经验
                levelDAO.updateUserLevel(userLevel);
                System.out.println("恭喜您完成连续登录7天成就，获得20经验！");
            } else if (achievement.getAchievementType().equals("consecutive_logins_30") && consecutiveDays >= 30 && !achievement.isCompleted()) {
                achievement.setCurrentValue(30);
                achievement.setCompleted(true);
                achievement.setCompletedDate(new Date());
                levelDAO.updateUserAchievement(achievement);
                UserLevel userLevel = levelDAO.getUserLevel(userId);
                userLevel.setExperience(userLevel.getExperience() + 50); // 连续登录30天+50经验
                levelDAO.updateUserLevel(userLevel);
                System.out.println("恭喜您完成连续登录30天成就，获得50经验！");
            }
        }
    }

    private void checkRecordAchievements(int userId, int totalRecords) throws SQLException {
        List<UserAchievement> achievements = levelDAO.getUserAchievements(userId);
        for (UserAchievement achievement : achievements) {
            if (achievement.getAchievementType().equals("total_records_50") && totalRecords >= 50 && !achievement.isCompleted()) {
                achievement.setCurrentValue(50);
                achievement.setCompleted(true);
                achievement.setCompletedDate(new Date());
                levelDAO.updateUserAchievement(achievement);
                UserLevel userLevel = levelDAO.getUserLevel(userId);
                userLevel.setExperience(userLevel.getExperience() + 30); // 累计记账50次+30经验
                levelDAO.updateUserLevel(userLevel);
                System.out.println("恭喜您完成累计记账50次成就，获得30经验！");
            } else if (achievement.getAchievementType().equals("total_records_100") && totalRecords >= 100 && !achievement.isCompleted()) {
                achievement.setCurrentValue(100);
                achievement.setCompleted(true);
                achievement.setCompletedDate(new Date());
                levelDAO.updateUserAchievement(achievement);
                UserLevel userLevel = levelDAO.getUserLevel(userId);
                userLevel.setExperience(userLevel.getExperience() + 50); // 累计记账100次+50经验
                levelDAO.updateUserLevel(userLevel);
                System.out.println("恭喜您完成累计记账100次成就，获得50经验！");
            }
        }
    }

    public UserLevel getUserLevel(int userId) throws SQLException {
        return levelDAO.getUserLevel(userId);
    }

    public List<LevelPrivilege> getUserPrivileges(int userId) throws SQLException {
        UserLevel userLevel = levelDAO.getUserLevel(userId);
        if (userLevel != null) {
            return levelDAO.getLevelPrivileges(userLevel.getLevelId());
        }
        return null;
    }

    public double getFinancialAnalysisDiscount(int userId) throws SQLException {
        List<LevelPrivilege> privileges = getUserPrivileges(userId);
        if (privileges != null) {
            for (LevelPrivilege privilege : privileges) {
                if (privilege.getPrivilegeType().equals("financial_analysis_discount")) {
                    return Double.parseDouble(privilege.getPrivilegeValue()) / 100.0;
                }
            }
        }
        return 1.0; // 默认无折扣
    }

    public int getFreeAnalysisCount(int userId) throws SQLException {
        List<LevelPrivilege> privileges = getUserPrivileges(userId);
        if (privileges != null) {
            for (LevelPrivilege privilege : privileges) {
                if (privilege.getPrivilegeType().equals("free_analysis_count")) {
                    return Integer.parseInt(privilege.getPrivilegeValue());
                }
            }
        }
        return 0; // 默认无免费分析次数
    }
}