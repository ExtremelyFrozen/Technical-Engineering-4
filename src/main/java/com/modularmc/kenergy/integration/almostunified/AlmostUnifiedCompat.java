package com.modularmc.kenergy.integration.almostunified;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.fml.ModList;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Almost Unified 可选集成：按统一配置的标签目标物品决定共享材料由哪个候选模组提供。
 * <p>
 * Almost Unified 的 API 只在逻辑服务端加载完标签后可用；它缺席或运行期未就绪时返回
 * {@code null}，调用方退回 {@code compat.providerPriority}。所有 API 引用隔离在嵌套
 * {@link Adapter} 中，避免未安装 Almost Unified 时触发类加载。
 */
public final class AlmostUnifiedCompat {

    private static final String MOD_ID = "almostunified";

    private AlmostUnifiedCompat() {}

    /**
     * 查询候选组里与 Almost Unified 目标物品一致的模组。
     *
     * @param candidates 候选模组 id，与 {@code outputs} 按顺序一一对应
     * @param outputs    每个候选模组对应的具体输出物品 id
     * @return 命中的候选模组 id；Almost Unified 未加载、未就绪或目标不在候选组内时返回 {@code null}
     */
    @Nullable
    public static String preferredProvider(List<String> candidates, List<String> outputs) {
        if (!ModList.get().isLoaded(MOD_ID) || candidates.isEmpty() || candidates.size() != outputs.size()) {
            return null;
        }
        return Adapter.preferredProvider(candidates, outputs);
    }

    /**
     * 按具体物品 id 在候选输出里定位归属模组；找不到或列表不一致时返回 {@code null}。
     * 单独暴露供条件契约测试，避免测试依赖 Almost Unified 运行期。
     */
    @Nullable
    static String matchTarget(List<String> candidates, List<String> outputs, String targetItemId) {
        if (candidates.isEmpty() || candidates.size() != outputs.size()) return null;
        int index = outputs.indexOf(targetItemId);
        return index >= 0 ? candidates.get(index) : null;
    }

    private static final class Adapter {

        private Adapter() {}

        @Nullable
        private static String preferredProvider(List<String> candidates, List<String> outputs) {
            if (!com.almostreliable.unified.api.AlmostUnified.INSTANCE.isRuntimeLoaded()) return null;
            for (int i = 0; i < outputs.size(); i++) {
                ResourceLocation outputId = ResourceLocation.tryParse(outputs.get(i));
                if (outputId == null) continue;
                Item output = BuiltInRegistries.ITEM.getOptional(outputId).orElse(null);
                if (output == null) continue;
                Item target = com.almostreliable.unified.api.AlmostUnified.INSTANCE.getVariantItemTarget(output);
                if (target == null) continue;
                ResourceLocation targetId = BuiltInRegistries.ITEM.getKey(target);
                String matched = matchTarget(candidates, outputs, targetId.toString());
                if (matched != null) return matched;
                // Almost Unified 选了候选组之外的物品：整组退回内置优先级，避免全部变体被剔除。
                return null;
            }
            return null;
        }
    }
}
