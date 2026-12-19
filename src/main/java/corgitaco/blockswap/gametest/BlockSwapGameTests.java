/*
 * Copyright (c) 2026 CorgiTaco
 *
 * This file is part of Block Swap, licensed under the GNU Lesser General Public License v3.0 (LGPL-3.0).
 * You should have received a copy of the LGPL-3.0 along with this program.
 * If not, see <https://www.gnu.org/licenses/lgpl-3.0.html>.
 */

package corgitaco.blockswap.gametest;

import corgitaco.blockswap.BlockSwap;
import corgitaco.blockswap.config.BlockSwapConfig;
import corgitaco.blockswap.swapper.Swapper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.BlockBasedTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.function.Consumer;

public class BlockSwapGameTests {

    public static void registerTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> env = event.registerEnvironment(
                Identifier.fromNamespaceAndPath(BlockSwap.MOD_ID, "default"),
                new TestEnvironmentDefinition.AllOf(List.of())
        );
        Holder<TestEnvironmentDefinition<?>> pistonEnv = event.registerEnvironment(
                Identifier.fromNamespaceAndPath(BlockSwap.MOD_ID, "piston"),
                new TestEnvironmentDefinition.AllOf(List.of())
        );

        Identifier emptyStructure = Identifier.fromNamespaceAndPath(BlockSwap.MOD_ID, "empty");

        register(event, env, "test_live_placement_granite_to_diorite", emptyStructure, BlockSwapGameTests::testLivePlacementGraniteToDiorite);
        register(event, env, "test_axis_property_remapping", emptyStructure, BlockSwapGameTests::testAxisPropertyRemapping);
        register(event, env, "test_stairs_property_remapping", emptyStructure, BlockSwapGameTests::testStairsPropertyRemapping);
        register(event, env, "test_waterlogged_property_remapping", emptyStructure, BlockSwapGameTests::testWaterloggedPropertyRemapping);
        register(event, env, "test_explicit_state_swapper", emptyStructure, BlockSwapGameTests::testExplicitStateSwapper);
        register(event, env, "test_unmapped_block_remains_unchanged", emptyStructure, BlockSwapGameTests::testUnmappedBlockRemainsUnchanged);
        register(event, env, "test_empty_config_changes_nothing", emptyStructure, BlockSwapGameTests::testEmptyConfigChangesNothing);
        register(event, env, "test_config_reload", emptyStructure, BlockSwapGameTests::testConfigReload);

        register(event, env, "test_option_true_live_placement_granite_not_swapped", emptyStructure, BlockSwapGameTests::testOptionTrueLivePlacementGraniteNotSwapped);
        register(event, env, "test_player_place_at_granite_not_swapped", emptyStructure, BlockSwapGameTests::testPlayerPlaceAtGraniteNotSwapped);
        register(event, env, "test_option_true_live_placement_axis_not_swapped", emptyStructure, BlockSwapGameTests::testOptionTrueLivePlacementAxisNotSwapped);
        register(event, env, "test_option_true_live_placement_stairs_not_swapped", emptyStructure, BlockSwapGameTests::testOptionTrueLivePlacementStairsNotSwapped);
        register(event, env, "test_option_true_dynamic_toggle_between_world_loads", emptyStructure, BlockSwapGameTests::testOptionTrueDynamicToggleBetweenWorldLoads);
        register(event, env, "test_world_gen_chunk_section_swapping_when_natural_only_is_true", emptyStructure, BlockSwapGameTests::testWorldGenChunkSectionSwappingWhenNaturalOnlyIsTrue);
        register(event, pistonEnv, "test_option_true_piston_pushing_block", emptyStructure, BlockSwapGameTests::testOptionTruePistonPushingBlock);

        register(event, env, "test_tag_swapper_ore_replacement", emptyStructure, BlockSwapGameTests::testTagSwapperOreReplacement);
        register(event, env, "test_tag_swapper_with_only_natural_gen_player_placement", emptyStructure, BlockSwapGameTests::testTagSwapperWithOnlyNaturalGenPlayerPlacement);

