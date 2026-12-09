package com.cham.backcraft.worldgen;

import com.cham.backcraft.Backcraft;
import com.cham.backcraft.entity.ModEntityRegister;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.MobSpawnSettings;

public class ModBiomes {
    private static ResourceKey<Biome> key(String path)
    {
        return ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(Backcraft.MODID,path));
    }

    public static final ResourceKey<Biome> LEVEL_0 = key("level_0");

    public static void bootstrap(BootstrapContext<Biome> context)
    {
        context.register(LEVEL_0,
                new Biome.BiomeBuilder()
                        .hasPrecipitation(false)
                        .temperature(0.0F)
                        .downfall(0.0F)
                        .specialEffects(new BiomeSpecialEffects.Builder()
                                .fogColor(0xfecf76)
                                .waterColor(0x6f96fb)
                                .waterFogColor(0x845601)
                                .skyColor(0x842500)
                                .build()
                        )
                        .mobSpawnSettings(new MobSpawnSettings.Builder()
                                .addSpawn(MobCategory.MONSTER,new MobSpawnSettings.SpawnerData(ModEntityRegister.SMILER.get(),100,1,1))
                                .build()
                        )
                        .generationSettings(BiomeGenerationSettings.EMPTY)
                        .build()
                );
    }
}
