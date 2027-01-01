package com.modularmc.kenergy.integration.jei;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.api.data.MachineAvailability;
import com.modularmc.kenergy.api.option.CoolantRecipe;
import com.modularmc.kenergy.api.option.Coolants;
import com.modularmc.kenergy.api.recipe.FormsCombinedRecipe;
import com.modularmc.kenergy.api.recipe.VirtualMiningRecipe;
import com.modularmc.kenergy.client.KERClientRecipeCache;
import com.modularmc.kenergy.common.gui.GhostItemDropTarget;
import com.modularmc.kenergy.common.gui.MachineProgressShortcut;
import com.modularmc.kenergy.common.blockentity.EngineFuelDisplay;
import com.modularmc.kenergy.common.blockentity.EngineFuels;
import com.modularmc.kenergy.common.blockentity.machine.BiomassBlockEntity;
import com.modularmc.kenergy.common.blockentity.machine.CondenserBlockEntity;
import com.modularmc.kenergy.common.blockentity.machine.ExtractorBlockEntity;
import com.modularmc.kenergy.common.blockentity.machine.MetalizerBlockEntity;
import com.modularmc.kenergy.common.data.KERBlocks;
import com.modularmc.kenergy.common.data.KERFluids;
import com.modularmc.kenergy.common.data.KERItems;
import com.modularmc.kenergy.common.data.KERRecipeTypes;
import com.modularmc.kenergy.network.JeiSyncState;
import com.modularmc.kenergy.utils.TagHelper;

import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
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
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

/**
 * JEI 插件：登记熔炼机三页、引擎燃料三页、冷却剂页与机器配方。
 * 机器配方经 {@code KERClientRecipeCache} 与 {@code JeiSyncState} 协调后注入。
 */
@JeiPlugin
public class KERJeiPlugin implements IModPlugin {

    private static final ResourceLocation UID = KER.id("jei_plugin");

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
    private record MachineTypeDef(
            mezz.jei.api.recipe.RecipeType<FormsCombinedRecipe> jeiType,
            Supplier<RecipeType<FormsCombinedRecipe>> kerType,
            com.tterrag.registrate.util.entry.BlockEntry<? extends Block> block) {}

    private static final List<MachineTypeDef> MACHINE_TYPES = buildMachineTypeDefs();

    // ── Engine fuel recipe types ─────────────────────────────────────
    public static final mezz.jei.api.recipe.RecipeType<EngineFuelDisplay> EXTRACTOR_FUEL =
            new mezz.jei.api.recipe.RecipeType<>(KER.id("extractor_fuel"), EngineFuelDisplay.class);
    public static final mezz.jei.api.recipe.RecipeType<EngineFuelDisplay> METALIZER_FUEL =
            new mezz.jei.api.recipe.RecipeType<>(KER.id("metalizer_fuel"), EngineFuelDisplay.class);
    public static final mezz.jei.api.recipe.RecipeType<EngineFuelDisplay> BIOMASS_FUEL =
            new mezz.jei.api.recipe.RecipeType<>(KER.id("biomass_fuel"), EngineFuelDisplay.class);

    // ── Cooler coolant recipe type ───────────────────────────────────
    public static final mezz.jei.api.recipe.RecipeType<CoolantRecipe> COOLER_COOLANT =
            new mezz.jei.api.recipe.RecipeType<>(KER.id("cooler_coolant"), CoolantRecipe.class);

    // ── Virtual mining / matter condenser catalyst pages ─────────────
    public static final mezz.jei.api.recipe.RecipeType<VirtualMiningRecipe> VIRTUAL_MINING =
            new mezz.jei.api.recipe.RecipeType<>(KER.id("virtual_mining"), VirtualMiningRecipe.class);
    public static final mezz.jei.api.recipe.RecipeType<MatterCondenserCatalystJeiCategory.Display> MATTER_CONDENSER_CATALYSTS =
            new mezz.jei.api.recipe.RecipeType<>(KER.id("matter_condenser_catalysts"), MatterCondenserCatalystJeiCategory.Display.class);

    // ═══════════════════════════════════════════════════════════════════
    //  Runtime coordination
    // ═══════════════════════════════════════════════════════════════════

