package com.fushu.mmceguiext.mixin;

import hellfirepvp.modularmachinery.common.crafting.helper.ProcessingComponent;
import org.junit.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class MixinRecipeCraftingContextTest {
    @Test
    public void nullOnlyCandidateListsAreTreatedAsEmpty() throws Exception {
        Map<Long, java.util.List<ProcessingComponent<?>>> result =
            new LinkedHashMap<Long, java.util.List<ProcessingComponent<?>>>();
        result.put(Long.valueOf(1L), Arrays.<ProcessingComponent<?>>asList((ProcessingComponent<?>) null));

        assertTrue(isEmptyResult(result));
    }

    @Test
    public void emptyAndNullOnlyResultsAreBothEmpty() throws Exception {
        Map<Long, java.util.List<ProcessingComponent<?>>> result =
            new LinkedHashMap<Long, java.util.List<ProcessingComponent<?>>>();
        result.put(Long.valueOf(1L), Collections.<ProcessingComponent<?>>singletonList(null));
        result.put(Long.valueOf(2L), Collections.<ProcessingComponent<?>>emptyList());

        assertTrue(isEmptyResult(result));
        assertTrue(isEmptyResult(
            Collections.<Long, java.util.List<ProcessingComponent<?>>>emptyMap()
        ));
    }

    private boolean isEmptyResult(Map<Long, java.util.List<ProcessingComponent<?>>> result) throws Exception {
        Method helper = MixinRecipeCraftingContext.class.getDeclaredMethod("mmceguiext$isEmptyResult", Map.class);
        assertTrue(Modifier.isPrivate(helper.getModifiers()));
        assertFalse(Modifier.isStatic(helper.getModifiers()));
        helper.setAccessible(true);
        return (Boolean) helper.invoke(new MixinRecipeCraftingContext() {}, result);
    }
}
