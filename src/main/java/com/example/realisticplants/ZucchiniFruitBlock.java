package com.realisticplants;

import java.util.concurrent.ThreadLocalRandom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A mature zucchini fruit occupying the farmland block beside its bush. */
public class ZucchiniFruitBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = Block.box(2, 0, 4, 14, 7, 12);

    public ZucchiniFruitBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos bushPos = pos.relative(state.getValue(FACING));
        return level.getBlockState(pos.below()).is(Blocks.FARMLAND)
                && level.getBlockState(bushPos).is(ModBlocks.ZUCCHINI_PLANT.get());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
            Player player, BlockHitResult hitResult) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        // The player harvests the fruit block itself; the bush is left in place.
        BlockPos bushPos = pos.relative(state.getValue(FACING));
        BlockEntity blockEntity = level.getBlockEntity(bushPos);
        int amount = 1;

        if (blockEntity instanceof NewCropPlantBlockEntity plant) {
            PlantData data = plant.getPlantData();
            int harvestAmount = PlantHarvest.getHarvestAmount(data);
            if (harvestAmount > 0 && PlantHarvest.harvest(data)) {
                amount = harvestAmount;
                plant.setChanged();

                int condition = Math.min(data.getHealth(), data.getMoisture());
                int seedChance = condition >= 75 ? 50 : condition >= 45 ? 30 : 10;
                if (ThreadLocalRandom.current().nextInt(100) < seedChance) {
                    giveItem(player, new ItemStack(ModItems.ZUCCHINI_SEEDS.get()));
                }

                PlantHarvest.RareHarvest rareHarvest = PlantHarvest.rollRareHarvest();
                if (rareHarvest == PlantHarvest.RareHarvest.GOLDEN) {
                    giveItem(player, new ItemStack(ModItems.GOLDEN_VEGETABLE.get()));
                } else if (rareHarvest == PlantHarvest.RareHarvest.MEGA) {
                    giveItem(player, new ItemStack(ModItems.MEGA_VEGETABLE.get()));
                }
                RareHarvestEffects.play(level, player, pos, rareHarvest);
            }
        }

        level.removeBlock(pos, false);
        giveItem(player, new ItemStack(ModItems.ZUCCHINI.get(), amount));
        return InteractionResult.SUCCESS;
    }

    private static void giveItem(Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false, Prediction.SERVER_ONLY);
        }
    }
}
