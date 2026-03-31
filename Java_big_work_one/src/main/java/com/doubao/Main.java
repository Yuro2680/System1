package com.doubao;

import com.doubao.dal.LedgerDAO;
import com.doubao.dal.UserDAO;
import com.doubao.dal.BudgetDAO;
import com.doubao.dal.AccountDAO;
import com.doubao.dal.DBUtils;
import com.doubao.model.LedgerRecord;
import com.doubao.model.User;
import com.doubao.model.Budget;
import com.doubao.model.Account;
import com.doubao.service.AIService;
import com.doubao.service.AuthService;
import com.doubao.service.LevelService;
import java.sql.Connection;
import java.sql.Statement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.ArrayList;
import java.util.Date;
import com.doubao.model.Category;

public class Main {
    private static AuthService authService = new AuthService();
    private static AIService aiService = new AIService();
    private static LedgerDAO ledgerDAO = new LedgerDAO();
    private static UserDAO userDAO = new UserDAO();
    private static BudgetDAO budgetDAO = new BudgetDAO();
    private static AccountDAO accountDAO = new AccountDAO();
    private static LevelService levelService = new LevelService();
    private static User currentUser = null;
    private static int currentOperationUserId = -1;

    public static void main(String[] args) {
        // 设置控制台字符编码为UTF-8
        try {
            System.setOut(new java.io.PrintStream(System.out, true, "UTF-8"));
        } catch (java.io.UnsupportedEncodingException e) {
            e.printStackTrace();
        }
        Scanner scanner = new Scanner(System.in);

        try {
            // 登录注册流程
            while (currentUser == null) {
                System.out.println("欢迎使用 AI 智能记账助手！");
                System.out.println("请选择身份：");
                System.out.println("1. 普通用户");
                System.out.println("2. 管理员");
                System.out.println("请输入身份编号：");
                
                String roleChoice = scanner.nextLine();
                
                if ("1".equals(roleChoice)) {
                    // 普通用户登录注册
                    System.out.println("\n请选择操作：");
                    System.out.println("1. 登录");
                    System.out.println("2. 注册");
                    System.out.println("请选择操作编号：");

                    String choice = scanner.nextLine();

                    switch (choice) {
                        case "1":
                            login(scanner, "user");
                            break;
                        case "2":
                            register(scanner, "user");
                            break;
                        default:
                            System.out.println("无效选择，请重新输入！");
                    }
                } else if ("2".equals(roleChoice)) {
                    // 管理员登录
                    adminLogin(scanner);
                } else {
                    System.out.println("无效选择，请重新输入！");
                }
            }

            // 主功能菜单
        System.out.println("\n登录成功！欢迎您，" + currentUser.getUsername() + "！");
        // 管理员操作循环
        while (currentUser.isAdmin()) {
            System.out.println("您拥有管理员权限");
            // 管理员选择用户
            if (!selectUserForAdmin(scanner)) {
                System.out.println("退出系统");
                return;
            }
            // 管理员选择操作方式
            System.out.println("\n请选择账户操作方式：");
            System.out.println("1. 查看账户");
            System.out.println("2. 冻结账户");
            System.out.println("3. 解冻账户");
            System.out.println("4. 返回上一级");
            System.out.print("请输入: ");
            String adminChoice = scanner.nextLine();
            
            if ("2".equals(adminChoice)) {
                // 冻结账户
                try {
                    userDAO.updateFrozenStatus(currentOperationUserId, true);
                    System.out.println("账户已冻结");
                    // 继续循环，返回选择用户界面
                    continue;
                } catch (SQLException e) {
                    System.out.println("冻结账户失败: " + e.getMessage());
                    // 继续循环，返回选择用户界面
                    continue;
                }
            } else if ("3".equals(adminChoice)) {
                // 解冻账户
                try {
                    userDAO.updateFrozenStatus(currentOperationUserId, false);
                    System.out.println("账户已解冻");
                    // 继续循环，返回选择用户界面
                    continue;
                } catch (SQLException e) {
                    System.out.println("解冻账户失败: " + e.getMessage());
                    // 继续循环，返回选择用户界面
                    continue;
                }
            } else if ("4".equals(adminChoice)) {
                // 返回上一级，继续循环
                continue;
            } else if (!"1".equals(adminChoice)) {
                System.out.println("无效选择，请重新输入");
                // 继续循环，返回选择用户界面
                continue;
            }
            
            // 选择1. 查看账户，执行查看操作
            // 检查账户是否被冻结
            try {
                User user = userDAO.getUserById(currentOperationUserId);
                if (user != null && user.isFrozen()) {
                    System.out.println("该账户已冻结，无法进行操作");
                    // 继续循环，返回选择用户界面
                    continue;
                }
            } catch (SQLException e) {
                System.out.println("检查账户状态失败: " + e.getMessage());
                // 继续循环，返回选择用户界面
                continue;
            }
            
            // 处理用户登录，更新等级系统
            try {
                levelService.handleUserLogin(currentOperationUserId);
            } catch (SQLException e) {
                System.out.println("等级系统处理失败: " + e.getMessage());
            }
            
            // 检查并创建账户（如果需要）
            try {
                List<Account> accounts = accountDAO.getAccountsByUserId(currentOperationUserId);
                if (accounts.isEmpty()) {
                    System.out.println("\n该用户还没有账户");
                }
            } catch (SQLException e) {
                System.out.println("账户检查失败: " + e.getMessage());
            }
            
            // 管理员查看账户的操作循环
            boolean adminViewing = true;
            while (adminViewing) {
                // 显示主菜单
                System.out.println("\n请选择操作：");
                System.out.println("1. 分析");
                System.out.println("3. 财务分析与建议");
                System.out.println("5. 查看VIP余额");
                System.out.println("6. 查看等级信息");
                System.out.println("7. 返回");
                System.out.print("请输入: ");
                String menuChoice = scanner.nextLine();

                if ("7".equals(menuChoice)) {
                    // 管理员返回选择用户界面
                    adminViewing = false;
                } else if ("3".equals(menuChoice)) {
                    // 处理财务分析与建议
                    try {
                        // 检查是否为VIP用户（账户余额大于等于10元）
                        List<Account> accounts = accountDAO.getAccountsByUserId(currentOperationUserId);
                        if (accounts.isEmpty()) {
                            System.out.println("该用户还没有账户，无法使用财务分析与建议功能");
                            continue;
                        }
                        Account account = accounts.get(0);
                        if (account.getBalance() < 10) {
                            System.out.println("该用户不是VIP用户或VIP已过期，无法使用财务分析与建议功能");
                            continue;
                        }
                        
                        // 检查等级特权
                        double discount = levelService.getFinancialAnalysisDiscount(currentOperationUserId);
                        int freeCount = levelService.getFreeAnalysisCount(currentOperationUserId);
                        
                        double cost = 10.0;
                        if (freeCount > 0) {
                            // 使用免费分析次数
                            System.out.println("使用免费分析次数，本次不扣款");
                        } else {
                            // 应用折扣
                            cost = 10.0 * discount;
                            accountDAO.updateBalance(account.getId(), -cost);
                            System.out.println("VIP用户使用财务分析与建议功能，扣款" + cost + "元，剩余余额: " + (account.getBalance() - cost));
                        }
                        
                        // 处理财务分析，更新等级系统
                        levelService.handleFinancialAnalysis(currentOperationUserId);
                        
                        // 执行财务分析
                        String analysisResult = aiService.financialAnalysis(currentOperationUserId);
                        System.out.println("\n财务分析与建议：");
                        System.out.println(analysisResult);
                    } catch (Exception e) {
                        System.out.println("财务分析失败: " + e.getMessage());
                    }
                } else if ("5".equals(menuChoice)) {
                    // 查看VIP余额
                    try {
                        List<Account> accounts = accountDAO.getAccountsByUserId(currentOperationUserId);
                        if (!accounts.isEmpty()) {
                            Account account = accounts.get(0);
                            double balance = account.getBalance();
                            System.out.println("\n该用户的VIP余额：" + balance);
                            if (balance >= 10) {
                                System.out.println("该用户是VIP用户，可使用财务分析与建议功能");
                                System.out.println("剩余可使用次数：" + (int)(balance / 10));
                            } else {
                                System.out.println("该用户不是VIP用户或VIP已过期");
                            }
                        } else {
                            System.out.println("该用户还没有账户");
                        }
                    } catch (SQLException e) {
                        System.out.println("查询余额失败: " + e.getMessage());
                    }
                } else if ("6".equals(menuChoice)) {
                    // 查看等级信息
                    try {
                        com.doubao.model.UserLevel userLevel = levelService.getUserLevel(currentOperationUserId);
                        if (userLevel != null) {
                            // 获取等级名称和信息
                            String levelName = "";
                            int nextLevelExp = 0;
                            try {
                                com.doubao.dal.LevelDAO levelDAO = new com.doubao.dal.LevelDAO();
                                com.doubao.model.Level level = levelDAO.getLevelByExperience(userLevel.getExperience());
                                if (level != null) {
                                    levelName = level.getName();
                                    // 计算距离下一等级的经验
                                    if (level.getMaxExperience() != null) {
                                        nextLevelExp = level.getMaxExperience() + 1;
                                    }
                                }
                            } catch (SQLException e) {
                                levelName = "Lv." + userLevel.getLevelId();
                            }
                            
                            System.out.println("\n==================================");
                            System.out.println("           等级信息");
                            System.out.println("==================================");
                            System.out.println("当前等级：" + levelName);
                            System.out.println("当前经验：" + userLevel.getExperience());
                            if (nextLevelExp > 0) {
                                System.out.println("距离下一等级还需：" + (nextLevelExp - userLevel.getExperience()) + "经验");
                            } else {
                                System.out.println("该用户已达到最高等级！");
                            }
                            System.out.println("连续登录天数：" + userLevel.getConsecutiveDays());
                            System.out.println("总登录次数：" + userLevel.getTotalLogins());
                            System.out.println("总记账次数：" + userLevel.getTotalRecords());
                            
                            // 查看等级特权
                            java.util.List<com.doubao.model.LevelPrivilege> privileges = levelService.getUserPrivileges(currentOperationUserId);
                            if (privileges != null && !privileges.isEmpty()) {
                                System.out.println("\n==================================");
                                System.out.println("           等级特权");
                                System.out.println("==================================");
                                for (com.doubao.model.LevelPrivilege privilege : privileges) {
                                    System.out.println(privilege.getDescription());
                                }
                            }
                            
                            // 查看成就进度
                            try {
                                com.doubao.dal.LevelDAO levelDAO = new com.doubao.dal.LevelDAO();
                                java.util.List<com.doubao.model.UserAchievement> achievements = levelDAO.getUserAchievements(currentOperationUserId);
                                if (achievements != null && !achievements.isEmpty()) {
                                    System.out.println("\n==================================");
                                    System.out.println("           成就进度");
                                    System.out.println("==================================");
                                    for (com.doubao.model.UserAchievement achievement : achievements) {
                                        String achievementName = "";
                                        switch (achievement.getAchievementType()) {
                                            case "consecutive_logins":
                                                achievementName = "连续登录7天";
                                                break;
                                            case "consecutive_logins_30":
                                                achievementName = "连续登录30天";
                                                break;
                                            case "total_records_50":
                                                achievementName = "累计记账50次";
                                                break;
                                            case "total_records_100":
                                                achievementName = "累计记账100次";
                                                break;
                                            default:
                                                achievementName = achievement.getAchievementType();
                                        }
                                        System.out.println(achievementName + ": " + achievement.getCurrentValue() + "/" + achievement.getTargetValue() + (achievement.isCompleted() ? " (已完成)" : " (进行中)"));
                                    }
                                }
                            } catch (SQLException e) {
                                // 成就查询失败，不影响其他信息显示
                            }
                            System.out.println("==================================");
                        } else {
                            System.out.println("该用户还没有等级信息");
                        }
                    } catch (SQLException e) {
                        System.out.println("查询等级信息失败: " + e.getMessage());
                    }
                } else if ("1".equals(menuChoice)) {
                    // 处理分析
                    System.out.println("\n请输入查询请求（例如：本月餐饮支出是多少）");
                    System.out.print("请输入: ");
                    String userInput = scanner.nextLine();

                    try {
                        // 检查是否为查询请求
                        if (aiService.isQuery(userInput)) {
                            // 处理查询请求
                            String result = aiService.analyzeData(userInput, currentOperationUserId, currentUser.isAdmin());
                            System.out.println("分析结果: ");
                            System.out.println(result);
                            
                            // 检查是否需要分页显示
                            if (userInput.contains("列出来") || userInput.contains("详细") || userInput.contains("明细")) {
                                // 提取分类信息
                                String category = "";
                                try {
                                    // 使用SQL查询来识别用户输入中提到的分类
                                    Connection conn = DBUtils.getConnection();
                                    Statement stmt = conn.createStatement();
                                    
                                    // 查询所有分类
                                    String categoriesSql = "SELECT name FROM categories";
                                    ResultSet rs = stmt.executeQuery(categoriesSql);
                                    
                                    // 遍历分类，检查用户输入是否包含分类名称
                                    while (rs.next()) {
                                        String categoryName = rs.getString("name");
                                        if (userInput.contains(categoryName)) {
                                            category = categoryName;
                                            break;
                                        }
                                    }
                                    rs.close();
                                    stmt.close();
                                    conn.close();
                                } catch (SQLException e) {
                                    System.out.println("查询分类失败: " + e.getMessage());
                                }
                                
                                if (!category.isEmpty()) {
                                    // 实现分页功能
                                    int page = 1;
                                    int pageSize = 5;
                                    boolean hasMore = true;
                                    
                                    while (hasMore) {
                                        try {
                                            // 获取总记录数
                                            int totalCount = aiService.getCategoryDetailsCount(currentOperationUserId, category);
                                            // 获取当前页数据
                                            List<Map<String, Object>> details = aiService.getCategoryDetails(currentOperationUserId, category, page, pageSize);
                                            
                                            System.out.println("\n第 " + page + " 页，共 " + (totalCount + pageSize - 1) / pageSize + " 页");
                                            System.out.println("\n" + category + "分类详细记录：");
                                            System.out.println("+------+------------+------------------+----------------+");
                                            System.out.println("| 序号 | 金额       | 子分类          | 日期           |");
                                            System.out.println("+------+------------+------------------+----------------+");
                                            
                                            if (details.isEmpty()) {
                                                System.out.println("|      | 无记录     |                  |                |");
                                            } else {
                                                for (int i = 0; i < details.size(); i++) {
                                                    Map<String, Object> record = details.get(i);
                                                    double amount = (double) record.get("amount");
                                                    String subcategory = record.get("subcategory") != null ? (String) record.get("subcategory") : "未分类";
                                                    String date = record.get("date") != null ? record.get("date").toString() : "";
                                                    
                                                    System.out.printf("| %4d | %10.2f | %16s | %14s |\n", 
                                                        (page - 1) * pageSize + i + 1, amount, subcategory, date);
                                                }
                                            }
                                            System.out.println("+------+------------+------------------+----------------+");
                                            
                                            System.out.println("\n请选择操作：");
                                            System.out.println("1. 查看下一页");
                                            System.out.println("2. 查看上一页");
                                            System.out.println("3. 退出查看");
                                            System.out.print("请输入: ");
                                            String pageChoice = scanner.nextLine();
                                            
                                            if ("1".equals(pageChoice)) {
                                                if (page * pageSize < totalCount) {
                                                    page++;
                                                } else {
                                                    System.out.println("已经是最后一页");
                                                }
                                            } else if ("2".equals(pageChoice)) {
                                                if (page > 1) {
                                                    page--;
                                                } else {
                                                    System.out.println("已经是第一页");
                                                }
                                            } else if ("3".equals(pageChoice)) {
                                                hasMore = false;
                                            } else {
                                                System.out.println("无效选择，请重新输入！");
                                            }
                                        } catch (Exception e) {
                                            System.out.println("获取详细记录失败: " + e.getMessage());
                                            hasMore = false;
                                        }
                                    }
                                }
                            }
                        } else {
                            // 管理员不能进行记账操作
                            System.out.println("管理员只能进行查询操作，不能修改用户数据");
                        }
                    } catch (Exception e) {
                        System.out.println("操作失败: " + e.getMessage());
                        System.out.println("请重试或输入其他内容");
                    }
                } else {
                    System.out.println("无效选择，请重新输入！");
                }
            }
        }
        
        // 处理用户登录，更新等级系统
        try {
            levelService.handleUserLogin(currentOperationUserId);
        } catch (SQLException e) {
            System.out.println("等级系统处理失败: " + e.getMessage());
        }

        // 检查并创建账户（如果需要）
        try {
            List<Account> accounts = accountDAO.getAccountsByUserId(currentOperationUserId);
            if (accounts.isEmpty()) {
                System.out.println("\n您还没有账户，需要创建账户并进行充值");
                System.out.println("1. 现在充值");
                System.out.println("2. 后续充值");
                System.out.print("请选择: ");
                String choice = scanner.nextLine();
                
                double balance = 0.0;
                if ("1".equals(choice)) {
                    System.out.print("请输入充值金额: ");
                    try {
                        balance = Double.parseDouble(scanner.nextLine());
                        if (balance < 0) {
                            System.out.println("充值金额不能为负数，默认创建余额为0的账户");
                            balance = 0.0;
                        }
                    } catch (NumberFormatException e) {
                        System.out.println("输入格式错误，默认创建余额为0的账户");
                        balance = 0.0;
                    }
                }
                
                // 创建账户
                Account account = new Account(currentOperationUserId, balance);
                accountDAO.saveAccount(account);
                System.out.println("账户创建成功！余额: " + balance);
            }
        } catch (SQLException e) {
            System.out.println("账户创建失败: " + e.getMessage());
        }

        while (true) {
            // 显示主菜单
            System.out.println("\n请选择操作：");
            // 普通用户菜单
            System.out.println("1. 记账或分析");
            System.out.println("2. 充值");
            System.out.println("3. 财务分析与建议(VIP)");
            System.out.println("4. 设置预算");
            System.out.println("5. 查看VIP余额");
            System.out.println("6. 查看等级信息");
            System.out.println("7. 退出");
            System.out.print("请输入: ");
            String menuChoice = scanner.nextLine();

            if ("7".equals(menuChoice)) {
                System.out.println("记账助手已退出，再见！");
                break;
            } else if ("2".equals(menuChoice)) {
                // 处理充值
                try {
                    List<Account> accounts = accountDAO.getAccountsByUserId(currentOperationUserId);
                    if (!accounts.isEmpty()) {
                        Account account = accounts.get(0);
                        System.out.println("当前余额: " + account.getBalance());
                        System.out.print("请输入充值金额: ");
                        try {
                            double rechargeAmount = Double.parseDouble(scanner.nextLine());
                            if (rechargeAmount < 0) {
                                System.out.println("充值金额不能为负数");
                                continue;
                            }
                            accountDAO.updateBalance(account.getId(), rechargeAmount);
                            System.out.println("充值成功！新余额: " + (account.getBalance() + rechargeAmount));
                            
                            // 处理充值，更新等级系统
                            try {
                                levelService.handleRecharge(currentOperationUserId, rechargeAmount);
                            } catch (SQLException e) {
                                System.out.println("等级系统处理失败: " + e.getMessage());
                            }
                        } catch (NumberFormatException e) {
                            System.out.println("输入格式错误");
                        }
                    } else {
                        System.out.println("您还没有账户");
                    }
                } catch (SQLException e) {
                    System.out.println("充值失败: " + e.getMessage());
                }
            } else if ("1".equals(menuChoice)) {
                // 处理记账或查询
                // 普通用户处理
                System.out.println("\n请输入记账信息（例如：吃午饭花了20）或查询请求（例如：本月餐饮支出是多少）");
                System.out.print("请输入: ");
                String userInput = scanner.nextLine();

                try {
                    if (aiService.isQuery(userInput)) {
                        // 处理查询请求
                        String result = aiService.analyzeData(userInput, currentOperationUserId, currentUser.isAdmin());
                        System.out.println("分析结果: ");
                        System.out.println(result);
                        
                        // 检查是否需要分页显示
                        if (userInput.contains("列出来") || userInput.contains("详细") || userInput.contains("明细")) {
                            // 提取分类信息
                            String category = "";
                            try {
                                // 使用SQL查询来识别用户输入中提到的分类
                                Connection conn = DBUtils.getConnection();
                                Statement stmt = conn.createStatement();
                                
                                // 查询所有分类
                                String categoriesSql = "SELECT name FROM categories";
                                ResultSet rs = stmt.executeQuery(categoriesSql);
                                
                                // 遍历分类，检查用户输入是否包含分类名称
                                while (rs.next()) {
                                    String categoryName = rs.getString("name");
                                    if (userInput.contains(categoryName)) {
                                        category = categoryName;
                                        break;
                                    }
                                }
                                rs.close();
                                stmt.close();
                                conn.close();
                            } catch (SQLException e) {
                                System.out.println("查询分类失败: " + e.getMessage());
                            }
                            
                            if (!category.isEmpty()) {
                                // 实现分页功能
                                int page = 1;
                                int pageSize = 5;
                                boolean hasMore = true;
                                
                                while (hasMore) {
                                    try {
                                        // 获取总记录数
                                        int totalCount = aiService.getCategoryDetailsCount(currentOperationUserId, category);
                                        // 获取当前页数据
                                        List<Map<String, Object>> details = aiService.getCategoryDetails(currentOperationUserId, category, page, pageSize);
                                        
                                        System.out.println("\n第 " + page + " 页，共 " + (totalCount + pageSize - 1) / pageSize + " 页");
                                        System.out.println("\n" + category + "分类详细记录：");
                                        System.out.println("+------+------------+------------------+----------------+");
                                        System.out.println("| 序号 | 金额       | 子分类          | 日期           |");
                                        System.out.println("+------+------------+------------------+----------------+");
                                        
                                        if (details.isEmpty()) {
                                            System.out.println("|      | 无记录     |                  |                |");
                                        } else {
                                            for (int i = 0; i < details.size(); i++) {
                                                Map<String, Object> record = details.get(i);
                                                double amount = (double) record.get("amount");
                                                String subcategory = record.get("subcategory") != null ? (String) record.get("subcategory") : "未分类";
                                                String date = record.get("date") != null ? record.get("date").toString() : "";
                                                
                                                System.out.printf("| %4d | %10.2f | %16s | %14s |\n", 
                                                    (page - 1) * pageSize + i + 1, amount, subcategory, date);
                                            }
                                        }
                                        System.out.println("+------+------------+------------------+----------------+");
                                        
                                        System.out.println("\n请选择操作：");
                                        System.out.println("1. 查看下一页");
                                        System.out.println("2. 查看上一页");
                                        System.out.println("3. 退出查看");
                                        System.out.print("请输入: ");
                                        String pageChoice = scanner.nextLine();
                                        
                                        if ("1".equals(pageChoice)) {
                                            if (page * pageSize < totalCount) {
                                                page++;
                                            } else {
                                                System.out.println("已经是最后一页");
                                            }
                                        } else if ("2".equals(pageChoice)) {
                                            if (page > 1) {
                                                page--;
                                            } else {
                                                System.out.println("已经是第一页");
                                            }
                                        } else if ("3".equals(pageChoice)) {
                                            hasMore = false;
                                        } else {
                                            System.out.println("无效选择，请重新输入！");
                                        }
                                    } catch (Exception e) {
                                        System.out.println("获取详细记录失败: " + e.getMessage());
                                        hasMore = false;
                                    }
                                }
                            }
                        }
                    } else {
                        // 处理记账请求
                        List<LedgerRecord> records = aiService.parseInput(userInput, currentOperationUserId);
                        for (LedgerRecord record : records) {
                            ledgerDAO.saveRecord(record);
                        }
                        System.out.println("记账成功！");
                        
                        // 处理记账，更新等级系统
                        try {
                            levelService.handleUserRecord(currentOperationUserId);
                        } catch (SQLException e) {
                            System.out.println("等级系统处理失败: " + e.getMessage());
                        }
                    }
                } catch (Exception e) {
                    System.out.println("操作失败: " + e.getMessage());
                    System.out.println("请重试或输入其他内容");
                }
            } else if ("3".equals(menuChoice)) {
                // 处理财务分析与建议
                try {
                    // 检查是否为VIP用户（账户余额大于等于10元）
                    List<Account> accounts = accountDAO.getAccountsByUserId(currentOperationUserId);
                    if (accounts.isEmpty()) {
                        System.out.println("您还没有账户，无法使用财务分析与建议功能");
                        continue;
                    }
                    Account account = accounts.get(0);
                    if (account.getBalance() < 10) {
                        System.out.println("您不是VIP用户或VIP已过期，无法使用财务分析与建议功能,请先充值以获取VIP权限");
                        continue;
                    }
                    
                    // 检查等级特权
                    double discount = levelService.getFinancialAnalysisDiscount(currentOperationUserId);
                    int freeCount = levelService.getFreeAnalysisCount(currentOperationUserId);
                    
                    double cost = 10.0;
                    if (freeCount > 0) {
                        // 使用免费分析次数
                        System.out.println("使用免费分析次数，本次不扣款");
                    } else {
                        // 应用折扣
                        cost = 10.0 * discount;
                        accountDAO.updateBalance(account.getId(), -cost);
                        System.out.println("VIP用户使用财务分析与建议功能，扣款" + cost + "元，剩余余额: " + (account.getBalance() - cost));
                    }
                    
                    // 处理财务分析，更新等级系统
                    levelService.handleFinancialAnalysis(currentOperationUserId);
                    
                    // 执行财务分析
                    String analysisResult = aiService.financialAnalysis(currentOperationUserId);
                    System.out.println("\n财务分析与建议：");
                    System.out.println(analysisResult);
                } catch (Exception e) {
                    System.out.println("财务分析失败: " + e.getMessage());
                }
            } else if ("4".equals(menuChoice)) {
                // 处理预算设置
                try {
                    System.out.println("\n预算设置");
                    System.out.println("1. 总预算");
                    System.out.println("2. 分类预算");
                    System.out.print("请选择预算类型: ");
                    String budgetTypeChoice = scanner.nextLine();
                    
                    if ("1".equals(budgetTypeChoice)) {
                        // 总预算
                        System.out.print("请输入预算金额: ");
                        double amount = Double.parseDouble(scanner.nextLine());
                        
                        System.out.println("预算周期：");
                        System.out.println("1. 本月");
                        System.out.println("2. 本季度");
                        System.out.println("3. 本年");
                        System.out.print("请选择: ");
                        String periodChoice = scanner.nextLine();
                        
                        Date startDate = new Date();
                        Date endDate = new Date();
                        String budgetType = "monthly";
                        
                        if ("1".equals(periodChoice)) {
                            // 本月
                            java.util.Calendar cal = java.util.Calendar.getInstance();
                            cal.set(java.util.Calendar.DAY_OF_MONTH, 1);
                            startDate = cal.getTime();
                            cal.set(java.util.Calendar.DAY_OF_MONTH, cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH));
                            endDate = cal.getTime();
                            budgetType = "monthly";
                        } else if ("2".equals(periodChoice)) {
                            // 本季度
                            java.util.Calendar cal = java.util.Calendar.getInstance();
                            int quarter = (cal.get(java.util.Calendar.MONTH) / 3) * 3;
                            cal.set(java.util.Calendar.MONTH, quarter);
                            cal.set(java.util.Calendar.DAY_OF_MONTH, 1);
                            startDate = cal.getTime();
                            cal.set(java.util.Calendar.MONTH, quarter + 2);
                            cal.set(java.util.Calendar.DAY_OF_MONTH, cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH));
                            endDate = cal.getTime();
                            budgetType = "quarterly";
                        } else if ("3".equals(periodChoice)) {
                            // 本年
                            java.util.Calendar cal = java.util.Calendar.getInstance();
                            cal.set(java.util.Calendar.MONTH, 0);
                            cal.set(java.util.Calendar.DAY_OF_MONTH, 1);
                            startDate = cal.getTime();
                            cal.set(java.util.Calendar.MONTH, 11);
                            cal.set(java.util.Calendar.DAY_OF_MONTH, 31);
                            endDate = cal.getTime();
                            budgetType = "yearly";
                        }
                        
                        // 创建总预算
                        Budget budget = new Budget(currentOperationUserId, null, null, amount, startDate, endDate);
                        budget.setBudgetType(budgetType);
                        budgetDAO.saveBudget(budget);
                        System.out.println("总预算设置成功！");
                        
                        // 处理预算设置，更新等级系统
                        try {
                            levelService.handleUserBudget(currentOperationUserId);
                        } catch (SQLException e) {
                            System.out.println("等级系统处理失败: " + e.getMessage());
                        }
                    } else if ("2".equals(budgetTypeChoice)) {
                        // 分类预算
                        // 获取所有分类
                        Connection conn = DBUtils.getConnection();
                        Statement stmt = conn.createStatement();
                        String categoriesSql = "SELECT id, name FROM categories WHERE type = 'expense'";
                        ResultSet rs = stmt.executeQuery(categoriesSql);
                        
                        List<Category> categories = new ArrayList<>();
                        int index = 1;
                        System.out.println("\n请选择分类：");
                        while (rs.next()) {
                            Category category = new Category();
                            category.setId(rs.getInt("id"));
                            category.setName(rs.getString("name"));
                            categories.add(category);
                            System.out.println(index + ". " + category.getName());
                            index++;
                        }
                        rs.close();
                        stmt.close();
                        conn.close();
                        
                        System.out.print("请输入分类编号: ");
                        int categoryIndex = Integer.parseInt(scanner.nextLine()) - 1;
                        if (categoryIndex >= 0 && categoryIndex < categories.size()) {
                            Category selectedCategory = categories.get(categoryIndex);
                            
                            System.out.print("请输入预算金额: ");
                            double amount = Double.parseDouble(scanner.nextLine());
                            
                            System.out.println("预算周期：");
                            System.out.println("1. 本月");
                            System.out.println("2. 本季度");
                            System.out.println("3. 本年");
                            System.out.print("请选择: ");
                            String periodChoice = scanner.nextLine();
                            
                            Date startDate = new Date();
                            Date endDate = new Date();
                            String budgetType = "monthly";
                            
                            if ("1".equals(periodChoice)) {
                                // 本月
                                java.util.Calendar cal = java.util.Calendar.getInstance();
                                cal.set(java.util.Calendar.DAY_OF_MONTH, 1);
                                startDate = cal.getTime();
                                cal.set(java.util.Calendar.DAY_OF_MONTH, cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH));
                                endDate = cal.getTime();
                                budgetType = "monthly";
                            } else if ("2".equals(periodChoice)) {
                                // 本季度
                                java.util.Calendar cal = java.util.Calendar.getInstance();
                                int quarter = (cal.get(java.util.Calendar.MONTH) / 3) * 3;
                                cal.set(java.util.Calendar.MONTH, quarter);
                                cal.set(java.util.Calendar.DAY_OF_MONTH, 1);
                                startDate = cal.getTime();
                                cal.set(java.util.Calendar.MONTH, quarter + 2);
                                cal.set(java.util.Calendar.DAY_OF_MONTH, cal.getActualMaximum(java.util.Calendar.DAY_OF_MONTH));
                                endDate = cal.getTime();
                                budgetType = "quarterly";
                            } else if ("3".equals(periodChoice)) {
                                // 本年
                                java.util.Calendar cal = java.util.Calendar.getInstance();
                                cal.set(java.util.Calendar.MONTH, 0);
                                cal.set(java.util.Calendar.DAY_OF_MONTH, 1);
                                startDate = cal.getTime();
                                cal.set(java.util.Calendar.MONTH, 11);
                                cal.set(java.util.Calendar.DAY_OF_MONTH, 31);
                                endDate = cal.getTime();
                                budgetType = "yearly";
                            }
                            
                            // 创建分类预算
                            Budget budget = new Budget(currentOperationUserId, selectedCategory.getId(), null, amount, startDate, endDate);
                            budget.setBudgetType(budgetType);
                            budgetDAO.saveBudget(budget);
                            System.out.println("分类预算设置成功！");
                            
                            // 处理预算设置，更新等级系统
                            try {
                                levelService.handleUserBudget(currentOperationUserId);
                            } catch (SQLException e) {
                                System.out.println("等级系统处理失败: " + e.getMessage());
                            }
                        } else {
                            System.out.println("无效的分类编号");
                        }
                    } else {
                        System.out.println("无效的选择");
                    }
                } catch (Exception e) {
                    System.out.println("预算设置失败: " + e.getMessage());
                }
            } else if ("5".equals(menuChoice)) {
                // 查看VIP余额
                try {
                    List<Account> accounts = accountDAO.getAccountsByUserId(currentOperationUserId);
                    if (!accounts.isEmpty()) {
                        Account account = accounts.get(0);
                        double balance = account.getBalance();
                        System.out.println("\n您的VIP余额：" + balance);
                        if (balance >= 10) {
                            System.out.println("您是VIP用户，可使用财务分析与建议功能");
                            System.out.println("剩余可使用次数：" + (int)(balance / 10));
                        } else {
                            System.out.println("您不是VIP用户或VIP已过期，请充值以获取VIP权限");
                        }
                    } else {
                        System.out.println("您还没有账户");
                    }
                } catch (SQLException e) {
                    System.out.println("查询余额失败: " + e.getMessage());
                }
            } else if ("6".equals(menuChoice)) {
                // 查看等级信息
                try {
                    com.doubao.model.UserLevel userLevel = levelService.getUserLevel(currentOperationUserId);
                    if (userLevel != null) {
                        // 获取等级名称和信息
                        String levelName = "";
                        int nextLevelExp = 0;
                        try {
                            com.doubao.dal.LevelDAO levelDAO = new com.doubao.dal.LevelDAO();
                            com.doubao.model.Level level = levelDAO.getLevelByExperience(userLevel.getExperience());
                            if (level != null) {
                                levelName = level.getName();
                                // 计算距离下一等级的经验
                                if (level.getMaxExperience() != null) {
                                    nextLevelExp = level.getMaxExperience() + 1;
                                }
                            }
                        } catch (SQLException e) {
                            levelName = "Lv." + userLevel.getLevelId();
                        }
                        
                        System.out.println("\n==================================");
                        System.out.println("           等级信息");
                        System.out.println("==================================");
                        System.out.println("当前等级：" + levelName);
                        System.out.println("当前经验：" + userLevel.getExperience());
                        if (nextLevelExp > 0) {
                            System.out.println("距离下一等级还需：" + (nextLevelExp - userLevel.getExperience()) + "经验");
                        } else {
                            System.out.println("您已达到最高等级！");
                        }
                        System.out.println("连续登录天数：" + userLevel.getConsecutiveDays());
                        System.out.println("总登录次数：" + userLevel.getTotalLogins());
                        System.out.println("总记账次数：" + userLevel.getTotalRecords());
                        
                        // 查看等级特权
                        java.util.List<com.doubao.model.LevelPrivilege> privileges = levelService.getUserPrivileges(currentOperationUserId);
                        if (privileges != null && !privileges.isEmpty()) {
                            System.out.println("\n==================================");
                            System.out.println("           等级特权");
                            System.out.println("==================================");
                            for (com.doubao.model.LevelPrivilege privilege : privileges) {
                                System.out.println(privilege.getDescription());
                            }
                        }
                        
                        // 查看成就进度
                        try {
                            com.doubao.dal.LevelDAO levelDAO = new com.doubao.dal.LevelDAO();
                            java.util.List<com.doubao.model.UserAchievement> achievements = levelDAO.getUserAchievements(currentOperationUserId);
                            if (achievements != null && !achievements.isEmpty()) {
                                System.out.println("\n==================================");
                                System.out.println("           成就进度");
                                System.out.println("==================================");
                                for (com.doubao.model.UserAchievement achievement : achievements) {
                                    String achievementName = "";
                                    switch (achievement.getAchievementType()) {
                                        case "consecutive_logins":
                                            achievementName = "连续登录7天";
                                            break;
                                        case "consecutive_logins_30":
                                            achievementName = "连续登录30天";
                                            break;
                                        case "total_records_50":
                                            achievementName = "累计记账50次";
                                            break;
                                        case "total_records_100":
                                            achievementName = "累计记账100次";
                                            break;
                                        default:
                                            achievementName = achievement.getAchievementType();
                                    }
                                    System.out.println(achievementName + ": " + achievement.getCurrentValue() + "/" + achievement.getTargetValue() + (achievement.isCompleted() ? " (已完成)" : " (进行中)"));
                                }
                            }
                        } catch (SQLException e) {
                            // 成就查询失败，不影响其他信息显示
                        }
                        System.out.println("==================================");
                    } else {
                        System.out.println("您还没有等级信息");
                    }
                } catch (SQLException e) {
                    System.out.println("查询等级信息失败: " + e.getMessage());
                }
            } else {
                System.out.println("无效选择，请重新输入！");
            }
        }
        } finally {
            scanner.close();
            aiService.shutdown();
        }
    }

    private static void login(Scanner scanner, String role) {
        System.out.print("请输入用户名: ");
        String username = scanner.nextLine();
        System.out.print("请输入密码: ");
        String password = scanner.nextLine();

        try {
            currentUser = authService.login(username, password);
            // 验证登录用户的角色是否与选择的角色匹配
            if (!currentUser.getRole().equals(role)) {
                System.out.println("登录失败: 角色不匹配！");
                currentUser = null;
                return;
            }
            // 设置当前操作用户ID
            currentOperationUserId = currentUser.getId();
            System.out.println("登录成功！");
        } catch (SQLException e) {
            System.out.println("登录失败: " + e.getMessage());
        }
    }

    private static void register(Scanner scanner, String role) {
        System.out.print("请输入用户名: ");
        String username = scanner.nextLine();
        System.out.print("请输入密码: ");
        String password = scanner.nextLine();
        System.out.print("请输入邮箱: ");
        String email = scanner.nextLine();

        // 询问是否充值
        System.out.println("\n是否需要充值VIP？");
        System.out.println("1. 是");
        System.out.println("2. 否");
        System.out.print("请选择: ");
        String choice = scanner.nextLine();
        
        double initialBalance = 0.0;
        if ("1".equals(choice)) {
            System.out.print("请输入充值金额: ");
            try {
                initialBalance = Double.parseDouble(scanner.nextLine());
                if (initialBalance < 0) {
                    System.out.println("充值金额不能为负数，默认充值0元");
                    initialBalance = 0.0;
                }
            } catch (NumberFormatException e) {
                System.out.println("输入格式错误，默认充值0元");
                initialBalance = 0.0;
            }
        }

        try {
            currentUser = authService.register(username, password, email, role, initialBalance);
            System.out.println("注册成功！初始余额: " + initialBalance);
        } catch (SQLException e) {
            System.out.println("注册失败: " + e.getMessage());
        }
    }

    private static void adminLogin(Scanner scanner) {
        System.out.print("请输入管理员用户名: ");
        String username = scanner.nextLine();
        System.out.print("请输入管理员密码: ");
        String password = scanner.nextLine();

        // 验证管理员账号密码
        if ("admin".equals(username) && "12345".equals(password)) {
            // 创建管理员用户对象
            currentUser = new User();
            currentUser.setUsername("admin");
            currentUser.setRole("admin");
            System.out.println("管理员登录成功！");
        } else {
            System.out.println("管理员账号或密码错误！");
        }
    }

    private static boolean selectUserForAdmin(Scanner scanner) {
        try {
            // 获取所有用户列表
            List<User> users = userDAO.getAllUsers();
            
            // 过滤掉管理员账户
            List<User> regularUsers = new ArrayList<>();
            for (User user : users) {
                if (!"admin".equals(user.getUsername())) {
                    regularUsers.add(user);
                }
            }
            
            if (regularUsers.isEmpty()) {
                System.out.println("系统中没有用户，请先注册用户！");
                return false;
            }
            
            System.out.println("\n请选择要操作的用户：");
            for (int i = 0; i < regularUsers.size(); i++) {
                User user = regularUsers.get(i);
                String frozenStatus = user.isFrozen() ? " [已冻结]" : "";
                System.out.println((i + 1) + ". " + user.getUsername() + " (ID: " + user.getId() + ")" + frozenStatus);
            }
            System.out.println((regularUsers.size() + 1) + ". 退出系统");
            
            System.out.print("请输入用户编号：");
            String choice = scanner.nextLine();
            
            try {
                int userIndex = Integer.parseInt(choice) - 1;
                if (userIndex >= 0 && userIndex < regularUsers.size()) {
                    User selectedUser = regularUsers.get(userIndex);
                    currentOperationUserId = selectedUser.getId();
                    System.out.println("已选择用户：" + selectedUser.getUsername());
                    return true;
                } else if (userIndex == regularUsers.size()) {
                    // 退出系统
                    return false;
                } else {
                    System.out.println("无效的用户编号！");
                    return false;
                }
            } catch (NumberFormatException e) {
                System.out.println("无效的输入！");
                return false;
            }
        } catch (SQLException e) {
            System.out.println("获取用户列表失败: " + e.getMessage());
            return false;
        }
    }
}
