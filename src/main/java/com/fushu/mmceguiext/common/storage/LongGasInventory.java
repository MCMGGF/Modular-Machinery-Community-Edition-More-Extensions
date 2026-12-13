package com.fushu.mmceguiext.common.storage;

import com.mekeng.github.common.me.inventory.IGasInventoryHost;
import com.mekeng.github.common.me.inventory.impl.GasInventory;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.GasTank;
import net.minecraft.nbt.NBTTagCompound;

import javax.annotation.Nullable;

/**
 * Long-backed gas slots used by MMCEME AE buses.
 *
 * <p>The Mekanism capability exposed by {@link #getTanks()} is intentionally
 * an int-sized compatibility view. Machine requirements and AE transfers use
 * the long methods directly.</p>
 */
public final class LongGasInventory extends GasInventory {
    private static final String SIZE_TAG = "size";
    private static final String CAPACITY_TAG = "capacity";
    private static final String STACK_TAG = "stored";
    private static final String AMOUNT_TAG = "longAmount";

    private final GasStack[] prototypes;
    private final long[] amounts;
    private final GasTank[] legacyViews;
    @Nullable
    private final IGasInventoryHost host;
    private long capacity;

    public LongGasInventory(int slotCount, long capacity, @Nullable IGasInventoryHost host) {
        // GasInventory's concrete type is part of the bus API. Its notifying
        // tanks would send changes even on a read-only refresh of the view.
        super(0, 1);
        int slots = Math.max(1, slotCount);
        this.prototypes = new GasStack[slots];
        this.amounts = new long[slots];
        this.legacyViews = new GasTank[slots];
        this.host = host;
        this.capacity = sanitizeCapacity(capacity);
        for (int i = 0; i < slots; i++) {
            this.legacyViews[i] = new GasTank(toLegacyAmount(this.capacity));
        }
    }

    public LongGasInventory(int slotCount, long capacity) {
        this(slotCount, capacity, null);
    }

    @Override
    public synchronized int size() {
        return this.prototypes.length;
    }

    @Override
    public synchronized boolean usable(int slot) {
        return slot >= 0 && slot < this.prototypes.length && this.capacity > 0L;
    }

    /**
     * Returns a refreshed int-sized view for Mekanism/Energistics callers.
     */
    @Override
    public synchronized GasTank[] getTanks() {
        for (int slot = 0; slot < this.legacyViews.length; slot++) {
            GasTank view = this.legacyViews[slot];
            view.setMaxGas(toLegacyAmount(this.capacity));
            GasStack prototype = this.prototypes[slot];
            if (prototype == null || this.amounts[slot] <= 0L) {
                view.setGas(null);
            } else {
                GasStack copy = prototype.copy();
                copy.amount = toLegacyAmount(this.amounts[slot]);
                view.setGas(copy);
            }
        }
        return this.legacyViews;
    }

    @Override
    @Nullable
    public synchronized GasStack getGasStack(int slot) {
        if (!usable(slot) || this.prototypes[slot] == null || this.amounts[slot] <= 0L) {
            return null;
        }
        GasStack result = this.prototypes[slot].copy();
        result.amount = toLegacyAmount(this.amounts[slot]);
        return result;
    }

    @Nullable
    public synchronized Gas getGasType(int slot) {
        return slot >= 0 && slot < this.prototypes.length && this.prototypes[slot] != null
            ? this.prototypes[slot].getGas()
            : null;
    }

    public synchronized long getAmount(int slot) {
        return slot >= 0 && slot < this.amounts.length ? Math.max(0L, this.amounts[slot]) : 0L;
    }

    public synchronized long getCapacity() {
        return this.capacity;
    }

    @Override
    public synchronized int addGas(int slot, GasStack stack, boolean simulate) {
        return toLegacyAmount(addGasLong(slot, stack, stack == null ? 0L : stack.amount, !simulate));
    }

    public synchronized long addGasLong(int slot, @Nullable GasStack stack, long requested, boolean doTransfer) {
        if (!usable(slot) || stack == null || stack.getGas() == null || requested <= 0L) {
            return 0L;
        }
        GasStack current = this.prototypes[slot];
        if (current != null && current.getGas() != stack.getGas()) {
            return 0L;
        }
        long free = Math.max(0L, this.capacity - this.amounts[slot]);
        long moved = Math.min(Math.max(0L, requested), free);
        if (doTransfer && moved > 0L) {
            if (current == null) {
                current = stack.copy();
                current.amount = 1;
                this.prototypes[slot] = current;
            }
            this.amounts[slot] += moved;
            notifyChanged(slot);
        }
        return moved;
    }

    @Override
    @Nullable
    public synchronized GasStack removeGas(int slot, GasStack stack, boolean simulate) {
        long moved = removeGasLong(slot, stack, stack == null ? 0L : stack.amount, !simulate);
        if (moved <= 0L || stack == null) {
            return null;
        }
        GasStack result = stack.copy();
        result.amount = toLegacyAmount(moved);
        return result;
    }

