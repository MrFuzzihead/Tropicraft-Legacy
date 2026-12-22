package net.tropicraft.client.entity.model;

import java.lang.reflect.Field;

import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.model.PositionTextureVertex;

import org.junit.Assert;
import org.junit.Test;

public class ModelFailgullTest {

    private static final float MAX_WING_ANGLE = 0.5f;
    private static final float ANGLE_TOLERANCE = 0.001f;

    @Test
    public void wingsFollowBoundedAgeBasedFlapCurve() {
        final ModelFailgull model = new ModelFailgull();
        final float[] ages = { 0.0f, 1.0f, 10.0f, 100.0f, 10000.0f };

        for (final float age : ages) {
            setAge(model, age);
            final float expected = (float) (Math.sin(age * 0.4) / 2.0);
            Assert.assertEquals("right wing at age " + age, expected, model.RightWing.rotateAngleZ, ANGLE_TOLERANCE);
            Assert.assertEquals("left wing at age " + age, -expected, model.RightWing1.rotateAngleZ, ANGLE_TOLERANCE);
        }
    }

    @Test
    public void wingsHaveNonZeroThicknessToPreventZFighting() throws ReflectiveOperationException {
        final ModelFailgull model = new ModelFailgull();
        assertWingThickness(model.RightWing);
        assertWingThickness(model.RightWing1);
    }

    @Test
    public void wingsStayBoundedAndOppositeOverLongLivedEntity() {
        final ModelFailgull model = new ModelFailgull();

        for (int age = 0; age <= 10000; age += 17) {
            setAge(model, age);
            final float right = model.RightWing.rotateAngleZ;
            final float left = model.RightWing1.rotateAngleZ;
            Assert.assertTrue("right wing exceeded its flap bound at age " + age, Math.abs(right) <= MAX_WING_ANGLE);
            Assert.assertTrue("left wing exceeded its flap bound at age " + age, Math.abs(left) <= MAX_WING_ANGLE);
            Assert.assertEquals("wings must mirror each other at age " + age, -right, left, ANGLE_TOLERANCE);
        }
    }

    private static void assertWingThickness(final ModelRenderer wing) throws ReflectiveOperationException {
        Assert.assertEquals(1, wing.cubeList.size());
        final ModelBox box = (ModelBox) wing.cubeList.get(0);
        final Field verticesField = ModelBox.class.getDeclaredField("vertexPositions");
        verticesField.setAccessible(true);
        final PositionTextureVertex[] vertices = (PositionTextureVertex[]) verticesField.get(box);
        float minX = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        for (final PositionTextureVertex vertex : vertices) {
            minX = Math.min(minX, (float) vertex.vector3D.xCoord);
            maxX = Math.max(maxX, (float) vertex.vector3D.xCoord);
        }
        Assert.assertEquals(-0.002f, minX, 0.0001f);
        Assert.assertEquals(0.002f, maxX, 0.0001f);
        Assert.assertTrue("wing must have non-zero thickness", maxX > minX);
    }

    private static void setAge(final ModelFailgull model, final float age) {
        model.setRotationAngles(0.0f, 0.0f, age, 0.0f, 0.0f, 0.0f, null);
    }
}
