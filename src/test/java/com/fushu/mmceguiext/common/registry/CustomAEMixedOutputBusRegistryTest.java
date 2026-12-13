package com.fushu.mmceguiext.common.registry;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

public class CustomAEMixedOutputBusRegistryTest {
    @Rule
    public TemporaryFolder temp = new TemporaryFolder();

    @Test
    public void loadsSparseAndImplicitCapacityCardSlotsWithoutOverwritingDuplicates() throws Exception {
        Path file = temp.newFile("output.json").toPath();
        String json = "{\"id\":\"demo_output\",\"gui\":{\"components\":["
            + "{\"type\":\"slot\",\"role\":\"capacity_card\",\"index\":1,\"x\":24},"
            + "{\"type\":\"slot\",\"role\":\"capacity_card\",\"index\":1,\"x\":42},"
            + "{\"type\":\"slot\",\"role\":\"capacity_card\",\"x\":60}]}}";
        Files.write(file, json.getBytes(StandardCharsets.UTF_8));
        CustomAEMixedOutputBusRegistry.Def def = CustomAEMixedOutputBusRegistry.load(file);
        assertNotNull(def);
        assertEquals(3, def.capacityCardSlots.size());
        assertNull(def.capacityCardSlots.get(0));
        assertEquals(24, def.capacityCardSlots.get(1).x);
        assertEquals(60, def.capacityCardSlots.get(2).x);
    }
}
