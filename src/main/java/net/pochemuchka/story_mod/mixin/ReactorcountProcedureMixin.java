package net.pochemuchka.story_mod.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.mcreator.protectionpixel.procedures.ReactorcountProcedure", remap = false)
public class ReactorcountProcedureMixin {

    @Inject(
            method = "execute(Lnet/minecraft/world/level/LevelAccessor;DDDLnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("HEAD"),
            remap = false
    )
    private static void accelerateReactorInNether(LevelAccessor world, double x, double y, double z,
                                                  Entity entity, ItemStack itemstack, CallbackInfo ci) {
        if (world.isClientSide() || entity == null || !(entity instanceof Player player)) {
            return;
        }

        String dim = player.level().dimension().location().toString();
        if (!dim.equals("minecraft:the_nether") && !dim.equals("callfromthedepth_:depth")) {
            return;
        }

        CompoundTag tag = itemstack.getOrCreateTag();
        double count = tag.getDouble("count");
        tag.putDouble("count", count + 1.0D);
    }
}