package com.modularmc.ker.api.recipe;

import com.modularmc.ker.common.blockentity.VirtualMiningRecipes;
import com.modularmc.ker.common.data.KERRecipeTypes;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

/**
 * 虚拟采掘数据包配方：采矿场安装指定升级组件后，每个采掘周期按概率产出物品或流体。
 *
 * <p>
 * 左侧升级原料决定该配方由哪张升级卡启用（冰川开采 / 熔岩开采等）；
 * 右侧最多 9 条物品产出与 2 条流体产出共用一张概率表：每个周期进行一次加权抽取，
 * 总概率之和不超过 1，余量表示本次采掘无产出。默认冰川/熔岩配方的概率和恰好为 1。
 */
public class VirtualMiningRecipe implements Recipe<SingleRecipeInput> {

    public static final int MAX_ITEM_OUTPUTS = 9;
    public static final int MAX_FLUID_OUTPUTS = 2;
    private static final double CHANCE_EPSILON = 1e-6;

    /** 共享占位分类：虚拟采掘配方不进配方书。 */
    private static final RecipeBookCategory UNCATEGORIZED = new RecipeBookCategory();

    public record ItemOutput(Ingredient ingredient, int count, double chance) {
        public ItemOutput {
            if (ingredient == null) {
                throw new IllegalArgumentException("virtual mining item output ingredient must not be null");
            }
            if (count <= 0 || count > 99) {
                throw new IllegalArgumentException("virtual mining item output count out of range: " + count);
            }
            validateChance(chance);
        }
    }

    public record FluidOutput(Identifier fluid, int amount, double chance) {
        public FluidOutput {
            if (fluid == null) {
                throw new IllegalArgumentException("virtual mining fluid output id must not be null");
            }
            if (amount <= 0) {
                throw new IllegalArgumentException("virtual mining fluid output amount must be positive: " + amount);
            }
            validateChance(chance);
        }
    }

    /** 一次抽中的结果：物品或流体二选一，或为空（落入未命中余量）。 */
    public record RolledOutput(ItemStack item, FluidStack fluid) {
        public static final RolledOutput EMPTY = new RolledOutput(ItemStack.EMPTY, FluidStack.EMPTY);

        public boolean isEmpty() {
            return item.isEmpty() && fluid.isEmpty();
        }
    }

    private final Ingredient upgrade;
    private final List<ItemOutput> itemOutputs;
    private final List<FluidOutput> fluidOutputs;
    private final double totalChance;
    private final int priority;

    public VirtualMiningRecipe(Ingredient upgrade, List<ItemOutput> itemOutputs, List<FluidOutput> fluidOutputs) {
        this(upgrade, itemOutputs, fluidOutputs, 0);
    }

    /**
     * @param priority 同匹配条件下的优先级，数值越大越先命中；默认 0。
     *                 用于在多个配方都匹配同一张升级卡（例如物品与标签重叠）时显式指定生效者。
     */
    public VirtualMiningRecipe(Ingredient upgrade, List<ItemOutput> itemOutputs, List<FluidOutput> fluidOutputs, int priority) {
        if (upgrade == null) {
            throw new IllegalArgumentException("virtual mining upgrade ingredient must not be null");
        }
        if (itemOutputs.size() > MAX_ITEM_OUTPUTS) {
            throw new IllegalArgumentException("virtual mining supports at most " + MAX_ITEM_OUTPUTS + " item outputs, got " + itemOutputs.size());
        }
        if (fluidOutputs.size() > MAX_FLUID_OUTPUTS) {
            throw new IllegalArgumentException("virtual mining supports at most " + MAX_FLUID_OUTPUTS + " fluid outputs, got " + fluidOutputs.size());
        }
        if (itemOutputs.isEmpty() && fluidOutputs.isEmpty()) {
            throw new IllegalArgumentException("virtual mining recipe must declare at least one output");
        }
        double total = 0.0;
        for (ItemOutput output : itemOutputs) {
            total += output.chance();
        }
        for (FluidOutput output : fluidOutputs) {
            total += output.chance();
        }
        if (total > 1.0 + CHANCE_EPSILON) {
            throw new IllegalArgumentException("virtual mining output chances must sum to at most 1.0, got " + total);
        }
        this.upgrade = upgrade;
        this.itemOutputs = List.copyOf(itemOutputs);
        this.fluidOutputs = List.copyOf(fluidOutputs);
        this.totalChance = total;
        this.priority = priority;
    }

    private static void validateChance(double chance) {
        if (!Double.isFinite(chance) || chance <= 0.0 || chance > 1.0 + CHANCE_EPSILON) {
            throw new IllegalArgumentException("virtual mining output chance must be in (0, 1], got " + chance);
        }
    }

    public Ingredient upgrade() {
        return upgrade;
    }

    public List<ItemOutput> itemOutputs() {
        return itemOutputs;
    }

    public List<FluidOutput> fluidOutputs() {
        return fluidOutputs;
    }

    public double totalChance() {
        return totalChance;
    }

    /** 同匹配条件下的优先级，数值越大越先命中。 */
    public int priority() {
        return priority;
    }

    /** 该配方是否由给定的升级组件物品启用。 */
    public boolean testUpgrade(ItemStack stack) {
        return !stack.isEmpty() && upgrade.test(stack);
    }

    /** 进行一次加权抽取；未落入任何条目时返回 {@link RolledOutput#EMPTY}。 */
    public RolledOutput roll(RandomSource random, Level level) {
        double pick = random.nextDouble() * Math.max(1.0, totalChance);
        double cursor = 0.0;
        for (ItemOutput output : itemOutputs) {
            cursor += output.chance();
            if (pick < cursor) {
                List<Holder<Item>> candidates = output.ingredient().items().toList();
                if (candidates.isEmpty()) return RolledOutput.EMPTY;
                ItemStack chosen = new ItemStack(candidates.get(random.nextInt(candidates.size())).value());
                chosen.setCount(Math.min(output.count(), Math.max(1, chosen.getMaxStackSize())));
                return new RolledOutput(chosen, FluidStack.EMPTY);
            }
        }
        for (FluidOutput output : fluidOutputs) {
            cursor += output.chance();
            if (pick < cursor) {
                var fluid = BuiltInRegistries.FLUID.getOptional(output.fluid()).orElse(null);
                if (fluid == null) return RolledOutput.EMPTY;
                return new RolledOutput(ItemStack.EMPTY, new FluidStack(fluid, output.amount()));
            }
        }
        return RolledOutput.EMPTY;
    }

    /** 供 JEI/校验使用的总概率条目列表（物品在前、流体在后）。 */
    public List<Double> allChances() {
        List<Double> list = new ArrayList<>(itemOutputs.size() + fluidOutputs.size());
        for (ItemOutput output : itemOutputs) list.add(output.chance());
        for (FluidOutput output : fluidOutputs) list.add(output.chance());
        return list;
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return testUpgrade(input.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return UNCATEGORIZED;
    }

    @Override
    public RecipeSerializer<? extends Recipe<SingleRecipeInput>> getSerializer() {
        return KERRecipeTypes.VIRTUAL_MINING_S.get();
    }

    @Override
    public RecipeType<? extends Recipe<SingleRecipeInput>> getType() {
        return KERRecipeTypes.VIRTUAL_MINING_T.get();
    }
}