    private static volatile IRecipeManager activeRecipeManager;
    private static volatile IRecipeManager smelterPopulatedManager;
    private static volatile boolean cacheListenerRegistered;
    private static volatile boolean cacheListenerActive;

    // ── Static helpers ───────────────────────────────────────────────

    private static ItemStack icon(String name) {
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(KER.id(name));
        return item != null ? new ItemStack(item) : new ItemStack(Items.FURNACE);
    }

    private static ItemStack engineIcon(String engineName) {
        String blockId = "engine_" + engineName;
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(KER.id(blockId));
        return item != null ? new ItemStack(item) : new ItemStack(Items.FURNACE);
    }

    static ItemStack smelterIcon() { return icon("machine_smelter"); }

    private static boolean machineEnabled(com.tterrag.registrate.util.entry.BlockEntry<? extends Block> block) {
        return block != null && MachineAvailability.isEnabled(block.get());
    }

    private static boolean categoryVisible(ResourceLocation id) {
        return com.modularmc.kenergy.api.xei.KERXeiApi.isCategoryVisible(id);
    }

    private record CategoryDef(String name, ResourceLocation id, ItemStack icon,
            com.tterrag.registrate.util.entry.BlockEntry<? extends Block> block) {}

    /**
     * 非机器页面（熔炉桥接、引擎燃料、冷却剂）的共享登记清单，供类别与催化剂两处注册使用。
     */
    private record AuxDef(ItemStack icon, mezz.jei.api.recipe.RecipeType<?> type,
            java.util.function.Function<IGuiHelper, IRecipeCategory<?>> category,
            com.tterrag.registrate.util.entry.BlockEntry<? extends Block> block) {}

    private List<CategoryDef> buildCategories() {
        return List.of(
                new CategoryDef("Pulverizer", KER.id("pulverizer"), icon("machine_pulverizer"), KERBlocks.MACHINE_PULVERIZER),
                new CategoryDef("Compressor", KER.id("compressor"), icon("machine_compressor"), KERBlocks.MACHINE_COMPRESSOR),
                new CategoryDef("Refiner", KER.id("refiner"), icon("machine_refiner"), KERBlocks.MACHINE_REFINER),
                new CategoryDef("Induction Furnace", KER.id("induction_furnace"), icon("machine_induction_furnace"), KERBlocks.MACHINE_INDUCTION_FURNACE),
                new CategoryDef("Psionicant", KER.id("psionicant"), icon("machine_psionicant"), KERBlocks.MACHINE_PSIONICANT));
    }

    private List<AuxDef> buildAuxCategories() {
        return List.of(
                new AuxDef(smelterIcon(), SMELTER_SMELTING,
                        h -> new SmelterJeiCategory(h, KER.id("smelter_smelting"), SMELTER_SMELTING, smelterIcon()), KERBlocks.MACHINE_SMELTER),
                new AuxDef(smelterIcon(), SMELTER_BLASTING,
                        h -> new SmelterJeiCategory(h, KER.id("smelter_blasting"), SMELTER_BLASTING, smelterIcon()), KERBlocks.MACHINE_SMELTER),
                new AuxDef(smelterIcon(), SMELTER_SMOKING,
                        h -> new SmelterJeiCategory(h, KER.id("smelter_smoking"), SMELTER_SMOKING, smelterIcon()), KERBlocks.MACHINE_SMELTER),
                new AuxDef(engineIcon("extraction"), EXTRACTOR_FUEL,
                        h -> new EngineFuelCategory(h, KER.id("extractor_fuel"), EXTRACTOR_FUEL,
                                engineIcon("extraction"), KERBlocks.ENGINE_EXTRACTION.get().getName()), KERBlocks.ENGINE_EXTRACTION),
                new AuxDef(engineIcon("metal"), METALIZER_FUEL,
                        h -> new EngineFuelCategory(h, KER.id("metalizer_fuel"), METALIZER_FUEL,
                                engineIcon("metal"), KERBlocks.ENGINE_METAL.get().getName()), KERBlocks.ENGINE_METAL),
                new AuxDef(engineIcon("biomass"), BIOMASS_FUEL,
                        h -> new EngineFuelCategory(h, KER.id("biomass_fuel"), BIOMASS_FUEL,
                                engineIcon("biomass"), KERBlocks.ENGINE_BIOMASS.get().getName()), KERBlocks.ENGINE_BIOMASS),
                new AuxDef(icon("machine_cooler"), COOLER_COOLANT,
                        h -> new CoolantJeiCategory(h, KER.id("cooler_coolant"), COOLER_COOLANT,
                                icon("machine_cooler"), KERBlocks.MACHINE_COOLER.get().getName()), KERBlocks.MACHINE_COOLER),
                new AuxDef(icon("machine_quarry"), VIRTUAL_MINING,
                        h -> new VirtualMiningJeiCategory(h, VIRTUAL_MINING, icon("machine_quarry")), KERBlocks.MACHINE_QUARRY),
                new AuxDef(icon("machine_matter_condenser"), MATTER_CONDENSER_CATALYSTS,
                        h -> new MatterCondenserCatalystJeiCategory(h, MATTER_CONDENSER_CATALYSTS, icon("machine_matter_condenser")), KERBlocks.MACHINE_CONDENSER));
    }

