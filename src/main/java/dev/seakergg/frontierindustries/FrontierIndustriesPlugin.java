package dev.seakergg.frontierindustries;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import javax.annotation.Nonnull;
/** Server-side entry point for FRONTIER INDUSTRIES. */
public final class FrontierIndustriesPlugin extends JavaPlugin {
    public FrontierIndustriesPlugin(@Nonnull JavaPluginInit init) { super(init); }
    @Override
    protected void setup() {
        // Bootstrap only. Gameplay registries are added in tested milestones.
    }
}
