package dev.visorcompat.tacz;

import dev.visorcompat.tacz.physical.HandOwnership;
import dev.visorcompat.tacz.physical.HandOwnership.Content;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Shared client/server inventory checks. Focus and pose validation remain platform-specific. */
public final class HandAccess {
    private HandAccess() {}

    private static Content content(ItemStack item) {
        if (item.isEmpty()) return Content.EMPTY;
        return Profiles.get(item) == null ? Content.OTHER : Content.PROFILED;
    }

    public static boolean single(Player player) {
        // Single has no stowed second binding. Preserve Visor's effective offhand.
        return HandOwnership.permits(false, content(player.getOffhandItem()));
    }

    public static boolean dual(Player player, int boundMain, int boundOff, int visorOff,
                               boolean offOwns, boolean ownerHeld, boolean helperHeld) {
        var inventory = player.getInventory();
        if (!HandOwnership.sameBinding(boundMain, boundOff, inventory.selected, visorOff)) return false;
        int owner = offOwns ? boundOff : boundMain;
        int helper = offOwns ? boundMain : boundOff;
        var selected = helper >= 0 && helper < 9 ? inventory.getItem(helper) : ItemStack.EMPTY;
        return HandOwnership.canAssist(owner, helper, ownerHeld, helperHeld,
            content(selected), content(inventory.offhand.get(0)));
    }
}
