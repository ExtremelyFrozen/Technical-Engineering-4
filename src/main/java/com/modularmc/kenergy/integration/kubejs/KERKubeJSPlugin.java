package com.modularmc.kenergy.integration.kubejs;

import com.modularmc.kenergy.KER;

import net.minecraft.core.registries.Registries;

import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponentTypeRegistry;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchemaRegistry;
import dev.latvian.mods.kubejs.recipe.schema.postprocessing.RecipePostProcessorTypeRegistry;
import dev.latvian.mods.kubejs.registry.BuilderTypeRegistry;
import dev.latvian.mods.kubejs.script.BindingRegistry;

/**
 * KubeJS 集成入口，靠 jar 根的 {@code kubejs.plugins.txt} 被发现。
 * <p>
 * 本类只被 KubeJS 加载：KubeJS 缺席时没人读那个文件，这个类也就不会被引用，
 * 主包不依赖任何 KubeJS 类型（与 JEI/Jade 的注解自动发现是同一套隔离方式）。
 */
public class KERKubeJSPlugin implements KubeJSPlugin {

    @Override
    public void init() {
        KER.LOGGER.info("KubeJS integration enabled");
    }

    @Override
    public void registerRecipeComponents(RecipeComponentTypeRegistry event) {
        event.register(FormsIngredientComponent.TYPE);
        event.register(VirtualMiningUpgradeComponent.TYPE);
        event.register(VirtualMiningItemOutputComponent.TYPE);
        event.register(VirtualMiningFluidOutputComponent.TYPE);
    }

    @Override
    public void registerRecipeSchemas(RecipeSchemaRegistry event) {
        KERRecipeSchemas.register(event);
    }

    @Override
    public void registerRecipePostProcessors(RecipePostProcessorTypeRegistry registry) {
        registry.register(VirtualMiningRecipeValidator.TYPE);
    }

    @Override
    public void registerBuilderTypes(BuilderTypeRegistry registry) {
        registry.of(Registries.ITEM, callback -> callback.add(KER.id("upgrade"), UpgradeItemBuilder.class, UpgradeItemBuilder::new));
    }

    @Override
    public void registerBindings(BindingRegistry event) {
        event.add("KERUpgrades", new KERUpgradeScriptApi());
        event.add("KERData", new KERDataScriptApi());
    }
}
