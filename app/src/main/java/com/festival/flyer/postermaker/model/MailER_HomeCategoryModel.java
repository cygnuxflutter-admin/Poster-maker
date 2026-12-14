package com.festival.flyer.postermaker.model;

public class MailER_HomeCategoryModel {
    private final int id;
    private final String name;
    private final String iconUrl;
    private final String bgColor;
    private final String borderColor;
    private final String actionType;
    private final String catId;
    private final String catName;
    private final String actionUrl;
    private final int sortOrder;
    private final int isActive;

    public MailER_HomeCategoryModel(
            int id,
            String name,
            String iconUrl,
            String bgColor,
            String borderColor,
            String actionType,
            String catId,
            String catName,
            String actionUrl,
            int sortOrder,
            int isActive
    ) {
        this.id = id;
        this.name = name != null ? name : "";
        this.iconUrl = iconUrl != null ? iconUrl : "";
        this.bgColor = bgColor != null ? bgColor : "";
        this.borderColor = borderColor != null ? borderColor : "";
        this.actionType = actionType != null ? actionType : "";
        this.catId = catId != null ? catId : "";
        this.catName = catName != null ? catName : "";
        this.actionUrl = actionUrl != null ? actionUrl : "";
        this.sortOrder = sortOrder;
        this.isActive = isActive;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getIconUrl() { return iconUrl; }
    public String getBgColor() { return bgColor; }
    public String getBorderColor() { return borderColor; }
    public String getActionType() { return actionType; }
    public String getCatId() { return catId; }
    public String getCatName() { return catName; }
    public String getActionUrl() { return actionUrl; }
    public int getSortOrder() { return sortOrder; }
    public int getIsActive() { return isActive; }
}
