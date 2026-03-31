package com.doubao.service;

import com.doubao.dal.DBUtils;
import com.doubao.dal.CategoryDAO;
import com.doubao.dal.AccountDAO;
import com.doubao.model.LedgerRecord;
import com.doubao.model.Category;
import com.doubao.model.Account;
import com.doubao.model.Budget;
import com.volcengine.ark.runtime.model.responses.content.InputContentItemText;
import com.volcengine.ark.runtime.model.responses.item.ItemEasyMessage;
import com.volcengine.ark.runtime.service.ArkService;
import com.volcengine.ark.runtime.model.responses.request.*;
import com.volcengine.ark.runtime.model.responses.response.ResponseObject;
import com.volcengine.ark.runtime.model.responses.constant.ResponsesConstants;
import com.volcengine.ark.runtime.model.responses.item.MessageContent;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Date;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
import java.sql.SQLException;

public class AIService {
    private ArkService arkService;
    private ObjectMapper objectMapper;
    private CategoryDAO categoryDAO;
    private AccountDAO accountDAO;
    private String modelId;

    public AIService() {
        // 从环境变量读取 API Key 和模型 ID
        String apiKey = System.getenv("ARK_API_KEY");
        this.modelId = System.getenv().getOrDefault("ARK_MODEL_ID", "doubao-seed-1-8-251228");
        this.arkService = ArkService.builder()
                .apiKey(apiKey)
                .baseUrl("https://ark.cn-beijing.volces.com/api/v3")
                .build();
        this.objectMapper = new ObjectMapper();
        this.categoryDAO = new CategoryDAO();
        this.accountDAO = new AccountDAO();
    }

    public List<LedgerRecord> parseInput(String userInput, int userId) throws Exception {
        // 获取当前日期
        String currentDate = new java.text.SimpleDateFormat("yyyy-MM-dd").format(new Date());
        // 构建提示词，要求豆包 API 返回指定的 JSON 格式
        String prompt = "请将以下自然语言文本解析为记账记录，支持多个消费项目。\n" +
                "请返回一个JSON数组，每个元素包含以下字段：\n" +
                "- amount：金额（数字）\n" +
                "- category：类别（字符串）\n" +
                "- note：备注（字符串）\n" +
                "- date：日期（格式：yyyy-MM-dd，如未指定则为今天的日期）\n" +
                "- action：操作类型（'add'表示添加，'update'表示修改，'delete'表示删除）\n" +
                "- targetId：如果是修改或删除操作，指定目标记录ID\n\n" +
                "重要提示：\n" +
                "1. 日期必须使用当前年份，除非用户明确指定了其他年份\n" +
                "2. 今天的日期是：" + currentDate + "\n" +
                "3. 请严格按照今天的日期格式生成date字段\n" +
                "4. 类别必须使用标准分类名称，例如：\n" +
                "   - 餐饮（包括吃饭、饮食、午饭、晚饭等）\n" +
                "   - 交通（包括通行、打车、公交、地铁、出行等）\n" +
                "   - 购物（包括买东西、消费、逛街等）\n" +
                "   - 娱乐（包括玩、休闲、游戏等）\n" +
                "   - 医疗（包括看病、医药、医院等）\n" +
                "   - 教育（包括学习、培训、学费等）\n" +
                "   - 工资（收入）\n" +
                "   - 奖金（收入）\n" +
                "   - 投资收益（收入）\n" +
                "   - 其他收入\n\n" +
                "示例1（添加单个消费）：\n" +
                "输入：吃午饭花了20\n" +
                "输出：[{\"amount\": 20.0, \"category\": \"餐饮\", \"note\": \"午饭\", \"date\": \"" + currentDate + "\", \"action\": \"add\", \"targetId\": null}]\n\n" +
                "示例2（添加多个消费）：\n" +
                "输入：我今天吃饭花了20，喝水花了2\n" +
                "输出：[{\"amount\": 20.0, \"category\": \"餐饮\", \"note\": \"吃饭\", \"date\": \"" + currentDate + "\", \"action\": \"add\", \"targetId\": null}, {\"amount\": 2.0, \"category\": \"餐饮\", \"note\": \"喝水\", \"date\": \"" + currentDate + "\", \"action\": \"add\", \"targetId\": null}]\n\n" +
                "示例3（交通消费）：\n" +
                "输入：打车花了30元\n" +
                "输出：[{\"amount\": 30.0, \"category\": \"交通\", \"note\": \"打车\", \"date\": \"" + currentDate + "\", \"action\": \"add\", \"targetId\": null}]\n\n" +
                "示例4（修改记录）：\n" +
                "输入：我今天吃饭的金额应该是25，不是20\n" +
                "输出：[{\"amount\": 25.0, \"category\": \"餐饮\", \"note\": \"吃饭\", \"date\": \"" + currentDate + "\", \"action\": \"update\", \"targetId\": null}]\n\n" +
                "重要提示：对于修改操作，如果无法确定具体的targetId，请将targetId设置为null，系统会自动查找匹配的记录进行更新。\n\n" +
                "输入：" + userInput + "\n" +
                "输出：";

        CreateResponsesRequest request = CreateResponsesRequest.builder()
                .model(modelId)
                .input(ResponsesInput.builder().addListItem(
                        ItemEasyMessage.builder().role(ResponsesConstants.MESSAGE_ROLE_USER).content(
                                MessageContent.builder()
                                        .addListItem(InputContentItemText.builder().text(prompt).build())
                                        .build()
                        ).build()
                ).build())
                .build();

        ResponseObject resp = arkService.createResponse(request);

        // 提取大模型的回复
        String jsonResponse = null;
        if (resp.getOutput() != null && !resp.getOutput().isEmpty()) {
            for (Object item : resp.getOutput()) {
                if (item instanceof com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage) {
                    com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage message = (com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage) item;
                    if (message.getContent() != null && !message.getContent().isEmpty()) {
                        for (Object contentItem : message.getContent()) {
                            if (contentItem instanceof com.volcengine.ark.runtime.model.responses.content.OutputContentItemText) {
                                com.volcengine.ark.runtime.model.responses.content.OutputContentItemText textItem = (com.volcengine.ark.runtime.model.responses.content.OutputContentItemText) contentItem;
                                jsonResponse = textItem.getText();
                                break;
                            }
                        }
                    }
                }
            }
        }

        if (jsonResponse == null) {
            throw new Exception("未收到有效回复");
        }

        // 解析 JSON 响应
        List<LedgerRecord> records = new ArrayList<>();
        JsonNode rootNode = objectMapper.readTree(jsonResponse);
        
        if (rootNode.isArray()) {
            for (JsonNode itemNode : rootNode) {
                LedgerRecord record = createLedgerRecord(itemNode, userId, userInput);
                if (record != null) {
                    records.add(record);
                }
            }
        } else {
            // 兼容单个对象的情况
            LedgerRecord record = createLedgerRecord(rootNode, userId, userInput);
            if (record != null) {
                records.add(record);
            }
        }

        return records;
    }

