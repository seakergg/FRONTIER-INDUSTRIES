package dev.seakergg.frontierindustries.world;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class RezonantWispModelAssetTest {
    private static final Path ROOT = Path.of("src/main/resources");

    @Test
    void wispUsesOriginalModelAndTexturePaths() throws IOException {
        JsonObject config = read("Server/Models/Beast/Frontier_Rezonant_Wisp.json");
        assertEquals("NPC/Beast/Frontier_Rezonant_Wisp/Models/Model.blockymodel",
                config.get("Model").getAsString());
        assertEquals("NPC/Beast/Frontier_Rezonant_Wisp/Models/Texture.png",
                config.get("Texture").getAsString());
    }

    @Test
    void wispModelKeepsAnimationCompatibleRigAndTextureIs128Square() throws IOException {
        JsonObject model = read("Common/NPC/Beast/Frontier_Rezonant_Wisp/Models/Model.blockymodel");
        String source = model.toString();
        for (String node : new String[] {"Origin","Pelvis","Belly","Chest","Head","Eye-Top","Eye-Bot","L-Arm","R-Arm","L-Thigh","R-Thigh"}) {
            assertTrue(source.contains("\"name\":\"" + node + "\""), "Missing rig node " + node);
        }
        byte[] png = Files.readAllBytes(ROOT.resolve("Common/NPC/Beast/Frontier_Rezonant_Wisp/Models/Texture.png"));
        assertTrue(png.length > 1000);
        assertArrayEquals(new byte[] {(byte)137,80,78,71,13,10,26,10}, java.util.Arrays.copyOf(png,8));
        assertEquals(128, ((png[16]&255)<<24)|((png[17]&255)<<16)|((png[18]&255)<<8)|(png[19]&255));
        assertEquals(128, ((png[20]&255)<<24)|((png[21]&255)<<16)|((png[22]&255)<<8)|(png[23]&255));
    }
    private static JsonObject read(String relative) throws IOException {
        Path path = ROOT.resolve(relative);
        assertTrue(Files.isRegularFile(path), "Missing asset: " + path);
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }
}