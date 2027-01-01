package trackapi.compat;

import net.minecraft.world.World;
import net.minecraft.block.AbstractRailBlock;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.BlockState;
import trackapi.lib.Gauges;
import trackapi.lib.ITrackV2;
import trackapi.lib.PathingData;

import java.util.HashMap;
import java.util.Map;

/**
 * Wrapper for vanilla rail
 */
public class MinecraftRail implements ITrackV2 {
	private static Map<AbstractRailBlock.RailShapeType, Vec3d> vectors = new HashMap<>();
	private static Map<AbstractRailBlock.RailShapeType, Vec3d> centers = new HashMap<>();
	static {
		Vec3d north = new Vec3d(0, 0, 1);
		Vec3d south = new Vec3d(0, 0, -1);
		Vec3d east = new Vec3d(1, 0, 0);
		Vec3d west = new Vec3d(-1, 0, 0);
		Vec3d ascending = new Vec3d(0, 1, 0);

        vectors.put(AbstractRailBlock.RailShapeType.ASCENDING_EAST, east.add(ascending).normalize());
        vectors.put(AbstractRailBlock.RailShapeType.ASCENDING_NORTH, north.add(ascending).normalize());
        vectors.put(AbstractRailBlock.RailShapeType.ASCENDING_SOUTH, south.add(ascending).normalize());
        vectors.put(AbstractRailBlock.RailShapeType.ASCENDING_WEST, west.add(ascending).normalize());
        vectors.put(AbstractRailBlock.RailShapeType.EAST_WEST, east.normalize());
        vectors.put(AbstractRailBlock.RailShapeType.NORTH_EAST, north.add(east).normalize());
        vectors.put(AbstractRailBlock.RailShapeType.NORTH_SOUTH, north.normalize());
        vectors.put(AbstractRailBlock.RailShapeType.NORTH_WEST, north.add(west).normalize());
        vectors.put(AbstractRailBlock.RailShapeType.SOUTH_EAST, south.add(east).normalize());
        vectors.put(AbstractRailBlock.RailShapeType.SOUTH_WEST, south.add(west).normalize());

        centers.put(AbstractRailBlock.RailShapeType.ASCENDING_EAST, new Vec3d(0.5, 0.5, 0.5));
        centers.put(AbstractRailBlock.RailShapeType.ASCENDING_NORTH, new Vec3d(0.5, 0.5, 0.5));
        centers.put(AbstractRailBlock.RailShapeType.ASCENDING_SOUTH, new Vec3d(0.5, 0.5, 0.5));
        centers.put(AbstractRailBlock.RailShapeType.ASCENDING_WEST, new Vec3d(0.5, 0.5, 0.5));
        centers.put(AbstractRailBlock.RailShapeType.EAST_WEST, new Vec3d(0.5, 0.1, 0.5));
        centers.put(AbstractRailBlock.RailShapeType.NORTH_EAST, new Vec3d(0.75, 0.1, 0.25));
        centers.put(AbstractRailBlock.RailShapeType.NORTH_SOUTH, new Vec3d(0.5, 0.1, 0.5));
        centers.put(AbstractRailBlock.RailShapeType.NORTH_WEST, new Vec3d(0.25, 0.1, 0.25));
        centers.put(AbstractRailBlock.RailShapeType.SOUTH_EAST, new Vec3d(0.75, 0.1, 0.75));
        centers.put(AbstractRailBlock.RailShapeType.SOUTH_WEST, new Vec3d(0.25, 0.1, 0.75));
	}


	private final AbstractRailBlock.RailShapeType direction;
	private final BlockPos pos;

	public MinecraftRail(World world, BlockPos pos) {
		this.pos = pos;
		BlockState state = world.getBlockState(pos);
        AbstractRailBlock blockrailbase = (AbstractRailBlock)state.getBlock();
        this.direction = state.get(blockrailbase.getShapeProperty());
	}

	@Override
	public double[] getTrackGauges() {
		return new double[]{Gauges.MINECRAFT};
	}

	@Override
	public<D extends PathingData> void getNextPosition(D inputData, Vec3d motion, double gauge) {
		Vec3d currentPosition = inputData.getPos();

        Vec3d trackMovement = vectors.get(direction);
		Vec3d trackCenter = centers.get(direction);

		Vec3d pos = new Vec3d(this.pos).add(trackCenter);
		Vec3d posRelativeToCenter = currentPosition.subtract(pos);
		double distanceToCenter = posRelativeToCenter.length();

		// Determine if trackMovement should be positive or negative as relative to block center
		boolean trackPosMotionInverted = posRelativeToCenter.distanceTo(trackMovement) < posRelativeToCenter.multiply(-1).distanceTo(trackMovement);

		boolean trackMotionInverted = motion.distanceTo(trackMovement) > motion.multiply(-1).distanceTo(trackMovement);

		Vec3d newPosition = pos;
		double factor =
				//Correct new pos to track alignment
				(trackPosMotionInverted ? -distanceToCenter : distanceToCenter)
				//And Move new pos along track alignment
				+ (trackMotionInverted ? -motion.length() : motion.length());
		newPosition = newPosition.add(trackMovement.multiply(factor));
		inputData.setPos(newPosition).setRoll(0d);
	}

	public static boolean isRail(World world, BlockPos pos) {
		return AbstractRailBlock.isRail(world, pos);
	}
}
