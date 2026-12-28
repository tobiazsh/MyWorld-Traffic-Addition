package at.tobiazsh.myworld.traffic_addition.screens;

import at.tobiazsh.myworld.traffic_addition.MyWorldTrafficAddition;
import at.tobiazsh.myworld.traffic_addition.imgui.fonts.DefaultFonts;
import at.tobiazsh.myworld.traffic_addition.imgui.main_windows.SignSelector;
import dev.tobiazsh.imguib3d.client.ImGuiDrawable;
import dev.tobiazsh.imguib3d.client.font.ImGuiFontScope;
import imgui.ImGuiIO;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class SignSelectionScreen extends Screen implements ImGuiDrawable {

    private static final SignSelector signSelector = new SignSelector("main_sign_selector");
    private final ImGuiFontScope fontScope = ImGuiFontScope.create();

    public SignSelectionScreen() {
        super(Component.translatable("screen." + MyWorldTrafficAddition.MOD_ID + ".sign_selection"));
    }

    @Override
    public void draw(ImGuiIO io) {
        fontScope.push(DefaultFonts.RobotoNormal, DefaultFonts.NORMAL_SIZE);
        signSelector.render();
        fontScope.pop();
    }

    @Override
    public void onClose() {
        super.onClose();
        signSelector.close();
    }

    public SignSelector getSignSelector() {
        return signSelector;
    }
}