    public synchronized long removeGasLong(int slot, @Nullable GasStack stack, long requested, boolean doTransfer) {
        if (!usable(slot) || stack == null || stack.getGas() == null || requested <= 0L) {
            return 0L;
        }
        GasStack current = this.prototypes[slot];
        if (current == null || current.getGas() != stack.getGas()) {
            return 0L;
        }
        long moved = Math.min(Math.max(0L, requested), Math.max(0L, this.amounts[slot]));
        if (doTransfer && moved > 0L) {
            this.amounts[slot] -= moved;
            if (this.amounts[slot] <= 0L) {
                this.amounts[slot] = 0L;
                this.prototypes[slot] = null;
            }
            notifyChanged(slot);
        }
        return moved;
    }

    @Override
    @Nullable
    public synchronized GasStack removeGas(int slot, int amount, boolean simulate) {
        GasStack current = getGasStack(slot);
        if (current == null) {
            return null;
        }
        return removeGas(slot, current.withAmount(amount), simulate);
    }

    @Override
    public synchronized void setGas(int slot, @Nullable GasStack stack) {
        if (stack == null) {
            setGasLong(slot, null, 0L);
        } else {
            setGasLong(slot, stack, Math.max(0L, stack.amount));
        }
    }

    public synchronized void setGasLong(int slot, @Nullable GasStack stack, long amount) {
        if (slot < 0 || slot >= this.prototypes.length) {
            return;
        }
        long sanitized = Math.max(0L, amount);
        if (stack == null || stack.getGas() == null || sanitized <= 0L) {
            this.prototypes[slot] = null;
            this.amounts[slot] = 0L;
        } else {
            GasStack copy = stack.copy();
            copy.amount = 1;
            this.prototypes[slot] = copy;
            this.amounts[slot] = sanitized;
        }
        notifyChanged(slot);
    }

    @Override
    public synchronized void setCap(int capacity) {
        setCapacity(capacity);
    }

    public synchronized void setCapacity(long capacity) {
        this.capacity = sanitizeCapacity(capacity);
        for (int slot = 0; slot < this.legacyViews.length; slot++) {
            this.legacyViews[slot].setMaxGas(toLegacyAmount(this.capacity));
        }
    }

    @Override
    public NBTTagCompound save() {
        return saveLong();
    }

    @Override
    public void load(NBTTagCompound data) {
        loadLong(data);
    }

    public synchronized NBTTagCompound saveLong() {
        NBTTagCompound result = new NBTTagCompound();
        result.setInteger(SIZE_TAG, this.prototypes.length);
        result.setLong(CAPACITY_TAG, this.capacity);
        for (int slot = 0; slot < this.prototypes.length; slot++) {
            GasStack prototype = this.prototypes[slot];
            if (prototype == null || this.amounts[slot] <= 0L) {
                continue;
            }
            NBTTagCompound entry = new NBTTagCompound();
            // GasInventory.load reads GasTank's stored/maxGas pair. Keep that
            // view usable while the full quantity lives alongside it.
            entry.setTag(STACK_TAG, getGasStack(slot).write(new NBTTagCompound()));
            entry.setInteger("maxGas", toLegacyAmount(this.capacity));
            entry.setLong(AMOUNT_TAG, this.amounts[slot]);
            result.setTag("#" + slot, entry);
        }
        return result;
    }

    /**
     * Reads the new long format and accepts the old GasInventory format.
     */
    public synchronized void loadLong(@Nullable NBTTagCompound data) {
        clearWithoutNotify();
        if (data == null) {
            return;
        }
        for (int slot = 0; slot < this.prototypes.length; slot++) {
            String key = "#" + slot;
            if (!data.hasKey(key, 10)) {
                continue;
            }
            NBTTagCompound entry = data.getCompoundTag(key);
            NBTTagCompound stackData = entry;
            if (entry.hasKey(STACK_TAG, 10)) {
                stackData = entry.getCompoundTag(STACK_TAG);
            } else if (entry.hasKey("stack", 10)) {
                stackData = entry.getCompoundTag("stack");
            }
            GasStack stack = GasStack.readFromNBT(stackData);
            if (stack == null || stack.getGas() == null) {
                continue;
            }
            long amount = entry.hasKey(AMOUNT_TAG, 4)
                ? entry.getLong(AMOUNT_TAG)
                : Math.max(0L, stack.amount);
            if (amount > 0L) {
                setGasLongWithoutNotify(slot, stack, amount);
            }
        }
    }

    /**
     * Imports the old Mekanism/Energistics GasInventory format. Values in the
     * old format are necessarily int-sized, but importing them here keeps
     * existing worlds and dropped blocks intact.
     */
    public void loadLegacy(@Nullable NBTTagCompound data) {
        loadLong(data);
    }

    private void clearWithoutNotify() {
        for (int slot = 0; slot < this.prototypes.length; slot++) {
            this.prototypes[slot] = null;
            this.amounts[slot] = 0L;
        }
    }

    private void setGasLongWithoutNotify(int slot, GasStack stack, long amount) {
        GasStack copy = stack.copy();
        copy.amount = 1;
        this.prototypes[slot] = copy;
        this.amounts[slot] = Math.max(0L, amount);
    }

    private void notifyChanged(int slot) {
        if (this.host != null) {
            this.host.onGasInventoryChanged(this, slot);
        }
    }

    private static long sanitizeCapacity(long value) {
        return Math.max(1L, value);
    }

    private static int toLegacyAmount(long value) {
        return value >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) Math.max(0L, value);
    }
}
