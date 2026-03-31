package com.doubao.model;

import java.util.Date;

public class Budget {
    private Integer id;
    private Integer userId;
    private Integer categoryId;
    private Integer subcategoryId;
    private Double amount;
    private Date startDate;
    private Date endDate;
    private String budgetType;
    private String status;
    private String description;
    private Date createdAt;
    private Date updatedAt;

    public Budget() {
    }

    public Budget(Integer userId, Integer categoryId, Integer subcategoryId, Double amount, Date startDate, Date endDate) {
        this.userId = userId;
        this.categoryId = categoryId;
        this.subcategoryId = subcategoryId;
        this.amount = amount;
        this.startDate = startDate;
        this.endDate = endDate;
        this.budgetType = "monthly";
        this.status = "active";
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
    }

    public Integer getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Integer categoryId) {
        this.categoryId = categoryId;
    }

    public Integer getSubcategoryId() {
        return subcategoryId;
    }

    public void setSubcategoryId(Integer subcategoryId) {
        this.subcategoryId = subcategoryId;
    }

    public Double getAmount() {
        return amount;
    }

    public void setAmount(Double amount) {
        this.amount = amount;
    }

    public Date getStartDate() {
        return startDate;
    }

    public void setStartDate(Date startDate) {
        this.startDate = startDate;
    }

    public Date getEndDate() {
        return endDate;
    }

    public void setEndDate(Date endDate) {
        this.endDate = endDate;
    }

    public String getBudgetType() {
        return budgetType;
    }

    public void setBudgetType(String budgetType) {
        this.budgetType = budgetType;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public Date getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Date updatedAt) {
        this.updatedAt = updatedAt;
    }

    public boolean isTotalBudget() {
        return categoryId == null;
    }

    public boolean isSubcategoryBudget() {
        return subcategoryId != null;
    }
}