    public String analyzeData(String userQuery, int userId, boolean isAdmin) throws Exception {
        // 第一步：让大模型分析用户查询并生成SQL
        String sqlPrompt = "请根据用户的查询需求，生成对应的MySQL SQL查询语句。\n" +
                "数据库表结构：\n" +
                "records表：\n" +
                "- id INT PRIMARY KEY AUTO_INCREMENT\n" +
                "- user_id INT 用户ID\n" +
                "- category_id INT 分类ID\n" +
                "- subcategory_id INT 子分类ID\n" +
                "- account_id INT 账户ID\n" +
                "- amount DOUBLE 金额\n" +
                "- note VARCHAR(255) 备注\n" +
                "- raw_text VARCHAR(255) 原始输入文本\n" +
                "- transaction_date DATE 交易日期\n" +
                "- created_at DATETIME 创建时间\n\n" +
                "categories表：\n" +
                "- id INT PRIMARY KEY AUTO_INCREMENT\n" +
                "- name VARCHAR(50) 分类名称\n" +
                "- type ENUM('income', 'expense') 分类类型\n" +
                "- created_at TIMESTAMP 创建时间\n" +
                "- updated_at TIMESTAMP 更新时间\n\n" +
                "subcategories表：\n" +
                "- id INT PRIMARY KEY AUTO_INCREMENT\n" +
                "- name VARCHAR(50) 子分类名称\n" +
                "- category_id INT 分类ID\n\n" +
                "accounts表：\n" +
                "- id INT PRIMARY KEY AUTO_INCREMENT\n" +
                "- user_id INT 用户ID\n" +
                "- balance DOUBLE 账户余额\n" +
                "- created_at DATETIME 创建时间\n" +
                "- updated_at DATETIME 更新时间\n\n" +
                "重要提示：\n" +
                "1. 对于日期范围查询，特别是'本月'、'这个月'等，必须使用DATE_FORMAT函数\n" +
                "2. 正确的当月查询格式：DATE_FORMAT(transaction_date, '%Y-%m') = DATE_FORMAT(NOW(), '%Y-%m')\n" +
                "3. 对于汇总查询，使用SUM(amount)计算总金额\n" +
                "4. 确保SQL语句语法正确，能够直接在MySQL中执行\n" +
                "5. 对于分类查询，使用LIKE '%分类名称%'进行模糊查询，以匹配可能的分类名称变体\n" +
                "6. 对于总支出查询，不需要分类条件，直接使用SUM(amount)\n" +
                "7. 当用户需要查看详细信息时，返回具体的交易记录，包括子分类信息\n" +
                "8. 请根据需要使用JOIN语句关联相关表\n\n" +
                "用户查询：" + userQuery + "\n" +
                "请只返回SQL语句，不要包含其他内容。";

        CreateResponsesRequest sqlRequest = CreateResponsesRequest.builder()
                .model(modelId)
                .input(ResponsesInput.builder().addListItem(
                        ItemEasyMessage.builder().role(ResponsesConstants.MESSAGE_ROLE_USER).content(
                                MessageContent.builder()
                                        .addListItem(InputContentItemText.builder().text(sqlPrompt).build())
                                        .build()
                        ).build()
                ).build())
                .build();

        ResponseObject sqlResp = arkService.createResponse(sqlRequest);
        String sql = null;

        if (sqlResp.getOutput() != null && !sqlResp.getOutput().isEmpty()) {
            for (Object item : sqlResp.getOutput()) {
                if (item instanceof com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage) {
                    com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage message = (com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage) item;
                    if (message.getContent() != null && !message.getContent().isEmpty()) {
                        for (Object contentItem : message.getContent()) {
                            if (contentItem instanceof com.volcengine.ark.runtime.model.responses.content.OutputContentItemText) {
                                com.volcengine.ark.runtime.model.responses.content.OutputContentItemText textItem = (com.volcengine.ark.runtime.model.responses.content.OutputContentItemText) contentItem;
                                sql = textItem.getText();
                                break;
                            }
                        }
                    }
                }
            }
        }

        if (sql == null) {
            throw new Exception("无法生成SQL查询");
        }

        // 去除Markdown代码块标记
        if (sql.startsWith("```")) {
            // 找到第一个```的结束位置
            int startIndex = sql.indexOf("```") + 3;
            // 找到第二个```的开始位置
            int endIndex = sql.lastIndexOf("```");
            if (endIndex > startIndex) {
                sql = sql.substring(startIndex, endIndex).trim();
            }
        }

        // 清理SQL语句开头的"sql"关键字
        if (sql.trim().toLowerCase().startsWith("sql")) {
            sql = sql.trim().substring(3).trim();
        }

        // 移除accounts表name字段的引用，因为accounts表没有name字段
        sql = sql.replace("a.name AS account_name", "");
        sql = sql.replace("a.name", "");

        // 处理多个SQL语句的情况，只取第一个SELECT语句
        if (sql.toUpperCase().contains("SELECT")) {
            // 找到第一个SELECT的开始位置
            int firstSelectIndex = sql.toUpperCase().indexOf("SELECT");
            // 找到第一个分号的位置
            int semicolonIndex = sql.indexOf(";");
            // 如果有分号，只取第一个SQL语句
            if (semicolonIndex != -1) {
                sql = sql.substring(firstSelectIndex, semicolonIndex + 1).trim();
            } else {
                // 如果没有分号，取整个语句
                sql = sql.substring(firstSelectIndex).trim();
            }
        }

        // 修复SQL语句，确保包含FROM关键字
        if (sql.toUpperCase().startsWith("SELECT") && !sql.toUpperCase().contains("FROM")) {
            // 如果缺少FROM关键字，添加默认的FROM子句
            sql = sql.replace("SELECT", "SELECT * FROM records");
        }
        
        // 确保FROM子句后有表名
        if (sql.toUpperCase().contains("FROM") && !sql.toUpperCase().contains("FROM records") && !sql.toUpperCase().contains("FROM categories") && !sql.toUpperCase().contains("FROM subcategories") && !sql.toUpperCase().contains("FROM accounts")) {
            // 如果FROM后没有有效表名，默认使用records表
            sql = sql.replace("FROM", "FROM records");
        }
        
        // 清理SQL语句中的多余空格
        sql = sql.replaceAll("\\s+", " ");
        
        // 确保SQL语句以分号结尾
        if (!sql.trim().endsWith(";")) {
            sql = sql.trim() + ";";
        }

        // 添加用户权限过滤
        if (!isAdmin) {
            if (sql.toUpperCase().startsWith("SELECT")) {
                // 检测records表的别名
                String recordsAlias = "records";
                
                // 简单的方式：直接使用r作为默认别名（如果存在），否则使用records
                // 这种方式更可靠，因为我们知道records表通常会有别名r
                if (sql.contains("records r")) {
                    recordsAlias = "r";
                } else if (sql.contains("records ")) {
                    // 尝试提取别名
                    int recordsIndex = sql.indexOf("records ");
                    int aliasStart = recordsIndex + "records ".length();
                    int aliasEnd = sql.indexOf(" ", aliasStart);
                    if (aliasEnd != -1) {
                        String potentialAlias = sql.substring(aliasStart, aliasEnd).trim();
                        // 检查是否是有效的别名（不是JOIN关键字）
                        String[] joinKeywords = {"JOIN", "INNER", "LEFT", "RIGHT"};
                        boolean isJoinKeyword = false;
                        for (String keyword : joinKeywords) {
                            if (potentialAlias.equalsIgnoreCase(keyword)) {
                                isJoinKeyword = true;
                                break;
                            }
                        }
                        if (!isJoinKeyword) {
                            recordsAlias = potentialAlias;
                        }
                    }
                }
                
                // 对于查询语句，添加user_id过滤
                if (sql.contains("WHERE")) {
                    // 检查是否已经包含user_id条件
                    if (!sql.toLowerCase().contains("user_id")) {
                        // 在WHERE关键字后添加条件
                        int whereIndex = sql.indexOf("WHERE");
                        sql = sql.substring(0, whereIndex + 5) + " " + recordsAlias + ".user_id = " + userId + " AND" + sql.substring(whereIndex + 5);
                    }
                } else {
                    // 找到语句的末尾位置
                    int semicolonIndex = sql.indexOf("; ");
                    int insertPosition = semicolonIndex != -1 ? semicolonIndex : sql.length();
                    
                    // 在语句末尾添加WHERE子句
                    sql = sql.substring(0, insertPosition) + " WHERE " + recordsAlias + ".user_id = " + userId + sql.substring(insertPosition);
                }
                
                // 替换可能存在的占位符为实际的userId值
                // 只替换不在引号内的占位符
                StringBuilder cleanSql = new StringBuilder();
                boolean inQuotes = false;
                char quoteChar = '"';
                for (int i = 0; i < sql.length(); i++) {
                    char c = sql.charAt(i);
                    if (c == '"' || c == '\'') {
                        if (!inQuotes) {
                            inQuotes = true;
                            quoteChar = c;
                        } else if (c == quoteChar) {
                            inQuotes = false;
                        }
                    } else if (c == '?' && !inQuotes) {
                        cleanSql.append(userId);
                        continue;
                    }
                    cleanSql.append(c);
                }
                sql = cleanSql.toString();
                
                // 清理多余的AND关键字
                sql = sql.replace("AND AND", "AND");
                sql = sql.replace("WHERE AND", "WHERE");
                // 清理可能的语法错误
                sql = sql.replace("= ;", "= " + userId + ";");
                // 修复特定的user_id语法错误
                if (sql.contains("user_id = ;")) {
                    sql = sql.replace("user_id = ;", "user_id = " + userId + ";");
                }
                if (sql.contains("r.user_id = ;")) {
                    sql = sql.replace("r.user_id = ;", "r.user_id = " + userId + ";");
                }
                
                // 确保SQL语句以分号结尾
                if (!sql.trim().endsWith(";")) {
                    sql = sql.trim() + ";";
                }
            } else if (sql.toUpperCase().startsWith("UPDATE") || sql.toUpperCase().startsWith("DELETE")) {
                // 对于修改语句，添加user_id过滤
                if (sql.contains("WHERE")) {
                    sql = sql.replace("WHERE", "WHERE user_id = " + userId + " AND");
                } else {
                    sql = sql.replace("records", "records WHERE user_id = " + userId);
                }
            }
        }

        // 第二步：执行SQL语句
        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;
        StringBuilder resultData = new StringBuilder();
        StringBuilder tableData = new StringBuilder();

        try {
            conn = DBUtils.getConnection();
            stmt = conn.createStatement();
            
            // 检测SQL语句类型
            String sqlUpper = sql.trim().toUpperCase();
            if (sqlUpper.startsWith("SELECT")) {
                // 执行查询语句
                try {
                    rs = stmt.executeQuery(sql);
                } catch (SQLException e) {
                    // SQL执行失败，尝试使用默认查询
                    System.out.println("SQL执行失败: " + e.getMessage());
                    System.out.println("使用默认查询语句");
                    // 使用默认的查询语句
                    String defaultSql = "SELECT r.id, r.amount, r.note, r.subcategory_id, s.name AS subcategory_name, r.transaction_date " +
                                     "FROM records r " +
                                     "LEFT JOIN subcategories s ON r.subcategory_id = s.id " +
                                     "WHERE r.user_id = " + userId + " " +
                                     "AND DATE_FORMAT(r.transaction_date, '%Y-%m') = DATE_FORMAT(NOW(), '%Y-%m') " +
                                     "ORDER BY r.transaction_date DESC";
                    rs = stmt.executeQuery(defaultSql);
                }
                
                // 构建结果数据
                int columnCount = rs.getMetaData().getColumnCount();
                boolean hasQueryResults = false;
                while (rs.next()) {
                    hasQueryResults = true;
                    for (int i = 1; i <= columnCount; i++) {
                        resultData.append(rs.getMetaData().getColumnName(i)).append(": ").append(rs.getString(i)).append(" | ");
                    }
                    resultData.append("\n");
                }
                
                // 如果没有查询结果，添加提示信息
                if (!hasQueryResults) {
                    resultData.append("暂无相关记录\n");
                }
                
                // 根据用户查询内容动态确定要查询的类别
                String matchedCategory = "";
                int matchedCategoryId = -1;
                
                // 确定用户查询的类别
                if (userQuery.contains("吃") || userQuery.contains("饭") || userQuery.contains("饮食") || userQuery.contains("餐")) {
                    matchedCategory = "餐饮";
                } else if (userQuery.contains("交通") || userQuery.contains("打" + "车") || userQuery.contains("公交") || userQuery.contains("地铁") || userQuery.contains("出行") || userQuery.contains("通行")) {
                    matchedCategory = "交通";
                } else if (userQuery.contains("购物") || userQuery.contains("买") || userQuery.contains("消费") || userQuery.contains("逛街")) {
                    matchedCategory = "购物";
                } else if (userQuery.contains("娱乐") || userQuery.contains("玩") || userQuery.contains("游戏") || userQuery.contains("休闲")) {
                    matchedCategory = "娱乐";
                } else if (userQuery.contains("医疗") || userQuery.contains("看病") || userQuery.contains("医药") || userQuery.contains("医院")) {
                    matchedCategory = "医疗";
                } else if (userQuery.contains("教育") || userQuery.contains("学习") || userQuery.contains("培训") || userQuery.contains("学费")) {
                    matchedCategory = "教育";
                }
                
                // 如果确定了类别，查询该类别的支出
                if (!matchedCategory.isEmpty()) {
                    // 查找对应的类别
                    Statement categoryStmt = conn.createStatement();
                    String categorySql = "SELECT id, name FROM categories WHERE name LIKE '%" + matchedCategory + "%'";
                    ResultSet categoryRs = categoryStmt.executeQuery(categorySql);
                    if (categoryRs.next()) {
                        matchedCategoryId = categoryRs.getInt("id");
                        matchedCategory = categoryRs.getString("name");
                    }
                    categoryRs.close();
                    categoryStmt.close();
                    
                    // 如果找到了类别，查询该大类下的所有子类支出
                    if (matchedCategoryId != -1) {
                        // 先查询该大类下的所有记录，不分组
                        Statement recordsStmt = conn.createStatement();
                        String allRecordsSql = "SELECT r.id, r.amount, r.note, r.subcategory_id, s.name AS subcategory_name, r.transaction_date " +
                                            "FROM records r " +
                                            "LEFT JOIN subcategories s ON r.subcategory_id = s.id " +
                                            "WHERE r.user_id = " + userId + " " +
                                            "AND r.category_id = " + matchedCategoryId + " " +
                                            "AND DATE_FORMAT(r.transaction_date, '%Y-%m') = DATE_FORMAT(NOW(), '%Y-%m')";
                        ResultSet allRecordsRs = recordsStmt.executeQuery(allRecordsSql);
                        
                        // 构建详细的支出明细
                        boolean hasData = false;
                        tableData.append("\n\n" + matchedCategory + "大类下的本月支出明细：\n");
                        tableData.append("+--------------+------------+------------------+\n");
                        tableData.append("| 子类别       | 支出金额   | 交易时间         |\n");
                        tableData.append("+--------------+------------+------------------+\n");
                        
                        double totalAmount = 0.0;
                        while (allRecordsRs.next()) {
                            hasData = true;
                            String subcategoryName = allRecordsRs.getString("subcategory_name");
                            if (subcategoryName == null) {
                                subcategoryName = "未分类";
                            }
                            double amount = allRecordsRs.getDouble("amount");
                            totalAmount += amount;
                            String transactionDate = allRecordsRs.getString("transaction_date");
                            // 格式化输出
                            tableData.append(String.format("| %-10s | %10.2f | %-16s |\n", subcategoryName, amount, transactionDate));
                        }
                        allRecordsRs.close();
                        recordsStmt.close();
                        
                        // 添加总计
                        if (hasData) {
                            tableData.append("+--------------+------------+------------------+\n");
                            tableData.append(String.format("| 总计         | %10.2f |                  |\n", totalAmount));
                            tableData.append("+--------------+------------+------------------+\n");
                        } else {
                            tableData.append("| 无记录       |      0.00 |                  |\n");
                            tableData.append("+--------------+------------+------------------+\n");
                        }
                    } else {
                        resultData.append("\n未找到" + matchedCategory + "类别");
                    }
                }
            } else {
                // 执行修改语句（DELETE、UPDATE、INSERT）
                int rowsAffected = stmt.executeUpdate(sql);
                resultData.append("操作成功，影响了 " + rowsAffected + " 行数据");
            }
            
            // 检查是否需要查询预算信息
            if (userQuery.contains("预算") || userQuery.contains("超预算")) {
                // 提取类别信息（支持模糊分类）
                String category = "";
                int categoryId = -1;
                
                // 确定分类名称
                if (userQuery.contains("吃") || userQuery.contains("饭") || userQuery.contains("饮食") || userQuery.contains("餐")) {
                    category = "餐饮";
                } else if (userQuery.contains("交通") || userQuery.contains("打" + "车") || userQuery.contains("公交") || userQuery.contains("地铁") || userQuery.contains("出行") || userQuery.contains("通行")) {
                    category = "交通";
                } else if (userQuery.contains("购物") || userQuery.contains("买") || userQuery.contains("消费") || userQuery.contains("逛街")) {
                    category = "购物";
                } else if (userQuery.contains("娱乐") || userQuery.contains("玩") || userQuery.contains("游戏") || userQuery.contains("休闲")) {
                    category = "娱乐";
                } else if (userQuery.contains("医疗") || userQuery.contains("看病") || userQuery.contains("医药") || userQuery.contains("医院")) {
                    category = "医疗";
                } else if (userQuery.contains("教育") || userQuery.contains("学习") || userQuery.contains("培训") || userQuery.contains("学费")) {
                    category = "教育";
                }
                
                // 动态查询分类ID
                if (!category.isEmpty()) {
                    // 使用新的Statement对象执行查询
                    Statement categoryStmt = conn.createStatement();
                    String categorySql = "SELECT id FROM categories WHERE name LIKE '%" + category + "%'";
                    ResultSet categoryRs = categoryStmt.executeQuery(categorySql);
                    if (categoryRs.next()) {
                        categoryId = categoryRs.getInt("id");
                    }
                    categoryRs.close();
                    categoryStmt.close();
                }
                
                if (!category.isEmpty()) {
                    // 提取子类别关键词（更灵活的匹配）
                    String subCategory = "";
                    
                    try {
                        // 从数据库中获取该分类下的所有子类别
                        Connection subConn = DBUtils.getConnection();
                        Statement subStmt = subConn.createStatement();
                        
                        // 查询该分类下的所有子类别
                        String subcategoriesSql = "SELECT s.name FROM subcategories s JOIN categories c ON s.category_id = c.id WHERE c.id = " + categoryId;
                        ResultSet subRs = subStmt.executeQuery(subcategoriesSql);
                        
                        // 遍历子类别，检查用户查询是否包含子类别名称
                        while (subRs.next()) {
                            String subcategoryName = subRs.getString("name");
                            if (userQuery.contains(subcategoryName)) {
                                subCategory = subcategoryName;
                                break;
                            }
                        }
                        subRs.close();
                        subStmt.close();
                        subConn.close();
                    } catch (SQLException e) {
                        // 数据库查询失败，使用默认子类别
                        subCategory = category;
                    }
                    
                    // 如果没有找到匹配的子类别，使用分类名称作为默认子类别
                    if (subCategory.isEmpty()) {
                        subCategory = category;
                    }
                    
                    // 查询预算信息
                    Statement budgetStmt = conn.createStatement();
                    String budgetSql = "SELECT b.amount FROM budgets b " +
                                    "LEFT JOIN categories c ON b.category_id = c.id " +
                                    "WHERE b.user_id = " + userId + " " +
                                    "AND (c.name = '" + category + "' OR b.category_id IS NULL OR b.category_id = " + categoryId + ") " +
                                    "AND b.start_date <= CURDATE() " +
                                    "AND b.end_date >= CURDATE()";
                    ResultSet budgetRs = budgetStmt.executeQuery(budgetSql);
                    if (budgetRs.next()) {
                        double budgetAmount = budgetRs.getDouble("amount");
                        resultData.append("预算金额: " + budgetAmount + " | ");
                    } else {
                        resultData.append("未设置预算 | ");
                    }
                    budgetRs.close();
                    budgetStmt.close();
                    
                    // 查询支出，根据是否有子类别进行过滤
                    Statement expenseStmt = conn.createStatement();
                    String expenseSql;
                    if (!subCategory.isEmpty()) {
                        // 按分类ID和子类别关键词过滤
                        expenseSql = "SELECT SUM(amount) AS total_expense FROM records " +
                                    "WHERE user_id = " + userId + " " +
                                    "AND category_id = " + categoryId + " " +
                                    "AND (note LIKE '%" + subCategory + "%' OR raw_text LIKE '%" + subCategory + "%') " +
                                    "AND DATE_FORMAT(transaction_date, '%Y-%m') = DATE_FORMAT(NOW(), '%Y-%m')";
                    } else {
                        // 只按分类ID过滤
                        expenseSql = "SELECT SUM(amount) AS total_expense FROM records " +
                                    "WHERE user_id = " + userId + " " +
                                    "AND category_id = " + categoryId + " " +
                                    "AND DATE_FORMAT(transaction_date, '%Y-%m') = DATE_FORMAT(NOW(), '%Y-%m')";
                    }
                    ResultSet expenseRs = expenseStmt.executeQuery(expenseSql);
                    if (expenseRs.next()) {
                        double totalExpense = expenseRs.getDouble("total_expense");
                        resultData.append("实际支出: " + totalExpense + " | ");
                    } else {
                        resultData.append("实际支出: 0.0 | ");
                    }
                    expenseRs.close();
                    expenseStmt.close();
                }
            }
        } finally {
            if (rs != null) rs.close();
            if (stmt != null) stmt.close();
            if (conn != null) conn.close();
        }

        // 第三步：让大模型分析数据并生成自然语言回复
        String analysisPrompt = "请分析以下数据库操作结果，并以自然、友好的语言总结给用户：\n\n" +
                "用户请求：" + userQuery + "\n\n" +
                "操作结果：\n" + resultData.toString() + "\n\n" +
                "详细支出明细：\n" + tableData.toString() + "\n\n" +
                "请用自然语言总结分析结果，不要包含技术术语。";

        CreateResponsesRequest analysisRequest = CreateResponsesRequest.builder()
                .model(modelId)
                .input(ResponsesInput.builder().addListItem(
                        ItemEasyMessage.builder().role(ResponsesConstants.MESSAGE_ROLE_USER).content(
                                MessageContent.builder()
                                        .addListItem(InputContentItemText.builder().text(analysisPrompt).build())
                                        .build()
                        ).build()
                ).build())
                .build();

        ResponseObject analysisResp = arkService.createResponse(analysisRequest);
        String analysisResult = null;

        if (analysisResp.getOutput() != null && !analysisResp.getOutput().isEmpty()) {
            for (Object item : analysisResp.getOutput()) {
                if (item instanceof com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage) {
                    com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage message = (com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage) item;
                    if (message.getContent() != null && !message.getContent().isEmpty()) {
                        for (Object contentItem : message.getContent()) {
                            if (contentItem instanceof com.volcengine.ark.runtime.model.responses.content.OutputContentItemText) {
                                com.volcengine.ark.runtime.model.responses.content.OutputContentItemText textItem = (com.volcengine.ark.runtime.model.responses.content.OutputContentItemText) contentItem;
                                analysisResult = textItem.getText();
                                break;
                            }
                        }
                    }
                }
            }
        }

        if (analysisResult == null) {
            throw new Exception("无法分析数据");
        }

        // 如果用户要求列出详细信息，添加表格
        if (userQuery.contains("列出来") || userQuery.contains("列出") || userQuery.contains("列表") || userQuery.contains("清单") || userQuery.contains("看看")) {
            analysisResult += tableData.toString();
        }

        return analysisResult;
    }

