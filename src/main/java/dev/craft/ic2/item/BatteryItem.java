package dev.craft.ic2.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * RE battery, energy crystal and lapotron crystal (IC2 {@code ItemBattery}). The RE battery merges IC2's separate
 * empty and charged items: without charge it shows no charge bar, as {@code itemBatREDischarged} did.
 * Phase 54 ({@code docs/spec/54-energie-nachtraege.md} §3): all of them stack to 16 in any charge state; only
 * identical charges merge, and a stack of more than one is never charged or discharged ({@link ElectricItems}).
 */
public class BatteryItem extends Item implements ElectricItem {
    public static final int STACK_SIZE = 16;

    private final int maxCharge;
    private final int transferLimit;
    private final int tier;
    /** RE battery only: separate empty state and right click discharging into the hotbar. */
    private final boolean reBattery;

    public BatteryItem(Properties properties, int maxCharge, int transferLimit, int tier, boolean reBattery) {
        super(properties.stacksTo(STACK_SIZE).setNoRepair());
        this.maxCharge = maxCharge;
        this.transferLimit = transferLimit;
        this.tier = tier;
        this.reBattery = reBattery;
    }

    @Override
    public int getMaxCharge() {
        return maxCharge;
    }

    @Override
    public int getTransferLimit() {
        return transferLimit;
    }

    @Override
    public int getTier() {
        return tier;
    }

    @Override
    public boolean canProvideEnergy() {
        return true;
    }

    public boolean isEmptyState(ItemStack stack) {
        return reBattery && ElectricItems.getCharge(stack) <= 0;
    }

    /**
     * Before Phase 54 RE and lithium batteries patched their stack size (1 when charged, removed when empty). Setting
     * the default value drops that patch again ({@code remove} would also hide the item's own default), so old
     * batteries stack again.
     */
    @Override
    public void onChargeChanged(ItemStack stack, int charge) {
        resetStackSize(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide()) {
            resetStackSize(stack);
        }
    }

    private static void resetStackSize(ItemStack stack) {
        if (stack.getMaxStackSize() != STACK_SIZE) {
            stack.set(DataComponents.MAX_STACK_SIZE, STACK_SIZE);
        }
    }

    /** Icon step 0 (empty) … 4 (full), IC2 {@code getIconFromDamage}. */
    public int getIconLevel(ItemStack stack) {
        if (isEmptyState(stack)) {
            return 0;
        }
        int damage = getChargeDamage(stack);
        if (damage <= 1) {
            return 4;
        } else if (damage <= 8) {
            return 3;
        } else if (damage <= 14) {
            return 2;
        }
        return damage <= 20 ? 1 : 0;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return !isEmptyState(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return ElectricItems.barWidth(this, stack);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return ElectricItems.barColor(this, stack);
    }

    /** Charged RE battery: discharges into electric non-battery items of the hotbar. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && reBattery && !isEmptyState(stack)) {
            boolean transferred = false;
            for (int i = 0; i < Inventory.getSelectionSize(); i++) {
                ItemStack target = player.getInventory().getItem(i);
                if (target.getItem() instanceof ElectricItem item && !(target.getItem() instanceof BatteryItem)) {
                    int transfer = ElectricItems.discharge(stack, 2 * transferLimit, item.getTier(), true, true);
                    transfer = ElectricItems.charge(target, transfer, tier, true, false);
                    ElectricItems.discharge(stack, transfer, item.getTier(), true, false);
                    if (transfer > 0) {
                        transferred = true;
                    }
                }
            }
            if (transferred) {
                player.containerMenu.broadcastChanges();
            }
        }
        return InteractionResultHolder.pass(stack);
    }
}
