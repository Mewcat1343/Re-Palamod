package net.mew.repalamod.client.bedrock;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.mew.repalamod.RepalamodMod;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** A model of Paladium Bedrock and its animations, read from assets/repalamod/bedrock. Sizes are in sixteenths of a block, the feet at zero. */
public final class BedrockModel {
    private static final Map<String, BedrockModel> MODELS = new HashMap<>();
    private static final int QUAD = 23;

    private record Bone(int parent, float[] pivot, float[] rotation, float[] quads) {}

    /** Rows of a time and three values. */
    private record Channel(float[] keys) {
        private float at(float time, int axis) {
            int last = keys.length / 4 - 1;
            if (time <= keys[0] || last == 0) return keys[1 + axis];
            for (int i = 1; i <= last; i++) {
                float to = keys[i * 4];
                if (time >= to) continue;
                float from = keys[(i - 1) * 4];
                return Mth.lerp((time - from) / (to - from), keys[(i - 1) * 4 + 1 + axis], keys[i * 4 + 1 + axis]);
            }
            return keys[last * 4 + 1 + axis];
        }
    }

    private record Moves(@Nullable Channel rotation, @Nullable Channel position, @Nullable Channel scale) {}

    public record Animation(float seconds, boolean loops, Map<Integer, Moves> bones) {}

    private final List<Bone> bones = new ArrayList<>();
    private final Map<String, Animation> animations = new HashMap<>();

    /** Forgets the files: they are read again when they are drawn. */
    public static void reload() {
        MODELS.clear();
    }

    public static BedrockModel of(String name) {
        return MODELS.computeIfAbsent(name, BedrockModel::read);
    }

