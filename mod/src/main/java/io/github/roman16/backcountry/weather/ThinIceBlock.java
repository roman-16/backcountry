package io.github.roman16.backcountry.weather;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

public final class ThinIceBlock extends IceBlock {
    public static final int THICKEST = 2;
    public static final IntegerProperty THICKNESS = IntegerProperty.create("thickness", 0, THICKEST);

    public ThinIceBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(THICKNESS, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(THICKNESS);
    }
}
