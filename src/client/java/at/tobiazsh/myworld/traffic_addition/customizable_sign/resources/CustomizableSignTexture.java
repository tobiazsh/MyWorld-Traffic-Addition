package at.tobiazsh.myworld.traffic_addition.customizable_sign.resources;

import at.tobiazsh.myworld.traffic_addition.MyWorldTrafficAddition;
import at.tobiazsh.myworld.traffic_addition.texture.HybridTexture;
import at.tobiazsh.myworld.traffic_addition.texture.TextureHelper;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

/**
 * A sign texture for the (customizable) sign. CURRENTLY <i>ONLY</i> FOR SIGN TEXTURES
 * INSIDE RESOURCES!
 * <p>
 * Loaded texture is mipmapped using {@link TextureHelper#fromStreamMipmapMax(InputStream, String)}
 */
public class CustomizableSignTexture {
    protected @Nullable HybridTexture texture;
    protected LoadState loadState = LoadState.NOT_LOADED;

    protected final UUID id;
    protected final Path imagePath;
    protected final String name;
    protected final boolean translatable;

    // !!! CURRENT JSON VERSION: 1

    protected static final String VERSION_KEY = "version";
    protected static final String ID_KEY = "id";
    protected static final String NAME_KEY = "name";
    protected static final String TRANSLATABLE_KEY = "translatable";
    protected static final String PATH_KEY = "path";

    protected CustomizableSignTexture(UUID id, String name, boolean translatable, Path imagePath) {
        this.id = id;
        this.name = name;
        this.imagePath = imagePath;
        this.translatable = translatable;
    }

    /**
     * Returns the name of the sign texture as a {@link Component}.
     * @return Either a {@link Component#literal(String)} or {@link Component#translatable(String)}, depending on
     * whether the sign texture is marked as translatable or not.
     */
    public Component getName() {
        return translatable ? Component.translatable(name) : Component.literal(name);
    }

    /**
     * Tries to load the texture from the path of the sign texture.
     * @throws NullPointerException if the image file does not exist.
     * @throws IOException if reading the image file failed.
     */
    public void loadTexture() throws IOException, NullPointerException {
        if (loadState == LoadState.FAILED)
            return; // Do not load again if failed previously

        try (var is = openResource(imagePath)) {
            var label = "Sign Texture: " + name;

            texture = HybridTexture.ofImGuiTexture(
                    TextureHelper.fromStreamMipmapMax(is, label),
                    Identifier.fromNamespaceAndPath(MyWorldTrafficAddition.MOD_ID, label)
            );

            loadState = LoadState.LOADED;
        } catch (IOException | NullPointerException e) {
            loadState = LoadState.FAILED;
            throw e;
        }
    }

    /**
     * Returns the texture of the sign texture. Could be null if it hasn't been loaded yet or a previous load failed.
     */
    public @Nullable HybridTexture getTexture() {
        return texture;
    }

    /**
     * If the texture is not loaded, tries to load the texture first using {@link #loadTexture()}, then touches
     * the texture to keep it alive and finally returns the loaded texture.
     * @throws NullPointerException if the image file does not exist.
     * @throws IOException if reading the image file failed.
     */
    public @Nullable HybridTexture loadTouchGet() throws IOException, NullPointerException {
        if (loadState == LoadState.NOT_LOADED)
            loadTexture();

        if (loadState == LoadState.FAILED)
            return null;

        if (texture != null)
            texture.touch();

        return texture;
    }

    /**
     * Informs strict about whether the texture is null or not. Does not inform about whether the texture is usable or
     * not. Use {@link #getTexture()} in combination with {@link HybridTexture#isUsable()} for that.
     */
    public boolean isTextureLoaded() {
        return texture != null;
    }

    /**
     * Returns the status of the SignTexture via a {@link LoadState}.
     */
    public LoadState getLoadState() {
        return loadState;
    }

    /**
     * Loads a sign texture from a JSON file. A path check is performed to verify the referenced image exists.
     *
     * <p>
     * The structure of the JSON file should look like this:
     * {@snippet lang="JSON":
     * {
     *     "version": 1,
     *     "id": "4bab0122-394b-4c41-a268-2d1013294d22",
     *     "name": "Truly Very Special Image",
     *     "translatable": false,
     *     "path": "./test"
     * }}
     *
     * Fields explained:
     *  <ul>
     *      <li><b>id:</b> A random UUID for the texture (static)</li>
     *      <li><b>name:</b> A translatable or static name for the image</li>
     *      <li><b>translatable:</b> Whether the name above is a translatable or not. Can be omitted if not.</li>
     *      <li><b>path:</b> Path to the image file relative to the JSON file.</li>
     * </ul>
     *
     *
     * @param filePath The filePath to the JSON file (INSIDE RESOURCES!)
     * @return A new sign texture with the specified values in the JSON.
     * @throws IllegalArgumentException If a field does not exist or has an invalid value. Can also be thrown if the
     * version isn't clear (e.g. two version syntaxes mixed) or the specified version doesn't exist.
     * @throws IOException if reading the file failed or the path check failed.
     */
    public static CustomizableSignTexture fromJson(String filePath) throws IllegalArgumentException, IOException {
        try (var is = CustomizableSignTexture.class.getResourceAsStream(filePath)) {
            if (is == null)
                throw new IOException("Could not load CustomizableSignTexture at (does file exist?): " + filePath);

            var content = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            JsonObject json = JsonParser.parseString(content).getAsJsonObject();
            return fromJson(json, Path.of(filePath));
        }
    }

