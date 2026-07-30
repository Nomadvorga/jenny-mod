package com.trolmastercard.sexmod.port.entity;

import com.trolmastercard.sexmod.port.network.GalathPayloads;
import com.trolmastercard.sexmod.port.registry.ModSounds;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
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
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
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
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public final class GalathEntity extends PathAwareEntity implements GeoEntity {
	private static final Map<UUID, GalathEntity> ACTIVE_SCENES = new HashMap<>();

	private static final TrackedData<Integer> NPC_MODE =
		DataTracker.registerData(GalathEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> ACTION_STATE =
		DataTracker.registerData(GalathEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> ACTION_TICKS =
		DataTracker.registerData(GalathEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Float> SCENE_AROUSAL =
		DataTracker.registerData(GalathEntity.class, TrackedDataHandlerRegistry.FLOAT);
	private static final TrackedData<Optional<UUID>> OWNER_UUID =
		DataTracker.registerData(GalathEntity.class, TrackedDataHandlerRegistry.OPTIONAL_UUID);
	private static final TrackedData<Optional<UUID>> SCENE_PLAYER_UUID =
		DataTracker.registerData(GalathEntity.class, TrackedDataHandlerRegistry.OPTIONAL_UUID);

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.galath.idle");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.galath.walk");
	private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.galath.running");
	private static final RawAnimation THREESOME_LICK =
		RawAnimation.begin().thenLoop("animation.galath.pussy_licking");
	private static final RawAnimation THREESOME_BACK =
		RawAnimation.begin().thenPlayAndHold("animation.galath.pussy_licking_back");

	@Nullable
	private UUID ownerUuid;
	private BlockPos homePos;
	@Nullable
	private UUID scenePlayerUuid;
	@Nullable
	private Vec3d sceneReturnPos;
	private float sceneReturnYaw;
	private float sceneReturnPitch;
	private boolean scenePlayerWasInvisible;
	private boolean scenePlayerHadNoGravity;
	private boolean scenePlayerWasInvulnerable;
	private boolean scenePlayerWasNoClip;
	private double scenePlayerX;
	private double scenePlayerY;
	private double scenePlayerZ;
	private float scenePlayerYaw;
	private float scenePlayerPitch;
	private int sceneLoopTick;
	private boolean sceneFastHeld;
	private int lastOwnerAttackedTime;
	@Nullable
	private ManglelieEntity sceneManglelie;
	private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

	public GalathEntity(EntityType<? extends PathAwareEntity> type, World world) {
		super(type, world);
		homePos = getBlockPos();
	}

	public static DefaultAttributeContainer.Builder createGalathAttributes() {
		return PathAwareEntity.createMobAttributes()
			.add(EntityAttributes.MAX_HEALTH, 110.0)
			.add(EntityAttributes.MOVEMENT_SPEED, 0.6)
			.add(EntityAttributes.ATTACK_DAMAGE, 12.0)
			.add(EntityAttributes.ARMOR, 8.0)
			.add(EntityAttributes.FOLLOW_RANGE, 50.0)
			.add(EntityAttributes.FLYING_SPEED, 0.6);
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		super.initDataTracker(builder);
		builder.add(NPC_MODE, NpcMode.WANDER.ordinal());
		builder.add(ACTION_STATE, ActionState.NONE.ordinal());
		builder.add(ACTION_TICKS, 0);
		builder.add(SCENE_AROUSAL, 0.0f);
		builder.add(OWNER_UUID, Optional.empty());
		builder.add(SCENE_PLAYER_UUID, Optional.empty());
	}

	@Override
	protected void initGoals() {
		goalSelector.add(0, new SwimGoal(this));
		goalSelector.add(1, new ActionLockGoal());
		goalSelector.add(2, new GalathMeleeAttackGoal());
		goalSelector.add(3, new FollowOwnerGoal());
		goalSelector.add(5, new WanderAroundFarGoal(this, 0.65) {
			@Override
			public boolean canStart() {
				return getNpcMode() == NpcMode.WANDER && super.canStart();
			}
		});
		goalSelector.add(6, new LookAtEntityGoal(this, PlayerEntity.class, 10.0f));
		goalSelector.add(7, new LookAroundGoal(this));
		targetSelector.add(1, new RevengeGoal(this));
		targetSelector.add(2, new DefendOwnerGoal());
	}

	@Override
	public void tick() {
		super.tick();

		if (getWorld().isClient) {
			return;
		}

		ActionState action = getActionState();

		if (action == ActionState.RIDE) {
			tickRide();
		}

		if (action.isScene()) {
			maintainScenePlayer();
			tickSceneArousal(action);

			if (action == ActionState.THREESOME_SLOW || action == ActionState.THREESOME_FAST) {
				maintainManglelie();
			}
		}

		int ticks = getActionTicks();

		if (ticks > 0) {
			dataTracker.set(ACTION_TICKS, ticks - 1);

			if (ticks <= 1) {
				finishAction(action);
			}
		}

		if (getNpcMode() == NpcMode.STAY && action == ActionState.NONE) {
			getNavigation().stop();
			setVelocity(0.0, getVelocity().y, 0.0);
		}
	}

	@Override
	protected ActionResult interactMob(PlayerEntity player, Hand hand) {
		if (getWorld().isClient) {
			return ActionResult.SUCCESS;
		}

		if (ownerUuid == null) {
			setOwnerUuid(player.getUuid());
			homePos = getBlockPos();
			setPersistent();
			startAction(ActionState.SUMMON);
			playGalathSound("dialog");
			player.sendMessage(Text.translatable("message.sexmod.galath.bonded"), true);
			return ActionResult.SUCCESS_SERVER;
		}

		if (!ownerUuid.equals(player.getUuid())) {
			player.sendMessage(Text.translatable("message.sexmod.galath.not_owner"), true);
			playGalathSound("hmph");
			return ActionResult.SUCCESS_SERVER;
		}

		if (getActionState() != ActionState.NONE) {
			player.sendMessage(Text.translatable("message.sexmod.galath.busy"), true);
			return ActionResult.SUCCESS_SERVER;
		}

		if (player instanceof ServerPlayerEntity serverPlayer) {
			ServerPlayNetworking.send(serverPlayer, new GalathPayloads.OpenMenu(getId()));
			playGalathSound("huh");
		}

		return ActionResult.SUCCESS_SERVER;
	}

	public void handleMenuAction(ServerPlayerEntity player, @Nullable MenuAction action) {
		if (action == null
			|| ownerUuid == null
			|| !ownerUuid.equals(player.getUuid())
			|| getActionState() != ActionState.NONE) {
			return;
		}

		switch (action) {
			case FOLLOW -> {
				setNpcMode(NpcMode.FOLLOW);
				player.sendMessage(Text.translatable("message.sexmod.galath.following"), true);
			}
			case STAY -> {
				setNpcMode(NpcMode.STAY);
				getNavigation().stop();
				player.sendMessage(Text.translatable("message.sexmod.galath.staying"), true);
			}
			case SET_HOME -> {
				homePos = getBlockPos();
				player.sendMessage(Text.translatable("message.sexmod.galath.home_set"), true);
			}
			case COWGIRL -> beginScene(player, SceneType.COWGIRL);
			case ANAL -> beginScene(player, SceneType.ANAL);
			case THREESOME -> beginScene(player, SceneType.THREESOME);
			case RIDE -> beginRide(player);
		}
	}

	private void beginRide(ServerPlayerEntity player) {
		setNpcMode(NpcMode.STAY);
		startAction(ActionState.RIDE);
		player.startRiding(this, true);
	}

	private void tickRide() {
		if (!(getFirstPassenger() instanceof PlayerEntity rider)) {
			setNoGravity(false);
			return;
		}

		setNoGravity(true);
		setYaw(rider.getYaw());
		setBodyYaw(rider.getYaw());
		setHeadYaw(rider.getYaw());
		float forward = rider.forwardSpeed;
		float sideways = rider.sidewaysSpeed;
		double yaw = Math.toRadians(rider.getYaw());
		double speed = forward < 0.0f ? 0.18 : 0.32;
		double velocityX = (-Math.sin(yaw) * forward + Math.cos(yaw) * sideways * 0.65) * speed;
		double velocityZ = (Math.cos(yaw) * forward + Math.sin(yaw) * sideways * 0.65) * speed;
		double velocityY = rider.upwardSpeed * 0.24;
		setVelocity(velocityX, velocityY, velocityZ);
		velocityDirty = true;
	}

	private boolean beginScene(ServerPlayerEntity player, SceneType type) {
		if (player.getWorld() != getWorld() || !player.isAlive()) {
			return false;
		}

		if (type == SceneType.THREESOME) {
			sceneManglelie = findManglelie();

			if (sceneManglelie == null) {
				player.sendMessage(Text.translatable("message.sexmod.galath.no_manglelie"), true);
				return false;
			}
		}

		GalathEntity oldScene = ACTIVE_SCENES.get(player.getUuid());

		if (oldScene != null && oldScene != this) {
			oldScene.endScene();
		}

		scenePlayerUuid = player.getUuid();
		dataTracker.set(SCENE_PLAYER_UUID, Optional.of(scenePlayerUuid));
		dataTracker.set(SCENE_AROUSAL, 0.0f);
		sceneLoopTick = 0;
		sceneFastHeld = false;
		sceneReturnPos = player.getPos();
		sceneReturnYaw = player.getYaw();
		sceneReturnPitch = player.getPitch();
		scenePlayerWasInvisible = player.isInvisible();
		scenePlayerHadNoGravity = player.hasNoGravity();
		scenePlayerWasInvulnerable = player.isInvulnerable();
		scenePlayerWasNoClip = player.noClip;

		float facing = player.getYaw() + 180.0f;
		setYaw(facing);
		setBodyYaw(facing);
		setHeadYaw(facing);
		getNavigation().stop();

		double radians = Math.toRadians(facing);
		double distance = type == SceneType.ANAL
			? 0.72
			: type == SceneType.COWGIRL ? 1.27 : 0.82;
		scenePlayerX = getX() - Math.sin(radians) * distance;
		// Cowgirl uses a lower first-person anchor than the other scenes.
		// This is the authoritative player/camera position, so the offset
		// remains effective even before the animated Head2 matrix is ready.
		scenePlayerY = type == SceneType.COWGIRL ? getY() - 1.18 : getY();
		scenePlayerZ = getZ() + Math.cos(radians) * distance;

		if (type == SceneType.ANAL) {
			// Match the original off-centre view: move the camera a little
			// toward Galath's right side instead of leaving it inside the
			// centre line of the animated player rig.
			double sideOffset = 0.28;
			scenePlayerX += Math.cos(radians) * sideOffset;
			scenePlayerZ += Math.sin(radians) * sideOffset;
		}

		scenePlayerYaw = type == SceneType.COWGIRL ? facing + 180.0f : facing;
		if (type == SceneType.ANAL) {
			scenePlayerYaw -= 18.0f;
		}
		scenePlayerPitch = type == SceneType.COWGIRL ? 18.0f : 48.0f;

		ACTIVE_SCENES.put(player.getUuid(), this);
		player.setNoGravity(true);
		player.setInvulnerable(true);
		player.setInvisible(true);
		player.noClip = true;
		player.setVelocity(Vec3d.ZERO);
		placeScenePlayer(player, true);
		ServerPlayNetworking.send(player, new GalathPayloads.OpenSceneControls(getId()));

		if (type == SceneType.THREESOME) {
			sceneManglelie.beginThreesome(this, player);
			startAction(ActionState.THREESOME_SLOW);
		} else if (type == SceneType.ANAL) {
			startAction(ActionState.ANAL_SLOW);
		} else {
			startAction(ActionState.COWGIRL_INTRO);
		}

		return true;
	}

	private void tickSceneArousal(ActionState action) {
		if (!action.isControllableLoop()) {
			return;
		}

		sceneLoopTick++;
		float increment = action.isFastLoop() ? 0.0085f : 0.004f;
		dataTracker.set(SCENE_AROUSAL, Math.min(1.0f, getSceneArousal() + increment));
	}

	private void finishAction(ActionState action) {
		switch (action) {
			case SUMMON, ATTACK_0, ATTACK_1, ATTACK_2 -> resetAction();
			case COWGIRL_INTRO -> startAction(ActionState.COWGIRL_SLOW);
			case COWGIRL_SLOW, COWGIRL_FAST, ANAL_SLOW, ANAL_FAST,
				THREESOME_SLOW, THREESOME_FAST -> startAction(action);
			case COWGIRL_CUM, ANAL_CUM, THREESOME_CUM -> endScene();
			case RIDE -> {
				if (!hasPassengers()) {
					resetAction();
					setNpcMode(NpcMode.FOLLOW);
				} else {
					startAction(ActionState.RIDE);
				}
			}
			default -> resetAction();
		}
	}

	public void handleSceneCommand(ServerPlayerEntity player, @Nullable SceneCommand command) {
		if (command == null
			|| scenePlayerUuid == null
			|| !scenePlayerUuid.equals(player.getUuid())
			|| !getActionState().isScene()) {
			return;
		}

		ActionState action = getActionState();

		switch (command) {
			case SLOW -> {
				sceneFastHeld = false;
				if (action == ActionState.COWGIRL_FAST) startAction(ActionState.COWGIRL_SLOW);
				if (action == ActionState.ANAL_FAST) startAction(ActionState.ANAL_SLOW);
				if (action == ActionState.THREESOME_FAST) {
					startAction(ActionState.THREESOME_SLOW);
					if (sceneManglelie != null) sceneManglelie.setThreesomeFast(false);
				}
			}
			case FAST -> {
				sceneFastHeld = true;
				if (action == ActionState.COWGIRL_SLOW) startAction(ActionState.COWGIRL_FAST);
				if (action == ActionState.ANAL_SLOW) startAction(ActionState.ANAL_FAST);
				if (action == ActionState.THREESOME_SLOW) {
					startAction(ActionState.THREESOME_FAST);
					if (sceneManglelie != null) sceneManglelie.setThreesomeFast(true);
				}
			}
			case FINISH -> {
				if (getSceneArousal() < 0.999f) {
					return;
				}

				if (action == ActionState.COWGIRL_SLOW || action == ActionState.COWGIRL_FAST) {
					startAction(ActionState.COWGIRL_CUM);
				} else if (action == ActionState.ANAL_SLOW || action == ActionState.ANAL_FAST) {
					startAction(ActionState.ANAL_CUM);
				} else if (action == ActionState.THREESOME_SLOW || action == ActionState.THREESOME_FAST) {
					startAction(ActionState.THREESOME_CUM);
					if (sceneManglelie != null) sceneManglelie.finishThreesome();
				}
				playGalathSound("orgasm");
			}
			case EXIT -> endScene();
		}
	}

	private void maintainScenePlayer() {
		ServerPlayerEntity player = getSceneServerPlayer();

		if (player == null || !player.isAlive() || player.getWorld() != getWorld()) {
			endScene();
			return;
		}

		player.setVelocity(Vec3d.ZERO);
		player.noClip = true;

		if (player.squaredDistanceTo(scenePlayerX, scenePlayerY, scenePlayerZ) > 0.0025) {
			placeScenePlayer(player, false);
		}
	}

	private void placeScenePlayer(ServerPlayerEntity player, boolean rotate) {
		if (!(getWorld() instanceof ServerWorld serverWorld)) {
			return;
		}

		player.teleport(
			serverWorld,
			scenePlayerX,
			scenePlayerY,
			scenePlayerZ,
			Set.of(),
			rotate ? scenePlayerYaw : player.getYaw(),
			rotate ? scenePlayerPitch : player.getPitch(),
			true
		);
	}

	private void maintainManglelie() {
		if (sceneManglelie == null || !sceneManglelie.isAlive()) {
			endScene();
			return;
		}

		sceneManglelie.setPosition(getX(), getY(), getZ());
		/*
		 * body2 and steve already carry a 180-degree rotation in the
		 * combined geometry. Applying another entity-level half turn moves
		 * that entire rig to the opposite side of Galath on modern
		 * GeckoLib. Keep the entity bases aligned and let the authored root
		 * rotations establish the three-person pose.
		 */
		float manglelieYaw = getYaw();
		sceneManglelie.setYaw(manglelieYaw);
		sceneManglelie.setBodyYaw(manglelieYaw);
		sceneManglelie.setHeadYaw(manglelieYaw);
		sceneManglelie.setVelocity(Vec3d.ZERO);
		sceneManglelie.velocityDirty = true;
	}

	private void endScene() {
		ServerPlayerEntity player = getSceneServerPlayer();
		dataTracker.set(SCENE_AROUSAL, 0.0f);

		if (player != null) {
			ServerPlayNetworking.send(player, new GalathPayloads.CloseSceneControls(getId()));
			player.setInvisible(scenePlayerWasInvisible);
			player.setNoGravity(scenePlayerHadNoGravity);
			player.setInvulnerable(scenePlayerWasInvulnerable);
			player.noClip = scenePlayerWasNoClip;
			player.setVelocity(Vec3d.ZERO);

			if (sceneReturnPos != null && getWorld() instanceof ServerWorld serverWorld) {
				player.teleport(
					serverWorld,
					sceneReturnPos.x,
					sceneReturnPos.y,
					sceneReturnPos.z,
					Set.of(),
					sceneReturnYaw,
					sceneReturnPitch,
					true
				);
			}
		}

		if (sceneManglelie != null) {
			sceneManglelie.endThreesome();
			sceneManglelie = null;
		}

		if (scenePlayerUuid != null) {
			ACTIVE_SCENES.remove(scenePlayerUuid, this);
		}

		scenePlayerUuid = null;
		dataTracker.set(SCENE_PLAYER_UUID, Optional.empty());
		sceneReturnPos = null;
		resetAction();
	}

	public static void endSceneForDisconnect(ServerPlayerEntity player) {
		GalathEntity galath = ACTIVE_SCENES.get(player.getUuid());

		if (galath != null) {
			galath.endScene();
		}
	}

	@Nullable
	private ServerPlayerEntity getSceneServerPlayer() {
		if (scenePlayerUuid == null || !(getWorld() instanceof ServerWorld serverWorld)) {
			return null;
		}

		return serverWorld.getServer().getPlayerManager().getPlayer(scenePlayerUuid);
	}

	@Nullable
	private ManglelieEntity findManglelie() {
		Box box = getBoundingBox().expand(24.0);
		return getWorld().getEntitiesByClass(
			ManglelieEntity.class,
			box,
			ManglelieEntity::isAlive
		).stream().min((a, b) -> Double.compare(squaredDistanceTo(a), squaredDistanceTo(b))).orElse(null);
	}

	private void startAction(ActionState action) {
		dataTracker.set(ACTION_STATE, action.ordinal());
		dataTracker.set(ACTION_TICKS, action.durationTicks);
		getNavigation().stop();
	}

	private void resetAction() {
		dataTracker.set(ACTION_STATE, ActionState.NONE.ordinal());
		dataTracker.set(ACTION_TICKS, 0);
	}

	private void playGalathSound(String category) {
		int count = ModSounds.galathCount(category);

		if (count > 0) {
			playSound(ModSounds.galath(category, random.nextInt(count)), 0.9f, 1.0f);
		}
	}

	@Nullable
	public PlayerEntity getOwner() {
		UUID uuid = getWorld().isClient ? dataTracker.get(OWNER_UUID).orElse(null) : ownerUuid;
		return uuid == null ? null : getWorld().getPlayerByUuid(uuid);
	}

	@Nullable
	public PlayerEntity getScenePlayer() {
		UUID uuid = getWorld().isClient
			? dataTracker.get(SCENE_PLAYER_UUID).orElse(null)
			: scenePlayerUuid;
		return uuid == null ? null : getWorld().getPlayerByUuid(uuid);
	}

	public float getSceneArousal() {
		return dataTracker.get(SCENE_AROUSAL);
	}

	public ActionState getActionState() {
		return ActionState.byOrdinal(dataTracker.get(ACTION_STATE));
	}

	public int getActionTicks() {
		return dataTracker.get(ACTION_TICKS);
	}

	public NpcMode getNpcMode() {
		return NpcMode.byOrdinal(dataTracker.get(NPC_MODE));
	}

	private void setNpcMode(NpcMode mode) {
		dataTracker.set(NPC_MODE, mode.ordinal());
	}

	private void setOwnerUuid(UUID uuid) {
		ownerUuid = uuid;
		dataTracker.set(OWNER_UUID, Optional.of(uuid));
	}

	public boolean usesCombinedManglelieModel() {
		return getActionState() == ActionState.THREESOME_SLOW
			|| getActionState() == ActionState.THREESOME_FAST
			|| getActionState() == ActionState.THREESOME_CUM;
	}

	@Override
	public void writeCustomDataToNbt(NbtCompound nbt) {
		super.writeCustomDataToNbt(nbt);
		nbt.putInt("GalathMode", getNpcMode().ordinal());
		nbt.putInt("GalathHomeX", homePos.getX());
		nbt.putInt("GalathHomeY", homePos.getY());
		nbt.putInt("GalathHomeZ", homePos.getZ());

		if (ownerUuid != null) {
			nbt.putUuid("GalathOwner", ownerUuid);
		}
	}

	@Override
	public void readCustomDataFromNbt(NbtCompound nbt) {
		super.readCustomDataFromNbt(nbt);
		setNpcMode(NpcMode.byOrdinal(nbt.getInt("GalathMode")));
		homePos = nbt.contains("GalathHomeX")
			? new BlockPos(nbt.getInt("GalathHomeX"), nbt.getInt("GalathHomeY"), nbt.getInt("GalathHomeZ"))
			: getBlockPos();

		if (nbt.containsUuid("GalathOwner")) {
			setOwnerUuid(nbt.getUuid("GalathOwner"));
		}
	}

	@Override
	public boolean damage(ServerWorld world, DamageSource source, float amount) {
		if (getActionState().isScene()) {
			return false;
		}

		return super.damage(world, source, amount);
	}

	@Override
	public void onDeath(DamageSource damageSource) {
		if (!getWorld().isClient && scenePlayerUuid != null) {
			endScene();
		}

		super.onDeath(damageSource);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return ModSounds.galath("breathing", random.nextInt(ModSounds.galathCount("breathing")));
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.galath("ahh", random.nextInt(ModSounds.galathCount("ahh")));
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.galath("aaa", random.nextInt(ModSounds.galathCount("aaa")));
	}

	@Override
	public int getMinAmbientSoundDelay() {
		return 180;
	}

	@Override
	public boolean canImmediatelyDespawn(double distanceSquared) {
		return false;
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		AnimationController<GalathEntity> controller = new AnimationController<>(this, "movement", 4, state -> {
			ActionState action = getActionState();

			/*
			 * pussy_licking_forward is an authored transition, not the fast
			 * loop. Re-selecting it whenever Shift changes state snaps Galath
			 * to its first keyframe. Keep one continuous loop and alter only
			 * the playback speed.
			 */
			if (action == ActionState.THREESOME_SLOW
				|| action == ActionState.THREESOME_FAST) {
				return state.setAndContinue(THREESOME_LICK);
			}

			if (action == ActionState.THREESOME_CUM) {
				return state.setAndContinue(THREESOME_BACK);
			}

			if (action != ActionState.NONE) {
				return state.setAndContinue(action.animation);
			}

			if (!state.isMoving()) {
				return state.setAndContinue(IDLE);
			}

			return state.getLimbSwingAmount() > 0.55f
				? state.setAndContinue(RUN)
				: state.setAndContinue(WALK);
		});
		controller.setAnimationSpeedHandler(galath ->
			galath.getActionState() == ActionState.THREESOME_FAST ? 1.65 : 1.0
		);

		controller.setSoundKeyframeHandler(event -> {
			String marker = event.getKeyframeData().getSound().toLowerCase();

			if (marker.contains("orgasm") || marker.contains("cum")) playGalathSound("orgasm");
			else if (marker.contains("giggle")) playGalathSound("giggle");
			else if (marker.contains("moan")) playGalathSound("moan");
			else if (marker.contains("charge")) playGalathSound(
				marker.contains("strong") ? "strongcharge" : "lightcharge"
			);
			else if (marker.contains("breath")) playGalathSound("breathing");
		});
		controllers.add(controller);
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return animationCache;
	}

	@Override
	protected void updatePassengerPosition(net.minecraft.entity.Entity passenger, PositionUpdater positionUpdater) {
		super.updatePassengerPosition(passenger, positionUpdater);

		if (passenger instanceof PlayerEntity player) {
			setYaw(player.getYaw());
			setBodyYaw(player.getYaw());
			setHeadYaw(player.getYaw());
		}
	}

	private final class ActionLockGoal extends Goal {
		private ActionLockGoal() {
			setControls(EnumSet.allOf(Control.class));
		}

		@Override
		public boolean canStart() {
			return getActionState() != ActionState.NONE && getActionState() != ActionState.RIDE;
		}

		@Override
		public boolean shouldContinue() {
			return getActionState() != ActionState.NONE && getActionState() != ActionState.RIDE;
		}
	}

	private final class GalathMeleeAttackGoal extends MeleeAttackGoal {
		private GalathMeleeAttackGoal() {
			super(GalathEntity.this, 1.15, true);
		}

		@Override
		public boolean canStart() {
			return getActionState() == ActionState.NONE && super.canStart();
		}

		@Override
		protected void attack(LivingEntity target) {
			if (canAttack(target)) {
				startAction(switch (random.nextInt(3)) {
					case 1 -> ActionState.ATTACK_1;
					case 2 -> ActionState.ATTACK_2;
					default -> ActionState.ATTACK_0;
				});
			}

			super.attack(target);
		}
	}

	private final class DefendOwnerGoal extends Goal {
		@Nullable
		private LivingEntity attacker;

		private DefendOwnerGoal() {
			setControls(EnumSet.of(Control.TARGET));
		}

		@Override
		public boolean canStart() {
			PlayerEntity owner = getOwner();

			if (owner == null || owner.getAttacker() == null) {
				return false;
			}

			int attackedTime = owner.getLastAttackedTime();

			if (attackedTime == lastOwnerAttackedTime) {
				return false;
			}

			attacker = owner.getAttacker();
			lastOwnerAttackedTime = attackedTime;
			return attacker != null && GalathEntity.this.canTarget(attacker);
		}

		@Override
		public void start() {
			setTarget(attacker);
		}
	}

	private final class FollowOwnerGoal extends Goal {
		@Override
		public boolean canStart() {
			PlayerEntity owner = getOwner();
			return getNpcMode() == NpcMode.FOLLOW
				&& getActionState() == ActionState.NONE
				&& owner != null
				&& squaredDistanceTo(owner) > 9.0;
		}

		@Override
		public boolean shouldContinue() {
			PlayerEntity owner = getOwner();
			return getNpcMode() == NpcMode.FOLLOW
				&& getActionState() == ActionState.NONE
				&& owner != null
				&& squaredDistanceTo(owner) > 4.0;
		}

		@Override
		public void tick() {
			PlayerEntity owner = getOwner();

			if (owner == null) {
				return;
			}

			if (squaredDistanceTo(owner) > 576.0) {
				refreshPositionAndAngles(owner.getX(), owner.getY(), owner.getZ(), getYaw(), getPitch());
			} else {
				getNavigation().startMovingTo(owner, 1.1);
			}
		}
	}

	private enum SceneType {
		COWGIRL,
		ANAL,
		THREESOME
	}

	public enum NpcMode {
		WANDER,
		FOLLOW,
		STAY;

		private static NpcMode byOrdinal(int ordinal) {
			NpcMode[] values = values();
			return ordinal >= 0 && ordinal < values.length ? values[ordinal] : WANDER;
		}
	}

	public enum MenuAction {
		COWGIRL,
		ANAL,
		THREESOME,
		RIDE,
		FOLLOW,
		STAY,
		SET_HOME;

		@Nullable
		public static MenuAction byId(int id) {
			MenuAction[] values = values();
			return id >= 0 && id < values.length ? values[id] : null;
		}
	}

	public enum SceneCommand {
		SLOW,
		FAST,
		FINISH,
		EXIT;

		@Nullable
		public static SceneCommand byId(int id) {
			SceneCommand[] values = values();
			return id >= 0 && id < values.length ? values[id] : null;
		}
	}

	public enum ActionState {
		NONE(0, IDLE),
		SUMMON(55, RawAnimation.begin().thenPlay("animation.galath.summon")),
		ATTACK_0(18, RawAnimation.begin().thenPlay("animation.galath.attack0")),
		ATTACK_1(20, RawAnimation.begin().thenPlay("animation.galath.attack1")),
		ATTACK_2(22, RawAnimation.begin().thenPlay("animation.galath.attack2")),
		COWGIRL_INTRO(115, RawAnimation.begin().thenPlay("animation.galath.rape_intro")),
		COWGIRL_SLOW(40, RawAnimation.begin().thenLoop("animation.galath.rape1")),
		COWGIRL_FAST(40, RawAnimation.begin().thenLoop("animation.galath.rape2")),
		COWGIRL_CUM(115, RawAnimation.begin().thenPlay("animation.galath.rape_cum")),
		ANAL_SLOW(40, RawAnimation.begin().thenLoop("animation.galath.corrupt_slow")),
		ANAL_FAST(30, RawAnimation.begin().thenLoop("animation.galath.corrupt_hard")),
		ANAL_CUM(90, RawAnimation.begin().thenPlay("animation.galath.corrupt_cum")),
		THREESOME_SLOW(40, RawAnimation.begin().thenLoop("animation.galath.pussy_licking")),
		THREESOME_FAST(30, RawAnimation.begin().thenLoop("animation.galath.pussy_licking_forward")),
		THREESOME_CUM(80, RawAnimation.begin().thenPlay("animation.galath.pussy_licking_back")),
		RIDE(40, RawAnimation.begin().thenLoop("animation.galath.controlled_flight"));

		private final int durationTicks;
		private final RawAnimation animation;

		ActionState(int durationTicks, RawAnimation animation) {
			this.durationTicks = durationTicks;
			this.animation = animation;
		}

		private static ActionState byOrdinal(int ordinal) {
			ActionState[] values = values();
			return ordinal >= 0 && ordinal < values.length ? values[ordinal] : NONE;
		}

		public boolean isScene() {
			return this == COWGIRL_INTRO
				|| this == COWGIRL_SLOW
				|| this == COWGIRL_FAST
				|| this == COWGIRL_CUM
				|| this == ANAL_SLOW
				|| this == ANAL_FAST
				|| this == ANAL_CUM
				|| this == THREESOME_SLOW
				|| this == THREESOME_FAST
				|| this == THREESOME_CUM;
		}

		public boolean isControllableLoop() {
			return this == COWGIRL_SLOW
				|| this == COWGIRL_FAST
				|| this == ANAL_SLOW
				|| this == ANAL_FAST
				|| this == THREESOME_SLOW
				|| this == THREESOME_FAST;
		}

		public boolean isFastLoop() {
			return this == COWGIRL_FAST || this == ANAL_FAST || this == THREESOME_FAST;
		}
	}
}
