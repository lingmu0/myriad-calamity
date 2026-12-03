package net.xuwu.myriadcalamity.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.xuwu.myriadcalamity.entity.SteveBoss;

public final class SteveBossRenderer extends MobRenderer<SteveBoss, PlayerModel<SteveBoss>> {
    private static final ResourceLocation STEVE_SKIN = ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png");

    public SteveBossRenderer(EntityRendererProvider.Context context) {
        super(context, new SteveModel(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
        addLayer(new HumanoidArmorLayer<>(this,
            new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
            new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), context.getModelManager()));
        addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(SteveBoss steve) {
        return STEVE_SKIN;
    }

    private static final class SteveModel extends PlayerModel<SteveBoss> {
        private SteveModel(ModelPart parts) {
            super(parts, false);
        }

        @Override
        public void setupAnim(SteveBoss steve, float limbSwing, float limbAmount, float age, float yaw, float pitch) {
            boolean rightHanded = steve.getMainArm() == HumanoidArm.RIGHT;
            ArmPose main = armPose(steve, InteractionHand.MAIN_HAND);
            ArmPose off = armPose(steve, InteractionHand.OFF_HAND);
            rightArmPose = rightHanded ? main : off;
            leftArmPose = rightHanded ? off : main;
            super.setupAnim(steve, limbSwing, limbAmount, age, yaw, pitch);

            if (steve.isUsingItem() && steve.getUseItem().getUseAnimation() == UseAnim.EAT) {
                boolean right = (steve.getUsedItemHand() == InteractionHand.MAIN_HAND) == rightHanded;
                ModelPart arm = right ? rightArm : leftArm;
                arm.xRot = -1.65F + head.xRot + 0.10F * Mth.sin(age * 1.6F);
                arm.yRot = head.yRot + (right ? -0.38F : 0.38F);
                arm.zRot = right ? 0.12F : -0.12F;
                (right ? rightSleeve : leftSleeve).copyFrom(arm);
            }
        }

        private static ArmPose armPose(SteveBoss steve, InteractionHand hand) {
            ItemStack stack = steve.getItemInHand(hand);
            if (stack.isEmpty()) return ArmPose.EMPTY;
            if (steve.isUsingItem() && steve.getUsedItemHand() == hand) {
                return switch (stack.getUseAnimation()) {
                    case BLOCK -> ArmPose.BLOCK;
                    case BOW -> ArmPose.BOW_AND_ARROW;
                    default -> ArmPose.ITEM;
                };
            }
            return ArmPose.ITEM;
        }
    }
}
