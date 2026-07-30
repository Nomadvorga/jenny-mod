package com.trolmastercard.sexmod.port.entity;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;
import java.util.Optional;
import java.util.UUID;

public final class ManglelieEntity extends PathAwareEntity implements GeoEntity {
	private static final TrackedData<Integer> ACTION_STATE =
		DataTracker.registerData(ManglelieEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Boolean> FOLLOWING =
		DataTracker.registerData(ManglelieEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
	private static final TrackedData<Optional<UUID>> OWNER_UUID =
		DataTracker.registerData(ManglelieEntity.class, TrackedDataHandlerRegistry.OPTIONAL_UUID);
	private static final TrackedData<Optional<UUID>> GALATH_UUID =
		DataTracker.registerData(ManglelieEntity.class, TrackedDataHandlerRegistry.OPTIONAL_UUID);

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.manglelie.idle");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.manglelie.walk");
	private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.manglelie.running");
	private static final RawAnimation SCARED_RUN_ANIMATION =
		RawAnimation.begin().thenLoop("animation.manglelie.scared_run");

	@Nullable
	private UUID ownerUuid;
	@Nullable
	private UUID galathUuid;
	private int actionTicks;
	private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

	public ManglelieEntity(EntityType<? extends PathAwareEntity> type, World world) {
		super(type, world);
	}

	public static DefaultAttributeContainer.Builder createManglelieAttributes() {
		return PathAwareEntity.createMobAttributes()
			.add(EntityAttributes.MAX_HEALTH, 80.0)
			.add(EntityAttributes.MOVEMENT_SPEED, 0.65)
			.add(EntityAttributes.ATTACK_DAMAGE, 6.0)
			.add(EntityAttributes.FOLLOW_RANGE, 32.0);
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		super.initDataTracker(builder);
		builder.add(ACTION_STATE, ActionState.NONE.ordinal());
		builder.add(FOLLOWING, true);
		builder.add(OWNER_UUID, Optional.empty());
		builder.add(GALATH_UUID, Optional.empty());
	}

	@Override
	protected void initGoals() {
		goalSelector.add(0, new SwimGoal(this));
		goalSelector.add(1, new ActionLockGoal());
		goalSelector.add(2, new FollowGalathGoal());
		goalSelector.add(4, new WanderAroundFarGoal(this, 0.65) {
			@Override
			public boolean canStart() {
				return isFollowing() && getActionState() == ActionState.NONE && super.canStart();
			}
		});
		goalSelector.add(5, new LookAtEntityGoal(this, PlayerEntity.class, 7.0f));
		goalSelector.add(6, new LookAroundGoal(this));
		targetSelector.add(1, new RevengeGoal(this));
	}

	@Override
	public void tick() {
		super.tick();

		if (getWorld().isClient) {
			return;
		}

		if (galathUuid == null && age % 40 == 0) {
			GalathEntity galath = findNearestGalath();

			if (galath != null) {
				setGalath(galath);
				PlayerEntity owner = galath.getOwner();

				if (owner != null) {
					setOwnerUuid(owner.getUuid());
				}
			}
		}

		if (actionTicks > 0 && --actionTicks <= 0) {
			if (getActionState() == ActionState.THREESOME_CUM) {
				// Galath releases us when the synchronized scene ends.
				actionTicks = 20;
			} else if (getActionState() == ActionState.THREESOME_SLOW
				|| getActionState() == ActionState.THREESOME_FAST) {
				/*
				 * These are looping scene states. Do not fall back to NONE
				 * after the initial synchronization window, otherwise the
				 * combined rig returns to its bind pose.
				 */
				actionTicks = 40;
			} else {
				setAction(ActionState.NONE, 0);
			}
		}
	}

	@Override
	protected ActionResult interactMob(PlayerEntity player, Hand hand) {
		if (getWorld().isClient) {
			return ActionResult.SUCCESS;
		}

		GalathEntity galath = getGalath();

		if (ownerUuid == null && galath != null && galath.getOwner() != null) {
			setOwnerUuid(galath.getOwner().getUuid());
		}

		if (ownerUuid == null) {
			setOwnerUuid(player.getUuid());
			player.sendMessage(Text.translatable("message.sexmod.manglelie.bonded"), true);
			return ActionResult.SUCCESS_SERVER;
		}

		if (!ownerUuid.equals(player.getUuid())) {
			player.sendMessage(Text.translatable("message.sexmod.manglelie.not_owner"), true);
			return ActionResult.SUCCESS_SERVER;
		}

		if (getActionState() != ActionState.NONE) {
			player.sendMessage(Text.translatable("message.sexmod.manglelie.busy"), true);
			return ActionResult.SUCCESS_SERVER;
		}

		setFollowing(!isFollowing());
		player.sendMessage(
			Text.translatable(isFollowing()
				? "message.sexmod.manglelie.following"
				: "message.sexmod.manglelie.staying"),
			true
		);
		return ActionResult.SUCCESS_SERVER;
	}

	public void beginThreesome(GalathEntity galath, ServerPlayerEntity player) {
		setGalath(galath);
		setOwnerUuid(player.getUuid());
		/*
		 * The original scene is driven by Manglelie's combined
		 * Galath/Manglelie/player rig. Keeping this entity invisible made
		 * Galath render that rig with the wrong animation file, leaving the
		 * partner and player branches in their bind poses.
		 */
		setInvisible(false);
		setNoGravity(true);
		setVelocity(Vec3d.ZERO);
		velocityDirty = true;
		setAction(ActionState.THREESOME_SLOW, 40);
		getNavigation().stop();
	}

	public void setThreesomeFast(boolean fast) {
		setAction(fast ? ActionState.THREESOME_FAST : ActionState.THREESOME_SLOW, 40);
	}

	public void finishThreesome() {
		setAction(ActionState.THREESOME_CUM, 70);
	}

	public void endThreesome() {
		setInvisible(false);
		setNoGravity(false);
		setVelocity(Vec3d.ZERO);
		velocityDirty = true;
		setAction(ActionState.NONE, 0);
	}

	private void setAction(ActionState action, int durationTicks) {
		dataTracker.set(ACTION_STATE, action.ordinal());
		actionTicks = durationTicks;
	}

	public ActionState getActionState() {
		return ActionState.byOrdinal(dataTracker.get(ACTION_STATE));
	}

	public boolean isFollowing() {
		return dataTracker.get(FOLLOWING);
	}

	public boolean usesCombinedSceneModel() {
		return getActionState().isScene();
	}

	private void setFollowing(boolean following) {
		dataTracker.set(FOLLOWING, following);
	}

	private void setOwnerUuid(UUID uuid) {
		ownerUuid = uuid;
		dataTracker.set(OWNER_UUID, Optional.of(uuid));
	}

	private void setGalath(GalathEntity galath) {
		galathUuid = galath.getUuid();
		dataTracker.set(GALATH_UUID, Optional.of(galathUuid));
	}

	@Nullable
	public GalathEntity getGalath() {
		UUID uuid = getWorld().isClient ? dataTracker.get(GALATH_UUID).orElse(null) : galathUuid;

		if (uuid == null) {
			return null;
		}

		for (GalathEntity galath : getWorld().getEntitiesByClass(
			GalathEntity.class,
			getBoundingBox().expand(64.0),
			entity -> uuid.equals(entity.getUuid())
		)) {
			return galath;
		}

		return null;
	}

	@Nullable
	private GalathEntity findNearestGalath() {
		return getWorld().getEntitiesByClass(
			GalathEntity.class,
			getBoundingBox().expand(48.0),
			GalathEntity::isAlive
		).stream().min((a, b) -> Double.compare(squaredDistanceTo(a), squaredDistanceTo(b))).orElse(null);
	}

	@Override
	public void writeCustomDataToNbt(NbtCompound nbt) {
		super.writeCustomDataToNbt(nbt);
		nbt.putBoolean("ManglelieFollowing", isFollowing());

		if (ownerUuid != null) nbt.putUuid("ManglelieOwner", ownerUuid);
		if (galathUuid != null) nbt.putUuid("ManglelieGalath", galathUuid);
	}

	@Override
	public void readCustomDataFromNbt(NbtCompound nbt) {
		super.readCustomDataFromNbt(nbt);
		setFollowing(!nbt.contains("ManglelieFollowing") || nbt.getBoolean("ManglelieFollowing"));

		if (nbt.containsUuid("ManglelieOwner")) setOwnerUuid(nbt.getUuid("ManglelieOwner"));
		if (nbt.containsUuid("ManglelieGalath")) {
			galathUuid = nbt.getUuid("ManglelieGalath");
			dataTracker.set(GALATH_UUID, Optional.of(galathUuid));
		}
	}

	@Override
	public boolean damage(ServerWorld world, DamageSource source, float amount) {
		if (getActionState().isScene()) {
			return false;
		}

		setAction(ActionState.SCARED_RUN, 45);
		return super.damage(world, source, amount);
	}

	@Override
	public boolean canImmediatelyDespawn(double distanceSquared) {
		return false;
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		AnimationController<ManglelieEntity> controller =
			new AnimationController<>(this, "movement", 4, state -> {
			ActionState action = getActionState();

			if (action != ActionState.NONE) {
				return state.setAndContinue(action.animation);
			}

			if (!state.isMoving()) {
				return state.setAndContinue(IDLE);
			}

			return state.getLimbSwingAmount() > 0.5f
				? state.setAndContinue(RUN)
				: state.setAndContinue(WALK);
		});

		/*
		 * The original animation file uses sound keyframes as scene/particle
		 * markers (cs0, sexui, pound, and similar). Registering the handler is
		 * still required by GeckoLib even when those markers are coordinated
		 * by Galath's scene controller.
		 */
		controller.setSoundKeyframeHandler(event -> {
		});
		controllers.add(controller);
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return animationCache;
	}

	private final class ActionLockGoal extends Goal {
		private ActionLockGoal() {
			setControls(EnumSet.allOf(Control.class));
		}

		@Override
		public boolean canStart() {
			return getActionState() != ActionState.NONE;
		}

		@Override
		public boolean shouldContinue() {
			return getActionState() != ActionState.NONE;
		}
	}

	private final class FollowGalathGoal extends Goal {
		@Nullable
		private GalathEntity galath;

		@Override
		public boolean canStart() {
			galath = getGalath();
			return isFollowing()
				&& getActionState() == ActionState.NONE
				&& galath != null
				&& squaredDistanceTo(galath) > 6.25;
		}

		@Override
		public boolean shouldContinue() {
			return isFollowing()
				&& getActionState() == ActionState.NONE
				&& galath != null
				&& galath.isAlive()
				&& squaredDistanceTo(galath) > 3.0;
		}

		@Override
		public void tick() {
			if (galath == null) {
				return;
			}

			if (squaredDistanceTo(galath) > 625.0) {
				refreshPositionAndAngles(galath.getX(), galath.getY(), galath.getZ(), getYaw(), getPitch());
			} else {
				getNavigation().startMovingTo(galath, 1.05);
			}
		}
	}

	public enum ActionState {
		NONE(IDLE),
		SCARED_RUN(SCARED_RUN_ANIMATION),
		SIT_ON_GALATH(RawAnimation.begin().thenLoop("animation.manglelie.sit_on_galath")),
		HUG(RawAnimation.begin().thenLoop("animation.shared.double_holding_soft")),
		THREESOME_SLOW(RawAnimation.begin().thenLoop("animation.shared.double_holding_slow")),
		THREESOME_FAST(RawAnimation.begin().thenLoop("animation.shared.double_holding_hard")),
		THREESOME_CUM(
			RawAnimation.begin().thenPlayAndHold("animation.shared.double_holding_cum")
		);

		private final RawAnimation animation;

		ActionState(RawAnimation animation) {
			this.animation = animation;
		}

		private static ActionState byOrdinal(int ordinal) {
			ActionState[] values = values();
			return ordinal >= 0 && ordinal < values.length ? values[ordinal] : NONE;
		}

		private boolean isScene() {
			return this == THREESOME_SLOW || this == THREESOME_FAST || this == THREESOME_CUM;
		}
	}
}
