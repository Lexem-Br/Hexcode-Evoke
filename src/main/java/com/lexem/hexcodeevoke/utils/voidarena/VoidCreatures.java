package com.lexem.hexcodeevoke.utils.voidarena;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class VoidCreatures {
    private static final List<VoidCreature> ALL = List.of(
            new VoidCreature("Void_Mannequin", false,
                    "Void_Mannequin_Lv1", "Void_Mannequin_Lv1_Minion", "Void_Mannequin_Lv2", "Void_Mannequin_Lv3", "Void_Mannequin_Lv4",
                    "Void_Mannequin_Archer_Lv1", "Void_Mannequin_Archer_Lv2"),
            new VoidCreature("Void_Creeping_Torch", false, "Void_Creeping_Torch", "Void_Creeping_Torch_Minion"),
            new VoidCreature("Void_Wisp_Torch", false, "Void_Wisp_Torch", "Void_Wisp_Torch_Minion"),
            new VoidCreature("Void_Chest_Spider", false, "Void_Chest_Spider"),
            new VoidCreature("Void_Baby_Chest_Spider", false, "Void_Baby_Chest_Spider"),
            new VoidCreature("Void_Mannequin_Mage", false, "Void_Mannequin_Mage"),
            new VoidCreature("Void_Golem", true, "Void_Golem")
    );
    private static final Map<String, VoidCreature> BY_ROLE = new HashMap<>();

    static {
        for (VoidCreature creature : ALL) {
            for (String role : creature.roles()) {
                BY_ROLE.put(role, creature);
            }
        }
    }

    private VoidCreatures() {
    }

    @Nonnull
    public static List<VoidCreature> getAll() {
        return ALL;
    }

    @Nullable
    public static VoidCreature byRole(@Nullable String roleName) {
        return roleName != null ? BY_ROLE.get(roleName) : null;
    }

    public record VoidCreature(@Nonnull String id, boolean hasWeakness, @Nonnull String... roles) {
        @Nonnull
        public String nameKey() {
            return "evoke.npcRoles." + id + ".name";
        }

        @Nonnull
        public String textKey(@Nonnull String section) {
            return "evoke.book.void_creatures." + id + "." + section;
        }

        @Nonnull
        public String imagePath() {
            return "Icons/ModelsGenerated/" + id + ".png";
        }

        @Nonnull
        public String silhouettePath() {
            return "UI/Custom/Images/VoidCreatures/" + id + ".png";
        }
    }
}