    /**
     * Loads a sign texture from a JSON file. A path check is performed to verify the referenced image exists.
     *
     * <p>
     * The structure of the JSON file should look like this:
     * {@snippet lang="JSON":
     * {
     *     "version": 1,
     *     "id": "4bab0122-394b-4c41-a268-2d1013294d22",
     *     "name": "Truly Very Special Image",
     *     "translatable": false,
     *     "path": "./test"
     * }}
     *
     * Fields explained:
     *  <ul>
     *      <li><b>id:</b> A random UUID for the texture (static)</li>
     *      <li><b>name:</b> A translatable or static name for the image</li>
     *      <li><b>translatable:</b> Whether the name above is a translatable or not. Can be omitted if not.</li>
     *      <li><b>path:</b> Path to the image file relative to the JSON file.</li>
     * </ul>
     *
     *
     * @param json The JSON containing the texture information. The structure depends on the version.
     * @param path The path to the JSON file, used for constructing the path for the image file.
     * @return A new sign texture with the specified values in the JSON.
     * @throws IllegalArgumentException If a field does not exist or has an invalid value. Can also be thrown if the
     * version isn't clear (e.g. two version syntaxes mixed) or the specified version doesn't exist.
     * @throws IOException if reading the file failed or the path check failed.
     */
    public static CustomizableSignTexture fromJson(JsonObject json, Path path) throws IllegalArgumentException, IOException {

        if (!json.has(VERSION_KEY))
            throw new IllegalArgumentException("Version specifier is missing in JSON.");

        //noinspection SwitchStatementWithTooFewBranches
        return switch (json.get(VERSION_KEY).getAsInt()) {
            case 1 -> parseV1(json, path);
            default -> throw new IllegalArgumentException("Invalid version: " + json.get(VERSION_KEY).getAsInt());
        };
    }

    /**
     * Parses the provided json of version 1 into a SignTexture. Does a path check whether the associated image file
     * exists.
     *
     * <p>
     * <b>STRUCTURE:</b>
     * {@snippet lang="JSON":
     * {
     *     "version": 1,
     *     "id": "4bab0122-394b-4c41-a268-2d1013294d22",
     *     "name": "Truly Very Special Image",
     *     "translatable": false,
     *     "path": "./test"
     * }}
     *
     * Fields explained:
     *  <ul>
     *      <li><b>id:</b> A random UUID for the texture (static)</li>
     *      <li><b>name:</b> A translatable or static name for the image</li>
     *      <li><b>translatable:</b> Whether the name above is a translatable or not. Can be omitted if not.</li>
     *      <li><b>path:</b> Path to the image file relative to the JSON file.</li>
     * </ul>
     *
     * @throws IllegalArgumentException missing fields or invalid values in JSON
     * @throws IOException path check failed.
     */
    private static CustomizableSignTexture parseV1(JsonObject json, Path filePath) throws IllegalArgumentException, IOException {
        if (!jsonFieldsExistV1(json))
            throw new IllegalArgumentException("JSON is missing one or more required fields.");

        UUID uuid = UUID.fromString(json.get(ID_KEY).getAsString());
        String name = json.get(NAME_KEY).getAsString();
        String path = json.get(PATH_KEY).getAsString();
        boolean translatable = json.has(TRANSLATABLE_KEY) && json.get(TRANSLATABLE_KEY).getAsBoolean();

        Path imagePath = filePath.getParent().resolve(Path.of(path).normalize()); // getParent() because path points to the json file

        try(var is = openResource(imagePath)) {
            if (is == null)
                throw new IOException("Failed to locate image file: " + imagePath);
        }

        return new CustomizableSignTexture(uuid, name, translatable, imagePath);
    }

    private static boolean jsonFieldsExistV1(JsonObject json) {
        return json.has(VERSION_KEY)
                && json.has(ID_KEY)
                && json.has(NAME_KEY)
                && json.has(PATH_KEY);
    }

    /**
     * Small helper to open normal {@link Path}s as a resource stream.
     */
    private static @Nullable InputStream openResource(Path path) {
        String resourcePath = path.toString().replace('\\', '/');
        InputStream stream = CustomizableSignTexture.class.getResourceAsStream(resourcePath);
        if (stream == null) {
            // Check whether it's missing from the classpath or from a different ClassLoader
            stream = Thread.currentThread().getContextClassLoader().getResourceAsStream(resourcePath.substring(1));
        }
        return stream;
    }

    public enum LoadState {
        NOT_LOADED,
        LOADED,
        FAILED
    }
}