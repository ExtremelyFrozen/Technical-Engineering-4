// -*- coding: utf-8 -*-
package com.modularmc.ker.integration.jei;

import com.modularmc.ker.KER;
import com.modularmc.ker.api.data.MachineAvailability;
import com.modularmc.ker.api.recipe.FormsCombinedRecipe;
import com.modularmc.ker.api.option.CoolantRecipe;
import com.modularmc.ker.api.option.Coolants;
import com.modularmc.ker.api.recipe.VirtualMiningRecipe;
import com.modularmc.ker.client.KERClientRecipeCache;
import com.modularmc.ker.common.gui.GhostItemDropTarget;
import com.modularmc.ker.common.gui.MachineProgressShortcut;
import com.modularmc.ker.common.blockentity.EngineFuelDisplay;
import com.modularmc.ker.common.blockentity.EngineFuels;
import com.modularmc.ker.common.blockentity.MatchFuel.FuelProfile;
import com.modularmc.ker.common.blockentity.machine.BiomassBlockEntity;
import com.modularmc.ker.common.blockentity.machine.CondenserBlockEntity;
import com.modularmc.ker.common.blockentity.machine.ExtractorBlockEntity;
import com.modularmc.ker.common.blockentity.machine.MetalizerBlockEntity;
import com.modularmc.ker.common.data.KERBlocks;
import com.modularmc.ker.common.data.KERFluids;
import com.modularmc.ker.common.data.KERItems;
import com.modularmc.ker.common.data.KERRecipeTypes;
import com.modularmc.ker.network.JeiSyncState;
import com.modularmc.ker.utils.TagHelper;

import net.minecraft.client.Minecraft;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.fluids.FluidStack;

import com.lowdragmc.lowdraglib2.gui.holder.ModularUIContainerScreen;
import com.lowdragmc.lowdraglib2.integration.xei.jei.ModularUIJEIHandlers;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import org.jetbrains.annotations.NotNull;

import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

@JeiPlugin
public class KERJeiPlugin implements IModPlugin {

    private static final Identifier UID = KER.id("jei_plugin");

    /** 方法引用存成常量：JEI 重载时会重复调用 registerGuiHandlers，去重才有意义。 */
    private static final MachineProgressShortcut.Binder PROGRESS_USES_BINDER = JeiProgressShortcutBinder::bind;

    private static final GhostItemDropTarget.Binder GHOST_ITEM_BINDER = JeiGhostItemBinder::bind;

    // ── Smelter JEI recipe types (three independent pages) ────────────
    public static final mezz.jei.api.recipe.RecipeType<SmelterJeiCategory.Recipe> SMELTER_SMELTING =
            new mezz.jei.api.recipe.RecipeType<>(KER.id("smelter_smelting"), SmelterJeiCategory.Recipe.class);
    public static final mezz.jei.api.recipe.RecipeType<SmelterJeiCategory.Recipe> SMELTER_BLASTING =
            new mezz.jei.api.recipe.RecipeType<>(KER.id("smelter_blasting"), SmelterJeiCategory.Recipe.class);
    public static final mezz.jei.api.recipe.RecipeType<SmelterJeiCategory.Recipe> SMELTER_SMOKING =
            new mezz.jei.api.recipe.RecipeType<>(KER.id("smelter_smoking"), SmelterJeiCategory.Recipe.class);

    // ── Machine JEI recipe type definitions ──────────────────────────
    // NOTE: kerType uses Supplier<RecipeType> to avoid eager DeferredHolder.get()
    // at class-load time.  JEI ServiceLoader may trigger KERJeiPlugin loading
    // before NeoForge registries are fully populated; Supplier defers resolution
    // until injection time (tryInjectMachineRecipes), where null is handled safely.
    private record MachineTypeDef(
            mezz.jei.api.recipe.RecipeType<FormsCombinedRecipe> jeiType,
            Supplier<net.minecraft.world.item.crafting.RecipeType<FormsCombinedRecipe>> kerType,
            DeferredHolder<Block, ? extends Block> block) {}

    private static final List<MachineTypeDef> MACHINE_TYPES = buildMachineTypeDefs();

