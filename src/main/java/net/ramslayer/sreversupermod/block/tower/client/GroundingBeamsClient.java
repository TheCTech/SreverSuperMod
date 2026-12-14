package net.ramslayer.sreversupermod.block.tower.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.ramslayer.sreversupermod.block.tower.power.GroundingPower;
import net.ramslayer.sreversupermod.block.tower.power.grounding.GroundingBeamPayload;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

// Draws the grounding beams like a guardian's: from the tower top to the flying player, getting brighter as it charges
public class GroundingBeamsClient {
    private static final Identifier BEAM_TEXTURE = Identifier.ofVanilla("textures/entity/guardian_beam.png");
    private static final RenderLayer LAYER = RenderLayer.getEntityCutoutNoCull(BEAM_TEXTURE);
    // A little longer than the server's update interval so the beam doesn't flicker between updates
    private static final int EXPIRY = GroundingPower.BEAM_UPDATE_INTERVAL * 2;

    private record Beam(Vec3d start, long startTime, int total, long expires) {}

    private static final Map<Integer, Beam> BEAMS = new HashMap<>();

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(GroundingBeamPayload.ID, (payload, context) -> {
            ClientWorld world = context.client().world;
            if (world == null) {
                return;
            }
            if (payload.ticks() <= 0) {
                BEAMS.remove(payload.entityId());
                return;
            }
            long now = world.getTime();
            BEAMS.put(payload.entityId(), new Beam(new Vec3d(payload.x(), payload.y(), payload.z()), now - payload.ticks(), Math.max(1, payload.total()), now + EXPIRY));
        });
        // Entity ids are per world
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> BEAMS.clear());
        WorldRenderEvents.AFTER_ENTITIES.register(GroundingBeamsClient::render);
    }

    private static void render(WorldRenderContext context) {
        ClientWorld world = context.world();
        VertexConsumerProvider consumers = context.consumers();
        if (BEAMS.isEmpty() || world == null || consumers == null) {
            return;
        }
        float tickDelta = context.tickCounter().getTickDelta(false);
        long now = world.getTime();
        Vec3d camera = context.camera().getPos();
        MatrixStack matrices = new MatrixStack();
        VertexConsumer buffer = consumers.getBuffer(LAYER);
        Iterator<Map.Entry<Integer, Beam>> iterator = BEAMS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<Integer, Beam> entry = iterator.next();
            Beam beam = entry.getValue();
            Entity target = world.getEntityById(entry.getKey());
            if (target == null || now > beam.expires()) {
                iterator.remove();
                continue;
            }
            float progress = MathHelper.clamp((now - beam.startTime() + tickDelta) / beam.total(), 0, 1);
            Vec3d to = target.getLerpedPos(tickDelta).add(0, target.getHeight() * 0.5, 0);
            matrices.push();
            matrices.translate(beam.start().x - camera.x, beam.start().y - camera.y, beam.start().z - camera.z);
            drawBeam(matrices, buffer, to.subtract(beam.start()), progress, now + tickDelta, now % 2 == 0);
            matrices.pop();
        }
    }

    // Same geometry and colors as GuardianEntityRenderer's beam
    private static void drawBeam(MatrixStack matrices, VertexConsumer buffer, Vec3d delta, float progress, float time, boolean evenTick) {
        float length = (float) (delta.length() + 1.0);
        Vec3d direction = delta.normalize();
        float pitch = (float) Math.acos(direction.y);
        float yaw = (float) Math.atan2(direction.z, direction.x);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(((float) (Math.PI / 2) - yaw) * MathHelper.DEGREES_PER_RADIAN));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pitch * MathHelper.DEGREES_PER_RADIAN));

        float spin = time * 0.05F * -1.5F;
        float scroll = time * 0.5F % 1.0F;
        float squared = progress * progress;
        int red = 64 + (int) (squared * 191.0F);
        int green = 32 + (int) (squared * 191.0F);
        int blue = 128 - (int) (squared * 64.0F);

        float x1 = MathHelper.cos(spin + (float) (Math.PI * 3.0 / 4.0)) * 0.282F;
        float z1 = MathHelper.sin(spin + (float) (Math.PI * 3.0 / 4.0)) * 0.282F;
        float x2 = MathHelper.cos(spin + (float) (Math.PI / 4)) * 0.282F;
        float z2 = MathHelper.sin(spin + (float) (Math.PI / 4)) * 0.282F;
        float x3 = MathHelper.cos(spin + ((float) Math.PI * 5.0F / 4.0F)) * 0.282F;
        float z3 = MathHelper.sin(spin + ((float) Math.PI * 5.0F / 4.0F)) * 0.282F;
        float x4 = MathHelper.cos(spin + ((float) Math.PI * 7.0F / 4.0F)) * 0.282F;
        float z4 = MathHelper.sin(spin + ((float) Math.PI * 7.0F / 4.0F)) * 0.282F;
        float a1 = MathHelper.cos(spin + (float) Math.PI) * 0.2F;
        float b1 = MathHelper.sin(spin + (float) Math.PI) * 0.2F;
        float a2 = MathHelper.cos(spin) * 0.2F;
        float b2 = MathHelper.sin(spin) * 0.2F;
        float a3 = MathHelper.cos(spin + (float) (Math.PI / 2)) * 0.2F;
        float b3 = MathHelper.sin(spin + (float) (Math.PI / 2)) * 0.2F;
        float a4 = MathHelper.cos(spin + (float) (Math.PI * 3.0 / 2.0)) * 0.2F;
        float b4 = MathHelper.sin(spin + (float) (Math.PI * 3.0 / 2.0)) * 0.2F;
        float vStart = -1.0F + scroll;
        float vEnd = length * 2.5F + vStart;

        MatrixStack.Entry entry = matrices.peek();
        vertex(buffer, entry, a1, length, b1, red, green, blue, 0.4999F, vEnd);
        vertex(buffer, entry, a1, 0.0F, b1, red, green, blue, 0.4999F, vStart);
        vertex(buffer, entry, a2, 0.0F, b2, red, green, blue, 0.0F, vStart);
        vertex(buffer, entry, a2, length, b2, red, green, blue, 0.0F, vEnd);
        vertex(buffer, entry, a3, length, b3, red, green, blue, 0.4999F, vEnd);
        vertex(buffer, entry, a3, 0.0F, b3, red, green, blue, 0.4999F, vStart);
        vertex(buffer, entry, a4, 0.0F, b4, red, green, blue, 0.0F, vStart);
        vertex(buffer, entry, a4, length, b4, red, green, blue, 0.0F, vEnd);
        float cap = evenTick ? 0.5F : 0.0F;
        vertex(buffer, entry, x1, length, z1, red, green, blue, 0.5F, cap + 0.5F);
        vertex(buffer, entry, x2, length, z2, red, green, blue, 1.0F, cap + 0.5F);
        vertex(buffer, entry, x4, length, z4, red, green, blue, 1.0F, cap);
        vertex(buffer, entry, x3, length, z3, red, green, blue, 0.5F, cap);
    }

    private static void vertex(VertexConsumer buffer, MatrixStack.Entry entry, float x, float y, float z, int red, int green, int blue, float u, float v) {
        buffer.vertex(entry, x, y, z)
                .color(red, green, blue, 255)
                .texture(u, v)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(LightmapTextureManager.MAX_LIGHT_COORDINATE)
                .normal(entry, 0.0F, 1.0F, 0.0F);
    }
}
