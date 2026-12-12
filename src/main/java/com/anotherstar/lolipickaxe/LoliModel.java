package com.anotherstar.lolipickaxe;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

// Geometry and texture coordinates ported from Is_GK's ModelLoli.
final class LoliModel extends HierarchicalModel<LoliMob> {
    private final ModelPart normal = layer().bakeRoot();
    private final ModelPart paper = paperLayer().bakeRoot();
    private static boolean paperMode() { return Settings.SPEC.isLoaded() && Settings.MODEL.get() == 1; }

    static final class Renderer extends MobRenderer<LoliMob, LoliModel> {
        Renderer(EntityRendererProvider.Context context) { super(context, new LoliModel(), .35F); }
        @Override public ResourceLocation getTextureLocation(LoliMob mob) {
            return LoliPickaxe.id(paperMode() ? "textures/entities/paper_loli.png" : "textures/entities/loli.png");
        }
    }

    @Override public ModelPart root() { return paperMode() ? paper : normal; }

    @Override public void setupAnim(LoliMob mob, float swing, float amplitude, float age, float yaw, float pitch) {
        var root = root();
        float step = Mth.cos(swing) * amplitude * 1.5F;
        root.getChild("leftArm").xRot = -step;
        root.getChild("rightArm").xRot = step;
        root.getChild("leftLeg").xRot = step;
        root.getChild("rightLeg").xRot = -step;
        root.getChild("head").xRot = pitch * Mth.DEG_TO_RAD;
        root.getChild("head").yRot = yaw * Mth.DEG_TO_RAD;
    }

    private static LayerDefinition paperLayer() {
        var mesh = new MeshDefinition();
        var model = mesh.getRoot();
        model.addOrReplaceChild("leftLeg", CubeListBuilder.create()
            .texOffs(18, 0).addBox(-1.5F, 0.0F, 0.0F, 3, 7, 0), PartPose.offset(1.5F, 17.0F, 0.0F));
        model.addOrReplaceChild("rightLeg", CubeListBuilder.create()
            .texOffs(12, 0).addBox(-1.5F, 0.0F, 0.0F, 3, 7, 0), PartPose.offset(-1.5F, 17.0F, 0.0F));
        model.addOrReplaceChild("body", CubeListBuilder.create()
            .texOffs(0, 0).addBox(-3.0F, -5.0F, 0.0F, 6, 8, 0), PartPose.offset(0.0F, 14.0F, 0.0F));
        model.addOrReplaceChild("head", CubeListBuilder.create()
            .texOffs(0, 8).addBox(-3.0F, -6.0F, 0.0F, 6, 6, 0), PartPose.offset(0.0F, 9.0F, 0.0F));
        model.addOrReplaceChild("leftArm", CubeListBuilder.create()
            .texOffs(28, 0).addBox(0.0F, 0.0F, 0.0F, 2, 8, 0), PartPose.offset(3.0F, 9.0F, 0.0F));
        model.addOrReplaceChild("rightArm", CubeListBuilder.create()
            .texOffs(24, 0).addBox(-2.0F, 0.0F, 0.0F, 2, 8, 0), PartPose.offset(-3.0F, 9.0F, 0.0F));
        return LayerDefinition.create(mesh, 32, 32);
    }