    private static BedrockModel read(String name) {
        BedrockModel model = new BedrockModel();
        try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(RepalamodMod.id("bedrock/" + name + ".json"))) {
            JsonObject file = JsonParser.parseReader(reader).getAsJsonObject();
            Map<String, Integer> places = new HashMap<>();
            for (JsonElement each : file.getAsJsonArray("bones")) {
                JsonObject bone = each.getAsJsonObject();
                List<Float> quads = new ArrayList<>();
                for (JsonElement quad : bone.getAsJsonArray("quads")) for (JsonElement value : quad.getAsJsonArray()) quads.add(value.getAsFloat());
                int parent = bone.has("parent") && !bone.get("parent").isJsonNull() ? places.get(bone.get("parent").getAsString()) : -1;
                places.put(bone.get("name").getAsString(), model.bones.size());
                model.bones.add(new Bone(parent, floats(bone.getAsJsonArray("pivot")), floats(bone.getAsJsonArray("rotation")), apart(array(quads))));
            }
            for (var each : file.getAsJsonObject("animations").entrySet()) {
                JsonObject animation = each.getValue().getAsJsonObject();
                Map<Integer, Moves> moves = new HashMap<>();
                for (var bone : animation.getAsJsonObject("bones").entrySet()) {
                    JsonObject own = bone.getValue().getAsJsonObject();
                    moves.put(places.get(bone.getKey()), new Moves(channel(own, "rotation"), channel(own, "position"), channel(own, "scale")));
                }
                model.animations.put(each.getKey(), new Animation(animation.get("length").getAsFloat(), animation.get("loop").getAsBoolean(), moves));
            }
        } catch (IOException | RuntimeException e) {
            RepalamodMod.LOGGER.error("Unreadable model {}", name, e);
        }
        return model;
    }

    @Nullable
    private static Channel channel(JsonObject bone, String name) {
        if (!bone.has(name)) return null;
        List<Float> keys = new ArrayList<>();
        for (JsonElement row : bone.getAsJsonArray(name)) for (JsonElement value : row.getAsJsonArray()) keys.add(value.getAsFloat());
        return keys.isEmpty() ? null : new Channel(array(keys));
    }

    private static float[] floats(JsonArray values) {
        float[] floats = new float[values.size()];
        for (int i = 0; i < floats.length; i++) floats[i] = values.get(i).getAsFloat();
        return floats;
    }

    private static float[] array(List<Float> values) {
        float[] floats = new float[values.size()];
        for (int i = 0; i < floats.length; i++) floats[i] = values.get(i);
        return floats;
    }

    /** In seconds, 0 for an animation that does not exist. */
    public float length(String animation) {
        Animation found = animations.get(animation);
        return found == null ? 0.0F : found.seconds;
    }

    /** The feet are at the origin of {@code pose}, the face towards the north. {@code seconds} count from the beginning of the animation. */
    public void render(PoseStack pose, VertexConsumer buffer, String animation, float seconds, int light, int overlay, float shade) {
        Animation playing = animations.get(animation);
        float time = playing == null ? 0.0F : playing.loops ? seconds % playing.seconds : Math.min(seconds, playing.seconds);
        PoseStack.Pose[] places = new PoseStack.Pose[bones.size()];
        for (int i = 0; i < bones.size(); i++) {
            Bone bone = bones.get(i);
            Moves moves = playing == null ? null : playing.bones.get(i);
            pose.pushPose();
            if (bone.parent >= 0) {
                PoseStack.Pose parent = places[bone.parent];
                pose.last().pose().set(parent.pose());
                pose.last().normal().set(parent.normal());
            }
            boolean hidden = move(pose, bone, moves, time);
            places[i] = pose.last();
            if (!hidden) draw(pose.last().pose(), pose.last().normal(), bone.quads, buffer, light, overlay, shade);
            pose.popPose();
        }
    }

    /** The two sides of a flat piece lie at the same place and flicker: each moves a hair towards its own side. */
    private static float[] apart(float[] quads) {
        Map<Set<List<Float>>, Integer> places = new HashMap<>();
        for (int i = 0; i + QUAD <= quads.length; i += QUAD) {
            Set<List<Float>> corners = new HashSet<>();
            for (int j = i + 3; j < i + QUAD; j += 5) corners.add(List.of(quads[j], quads[j + 1], quads[j + 2]));
            Integer other = places.putIfAbsent(corners, i);
            if (other == null) continue;
            shift(quads, other);
            shift(quads, i);
        }
        return quads;
    }

    private static void shift(float[] quads, int quad) {
        for (int j = quad + 3; j < quad + QUAD; j += 5) for (int axis = 0; axis < 3; axis++) quads[j + axis] += quads[quad + axis] * 0.06F;
    }

    /** True when the animation makes the bone vanish. */
    private static boolean move(PoseStack pose, Bone bone, @Nullable Moves moves, float time) {
        Channel turn = moves == null ? null : moves.rotation, shift = moves == null ? null : moves.position, size = moves == null ? null : moves.scale;
        if (shift != null) pose.translate(shift.at(time, 0) / 16.0F, shift.at(time, 1) / 16.0F, shift.at(time, 2) / 16.0F);
        pose.translate(bone.pivot[0] / 16.0F, bone.pivot[1] / 16.0F, bone.pivot[2] / 16.0F);
        for (int axis = 2; axis >= 0; axis--) {
            float angle = bone.rotation[axis] + (turn == null ? 0.0F : turn.at(time, axis));
            if (angle != 0.0F) pose.mulPose((axis == 0 ? Axis.XP : axis == 1 ? Axis.YP : Axis.ZP).rotationDegrees(angle));
        }
        boolean hidden = false;
        if (size != null) {
            float x = size.at(time, 0), y = size.at(time, 1), z = size.at(time, 2);
            hidden = Math.abs(x) < 0.01F || Math.abs(y) < 0.01F || Math.abs(z) < 0.01F;
            // never zero: the normals could not be turned any more
            pose.scale(hidden ? 0.001F : x, hidden ? 0.001F : y, hidden ? 0.001F : z);
        }
        pose.translate(-bone.pivot[0] / 16.0F, -bone.pivot[1] / 16.0F, -bone.pivot[2] / 16.0F);
        return hidden;
    }

    private static void draw(Matrix4f pose, Matrix3f normals, float[] quads, VertexConsumer buffer, int light, int overlay, float shade) {
        Vector3f normal = new Vector3f();
        Vector4f corner = new Vector4f();
        for (int i = 0; i + QUAD <= quads.length; i += QUAD) {
            normals.transform(normal.set(quads[i], quads[i + 1], quads[i + 2])).normalize();
            for (int j = i + 3; j < i + QUAD; j += 5) {
                pose.transform(corner.set(quads[j] / 16.0F, quads[j + 1] / 16.0F, quads[j + 2] / 16.0F, 1.0F));
                buffer.vertex(corner.x, corner.y, corner.z, shade, shade, shade, 1.0F, quads[j + 3], quads[j + 4], overlay, light, normal.x, normal.y, normal.z);
            }
        }
    }
}
