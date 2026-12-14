package com.benji.oasiso.client.renderer;

import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

import java.util.LinkedHashMap;
import java.util.Map;

final class WeaponRenderBuffers {
    private WeaponRenderBuffers() {}

    static MultiBufferSource.BufferSource create(int size) {
        Map<RenderType, BufferBuilder> fixed = new LinkedHashMap<>();
        fixed.put(RenderType.glintDirect(), new BufferBuilder(size));
        fixed.put(RenderType.entityGlintDirect(), new BufferBuilder(size));
        return MultiBufferSource.immediateWithBuffers(fixed, new BufferBuilder(size));
    }
}
