package io.github.roman16.backcountry.client;

import io.github.roman16.backcountry.weather.SnowFilledEntity;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElement;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

public final class SnowFilledModel implements IDynamicBakedModel {
    private static final ResourceLocation SNOW = ResourceLocation.withDefaultNamespace("block/snow");
    private static final float PIXELS = 16;
    private static final FaceBakery BAKERY = new FaceBakery();
    private static final ChunkRenderTypeSet SOLID = ChunkRenderTypeSet.of(RenderType.solid());
    private final BakedModel snow;
    private final Map<BlockState, Map<Direction, List<BakedQuad>>> culled = new ConcurrentHashMap<>();
    private final Map<BlockState, List<BakedQuad>> inside = new ConcurrentHashMap<>();

    public SnowFilledModel(BakedModel snow) {
        this.snow = snow;
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand, ModelData data, @Nullable RenderType renderType) {
        BlockState covered = data.get(SnowFilledEntity.COVERED);
        if (covered == null || covered.isAir()) {
            return snow.getQuads(state, side, rand, ModelData.EMPTY, renderType);
        }
        List<BakedQuad> quads = new ArrayList<>();
        BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(covered);
        if (renderType == null || model.getRenderTypes(covered, rand, ModelData.EMPTY).contains(renderType)) {
            quads.addAll(model.getQuads(covered, side, rand, ModelData.EMPTY, renderType));
        }
        if (renderType == null || renderType == RenderType.solid()) {
            fill(covered);
            quads.addAll(side == null ? inside.get(covered) : culled.get(covered).getOrDefault(side, List.of()));
        }
        return quads;
    }

    private void fill(BlockState covered) {
        if (inside.containsKey(covered)) {
            return;
        }
        TextureAtlasSprite sprite = Minecraft.getInstance().getModelManager().getAtlas(InventoryMenu.BLOCK_ATLAS).getSprite(SNOW);
        Map<Direction, List<BakedQuad>> onFaces = new EnumMap<>(Direction.class);
        List<BakedQuad> within = new ArrayList<>();
        for (AABB box : Shapes.join(Shapes.block(), covered.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO), BooleanOp.ONLY_FIRST).toAabbs()) {
            Vector3f from = new Vector3f((float) box.minX * PIXELS, (float) box.minY * PIXELS, (float) box.minZ * PIXELS);
            Vector3f to = new Vector3f((float) box.maxX * PIXELS, (float) box.maxY * PIXELS, (float) box.maxZ * PIXELS);
            for (Direction direction : Direction.values()) {
                boolean outer = outer(box, direction);
                BlockElementFace face = new BlockElementFace(outer ? direction : null, -1, "#snow", new BlockFaceUV(null, 0));
                BlockElement element = new BlockElement(from, to, Map.of(direction, face), null, true);
                BakedQuad quad = BAKERY.bakeQuad(element.from, element.to, element.faces.get(direction), sprite, direction, BlockModelRotation.X0_Y0, null, true);
                if (outer) {
                    onFaces.computeIfAbsent(direction, key -> new ArrayList<>()).add(quad);
                } else {
                    within.add(quad);
                }
            }
        }
        culled.put(covered, onFaces);
        inside.put(covered, within);
    }

    private static boolean outer(AABB box, Direction direction) {
        double edge = direction.getAxisDirection() == Direction.AxisDirection.POSITIVE ? box.max(direction.getAxis()) : box.min(direction.getAxis());
        return edge == (direction.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0);
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
        BlockState covered = data.get(SnowFilledEntity.COVERED);
        if (covered == null || covered.isAir()) {
            return SOLID;
        }
        return ChunkRenderTypeSet.union(SOLID, Minecraft.getInstance().getBlockRenderer().getBlockModel(covered).getRenderTypes(covered, rand, ModelData.EMPTY));
    }

    @Override
    public boolean useAmbientOcclusion() {
        return true;
    }

    @Override
    public boolean isGui3d() {
        return true;
    }

    @Override
    public boolean usesBlockLight() {
        return true;
    }

    @Override
    public boolean isCustomRenderer() {
        return false;
    }

    @Override
    @SuppressWarnings("deprecation")
    public TextureAtlasSprite getParticleIcon() {
        return snow.getParticleIcon();
    }

    @Override
    public ItemOverrides getOverrides() {
        return ItemOverrides.EMPTY;
    }

    @Override
    @SuppressWarnings("deprecation")
    public ItemTransforms getTransforms() {
        return snow.getTransforms();
    }
}
