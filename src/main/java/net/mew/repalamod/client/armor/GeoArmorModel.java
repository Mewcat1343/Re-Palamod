package net.mew.repalamod.client.armor;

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

/**
 * Paladium's own models of armour, which the boxes of the game cannot hold: each face has its own piece of the
 * texture. The file gives, for each slot and each part of the body, its faces: whole set or not, bright or not, the
 * normal, then the place and the texture of four corners.
 */
public final class GeoArmorModel extends HumanoidModel<LivingEntity> {
    private static final int FRAME_TICKS = 3, NUMBERS = 25;
    /** The one of the antique armour moves, and wakes up with the whole set. */
    public static final IClientItemExtensions ANTIQUE = extensions("antique_armor", 5, AntiqueArmorItem::isWhole);
    public static final IClientItemExtensions PROTOTYPE = extensions("prototype_armor", 1, wearer -> false);

    /** {@code frames}: the pictures of the texture, one under the other. */
    private static IClientItemExtensions extensions(String file, int frames, Predicate<LivingEntity> isWhole) {
        Map<EquipmentSlot, GeoArmorModel> models = new EnumMap<>(EquipmentSlot.class);
        return new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                GeoArmorModel model = models.computeIfAbsent(slot, each -> new GeoArmorModel(RepalamodMod.id("geo/" + file + ".json"), each, frames));
                model.whole = isWhole.test(entity);
                model.frame = entity.tickCount / FRAME_TICKS % frames;
                return model;
            }
        };
    }

    private final Map<ModelPart, List<float[]>> faces = new HashMap<>();
    private final int frames;
    private boolean whole;
    private int frame;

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
                if (face[0] == 1 != whole) continue;
                int shine = face[1] == 1 ? LightTexture.FULL_BRIGHT : light;
                for (int i = 5; i < NUMBERS; i += 5) {
                    out.vertex(at.pose(), face[i] / 16, face[i + 1] / 16, face[i + 2] / 16).color(red, green, blue, alpha).uv(face[i + 3], (face[i + 4] + frame) / frames)
                            .overlayCoords(overlay).uv2(shine).normal(at.normal(), face[2], face[3], face[4]).endVertex();
                }
            }
            pose.popPose();
        });
    }
}
