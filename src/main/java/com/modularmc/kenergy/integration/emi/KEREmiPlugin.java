package com.modularmc.kenergy.integration.emi;

import com.modularmc.kenergy.KER;
import com.modularmc.kenergy.api.data.MachineAvailability;
import com.modularmc.kenergy.api.option.CoolantRecipe;
import com.modularmc.kenergy.api.option.Coolants;
import com.modularmc.kenergy.api.recipe.FormsCombinedRecipe;
import com.modularmc.kenergy.api.recipe.VirtualMiningRecipe;
import com.modularmc.kenergy.common.blockentity.machine.CondenserBlockEntity;
import com.modularmc.kenergy.common.data.KERBlocks;
import com.modularmc.kenergy.common.data.KERFluids;
import com.modularmc.kenergy.common.data.KERItems;
import com.modularmc.kenergy.common.data.KERRecipeTypes;
import com.modularmc.kenergy.common.gui.GhostItemDropTarget;
import com.modularmc.kenergy.common.gui.MachineProgressShortcut;
import com.modularmc.kenergy.integration.xei.KERRecipeWidget;
import com.modularmc.kenergy.utils.TagHelper;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;

import com.lowdragmc.lowdraglib2.gui.holder.ModularUIContainerScreen;
import com.lowdragmc.lowdraglib2.integration.xei.emi.ModularUIEMIHandlers;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiInfoRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Bounds;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

@EmiEntrypoint
public class KEREmiPlugin implements EmiPlugin {

    private record CategoryDef(ResourceLocation id,
                               DeferredHolder<RecipeType<?>, RecipeType<FormsCombinedRecipe>> recipeType,
                               Supplier<ItemStack> iconStack,
                               Supplier<? extends net.minecraft.world.level.block.Block> block) {}

    private static boolean machineEnabled(Supplier<? extends net.minecraft.world.level.block.Block> block) {
        return block != null && MachineAvailability.isEnabled(block.get());
    }

    private static boolean categoryVisible(ResourceLocation id) {
        return com.modularmc.kenergy.api.xei.KERXeiApi.isCategoryVisible(id);
    }

    private static final int RECIPE_LOG_SAMPLE_LIMIT = 5;

    /** 方法引用存成常量：EMI 重载时重复 register 也不会重复挂监听器。 */
    private static final MachineProgressShortcut.Binder PROGRESS_USES_BINDER = EmiProgressShortcutBinder::bind;

    private static final GhostItemDropTarget.Binder GHOST_ITEM_BINDER = EmiGhostItemBinder::bind;

    private static final java.util.List<CategoryDef> CATEGORIES = java.util.List.of(
            new CategoryDef(KER.id("pulverizer"), KERRecipeTypes.PULVERIZER_T, KERBlocks.MACHINE_PULVERIZER::asStack, KERBlocks.MACHINE_PULVERIZER),
            new CategoryDef(KER.id("compressor"), KERRecipeTypes.COMPRESSOR_T, KERBlocks.MACHINE_COMPRESSOR::asStack, KERBlocks.MACHINE_COMPRESSOR),
            new CategoryDef(KER.id("refiner"), KERRecipeTypes.REFINER_T, KERBlocks.MACHINE_REFINER::asStack, KERBlocks.MACHINE_REFINER),
            new CategoryDef(KER.id("induction_furnace"), KERRecipeTypes.INDUCTION_FURNACE_T, KERBlocks.MACHINE_INDUCTION_FURNACE::asStack, KERBlocks.MACHINE_INDUCTION_FURNACE),
            new CategoryDef(KER.id("psionicant"), KERRecipeTypes.PSIONICANT_T, KERBlocks.MACHINE_PSIONICANT::asStack, KERBlocks.MACHINE_PSIONICANT));

    private static final class KEREmiCategory extends EmiRecipeCategory {

        private final ResourceLocation id;
        private final Component titleOverride;

        private KEREmiCategory(ResourceLocation id, EmiStack icon) {
            this(id, icon, null);
        }

        private KEREmiCategory(ResourceLocation id, EmiStack icon, Component titleOverride) {
            super(id, icon);
            this.id = id;
            this.titleOverride = titleOverride;
        }

        @Override
        public Component getName() {
            // smelter/engine 燃料类用 JEI 同源 lang 键（kenergyengineering.jei.category.<path>）
            return titleOverride != null ? titleOverride : KERRecipeWidget.titleEmi(id);
        }
    }

    private static EmiStack icon(ItemStack stack) {
        return stack.isEmpty() ? EmiStack.EMPTY : EmiStack.of(stack);
    }

