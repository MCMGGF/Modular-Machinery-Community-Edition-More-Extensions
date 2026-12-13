package com.fushu.mmceguiext.common.storage;

import com.fushu.mmceguiext.common.tile.TileCustomAEMixedInputBus;
import com.fushu.mmceguiext.common.tile.TileCustomAEMixedOutputBus;
import com.mekeng.github.common.me.inventory.impl.GasInventory;
import mekanism.api.gas.Gas;
import mekanism.api.gas.GasStack;
import net.minecraft.init.Bootstrap;
import org.junit.BeforeClass;
import org.junit.Test;
import sun.misc.Unsafe;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

public class MixedBusGasTransferTest {
    @BeforeClass
    public static void bootstrap() {
        if (!Bootstrap.isRegistered()) {
            Bootstrap.register();
        }
    }

    @Test
    public void bothBusTypesPreserveGasIdentityAndSimulation() throws Exception {
        for (Class<?> busType : new Class<?>[] {
            TileCustomAEMixedInputBus.class, TileCustomAEMixedOutputBus.class
        }) {
            Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
            unsafeField.setAccessible(true);
            Object bus = ((Unsafe) unsafeField.get(null)).allocateInstance(busType);
            LongGasInventory inventory = new LongGasInventory(3, 1000L);
            Gas hydrogen = new Gas("transfer_hydrogen", "transfer_hydrogen");
            Gas oxygen = new Gas("transfer_oxygen", "transfer_oxygen");
            inventory.setGasLong(0, new GasStack(hydrogen, 1), 100L);
            inventory.setGasLong(1, new GasStack(oxygen, 1), 200L);
            inventory.setGasLong(2, new GasStack(hydrogen, 1), 50L);
            set(bus, "gasTanks", inventory);
            if (busType == TileCustomAEMixedInputBus.class) {
                set(bus, "gasConfig", new GasInventory(3));
            }
            set(bus, "activeGasSlots", 3);
            set(bus, "definitionId", "");
            Method draw = busType.getDeclaredMethod("drawActiveGas", int.class, boolean.class);
            draw.setAccessible(true);
            GasStack simulated = (GasStack) draw.invoke(bus, 300, false);
            assertEquals(150, simulated.amount);
            assertSame(hydrogen, simulated.getGas());
            assertEquals(100L, inventory.getAmount(0));
            assertEquals(200L, inventory.getAmount(1));
            assertEquals(50L, inventory.getAmount(2));
            GasStack actual = (GasStack) draw.invoke(bus, 300, true);
            assertEquals(150, actual.amount);
            assertEquals(0L, inventory.getAmount(0));
            assertEquals(200L, inventory.getAmount(1));
            assertEquals(0L, inventory.getAmount(2));

            Method receive = busType.getDeclaredMethod("receiveActiveGas", GasStack.class, boolean.class);
            receive.setAccessible(true);
            assertEquals(100, ((Integer) receive.invoke(bus, new GasStack(hydrogen, 100), false)).intValue());
            assertEquals(0L, inventory.getAmount(0));
            assertEquals(100, ((Integer) receive.invoke(bus, new GasStack(hydrogen, 100), true)).intValue());
            assertEquals(100L, inventory.getAmount(0));
        }
    }

    private static void set(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
