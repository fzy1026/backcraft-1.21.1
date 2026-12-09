package com.cham.backcraft.worldgen;

import com.cham.backcraft.Backcraft;
import com.cham.backcraft.block.ModBlocks;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

public class Level0ChunkGenerator extends ChunkGenerator {
    public static final MapCodec<Level0ChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(ChunkGenerator::getBiomeSource)
    ).apply(instance, Level0ChunkGenerator::new));
    private static final int BEDROCK_Y = 0;          // 基岩高度
    private static final int FLOOR_Y = 1; //地板高度
    private static final int CEILING_Y = 8;        // 天花板高度 → 头顶净空 3 格
    private static final int MIN_Y = 0;
    private static final int HEIGHT = 64;          // 必须和 dimension_type 的 height 一致
    final int    ROAD_WIDTH    = 2;     // ★ 道路宽度：走廊与墙的最小单位（超格边长），1=细迷宫 2=中等 3=宽阔
    final double OPEN_RATIO    = 0.70;  // ★ 空地占比/种子密度（0~1），对应旧版 BASE_CHANCE
    final double CONNECT_BIAS  = 0.60;  // 连通生长阈值（0~1），对应旧版 IMPROVED_CHANCE
    final int    GROW_PASSES   = 4;     // 生长迭代次数（>=0），越大越连通、死路越少
    final int    STRUCT_SCALE  = 5;     // 片区边长（单位：超格），越大厚墙区/大空地越大
    final double DENSITY_SWING = 0.25;  // 片区密度起伏（0~1），越大厚墙与大空地越明显
    final double EDGE_JITTER   = 0.1;   // 边缘抖动（0~1），越大斜墙/无口密室越多（0=规整迷宫）
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState YELLOW_WALL = ModBlocks.YELLOW_WALL.get().defaultBlockState();
    private static final BlockState BEDROCK = Blocks.BEDROCK.defaultBlockState();
    private static final BlockState YELLOW_CARPET = Blocks.YELLOW_CARPET.defaultBlockState();

    public Level0ChunkGenerator(BiomeSource biomeSource) {
        super(biomeSource, biome -> BiomeGenerationSettings.EMPTY);
    }

    private static PositionalRandomFactory level0Random(RandomState randomState){
        return randomState.getOrCreateRandomFactory(
                ResourceLocation.fromNamespaceAndPath(Backcraft.MODID,"level_0")
        );
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState randomState, StructureManager structureManager, ChunkAccess chunkAccess) {
        Heightmap floorMap = chunkAccess.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap surfaceMap = chunkAccess.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        PositionalRandomFactory factory = level0Random(randomState);
        ChunkPos chunkPos = chunkAccess.getPos();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean[][] corridors = new boolean[16][16];
        final int W = Math.max(1, ROAD_WIDTH);
        final int S = Math.max(1, STRUCT_SCALE);
        final int P = Math.max(0, GROW_PASSES);

// 1) 世界对齐超格范围，四周外扩 P 圈（保证边界与相邻单元无缝）
        final int cxMin = Math.floorDiv(chunkPos.getMinBlockX(), W) - P;
        final int czMin = Math.floorDiv(chunkPos.getMinBlockZ(), W) - P;
        final int cxMax = Math.floorDiv(chunkPos.getMinBlockX() + 15, W) + P;
        final int czMax = Math.floorDiv(chunkPos.getMinBlockZ() + 15, W) + P;
        final int nx = cxMax - cxMin + 1;
        final int nz = czMax - czMin + 1;

// 2) 超格确定性随机值 + 片区密度（世界坐标为键）
        double[][] rnd  = new double[nx][nz];
        double[][] dens = new double[nx][nz];
        for (int i = 0; i < nx; i++) {
            for (int j = 0; j < nz; j++) {
                rnd[i][j] = factory.at((cxMin + i) * W, 0, (czMin + j) * W).nextDouble();
                int rx = Math.floorDiv(cxMin + i, S);
                int rz = Math.floorDiv(czMin + j, S);
                double dv = factory.at(rx * W * S + 16, 0, rz * W * S + 16).nextDouble();
                dens[i][j] = 1.0 - DENSITY_SWING + 2.0 * DENSITY_SWING * dv;
            }
        }

// 3) 第 0 轮：种子（初始空地）
        boolean[][] open = new boolean[nx][nz];
        for (int i = 0; i < nx; i++)
            for (int j = 0; j < nz; j++)
                open[i][j] = rnd[i][j] < OPEN_RATIO * dens[i][j];

// 4) 生长迭代（8 邻域、双缓冲同步，允许斜向蜿蜒；每轮向外长 1 格）
        for (int p = 0; p < P; p++) {
            boolean[][] next = new boolean[nx][nz];
            for (int i = 0; i < nx; i++) {
                for (int j = 0; j < nz; j++) {
                    boolean near = false;
                    for (int di = -1; di <= 1 && !near; di++)
                        for (int dj = -1; dj <= 1 && !near; dj++) {
                            if (di == 0 && dj == 0) continue;
                            int ii = i + di, jj = j + dj;
                            if (ii >= 0 && ii < nx && jj >= 0 && jj < nz) near = open[ii][jj];
                        }
                    next[i][j] = open[i][j] || (near && rnd[i][j] < CONNECT_BIAS);
                }
            }
            open = next;
        }

// 5) 写回 16x16 结果（含可选边缘抖动）
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int wx = lx + chunkPos.getMinBlockX();
                int wz = lz + chunkPos.getMinBlockZ();
                boolean v = open[Math.floorDiv(wx, W) - cxMin][Math.floorDiv(wz, W) - czMin];
                if (EDGE_JITTER > 0.0 && factory.at(wx, 0, wz).nextDouble() < EDGE_JITTER) v = !v;
                corridors[lx][lz] = v;
            }
        }

        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                //boolean corridor = isCorridor(lx + chunkPos.getMinBlockX(), lz + chunkPos.getMinBlockZ());

                for (int y = BEDROCK_Y; y <= CEILING_Y; y++) {
                    BlockState state = Blocks.AIR.defaultBlockState();

                    if(corridors[lx][lz]) {
                        if (y == BEDROCK_Y) {
                            state = BEDROCK;
                        } else if (y == FLOOR_Y || y == CEILING_Y) {
                            state = YELLOW_WALL;
                        } else if (y == FLOOR_Y + 1) {
                            state = YELLOW_CARPET;
                        } else {

                        }
                    }
                    else {
                        if(y == BEDROCK_Y) {
                            state = BEDROCK;
                        }
                        else if(y >= FLOOR_Y && y <= CEILING_Y) {
                            state = YELLOW_WALL;
                        }
                        else
                        {

                        }
                    }


                    if (!state.isAir()) {
                        chunkAccess.setBlockState(pos.set(lx, y, lz), state, false);
                        floorMap.update(lx, y, lz, state);
                        surfaceMap.update(lx, y, lz, state);
                    }
                }
            }
        }
        return CompletableFuture.completedFuture(chunkAccess);
    }

    @Override
    public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> structureSetLookup, RandomState randomState, long seed) {
        return ChunkGeneratorStructureState.createForFlat(randomState, seed, this.biomeSource, Stream.empty());
    }

    @Override
    public void buildSurface(WorldGenRegion worldGenRegion, StructureManager structureManager, RandomState randomState, ChunkAccess chunkAccess) {

    }

    @Override
    public void applyCarvers(WorldGenRegion worldGenRegion, long l, RandomState randomState, BiomeManager biomeManager, StructureManager structureManager, ChunkAccess chunkAccess, GenerationStep.Carving carving) {

    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion worldGenRegion) {

    }

    @Override
    public int getBaseHeight(int i, int i1, Heightmap.Types types, LevelHeightAccessor levelHeightAccessor, RandomState randomState) {
        return CEILING_Y + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int i, int i1, LevelHeightAccessor levelHeightAccessor, RandomState randomState) {
        BlockState[] states = new BlockState[levelHeightAccessor.getHeight()];
        Arrays.fill(states, Blocks.AIR.defaultBlockState());
        if (states.length > BEDROCK_Y) {
            states[BEDROCK_Y] = Blocks.BEDROCK.defaultBlockState();
        }
        if(states.length > FLOOR_Y) {
            states[FLOOR_Y] = ModBlocks.YELLOW_WALL.get().defaultBlockState();
        }
        if (states.length > CEILING_Y) {
            states[CEILING_Y] = ModBlocks.YELLOW_WALL.get().defaultBlockState();
        }
        return new NoiseColumn(levelHeightAccessor.getMinBuildHeight(), states);
    }

    @Override
    public int getGenDepth() {
        return HEIGHT;
    }

    @Override
    public int getMinY() {
        return MIN_Y;
    }

    @Override
    public int getSeaLevel() {
        return FLOOR_Y;
    }

    @Override
    public void addDebugScreenInfo(List<String> list, RandomState randomState, BlockPos blockPos) {

    }
}
