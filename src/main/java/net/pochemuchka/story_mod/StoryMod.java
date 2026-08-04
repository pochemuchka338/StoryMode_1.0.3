package net.pochemuchka.story_mod;

import com.mojang.logging.LogUtils;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.pochemuchka.story_mod.client.NetherAirOverlay;
import org.slf4j.Logger;

import java.lang.reflect.Method;
import java.util.List;

@Mod(StoryMod.MOD_ID)
public class StoryMod
{
    public static final String MOD_ID = "story_mod";
    private static final Logger LOGGER = LogUtils.getLogger();

    private static Class<?> backtankUtilClass;
    private static Method getAllWithAirMethod;
    private static Method consumeAirMethod;
    private static Method getAirMethod;
    private static Method hasAirRemainingMethod;

    static {
        try {
            backtankUtilClass = Class.forName("com.simibubi.create.content.equipment.armor.BacktankUtil");
            getAllWithAirMethod = backtankUtilClass.getMethod("getAllWithAir", net.minecraft.world.entity.LivingEntity.class);
            consumeAirMethod = backtankUtilClass.getMethod("consumeAir", net.minecraft.world.entity.LivingEntity.class, ItemStack.class, float.class);
            getAirMethod = backtankUtilClass.getMethod("getAir", ItemStack.class);
            hasAirRemainingMethod = backtankUtilClass.getMethod("hasAirRemaining", ItemStack.class);
        } catch (Exception e) {
            LOGGER.error("Failed to load BacktankUtil via reflection", e);
        }
    }

    public StoryMod(FMLJavaModLoadingContext context)
    {
        IEventBus modEventBus = context.getModEventBus();
        modEventBus.addListener(this::commonSetup);
        MinecraftForge.EVENT_BUS.register(this);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {}

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {}

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Player player = event.player;
        if (player.level().isClientSide) return;

        String dim = player.level().dimension().location().toString();
        boolean hasTasaki = CheckNetherArmorTasaky(player);
        boolean hasBalloon = CheckBalloon(player);
        boolean hasFullNetherite = ArmorCheck(player);
        boolean fullArmor = hasTasaki || hasFullNetherite;

        if (dim.equals("minecraft:overworld") && player.getY() >= 350) {
            if (fullArmor) return;

            if (hasBalloon) {
                try {
                    if (getAllWithAirMethod != null) {
                        List<?> backtanks = (List<?>) getAllWithAirMethod.invoke(null, player);
                        if (backtanks != null && !backtanks.isEmpty()) {
                            ItemStack tank = (ItemStack) backtanks.get(0);
                            boolean hasAir = hasAirRemainingMethod != null && (boolean) hasAirRemainingMethod.invoke(null, tank);
                            if (hasAir) {
                                consumeAirMethod.invoke(null, player, tank, 0.05f);
                                if (getAirMethod != null) {
                                    float remainingAir = (float) getAirMethod.invoke(null, tank);
                                    player.getPersistentData().putInt("VisualBacktankAir", (int)(remainingAir / 20f));
                                }
                                return;
                            }
                        }
                    }
                } catch (Exception e) {
                    LOGGER.error("Failed to consume backtank air", e);
                }
            }

            if (event.player.getAirSupply() > 0) {
                event.player.setAirSupply(event.player.getAirSupply() - 5);
                player.getPersistentData().putInt("VisualBacktankAir", (int)(event.player.getAirSupply() / 20f));
            } else {
                event.player.hurt(event.player.damageSources().drown(), 2.0F);
                player.getPersistentData().putInt("VisualBacktankAir", 0);
            }
            return;
        }

        if (!dim.equals("minecraft:the_nether") && !dim.equals("callfromthedepth_:depth")) return;
        if (player.isCreative() || player.isSpectator()) return;

        if (fullArmor) return;

        if (dim.equals("minecraft:the_nether")) player.setSecondsOnFire(2);

        if (hasBalloon) {
            try {
                if (getAllWithAirMethod != null) {
                    List<?> backtanks = (List<?>) getAllWithAirMethod.invoke(null, player);
                    if (backtanks != null && !backtanks.isEmpty()) {
                        ItemStack tank = (ItemStack) backtanks.get(0);
                        boolean hasAir = hasAirRemainingMethod != null && (boolean) hasAirRemainingMethod.invoke(null, tank);
                        if (hasAir) {
                            consumeAirMethod.invoke(null, player, tank, 0.05f);
                            if (getAirMethod != null) {
                                float remainingAir = (float) getAirMethod.invoke(null, tank);
                                player.getPersistentData().putInt("VisualBacktankAir", (int)(remainingAir / 20f));
                            }
                        }
                    }
                }
            } catch (Exception e) {
                LOGGER.error("Failed to consume backtank air", e);
            }
        } else {
            if (event.player.getAirSupply() > 0) {
                event.player.setAirSupply(event.player.getAirSupply() - 5);
                player.getPersistentData().putInt("VisualBacktankAir", (int)(event.player.getAirSupply() / 20f));
            } else {
                event.player.hurt(event.player.damageSources().drown(), 2.0F);
                player.getPersistentData().putInt("VisualBacktankAir", 0);
            }
        }
    }

    private boolean CheckBalloon(Player player) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST}) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!(stack.getItem() instanceof ArmorItem)) return false;

            switch (slot) {
                case HEAD -> {
                    if (!stack.getItem().getDescriptionId().equals("item.create.netherite_diving_helmet") && !stack.getItem().getDescriptionId().equals("item.create.copper_diving_helmet")) return false;
                }
                case CHEST -> {
                    if (!stack.getItem().getDescriptionId().equals("item.create.netherite_backtank") && !stack.getItem().getDescriptionId().equals("item.create.copper_backtank")) return false;
                }
            }
        }
        return true;
    }

    private boolean CheckNetherArmorTasaky(Player player) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = player.getItemBySlot(slot);

            switch (slot) {
                case HEAD -> {
                    if (!stack.getItem().getDescriptionId().equals("item.protection_pixel.tosaki_helmet")) return false;
                }
                case CHEST -> {
                    if (!stack.getItem().getDescriptionId().equals("item.protection_pixel.tosaki_chestplate")) return false;
                }
                case LEGS -> {
                    if (!stack.getItem().getDescriptionId().equals("item.protection_pixel.tosaki_leggings")) return false;
                }
                case FEET -> {
                    if (!stack.getItem().getDescriptionId().equals("item.protection_pixel.socks_boots")) return false;
                }
            }
        }
        return true;
    }

    private boolean ArmorCheck(Player player) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!(stack.getItem() instanceof ArmorItem armor)) return false;

            if (armor.getMaterial() != ArmorMaterials.NETHERITE) return false;

            switch (slot) {
                case HEAD -> {
                    if (!stack.getItem().getDescriptionId().equals("item.create.netherite_diving_helmet")) return false;
                }
                case CHEST -> {
                    if (!stack.getItem().getDescriptionId().equals("item.create.netherite_backtank")) return false;
                }
                case FEET -> {
                    if (!stack.getItem().getDescriptionId().equals("item.create.netherite_diving_boots")) return false;
                }
                case LEGS -> {}
            }
        }
        return true;
    }

    @Mod.EventBusSubscriber(modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents
    {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {}

        @SubscribeEvent
        public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("story_nether_air", NetherAirOverlay.INSTANCE);
        }
    }
}