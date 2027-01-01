// -*- coding: utf-8 -*-
package com.modularmc.ker.client.renderer;

import com.modularmc.ker.api.blockentity.CmMachineBlockEntity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.LineRenderPipelineVariant;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * 范围显示（Range Display）客户端渲染器。
 * <p>
 * 参考 just-dire-things 的 {@code AreaAffectingBER}：用客户端 BlockEntityRenderer
 * 每帧绘制工作范围线框，而非服务端粒子（更稳定、不受粒子寿命/距离限制）。
 * <p>
 * 读取机器的 {@code rangeVisible}（开关）与 {@code getRangeBoxes()}（工作范围 AABB 列表），
 * 用 {@link RenderPipelines#LINES} 渲染蓝色线框。
 */
public class RangeDisplayBER implements BlockEntityRenderer<CmMachineBlockEntity, RangeDisplayBER.RangeDisplayRenderState> {

    /** 范围边框颜色（RGB）。 */
    private static final int LINE_COLOR_RGB = 0xFF4A90D9;

    /** LINES 渲染类型（基于 RenderPipelines.LINES，支持 setLineWidth/setNormal）。 */
    private static final RenderType LINES = RenderType.create("kenergyengineering_range_lines",
            RenderSetup.builder(stage -> RenderPipelines.lines(new RenderPipelines.LinesParameters(LineRenderPipelineVariant.SOLID, stage)))
                    .createRenderSetup());

    public static class RangeDisplayRenderState extends BlockEntityRenderState {
        public boolean renderRange;
        public @Nullable List<AABB> boxes;
    }

    @Override
    public RangeDisplayRenderState createRenderState() {
        return new RangeDisplayRenderState();
    }

    @Override
    public void extractRenderState(CmMachineBlockEntity blockEntity, RangeDisplayRenderState state,
                                   float partialTicks, Vec3 cameraPosition,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
        state.renderRange = blockEntity.rangeVisible;
        if (state.renderRange) {
            // getRangeBoxes() 返回世界绝对坐标；BER 渲染用机器本地坐标（poseStack 以方块原点为基准），
            // 需减去机器位置转换为相对坐标。
            var bePos = blockEntity.getBlockPos();
            double ox = bePos.getX(), oy = bePos.getY(), oz = bePos.getZ();
            var absBoxes = blockEntity.getRangeBoxes();
            var relBoxes = new java.util.ArrayList<AABB>(absBoxes.size());
            for (AABB box : absBoxes) {
                relBoxes.add(box.move(-ox, -oy, -oz));
            }
            state.boxes = relBoxes;
        } else {
            state.boxes = null;
        }
    }

    @Override
    public void submit(RangeDisplayRenderState state, PoseStack poseStack,
                       SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        if (!state.renderRange || state.boxes == null || state.boxes.isEmpty()) {
            return;
        }
        for (AABB box : state.boxes) {
            submitNodeCollector.submitCustomGeometry(poseStack, LINES,
                    (pose, buffer) -> drawBoxLines(pose, buffer, box));
        }
    }

    /**
     * 沿 AABB 的 12 条棱绘制线框（每棱 2 顶点，normal 表示线方向，lineWidth 控制粗细）。
     * 与 just-dire-things {@code RenderHelpers.renderLines} 一致。
     */
    private static void drawBoxLines(PoseStack.Pose pose, VertexConsumer builder, AABB box) {
        float minX = (float) box.minX, minY = (float) box.minY, minZ = (float) box.minZ;
        float maxX = (float) box.maxX, maxY = (float) box.maxY, maxZ = (float) box.maxZ;
        final float lineWidth = 2.0F;
        // 12 条棱：每条由两个顶点组成，normal 表示该线方向（供 rendertype_lines shader 计算线宽）
        line(pose, builder, minX, minY, minZ, maxX, minY, minZ, lineWidth, 1, 0, 0);
        line(pose, builder, maxX, minY, minZ, maxX, minY, maxZ, lineWidth, 0, 0, 1);
        line(pose, builder, maxX, minY, maxZ, minX, minY, maxZ, lineWidth, -1, 0, 0);
        line(pose, builder, minX, minY, maxZ, minX, minY, minZ, lineWidth, 0, 0, -1);

        line(pose, builder, minX, maxY, minZ, maxX, maxY, minZ, lineWidth, 1, 0, 0);
        line(pose, builder, maxX, maxY, minZ, maxX, maxY, maxZ, lineWidth, 0, 0, 1);
        line(pose, builder, maxX, maxY, maxZ, minX, maxY, maxZ, lineWidth, -1, 0, 0);
        line(pose, builder, minX, maxY, maxZ, minX, maxY, minZ, lineWidth, 0, 0, -1);

        line(pose, builder, minX, minY, minZ, minX, maxY, minZ, lineWidth, 0, 1, 0);
        line(pose, builder, maxX, minY, minZ, maxX, maxY, minZ, lineWidth, 0, 1, 0);
        line(pose, builder, maxX, minY, maxZ, maxX, maxY, maxZ, lineWidth, 0, 1, 0);
        line(pose, builder, minX, minY, maxZ, minX, maxY, maxZ, lineWidth, 0, 1, 0);
    }

    private static void line(PoseStack.Pose pose, VertexConsumer builder,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             float lineWidth, float nx, float ny, float nz) {
        builder.addVertex(pose, x1, y1, z1).setColor(LINE_COLOR_RGB).setNormal(nx, ny, nz).setLineWidth(lineWidth);
        builder.addVertex(pose, x2, y2, z2).setColor(LINE_COLOR_RGB).setNormal(nx, ny, nz).setLineWidth(lineWidth);
    }
}