    public boolean isQuery(String userInput) throws Exception {
        // 让大模型判断用户输入是否为查询请求
        String prompt = "请判断以下用户输入是记账请求还是查询请求。\n" +
                "记账请求示例：\n" +
                "- 吃午饭花了20\n" +
                "- 打车花费30元\n" +
                "- 买咖啡15元\n\n" +
                "查询请求示例：\n" +
                "- 本月餐饮支出是多少\n" +
                "- 查看最近一周的消费\n" +
                "- 统计各类别支出\n\n" +
                "用户输入：" + userInput + "\n" +
                "请只返回'query'或'accounting'，不要包含其他内容。";

        CreateResponsesRequest request = CreateResponsesRequest.builder()
                .model(modelId)
                .input(ResponsesInput.builder().addListItem(
                        ItemEasyMessage.builder().role(ResponsesConstants.MESSAGE_ROLE_USER).content(
                                MessageContent.builder()
                                        .addListItem(InputContentItemText.builder().text(prompt).build())
                                        .build()
                        ).build()
                ).build())
                .build();

        ResponseObject resp = arkService.createResponse(request);
        String result = null;

        if (resp.getOutput() != null && !resp.getOutput().isEmpty()) {
            for (Object item : resp.getOutput()) {
                if (item instanceof com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage) {
                    com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage message = (com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage) item;
                    if (message.getContent() != null && !message.getContent().isEmpty()) {
                        for (Object contentItem : message.getContent()) {
                            if (contentItem instanceof com.volcengine.ark.runtime.model.responses.content.OutputContentItemText) {
                                com.volcengine.ark.runtime.model.responses.content.OutputContentItemText textItem = (com.volcengine.ark.runtime.model.responses.content.OutputContentItemText) contentItem;
                                result = textItem.getText();
                                break;
                            }
                        }
                    }
                }
            }
        }

        return "query".equals(result);
    }

