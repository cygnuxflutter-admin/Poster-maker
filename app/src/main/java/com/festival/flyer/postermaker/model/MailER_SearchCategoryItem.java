package com.festival.flyer.postermaker.model;

public class MailER_SearchCategoryItem {

    public enum CategoryType {
        TEMPLATE,
        BACKGROUND
    }

    private final String id;
    private final String name;
    private final String thumb;
    private final CategoryType type;
    private final int postCount;

    public MailER_SearchCategoryItem(String id, String name, String thumb, CategoryType type, int postCount) {
        this.id = id;
        this.name = name;
        this.thumb = thumb;
        this.type = type;
        this.postCount = postCount;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getThumb() {
        return thumb;
    }

    public CategoryType getType() {
        return type;
    }

    public int getPostCount() {
        return postCount;
    }
}
