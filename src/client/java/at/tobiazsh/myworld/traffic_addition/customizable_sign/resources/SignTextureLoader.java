package at.tobiazsh.myworld.traffic_addition.customizable_sign.resources;

import at.tobiazsh.myworld.traffic_addition.MyWorldTrafficAddition;
import at.tobiazsh.myworld.traffic_addition.filesystem.FileSystem;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.net.URISyntaxException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Stores and loads all preset images into a shared space.
 */
public class SignTextureLoader {
    private static final SignTextureLoader INSTANCE = new SignTextureLoader("/assets/" + MyWorldTrafficAddition.MOD_ID + "/textures/sign/textures");

    private final Map<UUID, CustomizableSignTexture> textures = new HashMap<>();

    /** The root folder of all textures */
    private final String texturePath;

    public SignTextureLoader(String texturePath) {
        this.texturePath = texturePath;
    }

    public static SignTextureLoader getInstance() {
        return INSTANCE;
    }

    /**
     * Loads all texture jsons out of the sign texture loader's path.
     * Does not load the texture files yet, only performs a path check.
     *
     * @throws IOException If gathering the JSONs failed.
     * @throws URISyntaxException If the URI of the root folder could not be constructed by
     * {@link at.tobiazsh.myworld.traffic_addition.filesystem.FileSystem.File}
     */
    public void load() throws IOException, URISyntaxException {
        var jsons = FileSystem.listAllRecursive(texturePath, true)
                .concentrateFiles()
                .concentrateFileType("JSON");

        for (FileSystem.DirectoryElement json : jsons) {
            if (!json.isFile())
                continue;

            try {
                var signTexture = CustomizableSignTexture.fromJson(json.path);
                textures.put(signTexture.id, signTexture);
            } catch (IOException | IllegalArgumentException e) {
                MyWorldTrafficAddition.LOGGER.error("Couldn't load texture: {}", json.name, e);
            }
        }
    }

    /**
     * Returns the collected {@link CustomizableSignTexture}s in a List not associated to the original map.
     */
    public List<CustomizableSignTexture> getSignTextures() {
        return textures.values().stream().toList();
    }

    /**
     * Gets the {@link CustomizableSignTexture} associated to the {@link UUID}.
     * @param id The id of the customizable sign texture.
     * @return Either the texture or null if none is found.
     */
    public @Nullable CustomizableSignTexture get(UUID id) {
        return textures.get(id);
    }
}
