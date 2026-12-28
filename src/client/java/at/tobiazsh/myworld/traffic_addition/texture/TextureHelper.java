package at.tobiazsh.myworld.traffic_addition.texture;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.textures.FilterMode;
import dev.tobiazsh.imguib3d.client.texture.ImGuiTexture;
import dev.tobiazsh.imguib3d.client.texture.ImGuiTextureImpl;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;

public class TextureHelper {

    /**
     * Returns a new {@link ImGuiTexture} with maximum mipmaps and {@link com.mojang.blaze3d.textures.FilterMode#NEAREST}.
     *
     * @param is The stream to read the image bytes from.
     * @param label The label that's assigned to the texture.
     * @return A new ImGuiTexture
     * @throws IOException If the file could not be read.
     */
    public static ImGuiTexture fromStreamMipmapMax(InputStream is, @Nullable String label) throws IOException {
        NativeImage image = NativeImage.read(is);

        // The following is basically a ceil(log_2(shorterSide))...
        // It determines the amount it can be scaled down until no further.
        // For example, for an image of 430x256:
        // Shorter side: 256px
        // Binary: 0000 0000 0000 0000 0000 0001 0000 0000
        // Leading zeroes: 0000 0000 0000 0000 0000 000 (= 23)
        // 32 (because int has 32 bits) - 23 (from above) = 9 (number consists of 9 bits)
        // So it can get scaled down 8 (9 minus the original) times until the maximum is reached:
        // 430x256 -> 215x128 -> 108x64 -> 54x32 -> 27x16 -> 14x8 -> 7x4 -> 4x2 -> 2x1 END
        //    1     |    2     |    3    |   4    |   5    |   6   |  7   |  7   |  8  |||
        //
        // Confirmation: log_2(256) = log(256)/log(2) = 8 🗸  <--->  2^8 == 256 🗸

        int shorterSide = Math.min(image.getHeight(), image.getWidth());
        int mipLevels = 32 - Integer.numberOfLeadingZeros(shorterSide);

        return new ImGuiTextureImpl(
                image,
                FilterMode.NEAREST,
                mipLevels,
                label
        );
    }
}