    // ── Engine fuel recipe types ─────────────────────────────────────
    public static final mezz.jei.api.recipe.RecipeType<EngineFuelDisplay> EXTRACTOR_FUEL =
            new mezz.jei.api.recipe.RecipeType<>(KER.id("extractor_fuel"), EngineFuelDisplay.class);
    public static final mezz.jei.api.recipe.RecipeType<EngineFuelDisplay> METALIZER_FUEL =
            new mezz.jei.api.recipe.RecipeType<>(KER.id("metalizer_fuel"), EngineFuelDisplay.class);
    public static final mezz.jei.api.recipe.RecipeType<EngineFuelDisplay> BIOMASS_FUEL =
            new mezz.jei.api.recipe.RecipeType<>(KER.id("biomass_fuel"), EngineFuelDisplay.class);

    // ── Cooler coolant recipe type（冷却剂无 RecipeType，条目由标签查询合成）────
    public static final mezz.jei.api.recipe.RecipeType<CoolantRecipe> COOLER_COOLANT =
            new mezz.jei.api.recipe.RecipeType<>(KER.id("cooler_coolant"), CoolantRecipe.class);

    // ── 虚拟采掘（数据包配方）与物质结晶器催化剂页 ───────────────────
    public static final mezz.jei.api.recipe.RecipeType<VirtualMiningRecipe> VIRTUAL_MINING =
            new mezz.jei.api.recipe.RecipeType<>(KER.id("virtual_mining"), VirtualMiningRecipe.class);
    public static final mezz.jei.api.recipe.RecipeType<MatterCondenserCatalystJeiCategory.Display> MATTER_CONDENSER_CATALYSTS =
            new mezz.jei.api.recipe.RecipeType<>(KER.id("matter_condenser_catalysts"), MatterCondenserCatalystJeiCategory.Display.class);

    // ═══════════════════════════════════════════════════════════════════
    //  Runtime coordination
    // ═══════════════════════════════════════════════════════════════════

    // Active JEI runtime recipe manager — set on onRuntimeAvailable,
    // nulled in deactivateRuntime(). volatile for cross-thread visibility.
    private static volatile IRecipeManager activeRecipeManager;

    // Smelter guard: separate from machine injection. volatile for
    // cross-thread visibility (JEI thread vs event bus thread).
    private static volatile IRecipeManager smelterPopulatedManager;

    // Cache update listener life-cycle: volatile since these flags are
    // written from onRuntimeAvailable/deactivateRuntime (JEI thread) and
    // read from onCacheUpdated (NeoForge event bus thread).
    private static volatile boolean cacheListenerRegistered;
    private static volatile boolean cacheListenerActive;

    // ── Static helpers ───────────────────────────────────────────────

    private static ItemStack icon(String name) {
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(KER.id(name));
        return item.isPresent() ? new ItemStack(item.get()) : new ItemStack(Items.FURNACE);
    }

    private static ItemStack engineIcon(String engineName) {
        String blockId = "engine_" + engineName;
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(KER.id(blockId));
        return item.isPresent() ? new ItemStack(item.get()) : new ItemStack(Items.FURNACE);
    }

    // ── Lazy icon accessor ──────────────────────────────────────────────
    // Single unified icon method for all three smelter JEI pages (smelting,
    // blasting, smoking) and their catalysts.  All use the machine_smelter
    // block item icon, consistent with other KER machine categories.
    // Resolution is deferred to JEI callback time (registerCategories,
    // registerRecipeCatalysts), when BuiltInRegistries is fully populated
    // and ItemStack construction is safe.  Each call returns a fresh
    // independent ItemStack.
    static ItemStack smelterIcon() { return icon("machine_smelter"); }

    private record CategoryDef(String name, Identifier id, ItemStack icon,
                               DeferredHolder<Block, ? extends Block> block) {}

    private static boolean machineEnabled(DeferredHolder<Block, ? extends Block> block) {
        return MachineAvailability.isEnabled(block.get());
    }

