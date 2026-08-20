package net.zodiuss.addon.action;

import java.util.Locale;

public enum ProjectileActionTrigger {
    SHOOT("shoot"),
    ENTITY_HIT("entity_hit"),
    BLOCK_HIT("block_hit"),
    HIT("hit");

    private final String id;

    ProjectileActionTrigger(String id) {
        this.id = id;
    }

    public String id() {
        return this.id;
    }

    public static ProjectileActionTrigger parse(String value) throws IllegalArgumentException {
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "shoot" -> SHOOT;
            case "entity_hit" -> ENTITY_HIT;
            case "block_hit" -> BLOCK_HIT;
            case "hit" -> HIT;
            default -> throw new IllegalArgumentException("Unknown projectile action trigger '" + value + "'");
        };
    }
}
