package com.realisticplants;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Zucchini foliage that produces a separate fruit block beside the bush. */
public class ZucchiniPlantBlock extends NewCropPlantBlock {
    public ZucchiniPlantBlock(Properties properties, String plantId,
            java.util.function.Supplier<? extends net.minecraft.world.item.Item> produceItem,
            java.util.function.Supplier<? extends net.minecraft.world.item.Item> seedsItem) {
        super(properties, plantId, produceItem, seedsItem);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hitResult) {
        return InteractionResult.PASS;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        BlockEntityTicker<T> parent = super.getTicker(level, state, type);
        if (parent == null) return null;
        return (world, pos, blockState, entity) -> {
            parent.tick(world, pos, blockState, entity);
            if (world.isClientSide() || !(entity instanceof NewCropPlantBlockEntity plant)) return;
            PlantData data = plant.getPlantData();
            if (!data.isHarvestReady()
                    || world.getBlockState(pos).getValue(AGE) < data.getDefinition().getMaxGrowthStage()) return;
            // One fruit per bush. A blocked fruit spot is retried on later ticks.
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockState nearby = world.getBlockState(pos.relative(direction));
                if (nearby.is(ModBlocks.ZUCCHINI_FRUIT.get())
                        && nearby.getValue(ZucchiniFruitBlock.FACING) == direction.getOpposite()) {
                    return;
                }
            }

            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos fruitPos = pos.relative(direction);
                if (!world.isEmptyBlock(fruitPos)) continue;
                BlockState fruit = ModBlocks.ZUCCHINI_FRUIT.get().defaultBlockState()
                        .setValue(ZucchiniFruitBlock.FACING, direction.getOpposite());
                if (fruit.canSurvive(world, fruitPos)) {
                    world.setBlock(fruitPos, fruit, 3);
                    break;
                }
            }
        };
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide()) {
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos fruitPos = pos.relative(direction);
                BlockState fruit = level.getBlockState(fruitPos);
                if (fruit.is(ModBlocks.ZUCCHINI_FRUIT.get())
                        && fruit.getValue(ZucchiniFruitBlock.FACING) == direction.getOpposite()) {
                    level.setBlock(fruitPos, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }
}
