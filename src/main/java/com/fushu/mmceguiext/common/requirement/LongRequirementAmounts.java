package com.fushu.mmceguiext.common.requirement;

import com.fushu.mmceguiext.MMCEGuiExt;
import hellfirepvp.modularmachinery.common.crafting.helper.ComponentRequirement;
import hellfirepvp.modularmachinery.common.crafting.helper.RecipeCraftingContext;
import hellfirepvp.modularmachinery.common.modifier.RecipeModifier;
import hellfirepvp.modularmachinery.common.machine.IOType;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

public final class LongRequirementAmounts {
    public static final long MAX_EXACT_DOUBLE_INTEGER = 9_007_199_254_740_991L;
    private static final AtomicBoolean PRECISION_FAILURE_LOGGED = new AtomicBoolean(false);
    private static final AtomicBoolean NON_FINITE_RESULT_LOGGED = new AtomicBoolean(false);

    private LongRequirementAmounts() {
    }

    public static long applyModifiers(List<RecipeModifier> modifiers, ComponentRequirement<?, ?> requirement, long amount) {
        if (modifiers == null || modifiers.isEmpty()) {
            return sanitizeAmount(amount);
        }
        boolean affectsAmount = false;
        for (RecipeModifier modifier : modifiers) {
            if (modifier.getTarget() != null
                && modifier.getTarget().equals(requirement.getRequirementType())
                && (requirement.getActionType() == null || modifier.getIOTarget() == requirement.getActionType())
                && !modifier.affectsChance()
                && !(modifier.getOperation() == RecipeModifier.OPERATION_ADD && modifier.getModifier() == 0F)
                && !(modifier.getOperation() == RecipeModifier.OPERATION_MULTIPLY && modifier.getModifier() == 1F)) {
                affectsAmount = true;
                break;
            }
        }
        if (!affectsAmount) {
            return sanitizeAmount(amount);
        }
        rejectModifierPrecisionLoss(amount);
        return applyModifiedDouble(
            RecipeModifier.applyModifiers(modifiers, requirement, (double) Math.max(0L, amount), false),
            amount
        );
    }

    public static long applyModifiers(RecipeCraftingContext context,
                                      ComponentRequirement<?, ?> requirement,
                                      long amount) {
        RecipeModifier.ModifierApplier applier =
            context.getModifierApplier(requirement.getRequirementType(), false);
        boolean input = requirement.getActionType() == null || requirement.getActionType() == IOType.INPUT;
        if (applier == null || (input
            ? applier.inputAdd == 0F && applier.inputMul == 1F
            : applier.outputAdd == 0F && applier.outputMul == 1F)) {
            return sanitizeAmount(amount);
        }
        rejectModifierPrecisionLoss(amount);
        return applyModifiedDouble(
            RecipeModifier.applyModifiers(context, requirement, (double) Math.max(0L, amount), false),
            amount
        );
    }

    public static long sanitizeAmount(long amount) {
        return Math.max(0L, amount);
    }

    public static int downcastAmount(long value) {
        return value >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) Math.max(0L, value);
    }

    public static long clampReportedAmount(long requested, long reported) {
        if (requested <= 0L || reported <= 0L) {
            return 0L;
        }
        return Math.min(requested, reported);
    }

    public static long saturatedMultiply(long left, int right) {
        if (left <= 0L || right <= 0) {
            return 0L;
        }
        if (left > Long.MAX_VALUE / (long) right) {
            return Long.MAX_VALUE;
        }
        return left * (long) right;
    }

    /**
     * Returns the amount that can be consumed or produced as complete
     * requirement units, never exceeding the requested parallel limit.
     */
    public static long completeAmount(long available, long required, int maxMultiplier) {
        if (available <= 0L || required <= 0L || maxMultiplier <= 0) {
            return 0L;
        }
        long completed = Math.min((long) maxMultiplier, available / required);
        if (completed <= 0L) {
            return 0L;
        }
        if (required > Long.MAX_VALUE / completed) {
            return Long.MAX_VALUE;
        }
        return completed * required;
    }

    public static long saturatedAdd(long left, long right) {
        if (left <= 0L) {
            return Math.max(0L, right);
        }
        if (right <= 0L) {
            return left;
        }
        if (left > Long.MAX_VALUE - right) {
            return Long.MAX_VALUE;
        }
        return left + right;
    }

    private static void rejectModifierPrecisionLoss(long amount) {
        if (amount > MAX_EXACT_DOUBLE_INTEGER) {
            if (PRECISION_FAILURE_LOGGED.compareAndSet(false, true)) {
                MMCEGuiExt.logger().error(
                    "Rejected a long fluid/gas requirement above {} because an MMCE RecipeModifier would "
                        + "convert it through double precision and could change the exact amount.",
                    MAX_EXACT_DOUBLE_INTEGER
                );
            }
            throw new IllegalStateException(
                "Long fluid/gas amount " + amount
                    + " cannot be modified exactly because MMCE RecipeModifier uses double precision; "
                    + "remove the modifier or keep the amount at most " + MAX_EXACT_DOUBLE_INTEGER + "."
            );
        }
    }

    private static long applyModifiedDouble(double modified, long original) {
        if (!Double.isFinite(modified)) {
            if (NON_FINITE_RESULT_LOGGED.compareAndSet(false, true)) {
                MMCEGuiExt.logger().error(
                    "Rejected a non-finite MMCE RecipeModifier result for long fluid/gas amount {}.",
                    original
                );
            }
            throw new IllegalStateException(
                "MMCE RecipeModifier produced a non-finite long fluid/gas amount."
            );
        }
        if (modified > MAX_EXACT_DOUBLE_INTEGER) {
            if (PRECISION_FAILURE_LOGGED.compareAndSet(false, true)) {
                MMCEGuiExt.logger().error(
                    "Rejected a modified long fluid/gas amount above {} because the MMCE RecipeModifier "
                        + "result no longer has an exact integer representation in double precision.",
                    MAX_EXACT_DOUBLE_INTEGER
                );
            }
            throw new IllegalStateException(
                "MMCE RecipeModifier produced a long fluid/gas amount above the exact double precision "
                    + "limit of " + MAX_EXACT_DOUBLE_INTEGER + "."
            );
        }
        if (modified <= 0.0D) {
            return 0L;
        }
        return Math.max(0L, Math.round(modified));
    }
}
