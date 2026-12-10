package com.pvz2mod.entity;

public enum PlantKind {
    SUNFLOWER("sunflower", 50, 80.0, 0.0, 0),
    PEASHOOTER("peashooter", 100, 80.0, 10.0, 30),
    REPEATER("repeater", 200, 80.0, 10.0, 30),
    WALLNUT("wallnut", 50, 400.0, 0.0, 0),
    CHERRY_BOMB("cherry_bomb", 150, 120.0, 60.0, 30),
    SNOW_PEA("snow_pea", 175, 80.0, 10.0, 30),
    PUFF_SHROOM("puff_shroom", 0, 60.0, 7.0, 28),
    KERNEL_PULT("kernel_pult", 100, 80.0, 9.0, 34),
    SNAPDRAGON("snapdragon", 150, 100.0, 14.0, 32),
    BLOOMERANG("bloomerang", 175, 90.0, 11.0, 32);

    public final String id;
    public final int sunCost;
    public final double maxHealth;
    public final double damage;
    public final int attackIntervalTicks;

    PlantKind(String id, int sunCost, double maxHealth, double damage, int attackIntervalTicks) {
        this.id = id;
        this.sunCost = sunCost;
        this.maxHealth = maxHealth;
        this.damage = damage;
        this.attackIntervalTicks = attackIntervalTicks;
    }
}
