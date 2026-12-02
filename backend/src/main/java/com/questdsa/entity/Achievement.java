package com.questdsa.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "achievements")
public class Achievement {

    @Id
    @Column(length = 50)
    private String id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private String description;

    @Column(name = "badge_icon", nullable = false, length = 50)
    private String badgeIcon;

    @Column(name = "color_hex", nullable = false, length = 10)
    private String colorHex;

    @Column(name = "xp_reward", nullable = false)
    private int xpReward;

    @Column(nullable = false)
    private String criteria;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    public Achievement() {}

    public Achievement(String id, String name, String description, String badgeIcon,
                       String colorHex, int xpReward, String criteria, int displayOrder) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.badgeIcon = badgeIcon;
        this.colorHex = colorHex;
        this.xpReward = xpReward;
        this.criteria = criteria;
        this.displayOrder = displayOrder;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getBadgeIcon() { return badgeIcon; }
    public void setBadgeIcon(String badgeIcon) { this.badgeIcon = badgeIcon; }

    public String getColorHex() { return colorHex; }
    public void setColorHex(String colorHex) { this.colorHex = colorHex; }

    public int getXpReward() { return xpReward; }
    public void setXpReward(int xpReward) { this.xpReward = xpReward; }

    public String getCriteria() { return criteria; }
    public void setCriteria(String criteria) { this.criteria = criteria; }

    public int getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
}