    public boolean isBudget(String userInput) throws Exception {
        // 让大模型判断用户输入是否为预算设置
        String prompt = "请判断以下用户输入是预算设置还是其他类型的请求。\n" +
                "预算设置示例：\n" +
                "- 我打算这个月吃饭的预算为100\n" +
                "- 本月交通预算300元\n" +
                "- 今年总预算5000\n\n" +
                "其他类型示例：\n" +
                "- 吃午饭花了20\n" +
                "- 本月餐饮支出是多少\n\n" +
                "用户输入：" + userInput + "\n" +
                "请只返回'budget'或'other'，不要包含其他内容。";

        CreateResponsesRequest request = CreateResponsesRequest.builder()
                .model(modelId)
                .input(ResponsesInput.builder().addListItem(
                        ItemEasyMessage.builder().role(ResponsesConstants.MESSAGE_ROLE_USER).content(
                                MessageContent.builder()
                                        .addListItem(InputContentItemText.builder().text(prompt).build())
                                        .build()
                        ).build()
                ).build())
                .build();

        ResponseObject resp = arkService.createResponse(request);
        String result = null;

        if (resp.getOutput() != null && !resp.getOutput().isEmpty()) {
            for (Object item : resp.getOutput()) {
                if (item instanceof com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage) {
                    com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage message = (com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage) item;
                    if (message.getContent() != null && !message.getContent().isEmpty()) {
                        for (Object contentItem : message.getContent()) {
                            if (contentItem instanceof com.volcengine.ark.runtime.model.responses.content.OutputContentItemText) {
                                com.volcengine.ark.runtime.model.responses.content.OutputContentItemText textItem = (com.volcengine.ark.runtime.model.responses.content.OutputContentItemText) contentItem;
                                result = textItem.getText();
                                break;
                            }
                        }
                    }
                }
            }
        }

        return "budget".equals(result);
    }