    private static boolean auxVisible(AuxDef aux) {
        return machineEnabled(aux.block()) && categoryVisible(aux.type().getUid());
    }

    private static List<MachineTypeDef> buildMachineTypeDefs() {
        return List.of(
                new MachineTypeDef(
                        new mezz.jei.api.recipe.RecipeType<>(KER.id("pulverizer"), FormsCombinedRecipe.class),
                        KERRecipeTypes.PULVERIZER_T::get, KERBlocks.MACHINE_PULVERIZER),
                new MachineTypeDef(
                        new mezz.jei.api.recipe.RecipeType<>(KER.id("compressor"), FormsCombinedRecipe.class),
                        KERRecipeTypes.COMPRESSOR_T::get, KERBlocks.MACHINE_COMPRESSOR),
                new MachineTypeDef(
                        new mezz.jei.api.recipe.RecipeType<>(KER.id("refiner"), FormsCombinedRecipe.class),
                        KERRecipeTypes.REFINER_T::get, KERBlocks.MACHINE_REFINER),
                new MachineTypeDef(
                        new mezz.jei.api.recipe.RecipeType<>(KER.id("induction_furnace"), FormsCombinedRecipe.class),
                        KERRecipeTypes.INDUCTION_FURNACE_T::get, KERBlocks.MACHINE_INDUCTION_FURNACE),
                new MachineTypeDef(
                        new mezz.jei.api.recipe.RecipeType<>(KER.id("psionicant"), FormsCombinedRecipe.class),
                        KERRecipeTypes.PSIONICANT_T::get, KERBlocks.MACHINE_PSIONICANT)
        );
    }

    @Override
    public @NotNull ResourceLocation getPluginUid() {
        return UID;
    }

    // ── Category Registration ────────────────────────────────────────────
    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper helper = registration.getJeiHelpers().getGuiHelper();
        com.modularmc.kenergy.integration.xei.KERXeiCategories.ensureRegistered();

        for (var data : buildCategories()) {
            if (!machineEnabled(data.block) || !categoryVisible(data.id)) continue;
            var type = new mezz.jei.api.recipe.RecipeType<FormsCombinedRecipe>(data.id, FormsCombinedRecipe.class);
            registration.addRecipeCategories(new KERJeiCategory(helper, data.id, type, data.icon));
        }

        for (var aux : buildAuxCategories()) {
            if (!auxVisible(aux)) continue;
            registration.addRecipeCategories(aux.category().apply(helper));
        }

