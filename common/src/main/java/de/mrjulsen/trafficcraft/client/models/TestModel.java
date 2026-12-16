package de.mrjulsen.trafficcraft.client.models;

import de.mrjulsen.mcdragonlib.client.model.ModelContext;
import de.mrjulsen.mcdragonlib.client.model.v2.DLModel;
import de.mrjulsen.mcdragonlib.client.model.v2.Mesh;
import de.mrjulsen.mcdragonlib.client.model.v2.ModelType;
import de.mrjulsen.mcdragonlib.client.model.v2.Quad;
import de.mrjulsen.trafficcraft.block.entity.PostBlockEntity;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

public class TestModel extends DLModel {

    @Override
    protected Mesh createMesh(ModelType type, BakedModel originalModel, BlockState state, RandomSource random, ModelContext context) {
        Mesh mesh = Mesh.fromBakedModel(originalModel, state, random);
        if (context.has(PostBlockEntity.PROPERTY_ATTACHMENTS)) {
            PostBlockEntity.AttachmentModelData[] attachments = context.get(PostBlockEntity.PROPERTY_ATTACHMENTS);
            for (PostBlockEntity.AttachmentModelData attachment : attachments) {
                Mesh m = attachment.attachment().getModel(state, random, context);
                m.rotate(attachment.rotation(), new Vector3f(0.5f));
                for (Quad quad : m) {
                    quad.cullface(null);
                }
                mesh.addAll(m);
            }
        }
        return mesh;
    }
}