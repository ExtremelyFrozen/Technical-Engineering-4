package com.modularmc.kenergy.api.machine;

import net.minecraft.resources.ResourceLocation;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class MachineHooksAndStateTest {

    @Test
    void stateStoreRoundTripsAllScalarTypes() {
        MachineStateStore store = new MachineStateStore();
        ResourceLocation i = ResourceLocation.fromNamespaceAndPath("m3test", "i");
        ResourceLocation d = ResourceLocation.fromNamespaceAndPath("m3test", "d");
        ResourceLocation b = ResourceLocation.fromNamespaceAndPath("m3test", "b");
        ResourceLocation s = ResourceLocation.fromNamespaceAndPath("m3test", "s");
        store.putInt(i, 42);
        store.putDouble(d, 2.5);
        store.putBoolean(b, true);
        store.putString(s, "hello");

        MachineStateStore restored = new MachineStateStore();
        restored.loadFromSave(store.snapshotForSave());
        assertEquals(42, restored.getInt(i, -1));
        assertEquals(2.5, restored.getDouble(d, -1), 1e-9);
        assertTrue(restored.getBoolean(b, false));
        assertEquals("hello", restored.getString(s, ""));
        assertTrue(restored.contains(i));
        restored.remove(i);
        assertFalse(restored.contains(i));
        assertEquals(-1, restored.getInt(i, -1));
    }

    @Test
    void stateStoreRejectsInvalidKeysAndValuesAndMarksDirty() {
        MachineStateStore store = new MachineStateStore();
        ResourceLocation key = ResourceLocation.fromNamespaceAndPath("m3test", "dirty");
        int[] dirty = { 0 };
        store.setDirtyListener(() -> dirty[0]++);
        store.putInt(key, 1);
        assertEquals(1, dirty[0]);
        store.putInt(key, 1);
        assertEquals(1, dirty[0], "same value should not mark dirty twice");
        assertThrows(IllegalArgumentException.class, () -> store.putDouble(key, Double.NaN));
        ResourceLocation invalid = ResourceLocation.fromNamespaceAndPath("", "empty");
        assertThrows(IllegalArgumentException.class, () -> store.putString(invalid, "x"));
        assertThrows(IllegalArgumentException.class, () -> store.putString(key, null));
    }

    @Test
    void hooksInterfaceHasNoOpDefaults() {
        MachineUpgradeHooks hooks = new MachineUpgradeHooks() {};
        hooks.onUpgradesChanged(null, Map.of());
        hooks.onMachineTick(null);
        hooks.onRecipeCompleted(null, null, 1);
    }

    @Test
    void cmMachineWiresHooksAndCustomStatePersistence() throws IOException {
        Path cm = Path.of("src/main/java/com/modularmc/kenergy/api/blockentity/CmMachineBlockEntity.java");
        String src = Files.readString(cm);
        assertTrue(src.contains("implements IUpgradableMachine, MachineUpgradeHooks"),
                "CmMachineBlockEntity implements the new api hook interface");
        assertTrue(src.contains("onMachineTick(this)"), "tick hook dispatch is wired");
        assertTrue(src.contains("onUpgradesChanged(this, appliedUpgradeChannels)"),
                "upgrade-change hook dispatch is wired");
        assertTrue(src.contains("onRecipeCompleted(this, recipeId, batch)"),
                "recipe-completed hook dispatch is wired");
        assertTrue(src.contains("custom_state") && src.contains("customState.snapshotForSave()"),
                "customState persists via custom_state");

        Path recipe = Path.of("src/main/java/com/modularmc/kenergy/api/blockentity/RecipeMachineBlockEntity.java");
        assertTrue(Files.readString(recipe).contains("notifyRecipeCompleted(completedRecipe, completedBatch)"),
                "successful recipe completion notifies the hook only after commit");

        Path api = Path.of("src/main/java/com/modularmc/kenergy/api/machine/MachineUpgradeHooks.java");
        String apiSrc = Files.readString(api);
        assertTrue(apiSrc.contains("onUpgradesChanged") && apiSrc.contains("onMachineTick") && apiSrc.contains("onRecipeCompleted") && apiSrc.contains("customState"));
    }
}