    public Budget parseBudget(String userInput, int userId) throws Exception {
        // 获取当前日期
        String currentDate = new java.text.SimpleDateFormat("yyyy-MM-dd").format(new Date());
        // 构建提示词，要求豆包 API 返回指定的 JSON 格式
        String prompt = "请将以下自然语言文本解析为预算设置。\n" +
                "请返回一个JSON对象，包含以下字段：\n" +
                "- amount：预算金额（数字）\n" +
                "- category：类别（字符串，如未指定则为null）\n" +
                "- subcategory：子类别（字符串，如未指定则为null）\n" +
                "- startDate：开始日期（格式：yyyy-MM-dd）\n" +
                "- endDate：结束日期（格式：yyyy-MM-dd）\n" +
                "- budgetType：预算类型（monthly/quarterly/yearly/custom，默认monthly）\n" +
                "- description：预算描述（字符串，如未指定则为null）\n\n" +
                "重要提示：\n" +
                "1. 日期必须使用当前年份，除非用户明确指定了其他年份\n" +
                "2. 今天的日期是：" + currentDate + "\n" +
                "3. 对于'本月'，开始日期为本月1日，结束日期为本月最后一天\n" +
                "4. 对于'今年'，开始日期为今年1月1日，结束日期为今年12月31日\n" +
                "5. 类别必须使用标准分类名称，例如：\n" +
                "   - 餐饮（包括吃饭、饮食等）\n" +
                "   - 交通（包括通行、打车、公交、地铁等）\n" +
                "   - 购物（包括买东西、消费等）\n" +
                "   - 娱乐（包括玩、休闲等）\n" +
                "   - 医疗（包括看病、医药等）\n" +
                "   - 教育（包括学习、培训等）\n" +
                "   - 工资（收入）\n" +
                "   - 奖金（收入）\n" +
                "   - 投资收益（收入）\n" +
                "   - 其他收入\n\n" +
                "示例1（本月预算）：\n" +
                "输入：我打算这个月吃饭的预算为100\n" +
                "输出：{\"amount\": 100.0, \"category\": \"餐饮\", \"subcategory\": \"吃饭\", \"startDate\": \"2024-03-01\", \"endDate\": \"2024-03-31\", \"budgetType\": \"monthly\", \"description\": null}\n\n" +
                "示例2（交通预算）：\n" +
                "输入：我打算这个月打车的预算为50\n" +
                "输出：{\"amount\": 50.0, \"category\": \"交通\", \"subcategory\": \"打车\", \"startDate\": \"2024-03-01\", \"endDate\": \"2024-03-31\", \"budgetType\": \"monthly\", \"description\": null}\n\n" +
                "示例3（无类别预算）：\n" +
                "输入：本月总预算5000\n" +
                "输出：{\"amount\": 5000.0, \"category\": null, \"subcategory\": null, \"startDate\": \"2024-03-01\", \"endDate\": \"2024-03-31\", \"budgetType\": \"monthly\", \"description\": null}\n\n" +
                "输入：" + userInput + "\n" +
                "输出：";

        CreateResponsesRequest request = CreateResponsesRequest.builder()
                .model(modelId)
                .input(ResponsesInput.builder().addListItem(
                        ItemEasyMessage.builder().role(ResponsesConstants.MESSAGE_ROLE_USER).content(
                                MessageContent.builder()
                                        .addListItem(InputContentItemText.builder().text(prompt).build())
                                        .build()
                        ).build()
                ).build())
                .build();

        ResponseObject resp = arkService.createResponse(request);
        String jsonResponse = null;

        if (resp.getOutput() != null && !resp.getOutput().isEmpty()) {
            for (Object item : resp.getOutput()) {
                if (item instanceof com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage) {
                    com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage message = (com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage) item;
                    if (message.getContent() != null && !message.getContent().isEmpty()) {
                        for (Object contentItem : message.getContent()) {
                            if (contentItem instanceof com.volcengine.ark.runtime.model.responses.content.OutputContentItemText) {
                                com.volcengine.ark.runtime.model.responses.content.OutputContentItemText textItem = (com.volcengine.ark.runtime.model.responses.content.OutputContentItemText) contentItem;
                                jsonResponse = textItem.getText();
                                break;
                            }
                        }
                    }
                }
            }
        }

        if (jsonResponse == null) {
            throw new Exception("未收到有效回复");
        }

        // 解析 JSON 响应
        JsonNode rootNode = objectMapper.readTree(jsonResponse);
        
        double amount = rootNode.has("amount") ? rootNode.get("amount").asDouble() : 0.0;
        String category = rootNode.has("category") && !rootNode.get("category").isNull() ? rootNode.get("category").asText() : null;
        String subcategory = rootNode.has("subcategory") && !rootNode.get("subcategory").isNull() ? rootNode.get("subcategory").asText() : null;
        String budgetType = rootNode.has("budgetType") && !rootNode.get("budgetType").isNull() ? rootNode.get("budgetType").asText() : "monthly";
        String description = rootNode.has("description") && !rootNode.get("description").isNull() ? rootNode.get("description").asText() : null;
        
        Date startDate = new Date();
        if (rootNode.has("startDate")) {
            try {
                startDate = new java.text.SimpleDateFormat("yyyy-MM-dd").parse(rootNode.get("startDate").asText());
            } catch (Exception e) {
                // 日期解析失败，使用当前日期
            }
        }
        
        Date endDate = new Date();
        if (rootNode.has("endDate")) {
            try {
                endDate = new java.text.SimpleDateFormat("yyyy-MM-dd").parse(rootNode.get("endDate").asText());
            } catch (Exception e) {
                // 日期解析失败，使用当前日期
            }
        }
        
        // 创建 Budget 对象
        Budget budget = new Budget(userId, null, null, amount, startDate, endDate);
        budget.setBudgetType(budgetType);
        budget.setDescription(description);
        
        // 设置分类ID和子类别ID
        if (category != null) {
            try {
                Integer categoryId = findCategoryId(category, userId);
                budget.setCategoryId(categoryId);
                
                // 设置子类别ID
                if (subcategory != null && categoryId != null) {
                    int subcategoryId = categoryDAO.findOrCreateSubcategory(subcategory, categoryId, userId);
                    budget.setSubcategoryId(subcategoryId);
                }
            } catch (SQLException e) {
                // 分类查找失败，忽略
            }
        }
        
        return budget;
    }