    private List<CategoryDef> buildCategories() {
        return List.of(
                new CategoryDef("Pulverizer", KER.id("pulverizer"), icon("machine_pulverizer"), KERBlocks.MACHINE_PULVERIZER),
                new CategoryDef("Compressor", KER.id("compressor"), icon("machine_compressor"), KERBlocks.MACHINE_COMPRESSOR),
                new CategoryDef("Refiner", KER.id("refiner"), icon("machine_refiner"), KERBlocks.MACHINE_REFINER),
                new CategoryDef("Induction Furnace", KER.id("induction_furnace"), icon("machine_induction_furnace"), KERBlocks.MACHINE_INDUCTION_FURNACE),
                new CategoryDef("Psionicant", KER.id("psionicant"), icon("machine_psionicant"), KERBlocks.MACHINE_PSIONICANT));
    }

    private static List<MachineTypeDef> buildMachineTypeDefs() {
        // Use method references (::get) for lazy Supplier resolution,
        // avoiding direct DeferredHolder get() at class-load time.
        return List.of(
                new MachineTypeDef(
                        new mezz.jei.api.recipe.RecipeType<>(KER.id("pulverizer"), FormsCombinedRecipe.class),
                        KERRecipeTypes.PULVERIZER_T::get,
                        KERBlocks.MACHINE_PULVERIZER),
                new MachineTypeDef(
                        new mezz.jei.api.recipe.RecipeType<>(KER.id("compressor"), FormsCombinedRecipe.class),
                        KERRecipeTypes.COMPRESSOR_T::get,
                        KERBlocks.MACHINE_COMPRESSOR),
                new MachineTypeDef(
                        new mezz.jei.api.recipe.RecipeType<>(KER.id("refiner"), FormsCombinedRecipe.class),
                        KERRecipeTypes.REFINER_T::get,
                        KERBlocks.MACHINE_REFINER),
                new MachineTypeDef(
                        new mezz.jei.api.recipe.RecipeType<>(KER.id("induction_furnace"), FormsCombinedRecipe.class),
                        KERRecipeTypes.INDUCTION_FURNACE_T::get,
                        KERBlocks.MACHINE_INDUCTION_FURNACE),
                new MachineTypeDef(
                        new mezz.jei.api.recipe.RecipeType<>(KER.id("psionicant"), FormsCombinedRecipe.class),
                        KERRecipeTypes.PSIONICANT_T::get,
                        KERBlocks.MACHINE_PSIONICANT)
        );
    }

    @Override
    public @NotNull Identifier getPluginUid() {
        return UID;
    }

    // ── Category Registration ────────────────────────────────────────────
    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        if (!KER.Mods.isJEILoaded()) return;

        IGuiHelper helper = registration.getJeiHelpers().getGuiHelper();
        com.modularmc.ker.integration.xei.KERXeiCategories.ensureRegistered();

        for (var data : buildCategories()) {
            if (!com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(data.id)) continue;
            var type = new mezz.jei.api.recipe.RecipeType<FormsCombinedRecipe>(data.id, FormsCombinedRecipe.class);
            registration.addRecipeCategories(new KERJeiCategory(helper, data.id, type, data.icon));
        }

        if (com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(SMELTER_SMELTING.getUid())) {
            registration.addRecipeCategories(
                    new SmelterJeiCategory(helper, KER.id("smelter_smelting"), SMELTER_SMELTING, smelterIcon()),
                    new SmelterJeiCategory(helper, KER.id("smelter_blasting"), SMELTER_BLASTING, smelterIcon()),
                    new SmelterJeiCategory(helper, KER.id("smelter_smoking"), SMELTER_SMOKING, smelterIcon())
            );
        }

        if (com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(EXTRACTOR_FUEL.getUid())) {
            registration.addRecipeCategories(
                    new EngineFuelCategory(helper, KER.id("extractor_fuel"), EXTRACTOR_FUEL,
                            engineIcon("extraction"),
                            KERBlocks.ENGINE_EXTRACTION.get().getName()));
        }
        if (com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(METALIZER_FUEL.getUid())) {
            registration.addRecipeCategories(
                    new EngineFuelCategory(helper, KER.id("metalizer_fuel"), METALIZER_FUEL,
                            engineIcon("metal"),
                            KERBlocks.ENGINE_METAL.get().getName()));
        }
        if (com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(BIOMASS_FUEL.getUid())) {
            registration.addRecipeCategories(
                    new EngineFuelCategory(helper, KER.id("biomass_fuel"), BIOMASS_FUEL,
                            engineIcon("biomass"),
                            KERBlocks.ENGINE_BIOMASS.get().getName()));
        }

