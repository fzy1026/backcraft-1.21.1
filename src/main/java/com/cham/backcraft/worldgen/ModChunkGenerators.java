package com.cham.backcraft.worldgen;

import com.cham.backcraft.Backcraft;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModChunkGenerators {
    public static final DeferredRegister<MapCodec<? extends ChunkGenerator>> CHUNK_GENERATORS =
            DeferredRegister.create(BuiltInRegistries.CHUNK_GENERATOR, Backcraft.MODID);

    public static void register(IEventBus bus) {
        CHUNK_GENERATORS.register("level_0",()->Level0ChunkGenerator.CODEC);
        CHUNK_GENERATORS.register(bus);
    }
}