    @Override
    public void register(EmiRegistry registry) {
        com.modularmc.kenergy.integration.xei.KERXeiCategories.ensureRegistered();
        // 禁用机器从 EMI 物品列表移除，并跳过它们的类别、工作台、配方与信息页。
        for (var def : com.modularmc.kenergy.api.machine.KERMachines.all()) {
            if (def.blockId() == null) continue;
            var block = BuiltInRegistries.BLOCK.get(def.blockId());
            if (block != null && !MachineAvailability.isEnabled(block)) {
                registry.removeEmiStacks(EmiStack.of(new ItemStack(block)));
            }
        }
        // 进度条按「显示用途」键或直接点击都能打开本机器配方页：把机器方块物品交给 EMI 的 stack 查询。
        MachineProgressShortcut.register(PROGRESS_USES_BINDER, EmiProgressShortcutBinder::openUses);
        // 管道黑白名单等元素可接收 EMI 拖入物品，桥本身不含 EMI 类型。
        GhostItemDropTarget.register(GHOST_ITEM_BINDER);
        registry.addExclusionArea(ModularUIContainerScreen.class, KEREmiPlugin::addModularExclusionArea);

        var allRecipeEntries = registry.getRecipeManager().getRecipes();
        var kerRecipeEntries = allRecipeEntries.stream()
                .filter(entry -> KER.MOD_ID.equals(entry.id().getNamespace()))
                .toList();

        KER.LOGGER.debug(
                "[EMI] RecipeManager currently has {} total recipes, {} from {}",
                allRecipeEntries.size(),
                kerRecipeEntries.size(),
                KER.MOD_ID);
        for (var def : CATEGORIES) {
            int pathMatches = (int) kerRecipeEntries.stream()
                    .filter(entry -> entry.id().getPath().contains("/" + def.id().getPath() + "/"))
                    .count();
            KER.LOGGER.debug(
                    "[EMI] Recipe path scan for {} matched {} entries under namespace {}",
                    def.id(),
                    pathMatches,
                    KER.MOD_ID);
        }
        // 熔炼机使用原版 RecipeType.SMELTING。
        if (machineEnabled(KERBlocks.MACHINE_SMELTER) && categoryVisible(KER.id("smelter_smelting"))) {
            registry.addWorkstation(dev.emi.emi.api.recipe.VanillaEmiRecipeCategories.SMELTING,
                    dev.emi.emi.api.stack.EmiStack.of(com.modularmc.kenergy.common.data.KERBlocks.MACHINE_SMELTER));
        }

        registerMachineCategories(registry);
        registerSmelterCategories(registry);
        registerEngineFuelCategories(registry);
        registerCoolantCategories(registry);
        registerVirtualMiningCategories(registry);
        registerMatterCondenserCatalystCategories(registry);
        registerCondenserInfo(registry);
    }

