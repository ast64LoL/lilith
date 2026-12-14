package ru.lilith.client;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import ru.lilith.DemonEntity;

public class DemonModel extends BipedEntityModel<DemonEntity> {
    public DemonModel(ModelPart root) { super(root); }

    public static TexturedModelData data() {
        ModelData data = BipedEntityModel.getModelData(Dilation.NONE, 0f);
        ModelPartData root = data.getRoot();
        ModelPartData head = root.getChild("head");
        head.addChild("back_hair", ModelPartBuilder.create().uv(0, 32).cuboid(-4.5f, -7f, 3f, 9, 14, 2), ModelTransform.NONE);
        head.addChild("horn_r", ModelPartBuilder.create().uv(24, 32).cuboid(-7f, -8f, -1f, 3, 2, 2)
                .uv(24, 36).cuboid(-8f, -7f, -1f, 2, 3, 2), ModelTransform.NONE);
        head.addChild("horn_l", ModelPartBuilder.create().uv(24, 32).mirrored().cuboid(4f, -8f, -1f, 3, 2, 2)
                .uv(24, 36).cuboid(6f, -7f, -1f, 2, 3, 2), ModelTransform.NONE);
        ModelPartData body = root.getChild("body");
        body.addChild("skirt", ModelPartBuilder.create().uv(0, 48).cuboid(-4.5f, 10f, -2.5f, 9, 5, 5), ModelTransform.NONE);
        body.addChild("bell", ModelPartBuilder.create().uv(40, 32).cuboid(-1f, 1f, -3f, 2, 2, 1), ModelTransform.NONE);
        return TexturedModelData.of(data, 64, 64);
    }

    @Override
    public void setAngles(DemonEntity e, float limbAngle, float limbDistance, float progress, float yaw, float pitch) {
        super.setAngles(e, limbAngle, limbDistance, progress, yaw, pitch);
        if (e.isDrinking()) {
            rightArm.pitch = -1.9f;
            rightArm.yaw = -0.4f;
        }
    }
}
