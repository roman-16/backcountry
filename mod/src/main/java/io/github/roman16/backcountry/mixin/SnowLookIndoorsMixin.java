package io.github.roman16.backcountry.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.teamtea.eclipticseasons.client.core.ExtraModelManager;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ExtraModelManager.class, remap = false)
abstract class SnowLookIndoorsMixin {
    private static final int OPEN_SKY = 15;

    @ModifyReturnValue(method = "findModel", at = @At("RETURN"))
    private static BakedModel backcountry$bareBesideARoom(BakedModel snowy, BlockAndTintGetter getter, BlockPos pos, BlockState state) {
        if (snowy == null || state.is(BlockTags.LEAVES)) {
            return snowy;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos beside = pos.relative(side);
            if (!getter.getBlockState(beside).isSolidRender(getter, beside) && getter.getBrightness(LightLayer.SKY, beside) < OPEN_SKY) {
                return null;
            }
        }
        return snowy;
    }
}
