package dev.visorcompat.tacz.server;

import com.tacz.guns.api.item.IGun;
import com.tacz.guns.item.ModernKineticGunScriptAPI;
import dev.visorcompat.tacz.physical.MagazineReservation;
import net.minecraft.world.item.ItemStack;

/** TaCZ item storage shared by both server routes. No stack copies or slot writes. */
enum PhysicalInventory implements MagazineReservation.Storage<ItemStack> {
    INSTANCE;

    public int count(ItemStack stack) {
        return IGun.getIGunOrNull(stack).getCurrentAmmoCount(stack);
    }
    public void count(ItemStack stack, int value) {
        IGun.getIGunOrNull(stack).setCurrentAmmoCount(stack, value);
    }
    public Integer read(ItemStack stack, String key) {
        return stack.hasTag() && stack.getTag().contains(key) ? stack.getTag().getInt(key) : null;
    }
    public void save(ItemStack stack, String key, int value) {
        stack.getOrCreateTag().putInt(key, value);
    }
    public void clear(ItemStack stack, String key) {
        stack.getTag().remove(key);
    }

    static boolean recover(ItemStack stack, MagazineReservation reservation) {
        return stack.hasTag() && stack.getTag().contains(reservation.key)
            && IGun.getIGunOrNull(stack) != null && reservation.restore(INSTANCE, stack);
    }

    /** Called only after the reload event and a fresh check of the operator binding. */
    static boolean insert(PhysicalItemSession<ItemStack> session, int slot, ItemStack current, ModernKineticGunScriptAPI api) {
        if (!session.commitInsertion(slot, current)) return false;
        int needed = Math.max(0, api.getNeededAmmoAmount());
        boolean consume = api.isReloadingNeedConsumeAmmo() && !api.getGunIndex().getGunData().getReloadData().isInfinite();
        if (needed > 0) api.putAmmoInMagazine(consume ? api.consumeAmmoFromPlayer(needed) : needed);
        return true;
    }
}