    /** 冷却器冷却剂页：与 JEI 相同，扫描所有物品的 c:coolants 标签。 */
    private void registerCoolantCategories(EmiRegistry registry) {
        if (!machineEnabled(KERBlocks.MACHINE_COOLER) || !categoryVisible(KER.id("cooler_coolant"))) return;
        var iconStack = KERBlocks.MACHINE_COOLER.asStack();
        var icon = icon(iconStack);
        var category = new KEREmiCategory(KER.id("cooler_coolant"), icon,
                KERBlocks.MACHINE_COOLER.get().getName());
        registry.addCategory(category);
        registry.addWorkstation(category, icon);

        List<CoolantRecipe> recipes = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            var stack = new ItemStack(item);
            if (stack.isEmpty()) continue;
            var coolant = Coolants.get(stack);
            if (coolant != null) {
                recipes.add(new CoolantRecipe(stack, coolant));
            }
        }
        recipes.sort(Comparator.comparing(r -> r.ingredients().get(0).getItem().toString()));
        int index = 0;
        for (var recipe : recipes) {
            registry.addRecipe(new CoolantEmiRecipe(category, recipeId(KER.id("cooler_coolant"), index++), recipe));
        }
        KER.LOGGER.info("[EMI] Coolant category registered with {} recipes", index);
    }

    /** 虚拟采掘页：读取数据包 virtual_mining 配方，供 EMI 继承 JEI 同源页面。 */
    private void registerVirtualMiningCategories(EmiRegistry registry) {
        if (!machineEnabled(KERBlocks.MACHINE_QUARRY) || !categoryVisible(KER.id("virtual_mining"))) return;
        var iconStack = KERBlocks.MACHINE_QUARRY.asStack();
        var icon = icon(iconStack);
        var category = new KEREmiCategory(KER.id("virtual_mining"), icon,
                Component.translatable("kenergyengineering.jei.virtual_mining"));
        registry.addCategory(category);
        registry.addWorkstation(category, icon);

        int index = 0;
        for (var entry : registry.getRecipeManager().getAllRecipesFor(KERRecipeTypes.VIRTUAL_MINING_T.get())) {
            VirtualMiningRecipe recipe = entry.value();
            if (recipe == null) continue;
            registry.addRecipe(new VirtualMiningEmiRecipe(category, recipeId(KER.id("virtual_mining"), index++), recipe));
        }
        KER.LOGGER.info("[EMI] Virtual mining category registered with {} recipes", index);
    }

    /**
     * 物质结晶器催化剂页：按物品自身标签分组（如 c:dusts/iron），每页 27 槽，
     * 超过 27 组自动拆分多页，与 JEI 页面保持一致。
     */
    private void registerMatterCondenserCatalystCategories(EmiRegistry registry) {
        if (!machineEnabled(KERBlocks.MACHINE_CONDENSER) || !categoryVisible(KER.id("matter_condenser_catalysts"))) return;
        var iconStack = KERBlocks.MACHINE_CONDENSER.asStack();
        var icon = icon(iconStack);
        var category = new KEREmiCategory(KER.id("matter_condenser_catalysts"), icon,
                Component.translatable("kenergyengineering.jei.matter_condenser_catalysts"));
        registry.addCategory(category);
        registry.addWorkstation(category, icon);

        List<ItemStack> catalysts = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            var stack = new ItemStack(item);
            if (!stack.isEmpty() && CondenserBlockEntity.isValidCatalyst(stack)) {
                catalysts.add(stack);
            }
        }
        catalysts.sort(Comparator.comparing(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()));
        List<CatalystSlot> entries = buildCatalystSlots(catalysts);
        int capacity = MatterCondenserCatalystEmiRecipe.CAPACITY;
        int page = 0;
        for (int start = 0; start < entries.size(); start += capacity) {
            int end = Math.min(entries.size(), start + capacity);
            List<Ingredient> pageSlots = entries.subList(start, end).stream().map(CatalystSlot::ingredient).toList();
            registry.addRecipe(new MatterCondenserCatalystEmiRecipe(
                    category, recipeId(KER.id("matter_condenser_catalysts"), page++), pageSlots));
        }
        KER.LOGGER.info("[EMI] Matter condenser catalyst category registered with {} pages", page);
    }

    private record CatalystSlot(String sortKey, Ingredient ingredient) {}

    /** 与 JEI 的 buildCatalystSlots 保持同一分组与排序规则。 */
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
                .sorted(Comparator.<TagKey<Item>>comparingInt(KEREmiPlugin::tagDepth).reversed()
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
     * 为物质结晶器注册信息页：机器方块、奇异物质与液态奇异物质桶共用催化剂 + 能量换流体的链路说明。
     */
    private void registerCondenserInfo(EmiRegistry registry) {
        if (!machineEnabled(KERBlocks.MACHINE_CONDENSER) || !categoryVisible(KER.id("matter_condenser_catalysts"))) return;
        List<Component> lines = CondenserBlockEntity.infoPages();
        if (lines.isEmpty()) return;
        List<EmiIngredient> targets = new java.util.ArrayList<>();
        targets.add(EmiStack.of(KERBlocks.MACHINE_CONDENSER.asStack()));
        targets.add(EmiStack.of(KERItems.BIZARRERIE.asStack()));
        ItemStack bucket = KERFluids.bucketOf("liquid_bizarrerie");
        if (!bucket.isEmpty()) {
            targets.add(EmiStack.of(bucket));
        }
        registry.addRecipe(new EmiInfoRecipe(targets, lines, KER.id("matter_condenser_info")));
    }

    /** 5 个 FormsCombinedRecipe 机器类别（既有机型）。 */
    private void registerMachineCategories(EmiRegistry registry) {
        KER.LOGGER.debug("[EMI] Registering KER EMI plugin with {} categories", CATEGORIES.size());
        for (var def : CATEGORIES) {
            if (!machineEnabled(def.block()) || !categoryVisible(def.id())) continue;
            var iconStack = def.iconStack().get();
            var icon = icon(iconStack);
            var category = new KEREmiCategory(def.id(), icon);
            var recipeType = def.recipeType().get();
            var recipes = registry.getRecipeManager().getAllRecipesFor(recipeType);

            KER.LOGGER.debug(
                    "[EMI] Category {} -> recipeType={}, iconEmpty={}, iconItem={}, recipeCount={}",
                    def.id(),
                    recipeType,
                    icon == EmiStack.EMPTY,
                    iconStack,
                    recipes.size());

            registry.addCategory(category);
            registry.addWorkstation(category, icon);
            KER.LOGGER.debug("[EMI] Category {} registered with workstation {}", def.id(), iconStack);

            int index = 0;
            for (var entry : recipes) {
                var recipe = entry.value();
                if (index < RECIPE_LOG_SAMPLE_LIMIT) {
                    KER.LOGGER.debug(
                            "[EMI]   Recipe {} -> id={}, inputs(items={}, fluids={}), outputs(items={}, fluids={}), time={}",
                            def.id(),
                            entry.id(),
                            recipe.allInputItems().size(),
                            recipe.allInputFluids().size(),
                            recipe.allOutputItems().size(),
                            recipe.allOutputFluids().size(),
                            recipe.time());
                }
                registry.addRecipe(new KEREmiRecipe(def.id(), category, recipe, entry.id()));
                index++;
            }
            KER.LOGGER.debug("[EMI] Category {} finished registering {} recipes", def.id(), index);
        }
    }

    private void registerSmelterCategories(EmiRegistry registry) {
        if (!machineEnabled(KERBlocks.MACHINE_SMELTER) || !categoryVisible(KER.id("smelter_smelting"))) return;
        record SmelterDef(ResourceLocation id,
                          net.minecraft.world.item.crafting.RecipeType<? extends net.minecraft.world.item.crafting.AbstractCookingRecipe> builtinType) {}

        var defs = List.of(
                new SmelterDef(KER.id("smelter_smelting"), net.minecraft.world.item.crafting.RecipeType.SMELTING),
                new SmelterDef(KER.id("smelter_blasting"), net.minecraft.world.item.crafting.RecipeType.BLASTING),
                new SmelterDef(KER.id("smelter_smoking"), net.minecraft.world.item.crafting.RecipeType.SMOKING));

        var icon = icon(com.modularmc.kenergy.common.data.KERBlocks.MACHINE_SMELTER.asStack());
        for (var def : defs) {
            // 标题复用 JEI 同源键 kenergyengineering.jei.category.smelter_*（KERLangHandler 已定义）
            var category = new KEREmiCategory(def.id(), icon,
                    Component.translatable(KER.MOD_ID + ".jei.category." + def.id().getPath()));
            registry.addCategory(category);
            registry.addWorkstation(category, icon);

            var recipes = collectSmelterRecipes(def.builtinType());
            int index = 0;
            for (var r : recipes) {
                registry.addRecipe(new SmelterEmiRecipe(category, recipeId(def.id(), index++), r));
            }
            KER.LOGGER.info("[EMI] Smelter category {} registered with {} recipes", def.id(), recipes.size());
        }
    }

    private void registerEngineFuelCategories(EmiRegistry registry) {
        record FuelDef(ResourceLocation id, ItemStack icon, Component title, String engineId, int baseRate) {}

        var manager = registry.getRecipeManager();
        var defs = List.of(
                new FuelDef(KER.id("extractor_fuel"), engineIcon("extraction"),
                        com.modularmc.kenergy.common.data.KERBlocks.ENGINE_EXTRACTION.get().getName(),
                        com.modularmc.kenergy.common.blockentity.EngineFuels.EXTRACTOR,
                        com.modularmc.kenergy.common.blockentity.machine.ExtractorBlockEntity.BASE_GENERATION_RATE),
                new FuelDef(KER.id("metalizer_fuel"), engineIcon("metal"),
                        com.modularmc.kenergy.common.data.KERBlocks.ENGINE_METAL.get().getName(),
                        com.modularmc.kenergy.common.blockentity.EngineFuels.METALIZER,
                        com.modularmc.kenergy.common.blockentity.machine.MetalizerBlockEntity.BASE_GENERATION_RATE),
                new FuelDef(KER.id("biomass_fuel"), engineIcon("biomass"),
                        com.modularmc.kenergy.common.data.KERBlocks.ENGINE_BIOMASS.get().getName(),
                        com.modularmc.kenergy.common.blockentity.EngineFuels.BIOMASS,
                        com.modularmc.kenergy.common.blockentity.machine.BiomassBlockEntity.BASE_GENERATION_RATE));

        for (var def : defs) {
            boolean enabled = switch (def.engineId()) {
                case com.modularmc.kenergy.common.blockentity.EngineFuels.EXTRACTOR -> machineEnabled(KERBlocks.ENGINE_EXTRACTION);
                case com.modularmc.kenergy.common.blockentity.EngineFuels.METALIZER -> machineEnabled(KERBlocks.ENGINE_METAL);
                case com.modularmc.kenergy.common.blockentity.EngineFuels.BIOMASS -> machineEnabled(KERBlocks.ENGINE_BIOMASS);
                default -> true;
            };
            if (!enabled || !categoryVisible(def.id())) continue;
            // 标题与 JEI 同源（KERBlocks.ENGINE_*.getName()）；jei.category.fuel_* 键无 lang 定义
            var category = new KEREmiCategory(def.id(), icon(def.icon()),
                    def.title());
            registry.addCategory(category);
            registry.addWorkstation(category, icon(def.icon()));

            var recipes = new java.util.ArrayList<com.modularmc.kenergy.common.blockentity.EngineFuelDisplay>();
            for (var holder : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
                var stack = new net.minecraft.world.item.ItemStack(holder);
                if (stack.isEmpty()) continue;
                // 燃料表来自数据包 engine_fuel 配方；未收录的物品走原版燃烧时间兜底
                var profile = com.modularmc.kenergy.common.blockentity.EngineFuels.profile(manager, def.engineId(), def.baseRate(), stack);
                if (!profile.isEmpty()) {
                    recipes.add(new com.modularmc.kenergy.common.blockentity.EngineFuelDisplay(stack, profile, def.baseRate()));
                }
            }
            recipes.sort(java.util.Comparator.comparing(r -> r.ingredients().get(0).getItem().toString()));

            int index = 0;
            com.modularmc.kenergy.common.blockentity.EngineFuelDisplay last = null;
            for (var r : recipes) {
                if (last != null && net.minecraft.world.item.ItemStack.isSameItemSameComponents(
                        r.ingredients().get(0), last.ingredients().get(0)))
                    continue;
                registry.addRecipe(new EngineFuelEmiRecipe(category, recipeId(def.id(), index++), r));
                last = r;
            }
            KER.LOGGER.info("[EMI] Engine fuel category {} registered with {} recipes", def.id(), index);
        }
    }

    /** 从 vanilla RecipeManager 采集烹饪配方为熔炼机 EMI 记录（与 JEI collectFromBuiltin 同源）。 */
    private List<SmelterEmiRecipe.RecipeData> collectSmelterRecipes(
                                                                    net.minecraft.world.item.crafting.RecipeType<? extends net.minecraft.world.item.crafting.AbstractCookingRecipe> builtinType) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level == null) return List.of();
        var registryAccess = level.registryAccess();
        @SuppressWarnings({ "rawtypes", "unchecked" })
        List<net.minecraft.world.item.crafting.RecipeHolder<net.minecraft.world.item.crafting.AbstractCookingRecipe>> all = (List) level.getRecipeManager().getAllRecipesFor((net.minecraft.world.item.crafting.RecipeType) builtinType);
        return all.stream()
                .map(net.minecraft.world.item.crafting.RecipeHolder::value)
                .map(r -> {
                    var ingredient = r.getIngredients().get(0);
                    if (ingredient == null || ingredient.isEmpty()) return null;
                    ItemStack output = r.getResultItem(registryAccess);
                    if (output.isEmpty()) return null;
                    return new SmelterEmiRecipe.RecipeData(
                            java.util.Arrays.stream(ingredient.getItems()).filter(s -> !s.isEmpty()).toList(), output.copy(), r.getCookingTime());
                })
                .filter(java.util.Objects::nonNull)
                // 边缘 modded Ingredient 过滤后可能为空列表：与 JEI Recipe.of 的 nonEmpty.isEmpty() 防御对齐
                .filter(r -> !r.inputs().isEmpty())
                .toList();
    }

    private static ItemStack engineIcon(String engineName) {
        String blockId = "engine_" + engineName;
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(KER.id(blockId));
        return item != null ? new net.minecraft.world.item.ItemStack(item) : new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.FURNACE);
    }

    private static ResourceLocation recipeId(ResourceLocation categoryId, int index) {
        // EMI 合成配方路径以 '/' 开头，使其跳过 vanilla RecipeManager 存在性校验。
        return KER.id("/" + categoryId.getPath() + "/" + index);
    }

    private static void addModularExclusionArea(ModularUIContainerScreen screen, Consumer<Bounds> consumer) {
        ModularUIEMIHandlers.EXCLUSION_AREA.addExclusionArea(screen, consumer);
    }
}
