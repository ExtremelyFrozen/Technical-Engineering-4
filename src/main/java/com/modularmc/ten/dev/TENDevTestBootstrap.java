package com.modularmc.ten.dev;

import com.modularmc.ten.TEN;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.testframework.conf.Feature;
import net.neoforged.testframework.conf.FrameworkConfiguration;

/**
 * 仅在 GameTest 服务端跑测（环境变量 TEST=true）时启用测试框架，
 * 使 @TestHolder / @GameTest 注解的测试类被收集并注册到 GameTestRunner。
 */
public final class TENDevTestBootstrap {

    private TENDevTestBootstrap() {}

    public static void init(IEventBus modBus, ModContainer container) {
        FrameworkConfiguration config = FrameworkConfiguration.builder(TEN.id("tests"))
                .enable(Feature.GAMETEST)
                .build();
        config.create().init(modBus, container);
    }
}