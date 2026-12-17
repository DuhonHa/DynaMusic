package com.duhonha.dynamusic.plugin;

import com.duhonha.dynamusic.plugin.api.DynaPlugin;

import java.lang.module.Configuration;
import java.lang.module.FindException;
import java.lang.module.ModuleFinder;
import java.lang.module.ModuleReference;
import java.lang.module.ResolutionException;
import java.nio.file.Path;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;
import java.util.Set;

final class PluginLoader {

    interface Loader {
        DynaPlugin load(Path jar) throws PluginException;
    }

    private PluginLoader() {}

    static DynaPlugin load(Path jar) throws PluginException {
        try {
            ModuleFinder finder = ModuleFinder.of(jar);
            Set<ModuleReference> found = finder.findAll();
            if (found.size() != 1) throw new PluginException("The plugin file must hold exactly one module.");
            String name = found.iterator().next().descriptor().name();
            ModuleLayer parent = PluginLoader.class.getModule().getLayer();
            if (parent == null) parent = ModuleLayer.boot();
            Configuration config = parent.configuration().resolve(finder, ModuleFinder.of(), Set.of(name));
            ModuleLayer layer = parent.defineModulesWithOneLoader(config, PluginLoader.class.getClassLoader());
            for (DynaPlugin plugin : ServiceLoader.load(layer, DynaPlugin.class)) {
                if (plugin.getClass().getModule().getLayer() == layer) return plugin;
            }
            throw new PluginException("The plugin doesn't provide a " + DynaPlugin.class.getSimpleName() + ".");
        } catch (FindException | ResolutionException | LayerInstantiationException | ServiceConfigurationError
                 | SecurityException e) {
            throw new PluginException("The plugin can't be loaded: " + e.getMessage());
        }
    }
}
