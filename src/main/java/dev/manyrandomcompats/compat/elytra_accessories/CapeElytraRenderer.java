package dev.manyrandomcompats.compat.elytra_accessories;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.wispforest.accessories.api.client.AccessoryRenderer;
import io.wispforest.accessories.api.slot.SlotReference;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ElytraModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Dibuja solo las ALAS de las elytras (Soul Elytra, elytras de Better End) cuando están en el slot de capa,
 * igual que la capa de elytra de vanilla. La "pechera" de las de Better End la dibuja la capa de armadura
 * del slot de pecho, así que en el slot de capa no aparece.
 */
public final class CapeElytraRenderer implements AccessoryRenderer {
    private static final ResourceLocation SOUL_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("deeperdarker", "textures/entity/soul_elytra.png");

    private ElytraModel<LivingEntity> elytraModel;
    private final Map<Item, ResourceLocation> textures = new HashMap<>();

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public <M extends LivingEntity> void render(ItemStack stack, SlotReference reference, PoseStack matrices,
                                                EntityModel<M> model, MultiBufferSource buffers, int light,
                                                float limbSwing, float limbSwingAmount, float partialTicks,
                                                float ageInTicks, float netHeadYaw, float headPitch) {
        ResourceLocation texture = textureFor(stack.getItem());
        if (texture == null) {
            return;
        }
        if (elytraModel == null) {
            elytraModel = new ElytraModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.ELYTRA));
        }
        LivingEntity entity = reference.entity();
        matrices.translate(0.0F, 0.0F, 0.125F);
        ((EntityModel) model).copyPropertiesTo((EntityModel) elytraModel);
        elytraModel.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        VertexConsumer consumer = ItemRenderer.getArmorFoilBuffer(buffers, RenderType.armorCutoutNoCull(texture), stack.hasFoil());
        elytraModel.renderToBuffer(matrices, consumer, light, OverlayTexture.NO_OVERLAY, -1);
    }

    private ResourceLocation textureFor(Item item) {
        if (textures.containsKey(item)) {
            return textures.get(item);
        }
        ResourceLocation texture = null;
        String id = BuiltInRegistries.ITEM.getKey(item).toString();
        if (id.equals("deeperdarker:soul_elytra")) {
            texture = SOUL_TEXTURE;
        } else {
            try {
                // BCLElytraItem.getModelTexture(): la textura de alas de las elytras de Better End
                Object result = item.getClass().getMethod("getModelTexture").invoke(item);
                if (result instanceof ResourceLocation location) {
                    texture = location;
                }
            } catch (Throwable ignored) {
                texture = null;
            }
        }
        textures.put(item, texture);
        return texture;
    }
}
