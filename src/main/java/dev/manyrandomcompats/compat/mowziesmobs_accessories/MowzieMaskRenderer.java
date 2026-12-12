package dev.manyrandomcompats.compat.mowziesmobs_accessories;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.wispforest.accessories.api.client.AccessoryRenderer;
import io.wispforest.accessories.api.slot.SlotReference;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/**
 * Dibuja la máscara en la cara igual que la capa de armadura lo haría en la cabeza: usa el modelo que la propia
 * máscara declara (IClientItemExtensions, el de GeckoLib de Mowzie's Mobs) y su textura (getArmorTexture).
 * Si algo falla, no dibuja nada.
 */
public final class MowzieMaskRenderer implements AccessoryRenderer {
    private HumanoidModel<LivingEntity> baseModel;

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public <M extends LivingEntity> void render(ItemStack stack, SlotReference reference, PoseStack matrices,
                                                EntityModel<M> model, MultiBufferSource buffers, int light,
                                                float limbSwing, float limbSwingAmount, float partialTicks,
                                                float ageInTicks, float netHeadYaw, float headPitch) {
        try {
            if (!(stack.getItem() instanceof ArmorItem armor)) {
                return;
            }
            LivingEntity entity = reference.entity();
            if (baseModel == null) {
                baseModel = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
            }
            if (model instanceof HumanoidModel parent) {
                parent.copyPropertiesTo((HumanoidModel) baseModel);
            }
            baseModel.setAllVisible(false);
            baseModel.head.visible = true;
            baseModel.hat.visible = true;

            HumanoidModel armorModel = IClientItemExtensions.of(stack)
                    .getHumanoidArmorModel(entity, stack, EquipmentSlot.HEAD, (HumanoidModel) baseModel);
            if (model instanceof HumanoidModel parent) {
                parent.copyPropertiesTo(armorModel);
            }
            for (ArmorMaterial.Layer layer : armor.getMaterial().value().layers()) {
                ResourceLocation texture = stack.getItem().getArmorTexture(stack, entity, EquipmentSlot.HEAD, layer, false);
                if (texture == null) {
                    texture = layer.texture(false);
                }
                VertexConsumer consumer = ItemRenderer.getArmorFoilBuffer(buffers, RenderType.armorCutoutNoCull(texture), stack.hasFoil());
                armorModel.renderToBuffer(matrices, consumer, light, OverlayTexture.NO_OVERLAY, -1);
            }
        } catch (Throwable ignored) {
            // nunca romper el render del jugador
        }
    }
}
