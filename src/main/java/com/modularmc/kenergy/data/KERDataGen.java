package com.modularmc.kenergy.data;

import com.modularmc.kenergy.data.lang.KERLangHandler;
import com.modularmc.kenergy.data.lang.KERTagLangGen;

import com.tterrag.registrate.providers.ProviderType;

import static com.modularmc.kenergy.common.registry.Registration.REGISTRATE;

public final class KERDataGen {

    public static void init() {
        REGISTRATE.addDataGenerator(ProviderType.LANG, KERLangHandler::init);
        // 标签本地化（独立文件）：JEI/NeoForge 标准键 tag.<registry>.<ns>.<path> + 旧短键
        REGISTRATE.addDataGenerator(ProviderType.LANG, KERTagLangGen::init);
    }
}