    public String financialAnalysis(int userId) throws Exception {
        // 第一步：查询用户的财务数据
        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;
        StringBuilder financialData = new StringBuilder();

        try {
            conn = DBUtils.getConnection();
            stmt = conn.createStatement();

            // 查询用户的收入和支出情况
            String incomeSql = "SELECT SUM(amount) AS total_income FROM records WHERE user_id = " + userId + " AND amount < 0";
            String expenseSql = "SELECT SUM(amount) AS total_expense FROM records WHERE user_id = " + userId + " AND amount > 0";
            String categorySql = "SELECT c.name AS category, SUM(r.amount) AS total_amount FROM records r JOIN categories c ON r.category_id = c.id WHERE r.user_id = " + userId + " AND r.amount > 0 GROUP BY c.name ORDER BY total_amount DESC";

            // 执行收入查询
            rs = stmt.executeQuery(incomeSql);
            if (rs.next()) {
                double totalIncome = Math.abs(rs.getDouble("total_income"));
                financialData.append("总收入: " + totalIncome + " | ");
            } else {
                financialData.append("总收入: 0.0 | ");
            }
            rs.close();

            // 执行支出查询
            rs = stmt.executeQuery(expenseSql);
            if (rs.next()) {
                double totalExpense = rs.getDouble("total_expense");
                financialData.append("总支出: " + totalExpense + " | ");
            } else {
                financialData.append("总支出: 0.0 | ");
            }
            rs.close();

            // 执行类别支出查询
            financialData.append("\n\n各类别支出情况：\n");
            rs = stmt.executeQuery(categorySql);
            while (rs.next()) {
                String category = rs.getString("category");
                double amount = rs.getDouble("total_amount");
                financialData.append(category + ": " + amount + "\n");
            }
            rs.close();

            // 查询预算信息
            financialData.append("\n\n预算信息：\n");
            String budgetSql = "SELECT b.amount, c.name AS category_name FROM budgets b LEFT JOIN categories c ON b.category_id = c.id WHERE b.user_id = " + userId + " AND b.start_date <= CURDATE() AND b.end_date >= CURDATE()";
            rs = stmt.executeQuery(budgetSql);
            boolean hasBudget = false;
            while (rs.next()) {
                hasBudget = true;
                double budgetAmount = rs.getDouble("amount");
                String categoryName = rs.getString("category_name");
                if (categoryName == null) {
                    financialData.append("总预算: " + budgetAmount + "\n");
                } else {
                    financialData.append(categoryName + "预算: " + budgetAmount + "\n");
                }
            }
            if (!hasBudget) {
                financialData.append("未设置预算\n");
            }
            rs.close();

        } finally {
            if (rs != null) rs.close();
            if (stmt != null) stmt.close();
            if (conn != null) conn.close();
        }

        // 第二步：让大模型分析财务数据并生成建议
        String analysisPrompt = "请分析以下用户的财务数据，并提供：\n1. 消费习惯分析\n2. 省钱建议\n3. 财务健康评估和改进建议\n4. 预算执行情况分析（如果有预算）\n\n财务数据：\n" + financialData.toString() + "\n\n请以自然、友好的语言提供详细的分析和建议，不要包含技术术语。";

        CreateResponsesRequest analysisRequest = CreateResponsesRequest.builder()
                .model(modelId)
                .input(ResponsesInput.builder().addListItem(
                        ItemEasyMessage.builder().role(ResponsesConstants.MESSAGE_ROLE_USER).content(
                                MessageContent.builder()
                                        .addListItem(InputContentItemText.builder().text(analysisPrompt).build())
                                        .build()
                        ).build()
                ).build())
                .build();

        ResponseObject analysisResp = arkService.createResponse(analysisRequest);
        String analysisResult = null;

        if (analysisResp.getOutput() != null && !analysisResp.getOutput().isEmpty()) {
            for (Object item : analysisResp.getOutput()) {
                if (item instanceof com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage) {
                    com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage message = (com.volcengine.ark.runtime.model.responses.item.ItemOutputMessage) item;
                    if (message.getContent() != null && !message.getContent().isEmpty()) {
                        for (Object contentItem : message.getContent()) {
                            if (contentItem instanceof com.volcengine.ark.runtime.model.responses.content.OutputContentItemText) {
                                com.volcengine.ark.runtime.model.responses.content.OutputContentItemText textItem = (com.volcengine.ark.runtime.model.responses.content.OutputContentItemText) contentItem;
                                analysisResult = textItem.getText();
                                break;
                            }
                        }
                    }
                }
            }
        }

        if (analysisResult == null) {
            throw new Exception("无法分析财务数据");
        }

        return analysisResult;
    }

