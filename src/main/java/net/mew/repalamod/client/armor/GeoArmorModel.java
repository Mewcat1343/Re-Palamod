package net.mew.repalamod.client.armor;

import net.minecraft.util.Mth;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mew.repalamod.RepalamodMod;
import net.mew.repalamod.content.armor.AntiqueArmorItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Paladium's own models of armour, which the boxes of the game cannot hold: each face has its own piece of the
 * texture. The file gives, for each slot and each part of the body, its faces: whole set or not, bright or not, the
 * normal, then the place and the texture of four corners.
 */
public final class GeoArmorModel extends HumanoidModel<LivingEntity> {
    private static final int FRAME_TICKS = 3, NUMBERS = 25;
    /** The one of the antique armour moves, and wakes up with the whole set. */
    public static final IClientItemExtensions ANTIQUE = extensions(() -> "antique_armor", 5, AntiqueArmorItem::isWhole);
    public static final IClientItemExtensions PROTOTYPE = extensions(() -> "prototype_armor", 1, wearer -> false);

    /** The suits of the caves. The game asks for this before the item knows its own name: hence a supplier. */
    public static IClientItemExtensions cave(Supplier<String> set) {
        return extensions(set, 1, wearer -> false);
    }

    /** {@code frames}: the pictures of the texture, one under the other. */
    private static IClientItemExtensions extensions(Supplier<String> file, int frames, Predicate<LivingEntity> isWhole) {
        Map<EquipmentSlot, GeoArmorModel> models = new EnumMap<>(EquipmentSlot.class);
        return new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                GeoArmorModel model = models.computeIfAbsent(slot, each -> new GeoArmorModel(RepalamodMod.id("geo/" + file.get() + ".json"), each, frames));
                model.whole = isWhole.test(entity);
                model.age = AntiqueAwakening.age(entity);
                model.frame = entity.tickCount / FRAME_TICKS % frames;
                return model;
            }

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return frames > 1 ? AntiqueItemRenderer.instance() : IClientItemExtensions.super.getCustomRenderer();
            }
        };
    }

    static GeoArmorModel antique(EquipmentSlot slot) {
        return new GeoArmorModel(RepalamodMod.id("geo/antique_armor.json"), slot, 5);
    }

    void animate(long tick) {
        frame = (int) (tick / FRAME_TICKS % frames);
    }

    /** The corners of the box that holds the piece, in blocks: least x, y, z, then greatest. */
    float[] bounds() {
        float[] box = {99, 99, 99, -99, -99, -99};
        faces.forEach((part, list) -> {
            for (float[] face : list) if (face[0] != 1) for (int i = 5; i < NUMBERS; i += 5) {
                float[] at = {face[i] + part.x, face[i + 1] + part.y, face[i + 2] + part.z};
                for (int axis = 0; axis < 3; axis++) {
                    box[axis] = Math.min(box[axis], at[axis] / 16);
                    box[axis + 3] = Math.max(box[axis + 3], at[axis] / 16);
                }
            }
        });
        return box;
    }

    private final Map<ModelPart, List<float[]>> faces = new HashMap<>();
    private final int frames;
    private static final float TALL = 34, AWAY = 9;
    private boolean whole;
    private int frame;
    /** Ticks since the whole set is worn. */
    private float age = AntiqueAwakening.AWAKE;

    private GeoArmorModel(ResourceLocation file, EquipmentSlot slot, int frames) {
        super(LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F), 64, 64).bakeRoot());
        this.frames = frames;
        Map<String, ModelPart> parts = Map.of("head", head, "body", body, "left_arm", leftArm, "right_arm", rightArm, "left_leg", leftLeg, "right_leg", rightLeg);
        try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(file)) {
            JsonObject own = GsonHelper.parse(reader).getAsJsonObject(slot.getName());
            if (own == null) return;
            for (String name : own.keySet()) {
                List<float[]> list = new ArrayList<>();
                for (JsonElement face : own.getAsJsonArray(name)) list.add(numbers(face.getAsJsonArray()));
                faces.put(parts.get(name), list);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static float[] numbers(JsonArray array) {
        float[] numbers = new float[NUMBERS];
        for (int i = 0; i < NUMBERS; i++) numbers[i] = array.get(i).getAsFloat();
        return numbers;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, float red, float green, float blue, float alpha) {
        faces.forEach((part, list) -> {
            pose.pushPose();
            part.translateAndRotate(pose);
            PoseStack.Pose at = pose.last();
            for (float[] face : list) {
                // while the set wakes up, each plate waits for the wave, then comes from afar and takes the place of the sleeping one
                float landed = whole ? Mth.clamp((age - (24 - part.y - face[6]) / TALL * AntiqueAwakening.CLIMB) / AntiqueAwakening.LANDING, 0, 1) : 0;
                if (face[0] == 1 ? landed == 0 : landed == 1) continue;
                float away = face[0] == 1 ? (1 - landed) * (1 - landed) * AWAY : 0;
                int shine = face[1] == 1 ? LightTexture.FULL_BRIGHT : light;
                for (int i = 5; i < NUMBERS; i += 5) {
                    out.vertex(at.pose(), (face[i] + face[2] * away) / 16, (face[i + 1] + face[3] * away) / 16, (face[i + 2] + face[4] * away) / 16).color(red, green, blue, alpha).uv(face[i + 3], (face[i + 4] + frame) / frames)
                            .overlayCoords(overlay).uv2(shine).normal(at.normal(), face[2], face[3], face[4]).endVertex();
                }
            }
            pose.popPose();
        });
    }
}
