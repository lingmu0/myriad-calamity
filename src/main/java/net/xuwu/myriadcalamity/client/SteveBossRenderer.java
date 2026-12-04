package net.xuwu.myriadcalamity.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.xuwu.myriadcalamity.entity.SteveBoss;

public final class SteveBossRenderer extends HumanoidMobRenderer<SteveBoss, AvatarRenderState, PlayerModel> {
    private static final Identifier STEVE_SKIN = Identifier.withDefaultNamespace("textures/entity/player/wide/steve.png");

    public SteveBossRenderer(EntityRendererProvider.Context context) {
        super(context, new SteveModel(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
        addLayer(new HumanoidArmorLayer<>(
            this,
            ArmorModelSet.bake(ModelLayers.PLAYER_ARMOR, context.getModelSet(), part -> new PlayerModel(part, false)),
            context.getEquipmentRenderer()
        ));
    }

    @Override
    public AvatarRenderState createRenderState() {
        return new AvatarRenderState();
    }

    @Override
    public Identifier getTextureLocation(AvatarRenderState state) {
        return STEVE_SKIN;
    }

    @Override
    protected HumanoidModel.ArmPose getArmPose(SteveBoss steve, HumanoidArm arm) {
        InteractionHand hand = arm == steve.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        ItemStack stack = steve.getItemInHand(hand);
        if (stack.isEmpty()) return HumanoidModel.ArmPose.EMPTY;
        if (steve.isUsingItem() && steve.getUsedItemHand() == hand) {
            return switch (stack.getUseAnimation()) {
                case BLOCK -> HumanoidModel.ArmPose.BLOCK;
                case BOW -> HumanoidModel.ArmPose.BOW_AND_ARROW;
                default -> HumanoidModel.ArmPose.ITEM;
            };
        }
        return HumanoidModel.ArmPose.ITEM;
    }

    private static final class SteveModel extends PlayerModel {
        private SteveModel(ModelPart parts) {
            super(parts, false);
        }

        @Override
        public void setupAnim(AvatarRenderState state) {
            super.setupAnim(state);
            if (state.isUsingItem) {
                HumanoidArm usedArm = state.useItemHand == InteractionHand.MAIN_HAND
                    ? state.mainArm : state.mainArm.getOpposite();
                if (state.getUseItemStackForArm(usedArm).getUseAnimation() == ItemUseAnimation.EAT) {
                    boolean right = usedArm == HumanoidArm.RIGHT;
                    ModelPart arm = right ? rightArm : leftArm;
                    arm.xRot = -1.65F + head.xRot + 0.10F * Mth.sin(state.ageInTicks * 1.6F);
                    arm.yRot = head.yRot + (right ? -0.38F : 0.38F);
                    arm.zRot = right ? 0.12F : -0.12F;
                }
            }
        }
    }
}
