package com.fushu.mmceguiext.common.requirement;

import hellfirepvp.modularmachinery.common.machine.IOType;
import hellfirepvp.modularmachinery.common.modifier.RecipeModifier;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import hellfirepvp.modularmachinery.common.lib.RequirementTypesMM;
import hellfirepvp.modularmachinery.common.crafting.requirement.type.RequirementTypeFluid;
import org.junit.Test;
import org.junit.BeforeClass;
import net.minecraft.init.Bootstrap;

import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static com.fushu.mmceguiext.common.requirement.LongRequirementAmounts.MAX_EXACT_DOUBLE_INTEGER;
import static org.junit.Assert.fail;
import static org.junit.Assert.assertTrue;

public class LongRequirementAmountsTest {
    @BeforeClass
    public static void bootstrap() {
        if (!Bootstrap.isRegistered()) {
            Bootstrap.register();
        }
    }

    @Test
    public void maxExactDoubleIntegerMatchesTheDoublePrecisionBoundary() {
        assertEquals(9_007_199_254_740_991L, LongRequirementAmounts.MAX_EXACT_DOUBLE_INTEGER);
    }

    @Test
    public void sanitizeAmountClampsNegativeValuesToZero() {
        assertEquals(0L, LongRequirementAmounts.sanitizeAmount(-1L));
    }

    @Test
    public void downcastAmountClampsLargeValuesToIntegerMaxValue() {
        assertEquals(Integer.MAX_VALUE, LongRequirementAmounts.downcastAmount(Long.MAX_VALUE));
    }

    @Test
    public void clampReportedAmountNeverExceedsRequestedAmount() {
        assertEquals(12L, LongRequirementAmounts.clampReportedAmount(12L, 99L));
        assertEquals(0L, LongRequirementAmounts.clampReportedAmount(12L, -1L));
        assertEquals(0L, LongRequirementAmounts.clampReportedAmount(0L, 12L));
    }

    @Test
    public void saturatedMultiplyPreservesNormalProducts() {
        assertEquals(42L, LongRequirementAmounts.saturatedMultiply(6L, 7));
    }

    @Test
    public void saturatedMultiplyReturnsZeroForNonPositiveInputs() {
        assertEquals(0L, LongRequirementAmounts.saturatedMultiply(0L, 7));
        assertEquals(0L, LongRequirementAmounts.saturatedMultiply(7L, 0));
        assertEquals(0L, LongRequirementAmounts.saturatedMultiply(-1L, 7));
    }

    @Test
    public void saturatedMultiplySaturatesOnOverflow() {
        assertEquals(Long.MAX_VALUE, LongRequirementAmounts.saturatedMultiply(Long.MAX_VALUE / 2 + 1, 3));
    }

    @Test
    public void completeAmountUsesOnlyCompleteRequirementUnits() {
        assertEquals(100L, LongRequirementAmounts.completeAmount(150L, 100L, 2));
        assertEquals(200L, LongRequirementAmounts.completeAmount(250L, 100L, 2));
    }

    @Test
    public void completeAmountReturnsZeroWhenOneCompleteUnitIsUnavailable() {
        assertEquals(0L, LongRequirementAmounts.completeAmount(99L, 100L, 2));
    }

    @Test
    public void completeAmountRespectsParallelLimitAndLongBoundary() {
        assertEquals(300L, LongRequirementAmounts.completeAmount(Long.MAX_VALUE, 100L, 3));
        assertEquals(Long.MAX_VALUE, LongRequirementAmounts.completeAmount(
            Long.MAX_VALUE,
            Long.MAX_VALUE,
            2
        ));
    }

    @Test
    public void completeAmountRejectsNonPositiveArguments() {
        assertEquals(0L, LongRequirementAmounts.completeAmount(100L, 0L, 2));
        assertEquals(0L, LongRequirementAmounts.completeAmount(100L, 100L, 0));
        assertEquals(0L, LongRequirementAmounts.completeAmount(-1L, 100L, 2));
    }

    @Test
    public void completeAmountOnlyUsesProductsThatFitInLong() {
        assertEquals(Long.MAX_VALUE, LongRequirementAmounts.completeAmount(Long.MAX_VALUE, Long.MAX_VALUE, 2));
        assertEquals(Long.MAX_VALUE - 1L, LongRequirementAmounts.completeAmount(
            Long.MAX_VALUE - 1L,
            Long.MAX_VALUE - 1L,
            2
        ));
    }

    @Test
    public void saturatedAddPreservesNormalSums() {
        assertEquals(42L, LongRequirementAmounts.saturatedAdd(17L, 25L));
    }

    @Test
    public void saturatedAddReturnsTheNonNegativeOperandWhenTheOtherSideIsNonPositive() {
        assertEquals(17L, LongRequirementAmounts.saturatedAdd(17L, 0L));
        assertEquals(25L, LongRequirementAmounts.saturatedAdd(0L, 25L));
        assertEquals(0L, LongRequirementAmounts.saturatedAdd(-5L, -1L));
    }

    @Test
    public void saturatedAddSaturatesOnOverflow() {
        assertEquals(Long.MAX_VALUE, LongRequirementAmounts.saturatedAdd(Long.MAX_VALUE - 1, 10L));
    }

    @Test
    public void modifiedResultCrossingDoubleExactRangeIsRejected() {
        RequirementLongFluid requirement = newRequirement(MAX_EXACT_DOUBLE_INTEGER);
        RecipeModifier modifier = new RecipeModifier(
            requirement.getRequirementType(), IOType.INPUT, 2.0F,
            RecipeModifier.OPERATION_MULTIPLY, false
        );
        try {
            LongRequirementAmounts.applyModifiers(Collections.singletonList(modifier), requirement,
                MAX_EXACT_DOUBLE_INTEGER);
            fail("Expected modified long amount above the exact double range to be rejected.");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("exact double precision"));
        }
    }

    @Test
    public void unrelatedModifiersPreserveFullLongPrecision() {
        RequirementLongFluid requirement = newRequirement(Long.MAX_VALUE);
        RecipeModifier outputOnly = new RecipeModifier(requirement.getRequirementType(), IOType.OUTPUT,
            2F, RecipeModifier.OPERATION_MULTIPLY, false);
        RecipeModifier chanceOnly = new RecipeModifier(requirement.getRequirementType(), IOType.INPUT,
            0.5F, RecipeModifier.OPERATION_MULTIPLY, true);
        RecipeModifier identity = new RecipeModifier(requirement.getRequirementType(), IOType.INPUT,
            1F, RecipeModifier.OPERATION_MULTIPLY, false);
        assertEquals(Long.MAX_VALUE, LongRequirementAmounts.applyModifiers(
            java.util.Arrays.asList(outputOnly, chanceOnly, identity), requirement, Long.MAX_VALUE));
        assertEquals(Long.MAX_VALUE, LongRequirementAmounts.applyModifiers(
            Collections.emptyList(), requirement, Long.MAX_VALUE));
    }

    private static RequirementLongFluid newRequirement(long amount) {
        RequirementTypeFluid previous = RequirementTypesMM.REQUIREMENT_FLUID;
        RequirementTypesMM.REQUIREMENT_FLUID = new RequirementTypeFluid();
        try {
            return new RequirementLongFluid(
            IOType.INPUT,
            new Fluid(
                "mmceme_precision_test",
                new ResourceLocation("mmceguiext", "test/precision"),
                new ResourceLocation("mmceguiext", "test/precision")
            ),
            amount
        );
        } finally {
            RequirementTypesMM.REQUIREMENT_FLUID = previous;
        }
    }
}