    private static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var model = mesh.getRoot();
        model.addOrReplaceChild("leftLeg", CubeListBuilder.create()
            .texOffs(0, 0).addBox(-1.5F, -1.0F, -1.5F, 3, 8, 3, new CubeDeformation(0.0F))
            , PartPose.offset(2.0F, 17.0F, 0.0F));
        model.addOrReplaceChild("rightLeg", CubeListBuilder.create()
            .texOffs(12, 0).addBox(-1.5F, -1.0F, -1.5F, 3, 8, 3, new CubeDeformation(0.0F))
            , PartPose.offset(-2.0F, 17.0F, 0.0F));
        model.addOrReplaceChild("body", CubeListBuilder.create()
            .texOffs(0, 41).addBox(-5.0F, 2.0F, -5.0F, 10, 2, 10, new CubeDeformation(0.0F))
            .texOffs(4, 31).addBox(-4.0F, 0.0F, -4.0F, 8, 2, 8, new CubeDeformation(0.0F))
            .texOffs(8, 20).addBox(-3.0F, -5.0F, -3.0F, 6, 5, 6, new CubeDeformation(0.0F))
            .texOffs(12, 13).addBox(-2.0F, -8.0F, -2.0F, 4, 3, 4, new CubeDeformation(0.0F))
            , PartPose.offset(0.0F, 14.0F, 0.0F));
        var head = model.addOrReplaceChild("head", CubeListBuilder.create()
            .texOffs(48, 0).addBox(-4.0F, -4.5F, -4.0F, 8, 8, 8, new CubeDeformation(-0.5F))
            , PartPose.offset(0.0F, 5.0F, 0.0F));
        head.addOrReplaceChild("hair", CubeListBuilder.create()
            .texOffs(80, 0).addBox(-4.0F, -4.5F, -4.0F, 8, 1, 8, new CubeDeformation(0.0F))
            .texOffs(80, 9).addBox(-4.0F, -3.5F, 3.0F, 8, 9, 1, new CubeDeformation(0.0F))
            .texOffs(112, 24).addBox(-3.0F, 5.5F, 3.0F, 6, 2, 1, new CubeDeformation(0.0F))
            .texOffs(80, 19).addBox(-2.0F, 7.5F, 3.5F, 4, 1, 1, new CubeDeformation(0.0F))
            .texOffs(90, 19).addBox(-2.0F, 8.5F, 4.0F, 4, 1, 1, new CubeDeformation(0.0F))
            .texOffs(80, 21).addBox(-1.0F, 9.5F, 4.5F, 2, 1, 1, new CubeDeformation(0.0F))
            .texOffs(86, 21).addBox(-1.0F, 10.5F, 5.0F, 2, 1, 1, new CubeDeformation(0.0F))
            .texOffs(104, 14).addBox(0.0F, -1.5F, -4.0F, 1, 1, 1, new CubeDeformation(0.0F))
            .texOffs(98, 15).addBox(1.0F, -3.5F, -4.0F, 1, 1, 1, new CubeDeformation(0.0F))
            .texOffs(104, 12).addBox(-2.0F, -3.5F, -4.0F, 1, 1, 1, new CubeDeformation(0.0F))
            .texOffs(98, 17).addBox(-4.0F, -1.5F, -4.0F, 1, 1, 1, new CubeDeformation(0.0F))
            .texOffs(104, 16).addBox(3.0F, -1.5F, -4.0F, 1, 1, 1, new CubeDeformation(0.0F))
            .texOffs(104, 9).addBox(-1.0F, -3.5F, -4.0F, 2, 2, 1, new CubeDeformation(0.0F))
            .texOffs(98, 9).addBox(2.0F, -3.5F, -4.0F, 2, 2, 1, new CubeDeformation(0.0F))
            .texOffs(98, 12).addBox(-4.0F, -3.5F, -4.0F, 2, 2, 1, new CubeDeformation(0.0F))
            .texOffs(112, 0).addBox(-4.0F, -3.5F, -3.0F, 1, 4, 6, new CubeDeformation(0.0F))
            .texOffs(102, 18).addBox(-4.0F, 0.5F, -1.0F, 1, 1, 4, new CubeDeformation(0.0F))
            .texOffs(112, 20).addBox(-4.0F, 1.5F, 1.0F, 1, 1, 2, new CubeDeformation(0.0F))
            .texOffs(124, 20).addBox(-4.0F, 2.5F, 2.0F, 1, 1, 1, new CubeDeformation(0.0F))
            .texOffs(102, 23).addBox(3.0F, 0.5F, -1.0F, 1, 1, 4, new CubeDeformation(0.0F))
            .texOffs(118, 20).addBox(3.0F, 1.5F, 1.0F, 1, 1, 2, new CubeDeformation(0.0F))
            .texOffs(124, 22).addBox(3.0F, 2.5F, 2.0F, 1, 1, 1, new CubeDeformation(0.0F))
            .texOffs(112, 10).addBox(3.0F, -3.5F, -3.0F, 1, 4, 6, new CubeDeformation(0.0F))
            , PartPose.offset(0.0F, 0.0F, 0.0F));
        model.addOrReplaceChild("leftArm", CubeListBuilder.create()
            .texOffs(26, 0).addBox(0.0F, 2.0F, -1.0F, 2, 5, 2, new CubeDeformation(0.0F))
            .texOffs(24, 7).addBox(-0.5F, -1.0F, -1.5F, 3, 3, 3, new CubeDeformation(0.0F))
            , PartPose.offsetAndRotation(3.0F, 10.0F, 0.0F, 0.0F, 0.0F, -0.3491F));
        model.addOrReplaceChild("rightArm", CubeListBuilder.create()
            .texOffs(38, 0).addBox(-2.0F, 2.0F, -1.0F, 2, 5, 2, new CubeDeformation(0.0F))
            .texOffs(36, 7).addBox(-2.5F, -1.0F, -1.5F, 3, 3, 3, new CubeDeformation(0.0F))
            , PartPose.offsetAndRotation(-3.0F, 10.0F, 0.0F, 0.0F, 0.0F, 0.3491F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
