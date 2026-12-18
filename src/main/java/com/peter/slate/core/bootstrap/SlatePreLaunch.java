package com.peter.slate.core.bootstrap;

import com.peter.slate.core.config.ConfigMigration;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import org.slf4j.LoggerFactory;

public final class SlatePreLaunch implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch() {
        try {
            ConfigMigration.migrate(FabricLoader.getInstance().getConfigDir());
        } catch (java.io.IOException exception) {
            // Loading defaults after a failed migration could overwrite the user's preferences.
            LoggerFactory.getLogger("slate").error("Could not migrate existing settings", exception);
            throw new IllegalStateException("Slate could not copy your existing settings. Original files are unchanged.", exception);
        }
    }
}