        KER.LOGGER.info("KER JEI plugin categories registered — uid: {}", UID);
    }

    // ── Recipe Registration ──────────────────────────────────────────────
    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var ingredientManager = registration.getIngredientManager();
        if (ingredientManager == null) return;

        var allStacks = ingredientManager.getAllItemStacks();
        if (allStacks == null) return;

        List<EngineFuelDisplay> extractorRecipes = new ArrayList<>();
        List<EngineFuelDisplay> metalizerRecipes = new ArrayList<>();
        List<EngineFuelDisplay> biomassRecipes = new ArrayList<>();
        List<CoolantRecipe> coolantRecipes = new ArrayList<>();

        // 燃料表来自数据包 engine_fuel 配方；未收录的物品走原版燃烧时间兜底。
        var level = net.minecraft.client.Minecraft.getInstance().level;
        var fuelManager = level == null ? null : level.getRecipeManager();

        for (ItemStack stack : allStacks) {
            if (stack == null || stack.isEmpty()) continue;

            int extractorRate = ExtractorBlockEntity.BASE_GENERATION_RATE;
            var extractorProfile = EngineFuels.profile(fuelManager, EngineFuels.EXTRACTOR, extractorRate, stack);
            if (!extractorProfile.isEmpty()) {
                extractorRecipes.add(new EngineFuelDisplay(stack, extractorProfile, extractorRate));
            }

            int metalRate = MetalizerBlockEntity.BASE_GENERATION_RATE;
            var metalProfile = EngineFuels.profile(fuelManager, EngineFuels.METALIZER, metalRate, stack);
            if (!metalProfile.isEmpty()) {
                metalizerRecipes.add(new EngineFuelDisplay(stack, metalProfile, metalRate));
            }

            int biomassRate = BiomassBlockEntity.BASE_GENERATION_RATE;
            var biomassProfile = EngineFuels.profile(fuelManager, EngineFuels.BIOMASS, biomassRate, stack);
            if (!biomassProfile.isEmpty()) {
                biomassRecipes.add(new EngineFuelDisplay(stack, biomassProfile, biomassRate));
            }

            var coolantValue = Coolants.get(stack);
            if (coolantValue != null) {
                coolantRecipes.add(new CoolantRecipe(stack, coolantValue));
            }
        }

        Comparator<EngineFuelDisplay> byItemIdThenComponents = Comparator.comparing(
                (EngineFuelDisplay r) -> r.ingredients().get(0).getItem().toString());
        Comparator<CoolantRecipe> coolantSortKey = Comparator.comparing(
                (CoolantRecipe r) -> r.ingredients().get(0).getItem().toString());

        com.modularmc.kenergy.integration.xei.KERXeiCategories.ensureRegistered();
        if (machineEnabled(KERBlocks.ENGINE_EXTRACTION) && categoryVisible(EXTRACTOR_FUEL.getUid())) {
            registration.addRecipes(EXTRACTOR_FUEL, dedupSorted(extractorRecipes, byItemIdThenComponents, EngineFuelDisplay::ingredients));
        }
        if (machineEnabled(KERBlocks.ENGINE_METAL) && categoryVisible(METALIZER_FUEL.getUid())) {
            registration.addRecipes(METALIZER_FUEL, dedupSorted(metalizerRecipes, byItemIdThenComponents, EngineFuelDisplay::ingredients));
        }
        if (machineEnabled(KERBlocks.ENGINE_BIOMASS) && categoryVisible(BIOMASS_FUEL.getUid())) {
            registration.addRecipes(BIOMASS_FUEL, dedupSorted(biomassRecipes, byItemIdThenComponents, EngineFuelDisplay::ingredients));
        }
        if (machineEnabled(KERBlocks.MACHINE_COOLER) && categoryVisible(COOLER_COOLANT.getUid())) {
            registration.addRecipes(COOLER_COOLANT, dedupSorted(coolantRecipes, coolantSortKey, CoolantRecipe::ingredients));
        }

        if (machineEnabled(KERBlocks.MACHINE_CONDENSER)) {
            registerCondenserInfo(registration);
            registerCondenserCatalysts(registration, allStacks);
        }
        if (machineEnabled(KERBlocks.MACHINE_QUARRY)) {
            registerVirtualMiningRecipes(registration, level, fuelManager);
        }
    }

    /** 虚拟采掘页：直接读取数据包 virtual_mining 配方。 */
    private static void registerVirtualMiningRecipes(IRecipeRegistration registration,
            net.minecraft.client.multiplayer.ClientLevel level,
            net.minecraft.world.item.crafting.RecipeManager recipeManager) {
        if (level == null || recipeManager == null) return;
        if (!machineEnabled(KERBlocks.MACHINE_QUARRY) || !categoryVisible(VIRTUAL_MINING.getUid())) return;
        List<VirtualMiningRecipe> list = recipeManager.getAllRecipesFor(KERRecipeTypes.VIRTUAL_MINING_T.get())
                .stream()
                .map(RecipeHolder::value)
                .toList();
        if (!list.isEmpty()) {
            registration.addRecipes(VIRTUAL_MINING, list);
        }
    }

    /** 物质结晶器催化剂页：按物品自身标签分组（如 c:dusts/iron），超过 27 组自动换页。 */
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

    private record CatalystSlot(String sortKey, Ingredient ingredient) {}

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
            slots.add(new CatalystSlot(tag.location().toString(), Ingredient.of(tag)));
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
        registration.addIngredientInfo(KERBlocks.MACHINE_CONDENSER.asStack(), VanillaTypes.ITEM_STACK, lines);
        registration.addItemStackInfo(new ItemStack(KERItems.BIZARRERIE.get()), lines);
        ItemStack bucket = KERFluids.bucketOf("liquid_bizarrerie");
        if (!bucket.isEmpty()) {
            registration.addItemStackInfo(bucket, lines);
        }
        // FluidEntry#getSource() 是泛型返回值，直接传进 FluidStack 会因 Holder/Fluid 两个重载打架
        FluidStack bizarrerie = new FluidStack((net.minecraft.world.level.material.Fluid) KERFluids.LIQUID_BIZARRERIE.getSource(), 1);
        registration.addIngredientInfo(bizarrerie, NeoForgeTypes.FLUID_STACK, lines);
    }

    // ═══════════════════════════════════════════════════════════════════
    //  Runtime Available — cache→runtime bridge
    // ═══════════════════════════════════════════════════════════════════

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        IRecipeManager recipeManager = jeiRuntime.getRecipeManager();

        // 禁用机器从 JEI 物品列表移除，连带隐藏它们的合成配方、催化剂与信息页入口。
        List<ItemStack> disabledMachines = new ArrayList<>();
        for (var def : com.modularmc.kenergy.api.machine.KERMachines.all()) {
            if (def.blockId() == null) continue;
            Block block = BuiltInRegistries.BLOCK.get(def.blockId());
            if (block != null && !MachineAvailability.isEnabled(block)) {
                disabledMachines.add(new ItemStack(block));
            }
        }
        if (!disabledMachines.isEmpty()) {
            jeiRuntime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, disabledMachines);
        }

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

        if (!cacheListenerRegistered) {
            NeoForge.EVENT_BUS.addListener(KERJeiPlugin::onRecipesUpdated);
            cacheListenerRegistered = true;
        }
        cacheListenerActive = true;

        tryInjectMachineRecipes();
    }

    private static void deactivateRuntime() {
        activeRecipeManager = null;
        smelterPopulatedManager = null;
        cacheListenerActive = false;
        KERClientRecipeCache.getState().deactivateRuntime();
    }

    // ── Cache → Runtime bridge listener ─────────────────────────────

    private static void onRecipesUpdated(RecipesUpdatedEvent event) {
        if (!cacheListenerActive) return;
        // Smelter recipes: level is guaranteed present on RecipesUpdatedEvent
        IRecipeManager manager = activeRecipeManager;
        if (manager != null && smelterPopulatedManager != manager) {
            injectSmelterRecipes(manager);
            smelterPopulatedManager = manager;
        }
        tryInjectMachineRecipes();
    }

    // ═══════════════════════════════════════════════════════════════════
    //  Machine recipe injection (via cache)
    // ═══════════════════════════════════════════════════════════════════

    private static void tryInjectMachineRecipes() {
        JeiSyncState state = KERClientRecipeCache.getState();
        if (!state.tryClaimInject()) return;

        IRecipeManager manager = activeRecipeManager;
        if (manager == null) return;

        for (var def : MACHINE_TYPES) {
            if (!machineEnabled(def.block)) continue;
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
                .filter(def -> machineEnabled(def.block))
                .mapToInt(def -> KERClientRecipeCache.getMachineRecipes(def.kerType.get()).size())
                .sum();
        KER.LOGGER.info("KER JEI machine recipes injected — generation: {}, total recipes: {}",
                state.getGeneration(), totalRecipes);
    }

    // ═══════════════════════════════════════════════════════════════════
    //  Smelter recipe injection (from builtin vanilla recipes)
    // ═══════════════════════════════════════════════════════════════════

    private static void injectSmelterRecipes(IRecipeManager recipeManager) {
        if (!machineEnabled(KERBlocks.MACHINE_SMELTER)) return;
        var smelting = collectFromBuiltin(recipeManager, net.minecraft.world.item.crafting.RecipeType.SMELTING);
        var blasting = collectFromBuiltin(recipeManager, net.minecraft.world.item.crafting.RecipeType.BLASTING);
        var smoking = collectFromBuiltin(recipeManager, net.minecraft.world.item.crafting.RecipeType.SMOKING);

        recipeManager.addRecipes(SMELTER_SMELTING, smelting);
        recipeManager.addRecipes(SMELTER_BLASTING, blasting);
        recipeManager.addRecipes(SMELTER_SMOKING, smoking);

        KER.LOGGER.info("KER JEI smelter recipes injected — smelting: {}, blasting: {}, smoking: {}",
                smelting.size(), blasting.size(), smoking.size());
    }

    private static List<SmelterJeiCategory.Recipe> collectFromBuiltin(
            IRecipeManager recipeManager,
            net.minecraft.world.item.crafting.RecipeType<? extends net.minecraft.world.item.crafting.AbstractCookingRecipe> builtinType) {
        var level = Minecraft.getInstance().level;
        if (level == null) return List.of();
        var registryAccess = level.registryAccess();
        @SuppressWarnings({"rawtypes", "unchecked"})
        List<RecipeHolder<net.minecraft.world.item.crafting.AbstractCookingRecipe>> allRecipes =
                (List<RecipeHolder<net.minecraft.world.item.crafting.AbstractCookingRecipe>>) (List) level.getRecipeManager().getAllRecipesFor((net.minecraft.world.item.crafting.RecipeType) builtinType);
        return allRecipes.stream()
                .map(RecipeHolder::value)
                .map(recipe -> {
                    var ingredient = recipe.getIngredients().get(0);
                    if (ingredient == null || ingredient.isEmpty()) return null;
                    ItemStack output = recipe.getResultItem(registryAccess);
                    if (output.isEmpty()) return null;
                    return SmelterJeiCategory.Recipe.of(ingredient, output, recipe.getCookingTime());
                })
                .filter(Objects::nonNull)
                .toList();
    }

    private static <T> List<T> dedupSorted(List<T> recipes, Comparator<T> sortKey,
                                           java.util.function.Function<T, List<ItemStack>> ingredientsOf) {
        if (recipes.isEmpty()) return List.of();
        List<T> sorted = new ArrayList<>(recipes);
        sorted.sort(sortKey);
        List<T> result = new ArrayList<>();
        result.add(sorted.get(0));
        for (int i = 1; i < sorted.size(); i++) {
            ItemStack current = ingredientsOf.apply(sorted.get(i)).get(0);
            ItemStack last = ingredientsOf.apply(result.get(result.size() - 1)).get(0);
            if (!ItemStack.isSameItemSameComponents(current, last)) {
                result.add(sorted.get(i));
            }
        }
        return result;
    }

    // ── Catalyst Registration ────────────────────────────────────────────
    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (var data : buildCategories()) {
            if (!machineEnabled(data.block) || !categoryVisible(data.id)) continue;
            var type = new mezz.jei.api.recipe.RecipeType<FormsCombinedRecipe>(data.id, FormsCombinedRecipe.class);
            registration.addRecipeCatalyst(data.icon, type);
        }

        for (var aux : buildAuxCategories()) {
            if (!auxVisible(aux)) continue;
            registration.addRecipeCatalyst(aux.icon(), aux.type());
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(ModularUIContainerScreen.class, ModularUIJEIHandlers.GUI_CONTAINER_HANDLER);
        // 进度条按「显示用途」键或直接点击都能打开本机器配方页：把机器方块物品交给 JEI 的 ingredient 查询。
        MachineProgressShortcut.register(PROGRESS_USES_BINDER, JeiProgressShortcutBinder::openUses);
        // 管道黑白名单等元素可接收 JEI 拖入物品，桥本身不含 JEI 类型。
        GhostItemDropTarget.register(GHOST_ITEM_BINDER);
    }
}