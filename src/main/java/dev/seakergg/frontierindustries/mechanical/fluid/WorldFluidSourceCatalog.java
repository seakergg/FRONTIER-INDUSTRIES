package dev.seakergg.frontierindustries.mechanical.fluid;

import java.util.List;
import java.util.Optional;

/** Maps vanilla placeable fluid items to their distinct world-fluid source assets. */
public final class WorldFluidSourceCatalog {
    public static final Source WATER = new Source("Fluid_Water", "Water_Source");
    public static final Source LAVA = new Source("Fluid_Lava", "Lava_Source");
    public static final List<Source> SOURCES = List.of(WATER, LAVA);

    private WorldFluidSourceCatalog() {
    }

    public static Optional<Source> findByWorldFluidId(String worldFluidId) {
        return SOURCES.stream()
                .filter(source -> source.worldFluidId().equals(worldFluidId))
                .findFirst();
    }

    public static Optional<Source> findByStorageFluidId(String storageFluidId) {
        return SOURCES.stream()
                .filter(source -> source.storageFluidId().equals(storageFluidId))
                .findFirst();
    }

    public record Source(String storageFluidId, String worldFluidId) {
        public Source {
            if (storageFluidId == null || storageFluidId.isBlank()
                    || worldFluidId == null || worldFluidId.isBlank()) {
                throw new IllegalArgumentException("Fluid source IDs cannot be blank.");
            }
        }
    }
}
