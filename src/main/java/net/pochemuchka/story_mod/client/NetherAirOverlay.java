package net.pochemuchka.story_mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.lang.reflect.Method;
import java.util.List;

public class NetherAirOverlay implements IGuiOverlay {
    public static final NetherAirOverlay INSTANCE = new NetherAirOverlay();

    private static Class<?> backtankUtilClass;
    private static Method getAllWithAirMethod;
    private static Method getAirMethod;

    static {
        try {
            backtankUtilClass = Class.forName("com.simibubi.create.content.equipment.armor.BacktankUtil");
            getAllWithAirMethod = backtankUtilClass.getMethod("getAllWithAir", net.minecraft.world.entity.LivingEntity.class);
            getAirMethod = backtankUtilClass.getMethod("getAir", ItemStack.class);
        } catch (Exception e) {}
    }

    @Override
    public void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.gameMode.getPlayerMode() == GameType.SPECTATOR)
            return;

        LocalPlayer player = mc.player;
        if (player == null)
            return;
        if (player.isCreative())
            return;

        String dim = player.level().dimension().location().toString();
        if (!dim.equals("minecraft:the_nether") && !dim.equals("callfromthedepth_:depth"))
            return;

        if (getAllWithAirMethod == null)
            return;

        List<?> backtanks;
        try {
            backtanks = (List<?>) getAllWithAirMethod.invoke(null, player);
        } catch (Exception e) {
            return;
        }

        if (backtanks == null || backtanks.isEmpty())
            return;

        ItemStack backtank = (ItemStack) backtanks.get(0);

        float air = 0;
        if (getAirMethod != null) {
            try {
                air = (float) getAirMethod.invoke(null, backtank);
            } catch (Exception e) {}
        }

        if (air <= 0)
            return;

        int timeLeft = (int) (air / 20f);

        PoseStack poseStack = graphics.pose();
        poseStack.pushPose();

        poseStack.translate(width / 2 + 90, height - 53 + (backtank.getItem().isFireResistant() ? 9 : 0), 0);

        graphics.renderItem(backtank, 0, 0);

        Component text = Component.literal(StringUtil.formatTickDuration(Math.max(0, timeLeft - 1) * 20));
        int color = 0xFF_FFFFFF;
        if (timeLeft < 60 && timeLeft % 2 == 0) {
            color = mixColors(0xFF_FF0000, color, Math.max(timeLeft / 60f, .25f));
        }
        graphics.drawString(mc.font, text, 16, 5, color);

        poseStack.popPose();
    }

    private static int mixColors(int c1, int c2, float ratio) {
        int r1 = (c1 >> 16) & 0xFF;
        int g1 = (c1 >> 8) & 0xFF;
        int b1 = c1 & 0xFF;
        int r2 = (c2 >> 16) & 0xFF;
        int g2 = (c2 >> 8) & 0xFF;
        int b2 = c2 & 0xFF;
        int r = (int) (r1 * ratio + r2 * (1 - ratio));
        int g = (int) (g1 * ratio + g2 * (1 - ratio));
        int b = (int) (b1 * ratio + b2 * (1 - ratio));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }
}