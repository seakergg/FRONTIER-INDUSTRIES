package dev.seakergg.frontierindustries.mechanical.runtime;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ShaftSegmentComponentTest {
    private static final Path ITEMS = Path.of("src/main/resources/Server/Item/Items");

    @Test
    void axisSpecificShaftFactoriesProduceValidPersistentProfiles() {
        for (String axis : new String[]{"X", "Y", "Z"}) {
            ShaftSegmentComponent component = ShaftSegmentComponent.shaft(axis);
            assertTrue(component.isValid());
            assertEquals("shaft", component.getKind());
            assertFalse(component.isCoupling());
            assertEquals(axis, component.getAxis());
            assertEquals(1.0, component.getRatio());
            assertFalse(component.isReverse());
            assertEquals(0.99, component.getEfficiency());
            assertNotNull(component.clone());
        }
    }

    @Test
    void couplingHasIndependentMultiAxisProfile() {
        ShaftSegmentComponent coupling = ShaftSegmentComponent.coupling();
        assertTrue(coupling.isValid());
        assertEquals("coupling", coupling.getKind());
        assertTrue(coupling.isCoupling());
        assertEquals(0.97, coupling.getEfficiency());
        assertNotNull(coupling.clone());
    }

    @Test
    void everyPhysicalShaftItemDeclaresTheRegisteredChunkStoreComponent() throws Exception {
        String[] files = {
                "Machine_Shaft_X.json", "Machine_Shaft_Y.json",
                "Machine_Shaft_Z.json", "Machine_Shaft_Coupling.json"
        };
        for (String file : files) {
            JsonObject item = JsonParser.parseString(Files.readString(ITEMS.resolve(file))).getAsJsonObject();
            JsonObject blockEntity = item.getAsJsonObject("BlockType").getAsJsonObject("BlockEntity");
            assertNotNull(blockEntity, file + " must create a block entity");
            JsonObject components = blockEntity.getAsJsonObject("Components");
            assertTrue(components.has(ShaftSegmentComponent.COMPONENT_ID),
                    file + " is missing its persistent shaft component");
            JsonObject profile = components.getAsJsonObject(ShaftSegmentComponent.COMPONENT_ID);
            assertTrue(profile.has("Kind"));
            assertTrue(profile.has("Axis"));
            assertTrue(profile.has("Ratio"));
            assertTrue(profile.has("Reverse"));
            assertTrue(profile.has("Efficiency"));
        }
    }
}
