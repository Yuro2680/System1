package com.doubao.model;

import java.util.Date;

public class Category {
    private Integer id;
    private String name;
    private String type;
    private Integer userId;
    private Date createdAt;
    private Date updatedAt;

    public Category() {
    }

    public Category(String name, String type, Integer userId) {
        this.name = name;
        this.type = type;
        this.userId = userId;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Integer getUserId() {
        return userId;
    }

    public void setUserId(Integer userId) {
        this.userId = userId;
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

    public boolean isSystemCategory() {
        return userId == null;
    }
}
