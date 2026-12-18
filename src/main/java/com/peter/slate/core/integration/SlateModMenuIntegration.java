package com.peter.slate.core.integration;

import com.peter.slate.core.ui.settings.SlateConfigScreen;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public class SlateModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return SlateConfigScreen::create;
    }
}
