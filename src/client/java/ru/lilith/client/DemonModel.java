package ru.lilith.client;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.util.math.MathHelper;
import ru.lilith.DemonEntity;

public class DemonModel extends BipedEntityModel<DemonEntity> {
    private final ModelPart tail1, tail2, tail3;

    public DemonModel(ModelPart root) {
        super(root);
        tail1 = body.getChild("tail1");
        tail2 = tail1.getChild("tail2");
        tail3 = tail2.getChild("tail3");
    }

    private static ModelPartBuilder box(int u, int v, float x, float y, float z, float w, float h, float d) {
        return ModelPartBuilder.create().uv(u, v).cuboid(x, y, z, w, h, d);
    }

    /** Размеры текстуры заданы как 128x64, а сам PNG в 4 раза больше: отсюда чёткость. */
    public static TexturedModelData data() {
        ModelData data = BipedEntityModel.getModelData(Dilation.NONE, 0f);
        ModelPartData root = data.getRoot();
        ModelPartData head = root.getChild("head");
        head.addChild("back_hair", box(0, 32, -4.5f, -7f, 3f, 9, 14, 2), ModelTransform.NONE);
        head.addChild("lock_r", box(64, 30, -5f, -4f, -4f, 2, 10, 1), ModelTransform.NONE);
        head.addChild("lock_l", box(64, 30, 3f, -4f, -4f, 2, 10, 1), ModelTransform.NONE);
        head.addChild("tuft_r", box(72, 30, -1f, -1f, -0.5f, 2, 2, 1), ModelTransform.of(-2f, -9f, -1f, 0f, 0f, 0.785f));
        head.addChild("tuft_l", box(72, 30, -1f, -1f, -0.5f, 2, 2, 1), ModelTransform.of(2f, -9f, -1f, 0f, 0f, 0.785f));
        head.addChild("horn_r", ModelPartBuilder.create().uv(24, 32).cuboid(-7f, -8f, -1f, 3, 2, 2)
                .uv(24, 36).cuboid(-8f, -7f, -1f, 2, 3, 2), ModelTransform.NONE);
        head.addChild("horn_l", ModelPartBuilder.create().uv(24, 32).cuboid(4f, -8f, -1f, 3, 2, 2)
                .uv(24, 36).cuboid(6f, -7f, -1f, 2, 3, 2), ModelTransform.NONE);

        ModelPartData body = root.getChild("body");
        body.addChild("chest", box(64, 0, -3.5f, 2f, -3.5f, 7, 3, 2), ModelTransform.NONE);
        body.addChild("bow", box(64, 6, -3f, 0.5f, -4f, 6, 2, 1), ModelTransform.NONE);
        body.addChild("bell", box(40, 32, -1f, 1f, -5f, 2, 2, 1), ModelTransform.NONE);
        body.addChild("skirt", box(0, 48, -4.5f, 9.5f, -2.5f, 9, 5, 5), ModelTransform.NONE);
        body.addChild("frill", box(64, 52, -5f, 13f, -3f, 10, 2, 6), ModelTransform.NONE);

        ModelPartData t1 = body.addChild("tail1", box(64, 10, -1f, -1f, 0f, 2, 2, 5), ModelTransform.of(0f, 10f, 2f, -0.7f, 0f, 0f));
        ModelPartData t2 = t1.addChild("tail2", box(64, 10, -1f, -1f, 0f, 2, 2, 5), ModelTransform.of(0f, 0f, 4.5f, 0.6f, 0f, 0f));
        ModelPartData t3 = t2.addChild("tail3", box(64, 18, -0.5f, -0.5f, 0f, 1, 1, 4), ModelTransform.of(0f, 0f, 4.5f, 0.7f, 0f, 0f));
        t3.addChild("tip", box(64, 24, -2f, -0.5f, 0f, 4, 1, 3), ModelTransform.pivot(0f, 0f, 3.5f));

        ModelPartData rightArm = root.getChild("right_arm");
        rightArm.addChild("sleeve_r", box(64, 42, -3.5f, -2.5f, -2.5f, 5, 4, 5), ModelTransform.NONE);
        ModelPartData leftArm = root.getChild("left_arm");
        leftArm.addChild("sleeve_l", box(64, 42, -1.5f, -2.5f, -2.5f, 5, 4, 5), ModelTransform.NONE);
        return TexturedModelData.of(data, 128, 64);
    }

    @Override
    public void setAngles(DemonEntity e, float limbAngle, float limbDistance, float progress, float yaw, float pitch) {
        super.setAngles(e, limbAngle, limbDistance, progress, yaw, pitch);
        // хвост виляет
        tail1.yaw = MathHelper.sin(progress * 0.09f) * 0.35f;
        tail2.yaw = MathHelper.sin(progress * 0.09f - 0.8f) * 0.4f;
        tail3.yaw = MathHelper.sin(progress * 0.09f - 1.6f) * 0.5f;
        if (e.isDrinking()) {
            rightArm.pitch = -1.9f;
            rightArm.yaw = -0.4f;
        }
    }
}