    public List<Map<String, Object>> getCategoryDetails(int userId, String category, int page, int pageSize) throws Exception {
        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;
        List<Map<String, Object>> details = new ArrayList<>();

        try {
            conn = DBUtils.getConnection();
            stmt = conn.createStatement();

            // 首先获取分类ID
            int categoryId = -1;
            String categoriesSql = "SELECT id, name FROM categories";
            rs = stmt.executeQuery(categoriesSql);
            while (rs.next()) {
                String categoryName = rs.getString("name");
                if (categoryName.equals(category)) {
                    categoryId = rs.getInt("id");
                    break;
                }
            }
            rs.close();

            if (categoryId == -1) {
                return details;
            }

            // 计算偏移量
            int offset = (page - 1) * pageSize;

            // 查询该分类下的详细记录，包括子分类信息
            String detailsSql = "SELECT r.id, r.amount, r.note, r.transaction_date, s.name AS subcategory_name " +
                    "FROM records r " +
                    "LEFT JOIN subcategories s ON r.subcategory_id = s.id " +
                    "WHERE r.user_id = " + userId + " " +
                    "AND r.category_id = " + categoryId + " " +
                    "ORDER BY r.transaction_date DESC " +
                    "LIMIT " + pageSize + " OFFSET " + offset;

            rs = stmt.executeQuery(detailsSql);
            while (rs.next()) {
                Map<String, Object> record = new HashMap<>();
                record.put("id", rs.getInt("id"));
                record.put("amount", rs.getDouble("amount"));
                record.put("note", rs.getString("note"));
                record.put("date", rs.getDate("transaction_date"));
                record.put("subcategory", rs.getString("subcategory_name"));
                details.add(record);
            }
            rs.close();

        } finally {
            if (rs != null) rs.close();
            if (stmt != null) stmt.close();
            if (conn != null) conn.close();
        }

        return details;
    }

    public int getCategoryDetailsCount(int userId, String category) throws Exception {
        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;
        int count = 0;

        try {
            conn = DBUtils.getConnection();
            stmt = conn.createStatement();

            // 首先获取分类ID
            int categoryId = -1;
            String categoriesSql = "SELECT id, name FROM categories";
            rs = stmt.executeQuery(categoriesSql);
            while (rs.next()) {
                String categoryName = rs.getString("name");
                if (categoryName.equals(category)) {
                    categoryId = rs.getInt("id");
                    break;
                }
            }
            rs.close();

            if (categoryId == -1) {
                return 0;
            }

            // 查询记录总数
            String countSql = "SELECT COUNT(*) AS count FROM records WHERE user_id = " + userId + " AND category_id = " + categoryId;
            rs = stmt.executeQuery(countSql);
            if (rs.next()) {
                count = rs.getInt("count");
            }
            rs.close();

        } finally {
            if (rs != null) rs.close();
            if (stmt != null) stmt.close();
            if (conn != null) conn.close();
        }

        return count;
    }

    private Integer findCategoryId(String categoryName, int userId) throws SQLException {
        List<Category> categories = categoryDAO.getCategoriesByUserId(userId);
        
        // 1. 尝试精确匹配分类名称
        for (Category category : categories) {
            if (category.getName().equals(categoryName)) {
                return category.getId();
            }
        }
        
        // 2. 尝试模糊匹配分类名称
        for (Category category : categories) {
            if (category.getName().contains(categoryName) || categoryName.contains(category.getName())) {
                return category.getId();
            }
        }
        
        // 3. 尝试基于分类类型的智能匹配
        // 对于支出类别的匹配
        if (isExpenseCategory(categoryName)) {
            for (Category category : categories) {
                if ("expense".equals(category.getType())) {
                    // 基于关键词匹配支出类别
                    if (isCategoryMatch(categoryName, category.getName())) {
                        return category.getId();
                    }
                }
            }
        }
        // 对于收入类别的匹配
        else if (isIncomeCategory(categoryName)) {
            for (Category category : categories) {
                if ("income".equals(category.getType())) {
                    // 基于关键词匹配收入类别
                    if (isCategoryMatch(categoryName, category.getName())) {
                        return category.getId();
                    }
                }
            }
        }
        
        // 4. 尝试基于关键词的匹配
        Map<String, String> keywordMap = buildKeywordMap();
        for (Map.Entry<String, String> entry : keywordMap.entrySet()) {
            if (categoryName.contains(entry.getKey())) {
                String matchedCategory = entry.getValue();
                // 查找对应的分类
                for (Category category : categories) {
                    if (isCategoryMatch(matchedCategory, category.getName())) {
                        return category.getId();
                    }
                }
            }
        }
        
        // 5. 尝试基于分类类型的默认匹配
        // 对于支出，返回第一个支出分类
        if (isExpenseCategory(categoryName)) {
            for (Category category : categories) {
                if ("expense".equals(category.getType())) {
                    return category.getId();
                }
            }
        }
        // 对于收入，返回第一个收入分类
        else if (isIncomeCategory(categoryName)) {
            for (Category category : categories) {
                if ("income".equals(category.getType())) {
                    return category.getId();
                }
            }
        }
        
        // 6. 如果没有找到匹配的分类，返回第一个分类的ID
        if (!categories.isEmpty()) {
            return categories.get(0).getId();
        }
        
        return null;
    }
    
    private Map<String, String> buildKeywordMap() {
        Map<String, String> keywordMap = new HashMap<>();
        // 餐饮相关关键词
        keywordMap.put("吃", "餐饮");
        keywordMap.put("饭", "餐饮");
        keywordMap.put("餐", "餐饮");
        keywordMap.put("饮", "餐饮");
        keywordMap.put("火锅", "餐饮");
        keywordMap.put("外卖", "餐饮");
        keywordMap.put("食堂", "餐饮");
        keywordMap.put("餐厅", "餐饮");
        // 交通相关关键词
        keywordMap.put("打", "交通");
        keywordMap.put("车", "交通");
        keywordMap.put("交通", "交通");
        keywordMap.put("出行", "交通");
        keywordMap.put("公交", "交通");
        keywordMap.put("地铁", "交通");
        keywordMap.put("打车", "交通");
        keywordMap.put("加油", "交通");
        // 购物相关关键词
        keywordMap.put("买", "购物");
        keywordMap.put("购", "购物");
        keywordMap.put("物", "购物");
        keywordMap.put("超市", "购物");
        keywordMap.put("商场", "购物");
        keywordMap.put("淘宝", "购物");
        keywordMap.put("京东", "购物");
        // 娱乐相关关键词
        keywordMap.put("玩", "娱乐");
        keywordMap.put("乐", "娱乐");
        keywordMap.put("娱", "娱乐");
        keywordMap.put("游戏", "娱乐");
        keywordMap.put("电影", "娱乐");
        keywordMap.put("旅游", "娱乐");
        keywordMap.put("休闲", "娱乐");
        // 医疗相关关键词
        keywordMap.put("医", "医疗");
        keywordMap.put("药", "医疗");
        keywordMap.put("病", "医疗");
        keywordMap.put("医院", "医疗");
        keywordMap.put("诊所", "医疗");
        keywordMap.put("药品", "医疗");
        // 教育相关关键词
        keywordMap.put("学", "教育");
        keywordMap.put("教", "教育");
        keywordMap.put("培训", "教育");
        keywordMap.put("学费", "教育");
        keywordMap.put("学习", "教育");
        keywordMap.put("课程", "教育");
        // 住房相关关键词
        keywordMap.put("房", "住房");
        keywordMap.put("住", "住房");
        keywordMap.put("房租", "住房");
        keywordMap.put("房贷", "住房");
        keywordMap.put("水电", "住房");
        keywordMap.put("物业", "住房");
        // 收入相关关键词
        keywordMap.put("工资", "工资");
        keywordMap.put("奖", "奖金");
        keywordMap.put("奖金", "奖金");
        keywordMap.put("投资", "投资");
        keywordMap.put("收益", "投资");
        keywordMap.put("利息", "投资");
        keywordMap.put("分红", "投资");
        
        return keywordMap;
    }
    
    private boolean isExpenseCategory(String categoryName) {
        String[] expenseKeywords = {"吃", "饭", "餐", "饮", "交通", "出行", "购物", "买", "娱乐", "玩", "医疗", "病", "教育", "学", "住房", "住", "火锅", "外卖", "超市", "商场", "游戏", "电影", "旅游", "医院", "药品", "培训", "学费", "房租", "房贷", "水电", "物业"};
        for (String keyword : expenseKeywords) {
            if (categoryName.contains(keyword)) {
                return true;
            }
        }
        return false;
    }
    
