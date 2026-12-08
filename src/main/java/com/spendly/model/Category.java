package com.spendly.model;

public class Category {
    private int categoryId;
    private Integer userId;
    private String name;
    private String type;

    public Category() {}

    public Category(int categoryId, Integer userId, String name, String type) {
        this.categoryId = categoryId;
        this.userId = userId;
        this.name = name;
        this.type = type;
    }

    public int getCategoryId() { return categoryId; }
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }

    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public boolean isDefault() { return userId == null; }

    @Override
    public String toString() { return name; }
}
