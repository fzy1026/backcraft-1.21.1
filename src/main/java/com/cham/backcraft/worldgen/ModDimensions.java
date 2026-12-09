package com.cham.backcraft.worldgen;

import com.cham.backcraft.Backcraft;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;

import java.util.OptionalLong;

public class ModDimensions {
        private static ResourceLocation id(String path) {
            return ResourceLocation.fromNamespaceAndPath(Backcraft.MODID,path);
        }

        public static final ResourceKey<DimensionType> LEVEL_O_TYPE =
                ResourceKey.create(Registries.DIMENSION_TYPE,id("level_0"));
        public static final ResourceKey<LevelStem> LEVEL_0 =
                ResourceKey.create(Registries.LEVEL_STEM,id("level_0"));

        public static void bootstrapTypes(BootstrapContext<DimensionType> context) {
            context.register(LEVEL_O_TYPE,new DimensionType(
                    OptionalLong.empty(),
                    false,
                    true,
                    false,
                    false,
                    1.0,
                    true,
                    false,
                    0,
                    64,
                    64,
                    BlockTags.INFINIBURN_OVERWORLD,
                    BuiltinDimensionTypes.OVERWORLD_EFFECTS,
                    0.2f,
                    new DimensionType.MonsterSettings(
                            false,
                            false,
                            ConstantInt.of(0),
                            0
                    )
            ));
        }

        public static void bootstrapStems(BootstrapContext<LevelStem> context) {
            HolderGetter<DimensionType> types = context.lookup(Registries.DIMENSION_TYPE);
            HolderGetter<Biome> biomes = context.lookup(Registries.BIOME);

            context.register(LEVEL_0,new LevelStem(
                    types.getOrThrow(LEVEL_O_TYPE),
                    new Level0ChunkGenerator(
                            new FixedBiomeSource(biomes.getOrThrow(ModBiomes.LEVEL_0))
                    )
            ));
        }
}