    private boolean isIncomeCategory(String categoryName) {
        String[] incomeKeywords = {"工资", "奖金", "投资", "收益", "收入", "利息", "分红", "奖"};
        for (String keyword : incomeKeywords) {
            if (categoryName.contains(keyword)) {
                return true;
            }
        }
        return false;
    }
    
    private boolean isCategoryMatch(String input, String categoryName) {
        // 简单的匹配逻辑
        if (input.equals(categoryName)) {
            return true;
        }
        if (input.contains(categoryName) || categoryName.contains(input)) {
            return true;
        }
        // 基于首字符匹配
        if (input.length() > 0 && categoryName.length() > 0 && 
            input.charAt(0) == categoryName.charAt(0)) {
            return true;
        }
        // 基于关键词匹配
        Map<String, String> keywordMap = buildKeywordMap();
        for (Map.Entry<String, String> entry : keywordMap.entrySet()) {
            if (input.contains(entry.getKey()) && categoryName.contains(entry.getValue())) {
                return true;
            }
        }
        return false;
    }

    private Integer getDefaultAccountId(int userId) throws SQLException {
        List<Account> accounts = accountDAO.getAccountsByUserId(userId);
        if (!accounts.isEmpty()) {
            return accounts.get(0).getId();
        }
        // 如果没有账户，创建一个默认账户
        // 这里简化处理，创建余额为0的账户
        // 实际应用中应该在用户注册时询问是否充值
        Account defaultAccount = new Account(userId, 0.0);
        accountDAO.saveAccount(defaultAccount);
        // 重新获取账户列表以获取新创建的账户ID
        accounts = accountDAO.getAccountsByUserId(userId);
        return accounts.isEmpty() ? null : accounts.get(0).getId();
    }

    public void shutdown() {
        if (arkService != null) {
            arkService.shutdownExecutor();
        }
    }
    
    // 创建LedgerRecord对象的辅助方法
    private LedgerRecord createLedgerRecord(JsonNode node, int userId, String userInput) {
        // 提取字段，添加空值检查
        double amount = node.has("amount") ? node.get("amount").asDouble() : 0.0;
        String category = node.has("category") ? node.get("category").asText() : "其他";
        String note = node.has("note") ? node.get("note").asText() : "";
        
        // 处理日期
        Date date = new Date();
        if (node.has("date")) {
            try {
                date = new java.text.SimpleDateFormat("yyyy-MM-dd").parse(node.get("date").asText());
            } catch (Exception e) {
                // 日期解析失败，使用当前日期
            }
        }
        
        // 创建 LedgerRecord 对象
        LedgerRecord record = new LedgerRecord(userId, amount, category, note, userInput, date);
        
        // 设置分类ID
        try {
            Integer categoryId = findCategoryId(category, userId);
            record.setCategoryId(categoryId);
            
            // 提取并设置子类别ID
            if (categoryId != null) {
                // 优先使用note作为子类别，因为AI模型返回的note通常更准确
                String subcategory = note;
                // 如果note为空，尝试从用户输入中提取子类别信息
                if (subcategory == null || subcategory.isEmpty()) {
                    subcategory = extractSubcategory(userInput, category, amount);
                }
                // 确保子类别不为空
                if (!subcategory.isEmpty()) {
                    // 查找或创建子类别
                    int subcategoryId = categoryDAO.findOrCreateSubcategory(subcategory, categoryId, userId);
                    record.setSubcategoryId(subcategoryId);
                }
            }
        } catch (SQLException e) {
            // 分类查找失败，忽略
        }
        
        // 设置账户ID
        try {
            Integer accountId = getDefaultAccountId(userId);
            record.setAccountId(accountId);
        } catch (SQLException e) {
            // 账户查找失败，忽略
        }
        
        // 处理操作类型和目标ID
        if (node.has("action")) {
            record.setAction(node.get("action").asText());
        }
        if (node.has("targetId")) {
            try {
                int targetId = node.get("targetId").asInt();
                if (targetId != 0) {
                    record.setTargetId(targetId);
                }
            } catch (Exception e) {
                // ID解析失败，忽略
            }
        }
        
        return record;
    }

    // 从用户输入中提取子类别
    private String extractSubcategory(String userInput, String category, double amount) {
        // 转换为小写以便匹配
        String input = userInput.toLowerCase();
        
        // 1. 根据金额精确定位用户输入中的具体项目
        // 查找包含金额的部分
        String amountStr = String.valueOf(amount);
        int amountIndex = input.indexOf(amountStr);
        if (amountIndex != -1) {
            // 向前查找"花了"关键词
            int spendIndex = input.lastIndexOf("花了", amountIndex);
            if (spendIndex != -1) {
                // 查找前面的逗号或句号，确定当前项目的开始位置
                int startIndex = input.lastIndexOf("，", spendIndex);
                if (startIndex == -1) {
                    startIndex = input.lastIndexOf(",", spendIndex);
                }
                if (startIndex == -1) {
                    startIndex = 0;
                } else {
                    startIndex += 1; // 跳过逗号
                }
                
                String activity = input.substring(startIndex, spendIndex).trim();
                // 移除"我"、"今天"、"昨天"等前缀
                activity = activity.replaceAll("我|今天|昨天|上午|下午|晚上|去|在", "").trim();
                if (!activity.isEmpty()) {
                    return activity;
                }
            }
        }
        
        // 2. 对于收入类型，尝试提取具体来源
        if (category.contains("收入")) {
            // 提取"中了"、"获得"、"收到"等关键词后面的内容
            String[] incomeKeywords = {"中了", "获得", "收到", "赚了", "赢了"};
            for (String keyword : incomeKeywords) {
                int keywordIndex = input.indexOf(keyword);
                if (keywordIndex != -1) {
                    String source = input.substring(keywordIndex + keyword.length()).trim();
                    // 移除金额部分和其他无关内容
                    source = source.replaceAll("\\d+.*$", "").trim();
                    source = source.replaceAll("[，,。.！!？?]", "").trim();
                    if (!source.isEmpty()) {
                        return source;
                    }
                }
            }
        }
        
        // 3. 尝试从整个输入中提取可能的活动或项目
        // 移除常见的前缀和后缀
        String cleanedInput = input;
        cleanedInput = cleanedInput.replaceAll("我|今天|昨天|上午|下午|晚上|去|在", "").trim();
        cleanedInput = cleanedInput.replaceAll("花了.*$", "").trim();
        cleanedInput = cleanedInput.replaceAll("\\d+.*$", "").trim();
        cleanedInput = cleanedInput.replaceAll("[，,。.！!？?]", "").trim();
        
        if (!cleanedInput.isEmpty()) {
            return cleanedInput;
        }
        
        // 4. 作为最后的尝试，使用AI模型来提取子类别
        // 这里可以调用豆包API来分析用户输入并提取子类别
        // 但为了简化，我们暂时返回空字符串，让调用方使用note作为子类别
        return "";
    }
    
    // 查看数据库中的所有记录
    public String viewAllRecords() throws Exception {
        String sql = "SELECT * FROM records";
        System.out.println("查看所有记录SQL: " + sql);
        
        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;
        StringBuilder resultData = new StringBuilder();
        
        try {
            conn = DBUtils.getConnection();
            stmt = conn.createStatement();
            rs = stmt.executeQuery(sql);
            
            int columnCount = rs.getMetaData().getColumnCount();
            while (rs.next()) {
                for (int i = 1; i <= columnCount; i++) {
                    resultData.append(rs.getMetaData().getColumnName(i)).append(": ").append(rs.getString(i)).append(" | ");
                }
                resultData.append("\n");
            }
            
            if (resultData.length() == 0) {
                resultData.append("数据库中没有记录");
            }
        } finally {
            if (rs != null) rs.close();
            if (stmt != null) stmt.close();
            if (conn != null) conn.close();
        }
        
        return resultData.toString();
    }
}
