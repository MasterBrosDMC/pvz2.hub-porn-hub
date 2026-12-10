package com.pvz2mod.entity;

public enum ZombieKind {
    NORMAL("pvz_zombie", 24.0, 0.19, 4.0, 1.0F),
    CONEHEAD("conehead_zombie", 46.0, 0.19, 4.0, 1.0F),
    BUCKETHEAD("buckethead_zombie", 78.0, 0.18, 4.5, 1.0F),
    GARGANTUAR("gargantuar", 220.0, 0.15, 18.0, 1.8F),
    MUMMY("mummy_zombie", 38.0, 0.21, 5.0, 1.0F);

    public final String id;
    public final double baseHealth;
    public final double speed;
    public final double damage;
    public final float scale;

    ZombieKind(String id, double baseHealth, double speed, double damage, float scale) {
        this.id = id;
        this.baseHealth = baseHealth;
        this.speed = speed;
        this.damage = damage;
        this.scale = scale;
    }
}
