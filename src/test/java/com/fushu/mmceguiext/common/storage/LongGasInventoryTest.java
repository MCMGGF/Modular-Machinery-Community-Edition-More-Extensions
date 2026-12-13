package com.fushu.mmceguiext.common.storage;

import com.mekeng.github.common.me.inventory.impl.GasInventory;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasRegistry;
import mekanism.api.gas.GasStack;
import mekanism.api.gas.GasTank;
import github.kasuminova.mmce.common.util.GasInventoryHandler;
import net.minecraft.nbt.NBTTagCompound;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class LongGasInventoryTest {
    private static Gas hydrogen;
    private static Gas oxygen;

    @BeforeClass
    public static void registerTestGases() {
        hydrogen = register("mmceme_long_inventory_hydrogen");
        oxygen = register("mmceme_long_inventory_oxygen");
    }

    @Test
    public void storesLongAmountsAndExposesBoundedCompatibilityView() {
        LongGasInventory inventory = new LongGasInventory(1, Long.MAX_VALUE);
        long amount = (long) Integer.MAX_VALUE + 10_000L;

        assertEquals(amount, inventory.addGasLong(0, new GasStack(hydrogen, 1), amount, true));
        assertEquals(amount, inventory.getAmount(0));
        assertEquals(Integer.MAX_VALUE, inventory.getGasStack(0).amount);
        assertEquals(Integer.MAX_VALUE, inventory.getTanks()[0].getStored());
        assertEquals(Integer.MAX_VALUE, inventory.getTanks()[0].getMaxGas());
    }

    @Test
    public void simulationDoesNotChangeLongState() {
        LongGasInventory inventory = new LongGasInventory(1, Long.MAX_VALUE);
        inventory.setGasLong(0, new GasStack(hydrogen, 1), 9_000_000_000L);

        assertEquals(2_000_000_000L, inventory.removeGasLong(
            0,
            new GasStack(hydrogen, 1),
            2_000_000_000L,
            false
        ));
        assertEquals(9_000_000_000L, inventory.getAmount(0));
        assertEquals(2_000_000_000L, inventory.addGasLong(
            0,
            new GasStack(hydrogen, 1),
            2_000_000_000L,
            false
        ));
        assertEquals(9_000_000_000L, inventory.getAmount(0));
    }

    @Test
    public void differentGasesCannotShareASlot() {
        LongGasInventory inventory = new LongGasInventory(1, 1_000L);
        assertEquals(500L, inventory.addGasLong(0, new GasStack(hydrogen, 1), 500L, true));
        assertEquals(0L, inventory.addGasLong(0, new GasStack(oxygen, 1), 500L, true));
        assertEquals(hydrogen, inventory.getGasType(0));
        assertEquals(500L, inventory.getAmount(0));
    }

    @Test
    public void longFormatRoundTripsAmountsAndTypes() {
        LongGasInventory original = new LongGasInventory(2, 12_000_000_000L);
        original.setGasLong(0, new GasStack(hydrogen, 1), 8_000_000_000L);
        original.setGasLong(1, new GasStack(oxygen, 1), 12_000_000_000L);

        LongGasInventory restored = new LongGasInventory(2, 12_000_000_000L);
        restored.loadLong(original.saveLong());

        assertEquals(8_000_000_000L, restored.getAmount(0));
        assertEquals(12_000_000_000L, restored.getAmount(1));
        assertEquals(hydrogen, restored.getGasType(0));
        assertEquals(oxygen, restored.getGasType(1));
    }

    @Test
    public void importsRealLegacyTanksAndRetainsOverflowAcrossSaveAndReload() {
        GasInventory legacy = new GasInventory(3, 400_000);
        // A plain Mekanism tank allows the real GasInventory serializer to
        // run without booting AE's network notification infrastructure.
        GasTank tank = new GasTank(400_000);
        tank.setGas(new GasStack(oxygen, 365_000));
        legacy.getTanks()[2] = tank;
        LongGasInventory migrated = new LongGasInventory(3, 500);
        migrated.loadLegacy(legacy.save());
        assertNull(migrated.getGasStack(0));
        assertEquals(365_000L, migrated.getAmount(2));
        assertEquals(oxygen, migrated.getGasType(2));
        assertEquals(0, migrated.addGas(2, new GasStack(oxygen, 1), false));

        GasInventory compatibilityView = migrated;
        LongGasInventory restored = new LongGasInventory(3, 500);
        restored.load(compatibilityView.save());
        assertEquals(365_000L, restored.getAmount(2));
        assertEquals(oxygen, restored.getGasType(2));
        assertEquals(500L, restored.getCapacity());
    }

    @Test
    public void legacyFormatMigratesIntoLongStorage() {
        NBTTagCompound legacy = new NBTTagCompound();
        NBTTagCompound slot = new GasStack(hydrogen, 123_456).write(new NBTTagCompound());
        legacy.setTag("#0", slot);

        LongGasInventory inventory = new LongGasInventory(1, 1_000_000L);
        inventory.loadLegacy(legacy);

        assertEquals(123_456L, inventory.getAmount(0));
        assertEquals(hydrogen, inventory.getGasType(0));
    }

    @Test
    public void removingTheWholeAmountClearsThePrototype() {
        LongGasInventory inventory = new LongGasInventory(1, 1_000L);
        inventory.setGasLong(0, new GasStack(hydrogen, 1), 1_000L);

        assertEquals(1_000L, inventory.removeGasLong(
            0,
            new GasStack(hydrogen, 1),
            Long.MAX_VALUE,
            true
        ));
        assertEquals(0L, inventory.getAmount(0));
        assertNull(inventory.getGasStack(0));
        assertFalse(inventory.getTanks()[0].getGas() != null);
    }

    @Test
    public void reducedCapacityDoesNotDiscardOverflow() {
        LongGasInventory inventory = new LongGasInventory(1, 10_000L);
        inventory.setGasLong(0, new GasStack(hydrogen, 1), 9_000L);
        inventory.setCapacity(1_000L);

        assertEquals(9_000L, inventory.getAmount(0));
        assertEquals(1_000, inventory.getTanks()[0].getMaxGas());
        assertNotNull(inventory.getGasStack(0));
    }

    private static Gas register(String name) {
        Gas existing = GasRegistry.getGas(name);
        if (existing != null) {
            return existing;
        }
        return GasRegistry.register(new Gas(name, name));
    }

    @Test
    public void inventoryBooleanUsesSimulationSemantics() {
        LongGasInventory inventory = new LongGasInventory(1, Long.MAX_VALUE);
        GasStack request = new GasStack(hydrogen, 100);
        assertEquals(100, inventory.addGas(0, request, true));
        assertEquals(0L, inventory.getAmount(0));
        assertEquals(100, inventory.addGas(0, request, false));
        assertEquals(100L, inventory.getAmount(0));
        assertEquals(100, inventory.removeGas(0, request, true).amount);
        assertEquals(100L, inventory.getAmount(0));
        assertEquals(100, inventory.removeGas(0, 100, false).amount);
        assertEquals(0L, inventory.getAmount(0));
    }

    @Test
    public void realMekanismAdapterDoesNotMutateDuringCapabilityQueries() {
        LongGasInventory inventory = new LongGasInventory(2, Long.MAX_VALUE);
        GasInventoryHandler handler = new GasInventoryHandler(inventory);
        GasStack request = new GasStack(hydrogen, 100);
        assertTrue(handler.canReceiveGas(null, hydrogen));
        assertEquals(0L, inventory.getAmount(0));
        assertEquals(100, handler.receiveGas(null, request, false));
        assertEquals(0L, inventory.getAmount(0));
        assertEquals(100, handler.receiveGas(null, request, true));
        assertEquals(100L, inventory.getAmount(0));
        assertTrue(handler.canDrawGas(null, hydrogen));
        assertEquals(100L, inventory.getAmount(0));
        assertEquals(100, handler.drawGas(request, false).amount);
        assertEquals(100L, inventory.getAmount(0));
        inventory.setGasLong(1, new GasStack(oxygen, 1), 200L);
        assertEquals(100, handler.drawGas(null, 300, true).amount);
        assertEquals(0L, inventory.getAmount(0));
        assertEquals(200L, inventory.getAmount(1));
    }
}
