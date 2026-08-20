package net.zodiuss.addon.action;

import java.util.Locale;

public enum ActionTrigger {
    EQUIPPED("equipped"),
    HELD("held"),
    RIGHT_CLICK("right_click"),
    INVENTORY("inventory"),
    HIT("hit"),
    EAT("eat");

    private final String id;

    ActionTrigger(String id) {
        this.id = id;
    }

    public String id() {
        return this.id;
    }

    public static ActionTrigger parse(String value) throws IllegalArgumentException {
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "equipped" -> EQUIPPED;
            case "held" -> HELD;
            case "right_click" -> RIGHT_CLICK;
            case "inventory" -> INVENTORY;
            case "hit" -> HIT;
            case "eat" -> EAT;
            default -> throw new IllegalArgumentException("Unknown action trigger '" + value + "'");
        };
    }
}
