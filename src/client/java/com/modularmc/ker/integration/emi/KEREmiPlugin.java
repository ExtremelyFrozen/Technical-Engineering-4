package com.modularmc.ker.integration.emi;

import com.modularmc.ker.KER;
import com.modularmc.ker.api.data.MachineAvailability;
import com.modularmc.ker.api.option.CoolantRecipe;
import com.modularmc.ker.api.option.Coolants;
import com.modularmc.ker.api.recipe.FormsCombinedRecipe;
import com.modularmc.ker.api.recipe.VirtualMiningRecipe;
import com.modularmc.ker.client.KERClientRecipeCache;
import com.modularmc.ker.common.blockentity.machine.CondenserBlockEntity;
import com.modularmc.ker.common.data.KERBlocks;
import com.modularmc.ker.common.data.KERFluids;
import com.modularmc.ker.common.data.KERItems;
import com.modularmc.ker.common.data.KERRecipeTypes;
import com.modularmc.ker.common.gui.GhostItemDropTarget;
import com.modularmc.ker.common.gui.MachineProgressShortcut;
import com.modularmc.ker.integration.xei.KERRecipeWidget;
import com.modularmc.ker.utils.TagHelper;

import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredHolder;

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

    private record CategoryDef(Identifier id,
                               DeferredHolder<RecipeType<?>, RecipeType<FormsCombinedRecipe>> recipeType,
                               Supplier<ItemStack> iconStack,
                               DeferredHolder<Block, ? extends Block> block) {}

    private static boolean machineEnabled(DeferredHolder<Block, ? extends Block> block) {
        return MachineAvailability.isEnabled(block.get());
    }

    private static final int RECIPE_LOG_SAMPLE_LIMIT = 5;

    /** 方法引用存成常量：EMI 重载时重复 register 也不会重复挂监听器。 */
    private static final MachineProgressShortcut.Binder PROGRESS_USES_BINDER = EmiProgressShortcutBinder::bind;

    private static final GhostItemDropTarget.Binder GHOST_ITEM_BINDER = EmiGhostItemBinder::bind;

    private static final java.util.List<CategoryDef> CATEGORIES = java.util.List.of(
            new CategoryDef(KER.id("pulverizer"), KERRecipeTypes.PULVERIZER_T, () -> new ItemStack(KERBlocks.MACHINE_PULVERIZER.get()), KERBlocks.MACHINE_PULVERIZER),
            new CategoryDef(KER.id("compressor"), KERRecipeTypes.COMPRESSOR_T, () -> new ItemStack(KERBlocks.MACHINE_COMPRESSOR.get()), KERBlocks.MACHINE_COMPRESSOR),
            new CategoryDef(KER.id("refiner"), KERRecipeTypes.REFINER_T, () -> new ItemStack(KERBlocks.MACHINE_REFINER.get()), KERBlocks.MACHINE_REFINER),
            new CategoryDef(KER.id("induction_furnace"), KERRecipeTypes.INDUCTION_FURNACE_T, () -> new ItemStack(KERBlocks.MACHINE_INDUCTION_FURNACE.get()), KERBlocks.MACHINE_INDUCTION_FURNACE),
            new CategoryDef(KER.id("psionicant"), KERRecipeTypes.PSIONICANT_T, () -> new ItemStack(KERBlocks.MACHINE_PSIONICANT.get()), KERBlocks.MACHINE_PSIONICANT));

    private static final class KEREmiCategory extends EmiRecipeCategory {

        private final Identifier id;
        private final Component titleOverride;

        private KEREmiCategory(Identifier id, EmiStack icon) {
            this(id, icon, null);
        }

        private KEREmiCategory(Identifier id, EmiStack icon, Component titleOverride) {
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
        com.modularmc.ker.integration.xei.KERXeiCategories.ensureRegistered();
        // 进度条按「显示用途」键或直接点击都能打开本机器配方页：把机器方块物品交给 EMI 的 stack 查询。
        MachineProgressShortcut.register(PROGRESS_USES_BINDER, EmiProgressShortcutBinder::openUses);
        // 管道黑白名单等元素可接收 EMI 拖入物品，桥本身不含 EMI 类型。
        GhostItemDropTarget.register(GHOST_ITEM_BINDER);
        EmiProgressShortcutBinder.registerHandlers(registry);
        EmiGhostItemBinder.registerHandler(registry);

        // 禁用机器从 EMI 物品列表移除，并跳过它们的类别、工作台、配方与信息页。
        for (var holder : KERBlocks.getAllFunctional()) {
            Block block = holder.get();
            if (!MachineAvailability.isEnabled(block)) {
                registry.removeEmiStacks(EmiStack.of(new ItemStack(block)));
            }
        }

        var allRecipeEntries = registry.getRecipeMap().values();
        var kerRecipeEntries = allRecipeEntries.stream()
                .filter(entry -> KER.MOD_ID.equals(entry.id().identifier().getNamespace()))
                .toList();

        KER.LOGGER.debug(
                "[EMI] RecipeManager currently has {} total recipes, {} from {}",
                allRecipeEntries.size(),
                kerRecipeEntries.size(),
                KER.MOD_ID);
        for (var def : CATEGORIES) {
            int pathMatches = (int) kerRecipeEntries.stream()
                    .filter(entry -> entry.id().identifier().getPath().contains("/" + def.id().getPath() + "/"))
                    .count();
            KER.LOGGER.debug(
                    "[EMI] Recipe path scan for {} matched {} entries under namespace {}",
                    def.id(),
                    pathMatches,
                    KER.MOD_ID);
        }
        // 熔炼机使用原版 RecipeType.SMELTING。
        if (com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(KER.id("smelter_smelting"))) {
            registry.addWorkstation(dev.emi.emi.api.recipe.VanillaEmiRecipeCategories.SMELTING,
                    dev.emi.emi.api.stack.EmiStack.of(new ItemStack(KERBlocks.MACHINE_SMELTER.get())));
        }

        registerMachineCategories(registry);
        registerSmelterCategories(registry, registry.getRecipeMap());
        registerEngineFuelCategories(registry);
        registerCoolantCategories(registry);
        registerVirtualMiningCategories(registry);
        registerMatterCondenserCatalystCategories(registry);
        registerCondenserInfo(registry);
    }

    /** 冷却器冷却剂页：与 JEI 相同，扫描所有物品的 c:coolants 标签。 */
    private void registerCoolantCategories(EmiRegistry registry) {
        if (!com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(KER.id("cooler_coolant"))) return;
        var iconStack = new ItemStack(KERBlocks.MACHINE_COOLER.get());
        var icon = icon(iconStack);
        var category = new KEREmiCategory(KER.id("cooler_coolant"), icon,
                KERBlocks.MACHINE_COOLER.get().getName());
        registry.addCategory(category);
        registry.addWorkstation(category, icon);

        List<CoolantRecipe> recipes = new ArrayList<>();
        for (var holder : BuiltInRegistries.ITEM) {
            var stack = new ItemStack(holder);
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
        if (!com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(KER.id("virtual_mining"))) return;
        var iconStack = new ItemStack(KERBlocks.MACHINE_QUARRY.get());
        var icon = icon(iconStack);
        var category = new KEREmiCategory(KER.id("virtual_mining"), icon,
                Component.translatable("kenergyengineering.jei.virtual_mining"));
        registry.addCategory(category);
        registry.addWorkstation(category, icon);

        int index = 0;
        for (var entry : registry.getRecipeMap().byType(KERRecipeTypes.VIRTUAL_MINING_T.get())) {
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
        if (!com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(KER.id("matter_condenser_catalysts"))) return;
        var iconStack = new ItemStack(KERBlocks.MACHINE_CONDENSER.get());
        var icon = icon(iconStack);
        var category = new KEREmiCategory(KER.id("matter_condenser_catalysts"), icon,
                Component.translatable("kenergyengineering.jei.matter_condenser_catalysts"));
        registry.addCategory(category);
        registry.addWorkstation(category, icon);

        List<ItemStack> catalysts = new ArrayList<>();
        for (var holder : BuiltInRegistries.ITEM) {
            var stack = new ItemStack(holder);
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
     * 为物质结晶器注册信息页：机器方块、奇异物质与液态奇异物质桶共用催化剂 + 能量换流体的链路说明。
     */
    private static void registerCondenserInfo(EmiRegistry registry) {
        if (!com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(KER.id("matter_condenser_catalysts"))) return;
        List<Component> lines = CondenserBlockEntity.infoPages();
        if (lines.isEmpty()) return;
        List<EmiIngredient> targets = new java.util.ArrayList<>();
        targets.add(EmiStack.of(new ItemStack(KERBlocks.MACHINE_CONDENSER.get())));
        targets.add(EmiStack.of(new ItemStack(KERItems.BIZARRERIE.get())));
        ItemStack bucket = new ItemStack(KERFluids.LIQUID_BIZARRERIE_BUCKET.get());
        if (!bucket.isEmpty()) {
            targets.add(EmiStack.of(bucket));
        }
        registry.addRecipe(new EmiInfoRecipe(targets, lines, KER.id("matter_condenser_info")));
    }

    /** 5 个 FormsCombinedRecipe 机器类别（既有机型）。 */
    private void registerMachineCategories(EmiRegistry registry) {
        KER.LOGGER.debug("[EMI] Registering KER EMI plugin with {} categories", CATEGORIES.size());
        for (var def : CATEGORIES) {
            if (!com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(def.id())) continue;
            var iconStack = def.iconStack().get();
            var icon = icon(iconStack);
            var category = new KEREmiCategory(def.id(), icon);
            var recipeType = def.recipeType().get();
            var recipes = registry.getRecipeMap().byType(recipeType);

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
                registry.addRecipe(new KEREmiRecipe(def.id(), category, recipe, entry.id().identifier()));
                index++;
            }
            KER.LOGGER.debug("[EMI] Category {} finished registering {} recipes", def.id(), index);
        }
    }

    private void registerSmelterCategories(EmiRegistry registry, net.minecraft.world.item.crafting.RecipeMap recipeMap) {
        if (!com.modularmc.ker.api.xei.KERXeiApi.isCategoryVisible(KER.id("smelter_smelting"))) return;
        record SmelterDef(Identifier id,
                          net.minecraft.world.item.crafting.RecipeType<? extends net.minecraft.world.item.crafting.AbstractCookingRecipe> builtinType) {}

        var defs = List.of(
                new SmelterDef(KER.id("smelter_smelting"), net.minecraft.world.item.crafting.RecipeType.SMELTING),
                new SmelterDef(KER.id("smelter_blasting"), net.minecraft.world.item.crafting.RecipeType.BLASTING),
                new SmelterDef(KER.id("smelter_smoking"), net.minecraft.world.item.crafting.RecipeType.SMOKING));

        var icon = icon(new ItemStack(com.modularmc.ker.common.data.KERBlocks.MACHINE_SMELTER.get()));
        for (var def : defs) {
            // 标题复用 JEI 同源键 kenergyengineering.jei.category.smelter_*（KERLangHandler 已定义）
            var category = new KEREmiCategory(def.id(), icon,
                    Component.translatable(KER.MOD_ID + ".jei.category." + def.id().getPath()));
            registry.addCategory(category);
            registry.addWorkstation(category, icon);

            var recipes = collectSmelterRecipes(recipeMap, def.builtinType());
            int index = 0;
            for (var r : recipes) {
                registry.addRecipe(new SmelterEmiRecipe(category, recipeId(def.id(), index++), r));
            }
            KER.LOGGER.info("[EMI] Smelter category {} registered with {} recipes", def.id(), recipes.size());
        }
    }

    private void registerEngineFuelCategories(EmiRegistry registry) {
        record FuelDef(Identifier id, ItemStack icon, Component title, String engineId, int baseRate) {}

        var fuelRecipes = KERClientRecipeCache.getEngineFuelRecipes();
        var level = net.minecraft.client.Minecraft.getInstance().level;
        var defs = List.of(
                new FuelDef(KER.id("extractor_fuel"), engineIcon("extraction"),
                        com.modularmc.ker.common.data.KERBlocks.ENGINE_EXTRACTION.get().getName(),
                        com.modularmc.ker.common.blockentity.EngineFuels.EXTRACTOR,
                        com.modularmc.ker.common.blockentity.machine.ExtractorBlockEntity.BASE_GENERATION_RATE),
                new FuelDef(KER.id("metalizer_fuel"), engineIcon("metal"),
                        com.modularmc.ker.common.data.KERBlocks.ENGINE_METAL.get().getName(),
                        com.modularmc.ker.common.blockentity.EngineFuels.METALIZER,
                        com.modularmc.ker.common.blockentity.machine.MetalizerBlockEntity.BASE_GENERATION_RATE),
                new FuelDef(KER.id("biomass_fuel"), engineIcon("biomass"),
                        com.modularmc.ker.common.data.KERBlocks.ENGINE_BIOMASS.get().getName(),
                        com.modularmc.ker.common.blockentity.EngineFuels.BIOMASS,
                        com.modularmc.ker.common.blockentity.machine.BiomassBlockEntity.BASE_GENERATION_RATE));

        for (var def : defs) {
            boolean enabled = switch (def.engineId()) {
                case com.modularmc.ker.common.blockentity.EngineFuels.EXTRACTOR -> machineEnabled(KERBlocks.ENGINE_EXTRACTION);
                case com.modularmc.ker.common.blockentity.EngineFuels.METALIZER -> machineEnabled(KERBlocks.ENGINE_METAL);
                case com.modularmc.ker.common.blockentity.EngineFuels.BIOMASS -> machineEnabled(KERBlocks.ENGINE_BIOMASS);
                default -> true;
            };
            if (!enabled) continue;
            // 标题与 JEI 同源（KERBlocks.ENGINE_*.getName()）；jei.category.fuel_* 键无 lang 定义
            var category = new KEREmiCategory(def.id(), icon(def.icon()),
                    def.title());
            registry.addCategory(category);
            registry.addWorkstation(category, icon(def.icon()));

            var recipes = new java.util.ArrayList<com.modularmc.ker.common.blockentity.EngineFuelDisplay>();
            for (var holder : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
                var stack = new net.minecraft.world.item.ItemStack(holder);
                if (stack.isEmpty()) continue;
                // 燃料表来自数据包 engine_fuel 配方；未收录的物品走原版燃烧时间兜底
                var profile = com.modularmc.ker.common.blockentity.EngineFuels.profile(fuelRecipes, level, def.engineId(), def.baseRate(), stack);
                if (!profile.isEmpty()) {
                    recipes.add(new com.modularmc.ker.common.blockentity.EngineFuelDisplay(stack, profile, def.baseRate()));
                }
            }
            recipes.sort(java.util.Comparator.comparing(r -> r.ingredients().get(0).getItem().toString()));

            int index = 0;
            com.modularmc.ker.common.blockentity.EngineFuelDisplay last = null;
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
    private List<SmelterEmiRecipe.RecipeData> collectSmelterRecipes(net.minecraft.world.item.crafting.RecipeMap recipeMap, net.minecraft.world.item.crafting.RecipeType<? extends net.minecraft.world.item.crafting.AbstractCookingRecipe> builtinType) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        if (level == null) return List.of();
        var registryAccess = level.registryAccess();
        @SuppressWarnings({ "rawtypes", "unchecked" })
        java.util.Collection<net.minecraft.world.item.crafting.RecipeHolder<net.minecraft.world.item.crafting.AbstractCookingRecipe>> all = (java.util.Collection) recipeMap.byType(builtinType);
        return all.stream()
                .map(net.minecraft.world.item.crafting.RecipeHolder::value)
                .map(r -> {
                    var ingredient = r.input();
                    if (ingredient == null || ingredient.isEmpty()) return null;
                    ItemStack output = r.assemble(new net.minecraft.world.item.crafting.SingleRecipeInput(ItemStack.EMPTY));
                    if (output.isEmpty()) return null;
                    return new SmelterEmiRecipe.RecipeData(
                            java.util.stream.StreamSupport.stream(java.util.Spliterators.spliteratorUnknownSize(ingredient.getValues().iterator(), java.util.Spliterator.ORDERED), false).map(net.minecraft.world.item.ItemStack::new).filter(s -> !s.isEmpty()).toList(), output.copy(), r.cookingTime());
                })
                .filter(java.util.Objects::nonNull)
                // 边缘 modded Ingredient 过滤后可能为空列表：与 JEI Recipe.of 的 nonEmpty.isEmpty() 防御对齐
                .filter(r -> !r.inputs().isEmpty())
                .toList();
    }

    private static ItemStack engineIcon(String engineName) {
        String blockId = "engine_" + engineName;
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(KER.id(blockId))
                .map(ref -> new net.minecraft.world.item.ItemStack(ref.value()))
                .orElseGet(() -> new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.FURNACE));
    }

    private static Identifier recipeId(Identifier categoryId, int index) {
        // EMI 合成配方路径以 '/' 开头，使其跳过 vanilla RecipeManager 存在性校验。
        return KER.id("/" + categoryId.getPath() + "/" + index);
    }
}