        if (com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(COOLER_COOLANT.getUid())) {
            registration.addRecipeCategories(
                    new CoolantJeiCategory(helper, KER.id("cooler_coolant"), COOLER_COOLANT,
                            icon("machine_cooler"),
                            KERBlocks.MACHINE_COOLER.get().getName())
            );
        }

        if (com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(VIRTUAL_MINING.getUid())) {
            registration.addRecipeCategories(
                    new VirtualMiningJeiCategory(helper, icon("machine_quarry"))
            );
        }
        if (com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(MATTER_CONDENSER_CATALYSTS.getUid())) {
            registration.addRecipeCategories(
                    new MatterCondenserCatalystJeiCategory(helper, icon("machine_matter_condenser"))
            );
        }

        KER.LOGGER.info("KER JEI plugin categories registered — uid: {}", UID);
    }

    // ── Recipe Registration ──────────────────────────────────────────────
    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (!KER.Mods.isJEILoaded()) return;

        // ── Engine fuel recipes from IIngredientManager ────────────────
        var ingredientManager = registration.getIngredientManager();
        if (ingredientManager == null) return;

        var allStacks = ingredientManager.getAllItemStacks();
        if (allStacks == null) return;

        var clientLevel = Minecraft.getInstance().level;

        // 燃料配方来自客户端同步缓存（数据包配方为事实源，不再走硬编码 MatchFuel 表）。
        List<com.modularmc.ker.api.recipe.EngineFuelRecipe> fuelRecipes = KERClientRecipeCache.getEngineFuelRecipes();

        List<EngineFuelDisplay> extractorRecipes = new ArrayList<>();
        List<EngineFuelDisplay> metalizerRecipes = new ArrayList<>();
        List<EngineFuelDisplay> biomassRecipes = new ArrayList<>();
        List<CoolantRecipe> coolantRecipes = new ArrayList<>();

        for (ItemStack stack : allStacks) {
            if (stack == null || stack.isEmpty()) continue;

            // 冷却剂：准入与分档全部来自 c:coolants 标签（见 Coolants）
            var coolantValue = Coolants.get(stack);
            if (coolantValue != null) {
                coolantRecipes.add(new CoolantRecipe(stack, coolantValue));
            }

            int extractorRate = ExtractorBlockEntity.BASE_GENERATION_RATE;
            FuelProfile extractor = EngineFuels.profile(fuelRecipes, clientLevel, EngineFuels.EXTRACTOR,
                    extractorRate, stack);
            if (!extractor.isEmpty()) {
                extractorRecipes.add(new EngineFuelDisplay(stack, extractor, extractorRate));
            }

            int metalRate = MetalizerBlockEntity.BASE_GENERATION_RATE;
            FuelProfile metal = EngineFuels.profile(fuelRecipes, clientLevel, EngineFuels.METALIZER,
                    metalRate, stack);
            if (!metal.isEmpty()) {
                metalizerRecipes.add(new EngineFuelDisplay(stack, metal, metalRate));
            }

            int biomassRate = BiomassBlockEntity.BASE_GENERATION_RATE;
            FuelProfile biomass = EngineFuels.profile(fuelRecipes, clientLevel, EngineFuels.BIOMASS,
                    biomassRate, stack);
            if (!biomass.isEmpty()) {
                biomassRecipes.add(new EngineFuelDisplay(stack, biomass, biomassRate));
            }
        }

        Comparator<EngineFuelDisplay> byItemIdThenComponents = Comparator.comparing(
                (EngineFuelDisplay r) -> r.ingredients().get(0).getItem().toString());

        if (machineEnabled(KERBlocks.ENGINE_EXTRACTION)) {
            registration.addRecipes(EXTRACTOR_FUEL, dedupSorted(extractorRecipes, byItemIdThenComponents));
        }
        if (com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(METALIZER_FUEL.getUid())) {
            registration.addRecipes(METALIZER_FUEL, dedupSorted(metalizerRecipes, byItemIdThenComponents));
        }
        if (com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(BIOMASS_FUEL.getUid())) {
            registration.addRecipes(BIOMASS_FUEL, dedupSorted(biomassRecipes, byItemIdThenComponents));
        }

        Comparator<CoolantRecipe> coolantSortKey = Comparator.comparing(
                (CoolantRecipe r) -> r.ingredients().get(0).getItem().toString());
        if (com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(COOLER_COOLANT.getUid())) {
            registration.addRecipes(COOLER_COOLANT, dedupCoolants(coolantRecipes, coolantSortKey));
        }

        // 虚拟采掘：来自客户端同步的数据包配方缓存
        List<VirtualMiningRecipe> virtualMiningRecipes = KERClientRecipeCache.getVirtualMiningRecipes();
        if (machineEnabled(KERBlocks.MACHINE_QUARRY) && !virtualMiningRecipes.isEmpty()) {
            registration.addRecipes(VIRTUAL_MINING, virtualMiningRecipes);
        }

        if (machineEnabled(KERBlocks.MACHINE_CONDENSER)) {
            // 物质结晶器催化剂页：按物品自身标签分组（如 c:dusts/iron），超过 27 组自动换页
            registerCondenserCatalysts(registration, allStacks);
            registerCondenserInfo(registration);
        }
    }

    private record CatalystSlot(String sortKey, Ingredient ingredient) {}

    private static void registerCondenserCatalysts(IRecipeRegistration registration, java.util.Collection<ItemStack> allStacks) {
        List<ItemStack> catalysts = allStacks.stream()
                .filter(CondenserBlockEntity::isValidCatalyst)
                .sorted(Comparator.comparing(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()))
                .toList();
        List<CatalystSlot> entries = buildCatalystSlots(catalysts);
        if (entries.isEmpty()) return;
        int capacity = MatterCondenserCatalystJeiCategory.CAPACITY;
        List<MatterCondenserCatalystJeiCategory.Display> pages = new ArrayList<>();
        for (int start = 0; start < entries.size(); start += capacity) {
            int end = Math.min(entries.size(), start + capacity);
            pages.add(new MatterCondenserCatalystJeiCategory.Display(
                    entries.subList(start, end).stream().map(CatalystSlot::ingredient).toList()));
        }
        registration.addRecipes(MATTER_CONDENSER_CATALYSTS, pages);
    }

    /**
     * 把催化剂物品按共享标签收拢成组，避免同一材质的多种粉尘逐项铺开；
     * 标签组优先选更具体的路径，匹配不到共用标签的物品保持单物品槽。
     */
    private static List<CatalystSlot> buildCatalystSlots(List<ItemStack> catalysts) {
        TagKey<Item> catalystTag = TagHelper.keyItem("kenergyengineering:catalyst");
        Map<Item, ItemStack> unique = new LinkedHashMap<>();
        for (ItemStack stack : catalysts) {
            unique.putIfAbsent(stack.getItem(), stack);
        }
        Map<TagKey<Item>, List<Item>> tagMembers = new LinkedHashMap<>();
        for (Item item : unique.keySet()) {
            BuiltInRegistries.ITEM.wrapAsHolder(item).tags()
                    .filter(tag -> !tag.equals(catalystTag))
                    .forEach(tag -> tagMembers.computeIfAbsent(tag, key -> new ArrayList<>()).add(item));
        }
        List<TagKey<Item>> groupedTags = tagMembers.entrySet().stream()
                .filter(entry -> entry.getValue().size() >= 2)
                .map(Map.Entry::getKey)
                .sorted(Comparator.<TagKey<Item>>comparingInt(KERJeiPlugin::tagDepth).reversed()
                        .thenComparing(Comparator.<TagKey<Item>>comparingInt(
                                tag -> tag.location().getPath().length()).reversed())
                        .thenComparing(tag -> tag.location().toString()))
                .toList();

        Set<Item> assigned = new HashSet<>();
        List<CatalystSlot> slots = new ArrayList<>();
        for (TagKey<Item> tag : groupedTags) {
            List<Item> members = tagMembers.get(tag);
            if (members.stream().anyMatch(assigned::contains)) continue;
            var contents = BuiltInRegistries.ITEM.getTagOrEmpty(tag);
            if (!contents.iterator().hasNext()) continue;
            slots.add(new CatalystSlot(tag.location().toString(),
                    Ingredient.of((HolderSet<Item>) contents)));
            assigned.addAll(members);
        }
        for (Item item : unique.keySet()) {
            if (assigned.contains(item)) continue;
            slots.add(new CatalystSlot(BuiltInRegistries.ITEM.getKey(item).toString(), Ingredient.of(item)));
        }
        slots.sort(Comparator.comparing(CatalystSlot::sortKey));
        return slots;
    }

    private static int tagDepth(TagKey<Item> tag) {
        String path = tag.location().getPath();
        int depth = 1;
        for (int i = 0; i < path.length(); i++) {
            if (path.charAt(i) == '/') depth++;
        }
        return depth;
    }

    /**
     * 物质结晶器的信息页：它没有 {@code RecipeType}（催化剂 + 能量直接换流体），
     * 说明挂在机器方块、奇异物质、液态奇异物质桶与流体本体上。
     */
    private static void registerCondenserInfo(IRecipeRegistration registration) {
        if (!machineEnabled(KERBlocks.MACHINE_CONDENSER)) return;
        Component[] lines = CondenserBlockEntity.infoPages().toArray(Component[]::new);
        if (lines.length == 0) return;
        registration.addIngredientInfo(new ItemStack(KERBlocks.MACHINE_CONDENSER.get()), VanillaTypes.ITEM_STACK, lines);
        registration.addItemStackInfo(new ItemStack(KERItems.BIZARRERIE.get()), lines);
        ItemStack bucket = new ItemStack(KERFluids.LIQUID_BIZARRERIE_BUCKET.get());
        if (!bucket.isEmpty()) {
            registration.addItemStackInfo(bucket, lines);
        }
        FluidStack bizarrerie = new FluidStack(KERFluids.LIQUID_BIZARRERIE_SOURCE.get(), 1);
        registration.addIngredientInfo(bizarrerie, NeoForgeTypes.FLUID_STACK, lines);
    }

    // ═══════════════════════════════════════════════════════════════════
    //  Runtime Available — cache→runtime bridge
    // ═══════════════════════════════════════════════════════════════════

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        if (!KER.Mods.isJEILoaded()) return;
        IRecipeManager recipeManager = jeiRuntime.getRecipeManager();

        // 禁用机器从 JEI 物品列表移除，连带隐藏它们的合成配方、催化剂与信息页入口。
        List<ItemStack> disabledMachines = new ArrayList<>();
        for (var holder : KERBlocks.getAllFunctional()) {
            Block block = holder.get();
            if (!MachineAvailability.isEnabled(block)) {
                disabledMachines.add(new ItemStack(block));
            }
        }
        if (!disabledMachines.isEmpty()) {
            jeiRuntime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, disabledMachines);
        }

        // Detect runtime change: a different IRecipeManager identity means
        // the previous JEI runtime is gone. deactivateRuntime() cleans up
        // all guards and nulls the old reference before we activate the new one.
        if (recipeManager != activeRecipeManager) {
            if (activeRecipeManager != null) {
                deactivateRuntime();
            }
            activeRecipeManager = recipeManager;
            KERClientRecipeCache.getState().activateRuntime();
        }

        // ── Smelter recipes (independent of cache readiness) ─────────
        if (smelterPopulatedManager != recipeManager) {
            injectSmelterRecipes(recipeManager);
            smelterPopulatedManager = recipeManager;
        }

        // ── Register cache → runtime bridge listener (once) ─────────
        if (!cacheListenerRegistered) {
            NeoForge.EVENT_BUS.addListener(KERJeiPlugin::onCacheUpdated);
            cacheListenerRegistered = true;
        }
        cacheListenerActive = true;

        // ── Machine recipes (from cache, if ready) ──────────────────
        tryInjectMachineRecipes();
    }

    /**
     * Deactivates the current runtime state: nulls the active manager
     * reference, clears the smelter guard, deactivates the cache listener,
     * and tells {@link JeiSyncState} to reset the machine injection guard.
     * <p>
     * Called from {@link #onRuntimeAvailable(IJeiRuntime)} when a change
     * in {@link IRecipeManager} identity is detected (world switch,
     * disconnect, reload). Not a JEI {@code IModPlugin} override — JEI
     * 29.13's API does not declare {@code onRuntimeUnavailable}.
     */
    private static void deactivateRuntime() {
        activeRecipeManager = null;
        smelterPopulatedManager = null;
        cacheListenerActive = false;
        KERClientRecipeCache.getState().deactivateRuntime();
    }

    // ═══════════════════════════════════════════════════════════════════
    //  Cache → Runtime bridge listener
    // ═══════════════════════════════════════════════════════════════════

    private static void onCacheUpdated(RecipesReceivedEvent event) {
        if (!cacheListenerActive) return;
        tryInjectMachineRecipes();
    }

    // ═══════════════════════════════════════════════════════════════════
    //  Machine recipe injection
    // ═══════════════════════════════════════════════════════════════════

    /**
     * Attempts to inject machine recipes via {@link JeiSyncState#tryClaimInject()}.
     * Only proceeds if the state machine grants an injection slot.
     * At most one injection per active runtime.
     * <p>
     * Resolves {@link #MACHINE_TYPES} via {@link Supplier#get()} lazily at
     * injection time (not at class load), and guards against null if NeoForge
     * registries are not yet populated.
     */
    private static void tryInjectMachineRecipes() {
        JeiSyncState state = KERClientRecipeCache.getState();
        if (!state.tryClaimInject()) return;

        IRecipeManager manager = activeRecipeManager;
        if (manager == null) return;

        for (var def : MACHINE_TYPES) {
            if (!MachineAvailability.isEnabled(def.block.get())) continue;
            var recipeType = def.kerType.get();
            if (recipeType == null) {
                KER.LOGGER.warn("Skipping machine {} — RecipeType not yet registered",
                        def.jeiType.getUid());
                continue;
            }
            List<FormsCombinedRecipe> cached = KERClientRecipeCache.getMachineRecipes(recipeType);
            if (!cached.isEmpty()) {
                manager.addRecipes(def.jeiType, cached);
            }
        }

        state.markMachinesInjected();

        int totalRecipes = MACHINE_TYPES.stream()
                .filter(def -> MachineAvailability.isEnabled(def.block.get()))
                .mapToInt(def -> KERClientRecipeCache.getMachineRecipes(def.kerType.get()).size())
                .sum();
        KER.LOGGER.info("KER JEI machine recipes injected — generation: {}, total recipes: {}",
                state.getGeneration(), totalRecipes);
    }

    // ═══════════════════════════════════════════════════════════════════
    //  Smelter recipe injection
    // ═══════════════════════════════════════════════════════════════════

    private static void injectSmelterRecipes(IRecipeManager recipeManager) {
        if (!machineEnabled(KERBlocks.MACHINE_SMELTER)) return;
        var smelting = collectFromBuiltin(recipeManager,
                IRecipeHolderType.create(net.minecraft.world.item.crafting.RecipeType.SMELTING));
        var blasting = collectFromBuiltin(recipeManager,
                IRecipeHolderType.create(net.minecraft.world.item.crafting.RecipeType.BLASTING));
        var smoking = collectFromBuiltin(recipeManager,
                IRecipeHolderType.create(net.minecraft.world.item.crafting.RecipeType.SMOKING));

        recipeManager.addRecipes(SMELTER_SMELTING, smelting);
        recipeManager.addRecipes(SMELTER_BLASTING, blasting);
        recipeManager.addRecipes(SMELTER_SMOKING, smoking);

        KER.LOGGER.info("KER JEI smelter recipes injected — smelting: {}, blasting: {}, smoking: {}",
                smelting.size(), blasting.size(), smoking.size());
    }

    private static <T extends AbstractCookingRecipe> List<SmelterJeiCategory.Recipe> collectFromBuiltin(
            IRecipeManager recipeManager,
            IRecipeHolderType<T> builtinType) {
        return recipeManager.createRecipeLookup(builtinType)
                .get()
                .map(holder -> {
                    T recipe = holder.value();
                    var ingredient = recipe.input();
                    if (ingredient.isEmpty()) return null;
                    // Safe for AbstractCookingRecipe: result is static (result.copy()),
                    // independent of input. Single-argument assemble(RecipeInput) is
                    // the valid API in NeoForge 26.1.
                    ItemStack output = recipe.assemble(new SingleRecipeInput(ItemStack.EMPTY));
                    if (output.isEmpty()) return null;
                    return SmelterJeiCategory.Recipe.of(ingredient, output, recipe.cookingTime());
                })
                .filter(Objects::nonNull)
                .toList();
    }

    private static List<EngineFuelDisplay> dedupSorted(List<EngineFuelDisplay> recipes, Comparator<EngineFuelDisplay> sortKey) {
        if (recipes.isEmpty()) return List.of();
        recipes.sort(sortKey);
        List<EngineFuelDisplay> result = new ArrayList<>();
        result.add(recipes.get(0));
        for (int i = 1; i < recipes.size(); i++) {
            ItemStack current = recipes.get(i).ingredients().get(0);
            ItemStack last = result.get(result.size() - 1).ingredients().get(0);
            if (!ItemStack.isSameItemSameComponents(current, last)) {
                result.add(recipes.get(i));
            }
        }
        return result;
    }

    private static List<CoolantRecipe> dedupCoolants(List<CoolantRecipe> recipes, Comparator<CoolantRecipe> sortKey) {
        if (recipes.isEmpty()) return List.of();
        recipes.sort(sortKey);
        List<CoolantRecipe> result = new ArrayList<>();
        result.add(recipes.get(0));
        for (int i = 1; i < recipes.size(); i++) {
            ItemStack current = recipes.get(i).ingredients().get(0);
            ItemStack last = result.get(result.size() - 1).ingredients().get(0);
            if (!ItemStack.isSameItemSameComponents(current, last)) {
                result.add(recipes.get(i));
            }
        }
        return result;
    }

    // ── Catalyst Registration ────────────────────────────────────────────
    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (!KER.Mods.isJEILoaded()) return;

        for (var data : buildCategories()) {
            if (!machineEnabled(data.block)) continue;
            var type = new mezz.jei.api.recipe.RecipeType<FormsCombinedRecipe>(data.id, FormsCombinedRecipe.class);
            registration.addRecipeCatalyst(data.icon, type);
        }

        if (machineEnabled(KERBlocks.MACHINE_SMELTER)) {
            registration.addRecipeCatalyst(smelterIcon(), SMELTER_SMELTING);
            registration.addRecipeCatalyst(smelterIcon(), SMELTER_BLASTING);
            registration.addRecipeCatalyst(smelterIcon(), SMELTER_SMOKING);
        }
        if (machineEnabled(KERBlocks.ENGINE_EXTRACTION)) {
            registration.addRecipeCatalyst(engineIcon("extraction"), EXTRACTOR_FUEL);
        }
        if (com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(METALIZER_FUEL.getUid())) {
            registration.addRecipeCatalyst(engineIcon("metal"), METALIZER_FUEL);
        }
        if (com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(BIOMASS_FUEL.getUid())) {
            registration.addRecipeCatalyst(engineIcon("biomass"), BIOMASS_FUEL);
        }
        if (com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(COOLER_COOLANT.getUid())) {
            registration.addRecipeCatalyst(icon("machine_cooler"), COOLER_COOLANT);
        }
        if (machineEnabled(KERBlocks.MACHINE_QUARRY)) {
            registration.addRecipeCatalyst(icon("machine_quarry"), VIRTUAL_MINING);
        }
        if (machineEnabled(KERBlocks.MACHINE_CONDENSER)) {
            registration.addRecipeCatalyst(icon("machine_matter_condenser"), MATTER_CONDENSER_CATALYSTS);
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        if (!KER.Mods.isJEILoaded()) return;
        registration.addGuiContainerHandler(ModularUIContainerScreen.class, ModularUIJEIHandlers.GUI_CONTAINER_HANDLER);
        // 进度条按「显示用途」键或直接点击都能打开本机器配方页：把机器方块物品交给 JEI 的 ingredient 查询。
        MachineProgressShortcut.register(PROGRESS_USES_BINDER, JeiProgressShortcutBinder::openUses);
        // 管道黑白名单等元素可接收 JEI 拖入物品，桥本身不含 JEI 类型。
        GhostItemDropTarget.register(GHOST_ITEM_BINDER);
    }
}