        register(event, env, "test_dimension_condition_in_game_test", emptyStructure, BlockSwapGameTests::testDimensionConditionInGameTest);
        register(event, env, "test_block_swap_reload_command", emptyStructure, BlockSwapGameTests::testBlockSwapReloadCommand);
    }

    public static class BlockSwapTestInstance extends BlockBasedTestInstance {
        private final Consumer<GameTestHelper> testFunc;

        public BlockSwapTestInstance(TestData<Holder<TestEnvironmentDefinition<?>>> testData, Consumer<GameTestHelper> testFunc) {
            super(testData);
            this.testFunc = testFunc;
        }

        @Override
        public void run(GameTestHelper helper) {
            this.testFunc.accept(helper);
        }
    }

    private static void register(RegisterGameTestsEvent event, Holder<TestEnvironmentDefinition<?>> env, String name, Identifier structure, Consumer<GameTestHelper> testFunc) {
        Identifier testId = Identifier.fromNamespaceAndPath(BlockSwap.MOD_ID, name);
        TestData<Holder<TestEnvironmentDefinition<?>>> testData = new TestData<>(env, structure, 100, 0, true);
        event.registerTest(testId, new BlockSwapTestInstance(testData, testFunc));
    }

    private static void setupTestConfig() {
        IdentityHashMap<Block, Block> blockMap = new IdentityHashMap<>();
        blockMap.put(Blocks.GRANITE, Blocks.DIORITE);
        blockMap.put(Blocks.OAK_LOG, Blocks.BIRCH_LOG);
        blockMap.put(Blocks.OAK_STAIRS, Blocks.BIRCH_STAIRS);
        blockMap.put(Blocks.OAK_SLAB, Blocks.BIRCH_SLAB);

        IdentityHashMap<BlockState, BlockState> stateMap = new IdentityHashMap<>();
        stateMap.put(Blocks.GOLD_BLOCK.defaultBlockState(), Blocks.EMERALD_BLOCK.defaultBlockState());

        BlockSwapConfig.getConfig(new BlockSwapConfig(blockMap, stateMap, false, false));
    }

    public static void testLivePlacementGraniteToDiorite(GameTestHelper helper) {
        setupTestConfig();
        BlockPos pos = new BlockPos(1, 1, 1);

        helper.setBlock(pos, Blocks.GRANITE);

        helper.assertBlockPresent(Blocks.DIORITE, pos);
        helper.succeed();
    }

    public static void testAxisPropertyRemapping(GameTestHelper helper) {
        setupTestConfig();
        BlockPos pos = new BlockPos(1, 1, 1);

        BlockState oakLogZ = Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        helper.setBlock(pos, oakLogZ);

        BlockState result = helper.getBlockState(pos);
        if (!result.is(Blocks.BIRCH_LOG)) {
            helper.fail("Expected birch_log but got " + result.getBlock(), pos);
        }
        if (result.getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Z) {
            helper.fail("Expected axis Z on birch_log but got " + result.getValue(RotatedPillarBlock.AXIS), pos);
        }

        helper.succeed();
    }

    public static void testStairsPropertyRemapping(GameTestHelper helper) {
        setupTestConfig();
        BlockPos pos = new BlockPos(1, 1, 1);

        BlockState oakStairs = Blocks.OAK_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, Direction.SOUTH)
                .setValue(StairBlock.HALF, Half.TOP)
                .setValue(StairBlock.SHAPE, StairsShape.INNER_LEFT);

        helper.setBlock(pos, oakStairs);

        BlockState result = helper.getBlockState(pos);
        if (!result.is(Blocks.BIRCH_STAIRS)) {
            helper.fail("Expected birch_stairs but got " + result.getBlock(), pos);
        }
        if (result.getValue(StairBlock.FACING) != Direction.SOUTH) {
            helper.fail("Expected facing SOUTH but got " + result.getValue(StairBlock.FACING), pos);
        }
        if (result.getValue(StairBlock.HALF) != Half.TOP) {
            helper.fail("Expected half TOP but got " + result.getValue(StairBlock.HALF), pos);
        }
        if (result.getValue(StairBlock.SHAPE) != StairsShape.INNER_LEFT) {
            helper.fail("Expected shape INNER_LEFT but got " + result.getValue(StairBlock.SHAPE), pos);
        }

        helper.succeed();
    }

    public static void testWaterloggedPropertyRemapping(GameTestHelper helper) {
        setupTestConfig();
        BlockPos pos = new BlockPos(1, 1, 1);

        BlockState oakSlab = Blocks.OAK_SLAB.defaultBlockState()
                .setValue(SlabBlock.WATERLOGGED, true)
                .setValue(SlabBlock.TYPE, SlabType.BOTTOM);

        helper.setBlock(pos, oakSlab);

        BlockState result = helper.getBlockState(pos);
        if (!result.is(Blocks.BIRCH_SLAB)) {
            helper.fail("Expected birch_slab but got " + result.getBlock(), pos);
        }
        if (!result.getValue(SlabBlock.WATERLOGGED)) {
            helper.fail("Expected waterlogged=true on birch_slab", pos);
        }
        if (result.getValue(SlabBlock.TYPE) != SlabType.BOTTOM) {
            helper.fail("Expected type BOTTOM on birch_slab but got " + result.getValue(SlabBlock.TYPE), pos);
        }

        helper.succeed();
    }

    public static void testExplicitStateSwapper(GameTestHelper helper) {
        setupTestConfig();
        BlockPos pos = new BlockPos(1, 1, 1);

        helper.setBlock(pos, Blocks.GOLD_BLOCK);

        helper.assertBlockPresent(Blocks.EMERALD_BLOCK, pos);
        helper.succeed();
    }

    public static void testUnmappedBlockRemainsUnchanged(GameTestHelper helper) {
        setupTestConfig();
        BlockPos pos = new BlockPos(1, 1, 1);

        helper.setBlock(pos, Blocks.STONE);

        helper.assertBlockPresent(Blocks.STONE, pos);
        helper.succeed();
    }

    public static void testEmptyConfigChangesNothing(GameTestHelper helper) {
        BlockSwapConfig.getConfig(BlockSwapConfig.DEFAULT);
        BlockPos pos1 = new BlockPos(1, 1, 1);
        BlockPos pos2 = new BlockPos(1, 1, 2);

        helper.setBlock(pos1, Blocks.GRANITE);
        helper.assertBlockPresent(Blocks.GRANITE, pos1);

        helper.setBlock(pos2, Blocks.OAK_LOG);
        helper.assertBlockPresent(Blocks.OAK_LOG, pos2);

        helper.succeed();
    }

    public static void testConfigReload(GameTestHelper helper) {
        IdentityHashMap<Block, Block> initialMap = new IdentityHashMap<>();
        initialMap.put(Blocks.GRANITE, Blocks.DIORITE);
        BlockSwapConfig.getConfig(new BlockSwapConfig(initialMap, new IdentityHashMap<>(), false, false));

        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, Blocks.GRANITE);
        helper.assertBlockPresent(Blocks.DIORITE, pos);

        IdentityHashMap<Block, Block> reloadedMap = new IdentityHashMap<>();
        reloadedMap.put(Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE);
        BlockSwapConfig.getConfig(new BlockSwapConfig(reloadedMap, new IdentityHashMap<>(), false, false));

        helper.setBlock(pos, Blocks.GRANITE);
        helper.assertBlockPresent(Blocks.GRANITE, pos);

        helper.setBlock(pos, Blocks.COBBLESTONE);
        helper.assertBlockPresent(Blocks.MOSSY_COBBLESTONE, pos);

        helper.succeed();
    }

    public static void testOptionTrueLivePlacementGraniteNotSwapped(GameTestHelper helper) {
        IdentityHashMap<Block, Block> blockMap = new IdentityHashMap<>();
        blockMap.put(Blocks.GRANITE, Blocks.DIORITE);
        BlockSwapConfig.getConfig(new BlockSwapConfig(blockMap, new IdentityHashMap<>(), false, false, true));

        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, Blocks.GRANITE);
        helper.assertBlockPresent(Blocks.GRANITE, pos);
        helper.succeed();
    }

    public static void testPlayerPlaceAtGraniteNotSwapped(GameTestHelper helper) {
        IdentityHashMap<Block, Block> blockMap = new IdentityHashMap<>();
        blockMap.put(Blocks.GRANITE, Blocks.DIORITE);
        BlockSwapConfig.getConfig(new BlockSwapConfig(blockMap, new IdentityHashMap<>(), false, false, true));

        BlockPos basePos = new BlockPos(1, 1, 1);
        BlockPos placePos = new BlockPos(1, 2, 1);
        helper.setBlock(basePos, Blocks.STONE);
        helper.setBlock(placePos, Blocks.AIR);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = new ItemStack(Items.GRANITE);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.placeAt(player, stack, basePos, Direction.UP);

        helper.assertBlockPresent(Blocks.GRANITE, placePos);
        helper.succeed();
    }

    public static void testOptionTrueLivePlacementAxisNotSwapped(GameTestHelper helper) {
        IdentityHashMap<Block, Block> blockMap = new IdentityHashMap<>();
        blockMap.put(Blocks.OAK_LOG, Blocks.BIRCH_LOG);
        BlockSwapConfig.getConfig(new BlockSwapConfig(blockMap, new IdentityHashMap<>(), false, false, true));

        BlockPos pos = new BlockPos(1, 1, 1);
        BlockState oakLogZ = Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        helper.setBlock(pos, oakLogZ);

        BlockState result = helper.getBlockState(pos);
        if (!result.is(Blocks.OAK_LOG)) {
            helper.fail("Expected oak_log to remain unswapped, but got " + result.getBlock(), pos);
        }
        if (result.getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Z) {
            helper.fail("Expected axis Z on unswapped oak_log, but got " + result.getValue(RotatedPillarBlock.AXIS), pos);
        }
        helper.succeed();
    }

    public static void testOptionTrueLivePlacementStairsNotSwapped(GameTestHelper helper) {
        IdentityHashMap<Block, Block> blockMap = new IdentityHashMap<>();
        blockMap.put(Blocks.OAK_STAIRS, Blocks.BIRCH_STAIRS);
        BlockSwapConfig.getConfig(new BlockSwapConfig(blockMap, new IdentityHashMap<>(), false, false, true));

        BlockPos pos = new BlockPos(1, 1, 1);
        BlockState oakStairs = Blocks.OAK_STAIRS.defaultBlockState()
                .setValue(StairBlock.FACING, Direction.SOUTH)
                .setValue(StairBlock.HALF, Half.TOP)
                .setValue(StairBlock.SHAPE, StairsShape.INNER_LEFT);
        helper.setBlock(pos, oakStairs);

        BlockState result = helper.getBlockState(pos);
        if (!result.is(Blocks.OAK_STAIRS)) {
            helper.fail("Expected oak_stairs to remain unswapped, but got " + result.getBlock(), pos);
        }
        if (result.getValue(StairBlock.FACING) != Direction.SOUTH) {
            helper.fail("Expected facing SOUTH on oak_stairs", pos);
        }
        if (result.getValue(StairBlock.HALF) != Half.TOP) {
            helper.fail("Expected half TOP on oak_stairs", pos);
        }
        if (result.getValue(StairBlock.SHAPE) != StairsShape.INNER_LEFT) {
            helper.fail("Expected shape INNER_LEFT on oak_stairs", pos);
        }
        helper.succeed();
    }

    public static void testOptionTrueDynamicToggleBetweenWorldLoads(GameTestHelper helper) {
        IdentityHashMap<Block, Block> blockMap = new IdentityHashMap<>();
        blockMap.put(Blocks.GRANITE, Blocks.DIORITE);
        BlockPos pos = new BlockPos(1, 1, 1);

        BlockSwapConfig.getConfig(new BlockSwapConfig(blockMap, new IdentityHashMap<>(), false, false, false));
        helper.setBlock(pos, Blocks.GRANITE);
        helper.assertBlockPresent(Blocks.DIORITE, pos);

        BlockSwapConfig.getConfig(new BlockSwapConfig(blockMap, new IdentityHashMap<>(), false, false, true));
        helper.setBlock(pos, Blocks.GRANITE);
        helper.assertBlockPresent(Blocks.GRANITE, pos);

        BlockSwapConfig.getConfig(new BlockSwapConfig(blockMap, new IdentityHashMap<>(), false, false, false));
        helper.setBlock(pos, Blocks.GRANITE);
        helper.assertBlockPresent(Blocks.DIORITE, pos);

        helper.succeed();
    }

    public static void testWorldGenChunkSectionSwappingWhenNaturalOnlyIsTrue(GameTestHelper helper) {
        IdentityHashMap<Block, Block> blockMap = new IdentityHashMap<>();
        blockMap.put(Blocks.GRANITE, Blocks.DIORITE);
        BlockSwapConfig.getConfig(new BlockSwapConfig(blockMap, new IdentityHashMap<>(), false, false, true));

        BlockPos absolutePos = helper.absolutePos(new BlockPos(1, 1, 1));
        LevelChunk chunk = helper.getLevel().getChunkAt(absolutePos);
        int sectionIndex = chunk.getSectionIndex(absolutePos.getY());
        LevelChunkSection section = chunk.getSection(sectionIndex);

        int localX = absolutePos.getX() & 15;
        int localY = absolutePos.getY() & 15;
        int localZ = absolutePos.getZ() & 15;

        Swapper.resetLivePlacement();

        section.setBlockState(localX, localY, localZ, Blocks.GRANITE.defaultBlockState(), false);
        BlockState placedState = section.getBlockState(localX, localY, localZ);

        if (!placedState.is(Blocks.DIORITE)) {
            helper.fail("Expected direct chunk section placement to be swapped to diorite during worldgen context, but got " + placedState.getBlock(), new BlockPos(1, 1, 1));
        }

        helper.succeed();
    }

    public static void testOptionTruePistonPushingBlock(GameTestHelper helper) {
        IdentityHashMap<Block, Block> blockMap = new IdentityHashMap<>();
        blockMap.put(Blocks.GRANITE, Blocks.DIORITE);
        BlockSwapConfig.getConfig(new BlockSwapConfig(blockMap, new IdentityHashMap<>(), false, false, true));

        BlockPos pistonPos = new BlockPos(1, 1, 1);
        BlockPos granitePos = new BlockPos(2, 1, 1);
        BlockPos destinationPos = new BlockPos(3, 1, 1);

        helper.setBlock(destinationPos, Blocks.AIR);
        helper.setBlock(granitePos, Blocks.GRANITE);
        helper.setBlock(pistonPos, Blocks.PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING, Direction.EAST));

        BlockPos redstonePos = new BlockPos(1, 2, 1);
        helper.setBlock(redstonePos, Blocks.REDSTONE_BLOCK);

        helper.runAtTickTime(15, () -> {
            BlockState pushedBlock = helper.getBlockState(destinationPos);
            if (!pushedBlock.is(Blocks.GRANITE)) {
                helper.fail("Expected granite moved by piston to remain granite, but was " + pushedBlock.getBlock(), destinationPos);
            }
            helper.succeed();
        });
    }

    public static void testTagSwapperOreReplacement(GameTestHelper helper) {
        String json = """
                {
                    "swapper": {
                        "#c:ores": "minecraft:infested_cobblestone"
                    },
                    "onlySwapNaturalGeneration": false
                }
                """;
        BlockSwapConfig config = BlockSwapConfig.parseJsonString(json).resolveTags();
        BlockSwapConfig.getConfig(config);

        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, Blocks.COAL_ORE);
        helper.assertBlockPresent(Blocks.INFESTED_COBBLESTONE, pos);

        helper.setBlock(pos, Blocks.DIAMOND_ORE);
        helper.assertBlockPresent(Blocks.INFESTED_COBBLESTONE, pos);

        helper.succeed();
    }

    public static void testTagSwapperWithOnlyNaturalGenPlayerPlacement(GameTestHelper helper) {
        String json = """
                {
                    "swapper": {
                        "#c:ores": "minecraft:infested_cobblestone"
                    },
                    "onlySwapNaturalGeneration": true
                }
                """;
        BlockSwapConfig config = BlockSwapConfig.parseJsonString(json).resolveTags();
        BlockSwapConfig.getConfig(config);

        BlockPos basePos = new BlockPos(1, 1, 1);
        BlockPos placePos = new BlockPos(1, 2, 1);
        helper.setBlock(basePos, Blocks.STONE);
        helper.setBlock(placePos, Blocks.AIR);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = new ItemStack(Items.DIAMOND_ORE);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        helper.placeAt(player, stack, basePos, Direction.UP);

        helper.assertBlockPresent(Blocks.DIAMOND_ORE, placePos);
        helper.succeed();
    }

    public static void testDimensionConditionInGameTest(GameTestHelper helper) {
        String json = """
                {
                    "swapper": {
                        "minecraft:granite": {
                            "replaceWith": "minecraft:diorite",
                            "dimension": "minecraft:overworld"
                        },
                        "minecraft:andesite": {
                            "replaceWith": "minecraft:sponge",
                            "dimension": "minecraft:the_nether"
                        }
                    },
                    "onlySwapNaturalGeneration": false
                }
                """;
        BlockSwapConfig config = BlockSwapConfig.parseJsonString(json).resolveTags();
        BlockSwapConfig.setPlacementConfig(config);
        BlockSwapConfig.setWorldGenConfig(config);

        BlockPos pos1 = new BlockPos(1, 1, 1);
        BlockPos pos2 = new BlockPos(1, 2, 1);

        helper.setBlock(pos1, Blocks.GRANITE);
        helper.assertBlockPresent(Blocks.DIORITE, pos1);

        helper.setBlock(pos2, Blocks.ANDESITE);
        helper.assertBlockPresent(Blocks.ANDESITE, pos2);

        helper.succeed();
    }

    public static void testBlockSwapReloadCommand(GameTestHelper helper) {
        Path configFile = BlockSwap.CONFIG_PATH.resolve("block_swap.json5");
        try {
            Files.createDirectories(configFile.getParent());

            String initialJson = """
                    {
                        "swapper": {
                            "minecraft:granite": "minecraft:diorite"
                        },
                        "onlySwapNaturalGeneration": false
                    }
                    """;
            Files.writeString(configFile, initialJson);

            BlockSwapConfig initial = BlockSwapConfig.loadFromFile(configFile).resolveTags();
            BlockSwapConfig.setWorldGenConfig(initial);
            BlockSwapConfig.setPlacementConfig(initial);

            BlockPos pos = new BlockPos(1, 1, 1);
            helper.setBlock(pos, Blocks.GRANITE);
            helper.assertBlockPresent(Blocks.DIORITE, pos);

            String updatedJson = """
                    {
                        "swapper": {
                            "minecraft:granite": "minecraft:emerald_block"
                        },
                        "onlySwapNaturalGeneration": false
                    }
                    """;
            Files.writeString(configFile, updatedJson);

            helper.getLevel().getServer().getCommands().performPrefixedCommand(
                    helper.getLevel().getServer().createCommandSourceStack(),
                    "blockswap reload"
            );

            Identifier overworld = helper.getLevel().dimension().identifier();
            if (BlockSwapConfig.getWorldGenConfig().getTargetBlock(Blocks.GRANITE, overworld) != Blocks.DIORITE) {
                helper.fail("Expected worldGenConfig granite target to remain diorite, but was "
                        + BlockSwapConfig.getWorldGenConfig().getTargetBlock(Blocks.GRANITE, overworld));
            }

            helper.setBlock(pos, Blocks.AIR);
            helper.setBlock(pos, Blocks.GRANITE);
            helper.assertBlockPresent(Blocks.EMERALD_BLOCK, pos);

            helper.succeed();
        } catch (Exception e) {
            helper.fail("Exception during reload command gametest: " + e.getMessage());
        }
    }
}
