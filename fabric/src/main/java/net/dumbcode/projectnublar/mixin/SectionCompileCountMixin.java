package net.dumbcode.projectnublar.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.dumbcode.projectnublar.clientgametest.CompileCount;
import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Counts for {@link CompileCount} how often the game builds a chunk section for drawing, while the
 * night scene of the client GameTests asks for it. In play it changes nothing.
 */
@Mixin(SectionCompiler.class)
abstract class SectionCompileCountMixin {
    /**
     * Whether a build counts is decided once, at its start, so the count of running ones fits. When
     * the method has changed after an update, the game starts without the counter, and the scene
     * that needs it fails.
     */
    @WrapMethod(
            method =
                    "compile(Lnet/minecraft/core/SectionPos;"
                            + "Lnet/minecraft/client/renderer/chunk/RenderSectionRegion;"
                            + "Lcom/mojang/blaze3d/vertex/VertexSorting;"
                            + "Lnet/minecraft/client/renderer/SectionBufferBuilderPack;)"
                            + "Lnet/minecraft/client/renderer/chunk/SectionCompiler$Results;",
            require = 0)
    private SectionCompiler.Results projectnublar$countCompile(
            SectionPos sectionPos,
            RenderSectionRegion region,
            VertexSorting vertexSorting,
            SectionBufferBuilderPack builders,
            Operation<SectionCompiler.Results> compile) {
        if (!CompileCount.on) {
            return compile.call(sectionPos, region, vertexSorting, builders);
        }
        CompileCount.running.incrementAndGet();
        try {
            return compile.call(sectionPos, region, vertexSorting, builders);
        } finally {
            CompileCount.done.incrementAndGet();
            CompileCount.running.decrementAndGet();
        }
    }
}
