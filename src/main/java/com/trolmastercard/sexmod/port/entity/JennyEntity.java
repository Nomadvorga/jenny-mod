package com.trolmastercard.sexmod.port.entity;

import com.trolmastercard.sexmod.port.network.JennyPayloads;
import com.trolmastercard.sexmod.port.network.JennyNetworking;
import com.trolmastercard.sexmod.port.registry.ModSounds;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.DoorInteractGoal;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.TemptGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.EnderPearlEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.recipe.Ingredient;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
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

public final class JennyEntity extends PathAwareEntity implements GeoEntity {
	private static final Map<UUID, JennyEntity> ACTIVE_SCENES = new HashMap<>();

	private static final TrackedData<Integer> NPC_MODE =
		DataTracker.registerData(JennyEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> ACTION_STATE =
		DataTracker.registerData(JennyEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Integer> ACTION_TICKS =
		DataTracker.registerData(JennyEntity.class, TrackedDataHandlerRegistry.INTEGER);
	private static final TrackedData<Float> SCENE_AROUSAL =
		DataTracker.registerData(JennyEntity.class, TrackedDataHandlerRegistry.FLOAT);
	private static final TrackedData<Boolean> DRESSED =
		DataTracker.registerData(JennyEntity.class, TrackedDataHandlerRegistry.BOOLEAN);
	private static final TrackedData<Optional<UUID>> OWNER_UUID =
		DataTracker.registerData(JennyEntity.class, TrackedDataHandlerRegistry.OPTIONAL_UUID);
	private static final TrackedData<Optional<UUID>> SCENE_PLAYER_UUID =
		DataTracker.registerData(JennyEntity.class, TrackedDataHandlerRegistry.OPTIONAL_UUID);
	private static final TrackedData<ItemStack> OFFERED_ITEM =
		DataTracker.registerData(JennyEntity.class, TrackedDataHandlerRegistry.ITEM_STACK);

	private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.jenny.idle");
	private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.jenny.walk");
	private static final RawAnimation FAST_WALK = RawAnimation.begin().thenLoop("animation.jenny.fastwalk");
	private static final RawAnimation RUN = RawAnimation.begin().thenLoop("animation.jenny.run");
	private static final RawAnimation WAVE = RawAnimation.begin().thenPlay("animation.jenny.wave");
	private static final RawAnimation SIT = RawAnimation.begin().thenLoop("animation.jenny.sit");
	private static final RawAnimation PAYMENT = RawAnimation.begin().thenPlay("animation.jenny.payment");
	private static final RawAnimation THROW_PEARL = RawAnimation.begin().thenPlay("animation.jenny.throwpearl");
	private static final RawAnimation ATTACK_0 = RawAnimation.begin().thenPlay("animation.jenny.attack0");
	private static final RawAnimation ATTACK_1 = RawAnimation.begin().thenPlay("animation.jenny.attack1");
	private static final RawAnimation ATTACK_2 = RawAnimation.begin().thenPlay("animation.jenny.attack2");
	private static final RawAnimation STRIP = RawAnimation.begin().thenPlay("animation.jenny.strip");
	private static final RawAnimation BLOWJOB_INTRO =
		RawAnimation.begin().thenPlay("animation.jenny.blowjobintro");
	private static final RawAnimation BLOWJOB_SUCK =
		RawAnimation.begin().thenLoop("animation.jenny.blowjobsuck");
	private static final RawAnimation BLOWJOB_THRUST =
		RawAnimation.begin().thenLoop("animation.jenny.blowjobthrust");
	private static final RawAnimation BLOWJOB_CUM =
		RawAnimation.begin().thenPlay("animation.jenny.blowjobcum");
	private static final RawAnimation PAIZURI_START =
		RawAnimation.begin().thenPlay("animation.jenny.paizuri_start");
	private static final RawAnimation PAIZURI_SLOW =
		RawAnimation.begin().thenLoop("animation.jenny.paizuri_slow");
	private static final RawAnimation PAIZURI_FAST =
		RawAnimation.begin().thenLoop("animation.jenny.paizuri_fast");
	private static final RawAnimation PAIZURI_CUM =
		RawAnimation.begin().thenPlay("animation.jenny.paizuri_cum");
	private static final RawAnimation DOGGY_GO_BED =
		RawAnimation.begin().thenPlay("animation.jenny.doggygoonbed");
	private static final RawAnimation DOGGY_START =
		RawAnimation.begin().thenPlay("animation.jenny.doggystart");
	private static final RawAnimation DOGGY_SLOW =
		RawAnimation.begin().thenLoop("animation.jenny.doggyslow");
	private static final RawAnimation DOGGY_FAST =
		RawAnimation.begin().thenLoop("animation.jenny.doggyfast_soft");
	private static final RawAnimation DOGGY_CUM =
		RawAnimation.begin().thenPlay("animation.jenny.doggycum");

	@Nullable
	private UUID ownerUuid;
	private BlockPos homePos;
	private float pendingPearlYaw;
	private float pendingPearlPitch;
	private int lastOwnerAttackedTime;
	private Service pendingService = Service.NONE;
	@Nullable
	private UUID pendingScenePlayerUuid;
	@Nullable
	private UUID paymentPlayerUuid;
	@Nullable
	private Vec3d paymentReturnPos;
	private float paymentReturnYaw;
	private float paymentReturnPitch;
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
	private double sceneCameraBaseX;
	private double sceneCameraBaseY;
	private double sceneCameraBaseZ;
	private float sceneCameraBaseYaw;
	private float scenePlayerYaw;
	private float scenePlayerPitch;
	private static final int SCENE_TRANSITION_DURATION = 24;
	private int sceneTransitionTicks;
	private int sceneLoopTick;
	private boolean sceneFastHeld;
	private final AnimatableInstanceCache animationCache = GeckoLibUtil.createInstanceCache(this);

	public JennyEntity(EntityType<? extends PathAwareEntity> type, World world) {
		super(type, world);
		homePos = getBlockPos();

		if (getNavigation() instanceof MobNavigation navigation) {
			navigation.setCanPathThroughDoors(true);
		}
	}

	public static DefaultAttributeContainer.Builder createJennyAttributes() {
		return PathAwareEntity.createMobAttributes()
			.add(EntityAttributes.MAX_HEALTH, 20.0)
			.add(EntityAttributes.MOVEMENT_SPEED, 0.5)
			.add(EntityAttributes.ATTACK_DAMAGE, 4.0)
			.add(EntityAttributes.FOLLOW_RANGE, 30.0)
			.add(EntityAttributes.TEMPT_RANGE, 10.0);
	}

	@Override
	protected void initDataTracker(DataTracker.Builder builder) {
		super.initDataTracker(builder);
		builder.add(NPC_MODE, NpcMode.WANDER.ordinal());
		builder.add(ACTION_STATE, ActionState.NONE.ordinal());
		builder.add(ACTION_TICKS, 0);
		builder.add(SCENE_AROUSAL, 0.0f);
		builder.add(DRESSED, true);
		builder.add(OWNER_UUID, Optional.empty());
		builder.add(SCENE_PLAYER_UUID, Optional.empty());
		builder.add(OFFERED_ITEM, ItemStack.EMPTY);
	}

	@Override
	protected void initGoals() {
		goalSelector.add(0, new SwimGoal(this));
		goalSelector.add(1, new ActionLockGoal());
		goalSelector.add(1, new StayGoal());
		goalSelector.add(2, new JennyMeleeAttackGoal());
		goalSelector.add(2, new TemptGoal(
			this,
			0.4,
			Ingredient.ofItems(Items.EMERALD, Items.DIAMOND, Items.GOLD_INGOT, Items.ENDER_PEARL),
			false
		));
		goalSelector.add(3, new DoorInteractGoal(this) {
			private int closeCountdown;

			@Override
			public boolean canStart() {
				return getNpcMode() != NpcMode.STAY && super.canStart();
			}

			@Override
			public void start() {
				super.start();
				closeCountdown = 10;
				setDoorOpen(true);
			}

			@Override
			public boolean shouldContinue() {
				return closeCountdown > 0;
			}

			@Override
			public void tick() {
				super.tick();
				closeCountdown--;
			}

			@Override
			public void stop() {
				setDoorOpen(false);
				super.stop();
			}
		});
		goalSelector.add(4, new FollowOwnerGoal());
		goalSelector.add(4, new ReturnHomeGoal());
		goalSelector.add(5, new LookAtEntityGoal(this, PlayerEntity.class, 6.0f, 1.0f));
		goalSelector.add(5, new ModeWanderGoal());
		goalSelector.add(6, new LookAroundGoal(this));

		targetSelector.add(1, new RevengeGoal(this) {
			@Override
			public boolean canStart() {
				return getAttacker() != getOwner() && super.canStart();
			}
		});
		targetSelector.add(2, new DefendOwnerGoal());
	}

	@Override
	public void tick() {
		super.tick();

		if (!getWorld().isClient && getActionTicks() > 0) {
			int remainingTicks = getActionTicks();
			ActionState currentAction = getActionState();
			int elapsedTicks = currentAction.durationTicks - remainingTicks;

			if (currentAction.isPartnerScene()) {
				maintainScenePlayer();
			}

			if (currentAction == ActionState.PAYMENT && !maintainPaymentPlayer()) {
				return;
			}

			handleOriginalTimedEvents(currentAction, elapsedTicks);

			if (currentAction == ActionState.THROW_PEARL
				&& remainingTicks == ActionState.THROW_PEARL.durationTicks - 19) {
				throwPendingPearl();
			}

			if (currentAction == ActionState.STRIP
				&& remainingTicks == ActionState.STRIP.durationTicks - 60) {
				setDressed(!isDressed());
			}

			if (currentAction.isControllableLoop()) {
				tickSceneArousal(currentAction);

				if (currentAction.isFastLoop()) {
					dataTracker.set(ACTION_TICKS, remainingTicks - 1);

					if (remainingTicks <= 1) {
						if (sceneFastHeld) {
							dataTracker.set(ACTION_TICKS, currentAction.durationTicks);
						} else {
							startAction(currentAction.slowVariant());
						}
					}
				}

				return;
			}

			dataTracker.set(ACTION_TICKS, remainingTicks - 1);

			if (remainingTicks <= 1) {
				finishAction(currentAction);
			}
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
			player.sendMessage(Text.translatable("message.sexmod.jenny.bonded"), true);
			if (player instanceof ServerPlayerEntity serverPlayer) {
				sendJennyDialogueTo(serverPlayer, "jenny.dialogue.hihi");
			}
			waveAndGreet();
			return ActionResult.SUCCESS_SERVER;
		}

		if (!ownerUuid.equals(player.getUuid())) {
			player.sendMessage(Text.translatable("message.sexmod.jenny.not_owner"), true);
			playJennySound("huh");
			return ActionResult.SUCCESS_SERVER;
		}

		if (getActionState() != ActionState.NONE) {
			if (player instanceof ServerPlayerEntity serverPlayer) {
				sendJennyDialogueTo(serverPlayer, "jenny.dialogue.busy");
			}
			return ActionResult.SUCCESS_SERVER;
		}

		if (player instanceof ServerPlayerEntity serverPlayer) {
			ServerPlayNetworking.send(serverPlayer, new JennyPayloads.OpenMenu(getId()));
		}

		return ActionResult.SUCCESS_SERVER;
	}

	public void handleMenuAction(ServerPlayerEntity player, MenuAction action) {
		if (action == null
			|| ownerUuid == null
			|| !ownerUuid.equals(player.getUuid())
			|| getActionState() != ActionState.NONE) {
			return;
		}

		switch (action) {
			case FOLLOW -> {
				setNpcMode(NpcMode.FOLLOW);
				sendJennyDialogueTo(player, "jenny.dialogue.followme", player.getName().getString());
				playJennySound("happyoh");
			}
			case STOP_FOLLOWING -> {
				setNpcMode(NpcMode.WANDER);
				sendJennyDialogueTo(player, "jenny.dialogue.bye");
				playJennySound("huh");
			}
			case GO_HOME -> {
				setNpcMode(NpcMode.WANDER);
				Vec3d home = Vec3d.ofBottomCenter(homePos);
				getNavigation().startMovingTo(home.x, home.y, home.z, 0.35);
				sendJennyDialogueTo(player, "jenny.dialogue.bye2");
			}
			case SET_HOME -> {
				homePos = getBlockPos();
				player.sendMessage(Text.translatable("message.sexmod.jenny.home_set"), true);
				playJennySound("happyoh");
			}
			case BLOWJOB -> beginPaidService(player, Service.BLOWJOB, Items.EMERALD, 3);
			case BOOBJOB -> beginPaidService(player, Service.BOOBJOB, Items.ENDER_PEARL, 2);
			case DOGGY -> beginPaidService(player, Service.DOGGY, Items.DIAMOND, 2);
			case STRIP_OR_DRESS -> {
				if (isDressed()) {
					beginPaidService(player, Service.STRIP, Items.GOLD_INGOT, 1);
				} else {
					pendingService = Service.NONE;
					startAction(ActionState.STRIP);
				}
			}
		}
	}

	private void beginPaidService(ServerPlayerEntity player, Service service, Item paymentItem, int count) {
		if (!takeItems(player, paymentItem, count)) {
			player.sendMessage(
				Text.translatable(
					"message.sexmod.jenny.missing_payment",
					count,
					new ItemStack(paymentItem).getName()
				),
				true
			);
			playJennySound("hmph");
			return;
		}

		pendingService = service;
		pendingScenePlayerUuid = service.isPartnerScene() ? player.getUuid() : null;
		beginPaymentPlayerLock(player);
		dataTracker.set(OFFERED_ITEM, new ItemStack(paymentItem, count));
		startAction(ActionState.PAYMENT);
	}

	private void beginPaymentPlayerLock(ServerPlayerEntity player) {
		paymentPlayerUuid = player.getUuid();
		paymentReturnPos = player.getPos();
		paymentReturnYaw = player.getYaw();
		paymentReturnPitch = player.getPitch();
		double outwardX = player.getX() - getX();
		double outwardZ = player.getZ() - getZ();
		double outwardLength = Math.sqrt(outwardX * outwardX + outwardZ * outwardZ);

		if (outwardLength < 0.001) {
			double yawRadians = Math.toRadians(player.getYaw());
			outwardX = Math.sin(yawRadians);
			outwardZ = -Math.cos(yawRadians);
		} else {
			outwardX /= outwardLength;
			outwardZ /= outwardLength;
		}

		double paymentDistance = 1.0;
		double paymentX = getX() + outwardX * paymentDistance;
		double paymentY = getY();
		double paymentZ = getZ() + outwardZ * paymentDistance;
		double lookX = getX() - paymentX;
		double lookY = getY() + getHeight() * 0.55
			- (paymentY + player.getEyeHeight(player.getPose()));
		double lookZ = getZ() - paymentZ;
		double lookHorizontal = Math.sqrt(lookX * lookX + lookZ * lookZ);
		float paymentYaw = (float)Math.toDegrees(Math.atan2(-lookX, lookZ));
		float paymentPitch = (float)-Math.toDegrees(Math.atan2(lookY, lookHorizontal));
		float jennyYaw = paymentYaw + 180.0f;

		setYaw(jennyYaw);
		setBodyYaw(jennyYaw);
		setHeadYaw(jennyYaw);
		getNavigation().stop();

		if (getWorld() instanceof ServerWorld serverWorld) {
			player.teleport(
				serverWorld,
				paymentX,
				paymentY,
				paymentZ,
				Set.of(),
				paymentYaw,
				paymentPitch,
				true
			);
		}
	}

	private boolean maintainPaymentPlayer() {
		ServerPlayerEntity player = getPaymentServerPlayer();

		if (player == null || !player.isAlive() || player.getWorld() != getWorld()) {
			clearPaymentPlayerLock();
			pendingService = Service.NONE;
			pendingScenePlayerUuid = null;
			resetAction();
			return false;
		}

		player.setVelocity(Vec3d.ZERO);
		return true;
	}

	@Nullable
	private ServerPlayerEntity getPaymentServerPlayer() {
		if (paymentPlayerUuid == null || !(getWorld() instanceof ServerWorld serverWorld)) {
			return null;
		}

		return serverWorld.getServer().getPlayerManager().getPlayer(paymentPlayerUuid);
	}

	private void clearPaymentPlayerLock() {
		paymentPlayerUuid = null;
		paymentReturnPos = null;
	}

	private boolean takeItems(ServerPlayerEntity player, Item item, int count) {
		if (player.getAbilities().creativeMode) {
			return true;
		}

		if (player.getInventory().count(item) < count) {
			return false;
		}

		int remaining = count;

		for (int slot = 0; slot < player.getInventory().size() && remaining > 0; slot++) {
			ItemStack stack = player.getInventory().getStack(slot);

			if (!stack.isOf(item)) {
				continue;
			}

			int removed = Math.min(stack.getCount(), remaining);
			stack.decrement(removed);
			remaining -= removed;
		}

		player.getInventory().markDirty();
		return remaining == 0;
	}

	private void waveAndGreet() {
		startAction(ActionState.WAVE);
		playJennySound(random.nextBoolean() ? "giggle" : "happyoh");
	}

	private void startAction(ActionState action) {
		if (getActionState() != action) {
			sceneLoopTick = 0;
		}

		dataTracker.set(ACTION_STATE, action.ordinal());
		dataTracker.set(ACTION_TICKS, action.durationTicks);
		getNavigation().stop();
	}

	private void tickSceneArousal(ActionState action) {
		sceneLoopTick++;
		int phase = sceneLoopTick % action.loopPeriodTicks();
		float increment = switch (action) {
			case BLOWJOB_SUCK -> phase == 13 || phase == 73 ? 0.02f : 0.0f;
			case BLOWJOB_THRUST -> phase == 6 ? 0.04f : 0.0f;
			case PAIZURI_SLOW -> phase == 18 ? 0.02f : 0.0f;
			case PAIZURI_FAST -> phase == 2 ? 0.04f : 0.0f;
			case DOGGY_SLOW -> phase == 9 ? 0.00666f : 0.0f;
			case DOGGY_FAST -> phase == 4 ? 0.02f : 0.0f;
			default -> 0.0f;
		};

		if (increment > 0.0f) {
			dataTracker.set(SCENE_AROUSAL, Math.min(1.0f, getSceneArousal() + increment));
		}
	}

	private void handleOriginalTimedEvents(ActionState action, int elapsedTicks) {
		switch (action) {
			case PAYMENT -> {
				if (elapsedTicks == 18) {
					sendJennyDialogue("jenny.dialogue.huh");
					playJennySound("huh", 1);
				} else if (elapsedTicks == 42) {
					sendPlayerDialogue(switch (pendingService) {
						case STRIP -> "jenny.dialogue.showBobsandveganapls";
						case BLOWJOB -> "jenny.dialogue.giveblowjob";
						case DOGGY -> "jenny.dialogue.givesex";
						case BOOBJOB -> "jenny.dialogue.givebooba";
						default -> null;
					});
					playSound(ModSounds.misc("plob", 0), 0.5f, 1.0f);
				} else if (elapsedTicks == 83) {
					sendJennyDialogue("jenny.dialogue.hehe");
					playJennySound("giggle");
				} else if (elapsedTicks == 164) {
					dataTracker.set(OFFERED_ITEM, ItemStack.EMPTY);
				}
			}
			case BLOWJOB_INTRO -> {
				switch (elapsedTicks) {
					case 82 -> {
						sendJennyDialogue("jenny.dialogue.blowjobtext1");
						playJennySound("mmm", 8);
					}
					case 124 -> {
						sendJennyDialogue("jenny.dialogue.blowjobtext2");
						playJennySound("lightbreathing", 8);
					}
					case 162 -> {
						sendJennyDialogue("jenny.dialogue.blowjobtext3");
						playJennySound("aftersessionmoan", 0);
					}
					case 262 -> {
						sendJennyDialogue("jenny.dialogue.blowjobtext4");
						playJennySound("hmph", 1);
					}
					case 302 -> {
						sendJennyDialogue("jenny.dialogue.blowjobtext5");
						playJennySound("lightbreathing", 8);
					}
					case 467 -> {
						sendJennyDialogue("jenny.dialogue.blowjobtext6");
						playJennySound("giggle", 4);
					}
					case 510 -> {
						sendPlayerDialogue("jenny.dialogue.blowjobtext7");
						playSound(ModSounds.misc("plob", 0), 0.5f, 1.0f);
					}
					case 538 -> {
						sendJennyDialogue("jenny.dialogue.blowjobtext8");
						playJennySound("giggle", 2);
					}
					case 722 -> applyOriginalCameraOffset(-0.65, -0.8, -0.25, 60.0f, -3.0f);
					default -> {
					}
				}
			}
			case PAIZURI_START -> {
				if (elapsedTicks == 67) {
					applyOriginalCameraOffset(-0.7, -0.6, 0.2, 60.0f, -3.0f);
				}
			}
			case DOGGY_GO_BED -> {
				if (elapsedTicks == 50) {
					sendJennyDialogue("jenny.dialogue.doggytext1");
					playJennySound("lightbreathing", 9);
				} else if (elapsedTicks == 83) {
					sendJennyDialogue("jenny.dialogue.doggytext2");
					playJennySound("giggle", 0);
				}
			}
			default -> {
			}
		}
	}

	private void sendJennyDialogue(@Nullable String translationKey) {
		sendDialogue(Text.literal("<Jenny> "), translationKey);
	}

	private void sendPlayerDialogue(@Nullable String translationKey) {
		ServerPlayerEntity player = getDialoguePlayer();

		if (player != null) {
			sendDialogue(Text.literal("<" + player.getName().getString() + "> "), translationKey);
		}
	}

	private void sendDialogue(Text prefix, @Nullable String translationKey) {
		if (translationKey == null) {
			return;
		}

		ServerPlayerEntity player = getDialoguePlayer();

		if (player != null) {
			player.sendMessage(prefix.copy().append(Text.translatable(translationKey)), false);
		}
	}

	private void sendJennyDialogueTo(ServerPlayerEntity player, String translationKey, Object... args) {
		player.sendMessage(
			Text.literal("<Jenny> ").append(Text.translatable(translationKey, args)),
			false
		);
	}

	@Nullable
	private ServerPlayerEntity getDialoguePlayer() {
		if (!(getWorld() instanceof ServerWorld serverWorld)) {
			return null;
		}

		UUID uuid = scenePlayerUuid != null ? scenePlayerUuid
			: paymentPlayerUuid != null ? paymentPlayerUuid
			: pendingScenePlayerUuid != null ? pendingScenePlayerUuid
			: ownerUuid;
		return uuid == null ? null : serverWorld.getServer().getPlayerManager().getPlayer(uuid);
	}

	private void finishAction(ActionState action) {
		switch (action) {
			case PAYMENT -> startPendingService();
			case BLOWJOB_INTRO -> startAction(ActionState.BLOWJOB_SUCK);
			case PAIZURI_START -> startAction(ActionState.PAIZURI_SLOW);
			case DOGGY_GO_BED -> startAction(ActionState.DOGGY_START);
			case DOGGY_START -> startAction(ActionState.DOGGY_SLOW);
			case BLOWJOB_CUM, PAIZURI_CUM, DOGGY_CUM -> endPartnerScene();
			default -> {
				dataTracker.set(ACTION_STATE, ActionState.NONE.ordinal());
				dataTracker.set(ACTION_TICKS, 0);
			}
		}
	}

	private void startPendingService() {
		Service service = pendingService;
		pendingService = Service.NONE;

		if (service.isPartnerScene() && !beginPartnerScene(service)) {
			clearPaymentPlayerLock();
			resetAction();
			return;
		}

		clearPaymentPlayerLock();
		dataTracker.set(OFFERED_ITEM, ItemStack.EMPTY);

		switch (service) {
			case BLOWJOB -> startAction(ActionState.BLOWJOB_INTRO);
			case BOOBJOB -> startAction(ActionState.PAIZURI_START);
			case DOGGY -> startAction(ActionState.DOGGY_GO_BED);
			case STRIP -> startAction(ActionState.STRIP);
			default -> resetAction();
		}
	}

	private boolean beginPartnerScene(Service service) {
		if (!(getWorld() instanceof ServerWorld serverWorld) || pendingScenePlayerUuid == null) {
			pendingScenePlayerUuid = null;
			return false;
		}

		ServerPlayerEntity player = serverWorld.getServer().getPlayerManager().getPlayer(pendingScenePlayerUuid);
		pendingScenePlayerUuid = null;

		if (player == null || player.getWorld() != serverWorld || !player.isAlive()) {
			return false;
		}

		JennyEntity previousScene = ACTIVE_SCENES.get(player.getUuid());

		if (previousScene != null && previousScene != this) {
			previousScene.endPartnerScene();
		}

		scenePlayerUuid = player.getUuid();
		dataTracker.set(SCENE_PLAYER_UUID, Optional.of(scenePlayerUuid));
		dataTracker.set(SCENE_AROUSAL, 0.0f);
		sceneLoopTick = 0;
		sceneFastHeld = false;
		boolean hasPaymentReturn = paymentPlayerUuid != null
			&& paymentPlayerUuid.equals(player.getUuid())
			&& paymentReturnPos != null;
		sceneReturnPos = hasPaymentReturn ? paymentReturnPos : player.getPos();
		sceneReturnYaw = hasPaymentReturn ? paymentReturnYaw : player.getYaw();
		sceneReturnPitch = hasPaymentReturn ? paymentReturnPitch : player.getPitch();
		scenePlayerWasInvisible = player.isInvisible();
		scenePlayerHadNoGravity = player.hasNoGravity();
		scenePlayerWasInvulnerable = player.isInvulnerable();
		scenePlayerWasNoClip = player.noClip;

		float jennyYaw = player.getYaw() + 180.0f;
		setYaw(jennyYaw);
		setBodyYaw(jennyYaw);
		setHeadYaw(jennyYaw);

		double radians = Math.toRadians(jennyYaw);

		if (service == Service.DOGGY) {
			// Keep the doggy camera inside the animated partner rig: slightly
			// ahead of its center, without letting it pass through the body.
			// The player and animated partner rig stay on one stable anchor.
			// User camera distance is applied client-side during rendering.
			double distance = JennyNetworking.DOGGY_SCENE_PLAYER_ANCHOR;
			scenePlayerX = getX() - Math.sin(radians) * distance;
			scenePlayerY = getY();
			scenePlayerZ = getZ() + Math.cos(radians) * distance;
			scenePlayerYaw = jennyYaw;
			scenePlayerPitch = 60.0f;
		} else {
			// Keep the introductory kiss visible without placing the camera
			// inside Jenny's head.
			double distance = 0.85;
			scenePlayerX = getX() - Math.sin(radians) * distance;
			scenePlayerY = getY();
			scenePlayerZ = getZ() + Math.cos(radians) * distance;
			scenePlayerYaw = jennyYaw + 180.0f;
			scenePlayerPitch = 8.0f;
		}

		sceneCameraBaseX = scenePlayerX;
		sceneCameraBaseY = scenePlayerY;
		sceneCameraBaseZ = scenePlayerZ;
		sceneCameraBaseYaw = scenePlayerYaw;
		ACTIVE_SCENES.put(player.getUuid(), this);
		player.setNoGravity(true);
		player.setInvulnerable(true);
		player.setInvisible(true);
		player.noClip = true;
		player.setVelocity(Vec3d.ZERO);

		if (service == Service.DOGGY) {
			// Doggy deliberately starts immediately, without the kiss-style
			// camera glide used by the other paid scenes.
			sceneTransitionTicks = 0;
			placeScenePlayer(player, true);
		} else {
			sceneTransitionTicks = SCENE_TRANSITION_DURATION;
			ServerPlayNetworking.send(player, new JennyPayloads.CameraTransition(
				scenePlayerX,
				scenePlayerY + player.getEyeHeight(player.getPose()),
				scenePlayerZ,
				scenePlayerYaw,
				scenePlayerPitch,
				SCENE_TRANSITION_DURATION
			));
		}

		ServerPlayNetworking.send(player, new JennyPayloads.OpenSceneControls(getId()));
		return true;
	}

	private void maintainScenePlayer() {
		ServerPlayerEntity player = getSceneServerPlayer();

		if (player == null || !player.isAlive() || player.getWorld() != getWorld()) {
			endPartnerScene();
			return;
		}

		player.setVelocity(Vec3d.ZERO);
		player.noClip = true;

		if (sceneTransitionTicks > 0) {
			sceneTransitionTicks--;

			if (sceneTransitionTicks <= 0) {
				placeScenePlayer(player, true);
			}

			return;
		}

		if (player.squaredDistanceTo(scenePlayerX, scenePlayerY, scenePlayerZ) > 0.01) {
			placeScenePlayer(player, false);
		}
	}

	private void placeScenePlayer(ServerPlayerEntity player, boolean applyInitialRotation) {
		if (!(getWorld() instanceof ServerWorld serverWorld)) {
			return;
		}

		player.teleport(
			serverWorld,
			scenePlayerX,
			scenePlayerY,
			scenePlayerZ,
			Set.of(),
			applyInitialRotation ? scenePlayerYaw : player.getYaw(),
			applyInitialRotation ? scenePlayerPitch : player.getPitch(),
			true
		);
	}

	public void handleSceneCommand(ServerPlayerEntity player, @Nullable SceneCommand command) {
		if (command == null
			|| scenePlayerUuid == null
			|| !scenePlayerUuid.equals(player.getUuid())
			|| !getActionState().isPartnerScene()) {
			return;
		}

		ActionState action = getActionState();

		switch (command) {
			case SLOW -> {
				sceneFastHeld = false;
			}
			case FAST -> {
				sceneFastHeld = true;

				if (action == ActionState.BLOWJOB_SUCK) {
					startAction(ActionState.BLOWJOB_THRUST);
				} else if (action == ActionState.PAIZURI_SLOW) {
					startAction(ActionState.PAIZURI_FAST);
				} else if (action == ActionState.DOGGY_SLOW) {
					startAction(ActionState.DOGGY_FAST);
				}
			}
			case FINISH -> {
				if (getSceneArousal() < 1.0f) {
					return;
				}

				sceneFastHeld = false;

				if (action == ActionState.BLOWJOB_SUCK || action == ActionState.BLOWJOB_THRUST) {
					scenePlayerX = sceneCameraBaseX;
					scenePlayerY = sceneCameraBaseY;
					scenePlayerZ = sceneCameraBaseZ;
					scenePlayerYaw = sceneCameraBaseYaw;
					scenePlayerPitch = 70.0f;
					placeScenePlayer(player, true);
					startAction(ActionState.BLOWJOB_CUM);
				} else if (action == ActionState.PAIZURI_SLOW || action == ActionState.PAIZURI_FAST) {
					startAction(ActionState.PAIZURI_CUM);
				} else if (action == ActionState.DOGGY_SLOW || action == ActionState.DOGGY_FAST) {
					startAction(ActionState.DOGGY_CUM);
				}
			}
			case EXIT -> endPartnerScene();
		}
	}

	private void applyOriginalCameraOffset(
		double lateral,
		double vertical,
		double forward,
		float yawOffset,
		float pitch
	) {
		ServerPlayerEntity player = getSceneServerPlayer();

		if (player == null) {
			return;
		}

		double radians = Math.toRadians(sceneCameraBaseYaw);
		double sideRadians = Math.toRadians(sceneCameraBaseYaw + 90.0f);
		scenePlayerX = sceneCameraBaseX
			- Math.sin(sideRadians) * lateral
			- Math.sin(radians) * forward;
		scenePlayerY = sceneCameraBaseY + vertical;
		scenePlayerZ = sceneCameraBaseZ
			+ Math.cos(sideRadians) * lateral
			+ Math.cos(radians) * forward;
		scenePlayerYaw = sceneCameraBaseYaw + yawOffset;
		scenePlayerPitch = pitch;
		placeScenePlayer(player, true);
	}

	private void endPartnerScene() {
		ServerPlayerEntity player = getSceneServerPlayer();
		sceneTransitionTicks = 0;
		sceneLoopTick = 0;
		sceneFastHeld = false;
		dataTracker.set(SCENE_AROUSAL, 0.0f);

		if (player != null) {
			ServerPlayNetworking.send(player, new JennyPayloads.CloseSceneControls(getId()));
			restoreScenePlayer(player);
		}

		if (scenePlayerUuid != null) {
			ACTIVE_SCENES.remove(scenePlayerUuid, this);
		}

		scenePlayerUuid = null;
		dataTracker.set(SCENE_PLAYER_UUID, Optional.empty());
		sceneReturnPos = null;
		resetAction();
	}

	private void restoreScenePlayer(ServerPlayerEntity player) {
		player.setInvisible(scenePlayerWasInvisible);
		player.setNoGravity(scenePlayerHadNoGravity);
		player.setInvulnerable(scenePlayerWasInvulnerable);
		player.noClip = scenePlayerWasNoClip;
		player.setVelocity(Vec3d.ZERO);

		if (sceneReturnPos != null
			&& player.isAlive()
			&& getWorld() instanceof ServerWorld serverWorld
			&& player.getWorld() == serverWorld) {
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

	@Nullable
	private ServerPlayerEntity getSceneServerPlayer() {
		if (scenePlayerUuid == null || !(getWorld() instanceof ServerWorld serverWorld)) {
			return null;
		}

		return serverWorld.getServer().getPlayerManager().getPlayer(scenePlayerUuid);
	}

	public static void endSceneForDisconnect(ServerPlayerEntity player) {
		JennyEntity jenny = ACTIVE_SCENES.get(player.getUuid());

		if (jenny != null) {
			jenny.endPartnerScene();
		}
	}

	private void resetAction() {
		dataTracker.set(ACTION_STATE, ActionState.NONE.ordinal());
		dataTracker.set(ACTION_TICKS, 0);
		dataTracker.set(OFFERED_ITEM, ItemStack.EMPTY);
		clearPaymentPlayerLock();
	}

	private void throwPendingPearl() {
		if (!(getWorld() instanceof ServerWorld serverWorld)) {
			return;
		}

		ItemStack pearlStack = new ItemStack(Items.ENDER_PEARL);
		EnderPearlEntity pearl = new EnderPearlEntity(serverWorld, this, pearlStack);
		pearl.setPosition(getX(), getEyeY() - 0.1, getZ());
		pearl.setVelocity(this, pendingPearlPitch, pendingPearlYaw, 0.0f, 1.4f, 1.0f);
		serverWorld.spawnEntity(pearl);
		playSound(SoundEvents.ENTITY_ENDER_PEARL_THROW, 1.0f, 0.95f + random.nextFloat() * 0.1f);
	}

	private void playJennySound(String category) {
		int count = ModSounds.count(category);

		if (count > 0) {
			playJennySound(category, random.nextInt(count));
		}
	}

	private void playJennySound(String category, int index) {
		int count = ModSounds.count(category);

		if (count > 0) {
			playSound(ModSounds.jenny(category, Math.floorMod(index, count)), 0.85f, 1.0f);
		}
	}

	private void playMiscSound(String category, float volume) {
		int count = ModSounds.miscCount(category);

		if (count > 0) {
			playSound(ModSounds.misc(category, random.nextInt(count)), volume, 1.0f);
		}
	}

	@Nullable
	public PlayerEntity getOwner() {
		UUID uuid = getWorld().isClient ? dataTracker.get(OWNER_UUID).orElse(null) : ownerUuid;

		if (uuid == null) {
			return null;
		}

		return getWorld().getPlayerByUuid(uuid);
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

	public ItemStack getOfferedItem() {
		return dataTracker.get(OFFERED_ITEM);
	}

	public boolean shouldRenderOfferedItem() {
		if (getActionState() != ActionState.PAYMENT || getOfferedItem().isEmpty()) {
			return false;
		}

		int elapsed = ActionState.PAYMENT.durationTicks - getActionTicks();
		return elapsed >= 2 && elapsed < 164;
	}

	private void setOwnerUuid(UUID uuid) {
		ownerUuid = uuid;
		dataTracker.set(OWNER_UUID, Optional.of(uuid));
	}

	public NpcMode getNpcMode() {
		int ordinal = dataTracker.get(NPC_MODE);
		NpcMode[] values = NpcMode.values();
		return ordinal >= 0 && ordinal < values.length ? values[ordinal] : NpcMode.WANDER;
	}

	public void setNpcMode(NpcMode mode) {
		dataTracker.set(NPC_MODE, mode.ordinal());
	}

	public int getActionTicks() {
		return dataTracker.get(ACTION_TICKS);
	}

	public ActionState getActionState() {
		return ActionState.byOrdinal(dataTracker.get(ACTION_STATE));
	}

	public boolean isDressed() {
		return dataTracker.get(DRESSED);
	}

	private void setDressed(boolean dressed) {
		dataTracker.set(DRESSED, dressed);
	}

	@Override
	public void writeCustomDataToNbt(NbtCompound nbt) {
		super.writeCustomDataToNbt(nbt);
		nbt.putInt("JennyNpcMode", getNpcMode().ordinal());
		nbt.putBoolean("JennyDressed", isDressed());
		nbt.putInt("JennyHomeX", homePos.getX());
		nbt.putInt("JennyHomeY", homePos.getY());
		nbt.putInt("JennyHomeZ", homePos.getZ());

		if (ownerUuid != null) {
			nbt.putUuid("JennyOwner", ownerUuid);
		}
	}

	@Override
	public void readCustomDataFromNbt(NbtCompound nbt) {
		super.readCustomDataFromNbt(nbt);
		setNpcMode(NpcMode.byOrdinal(nbt.getInt("JennyNpcMode")));
		setDressed(!nbt.contains("JennyDressed") || nbt.getBoolean("JennyDressed"));

		if (nbt.contains("JennyHomeX")) {
			homePos = new BlockPos(
				nbt.getInt("JennyHomeX"),
				nbt.getInt("JennyHomeY"),
				nbt.getInt("JennyHomeZ")
			);
		} else {
			homePos = getBlockPos();
		}

		if (nbt.containsUuid("JennyOwner")) {
			setOwnerUuid(nbt.getUuid("JennyOwner"));
		}
	}

	@Override
	public void onDeath(DamageSource damageSource) {
		if (!getWorld().isClient && scenePlayerUuid != null) {
			endPartnerScene();
		}

		super.onDeath(damageSource);
	}

	@Override
	public void remove(RemovalReason reason) {
		if (!getWorld().isClient && scenePlayerUuid != null) {
			endPartnerScene();
		}

		super.remove(reason);
	}

	@Override
	public boolean damage(ServerWorld world, DamageSource source, float amount) {
		ActionState action = getActionState();

		if (action == ActionState.PAYMENT || action.isPartnerScene()) {
			return false;
		}

		return super.damage(world, source, amount);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return ModSounds.jenny("lightbreathing", random.nextInt(ModSounds.count("lightbreathing")));
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.jenny("hmph", random.nextInt(ModSounds.count("hmph")));
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.jenny("sadoh", random.nextInt(ModSounds.count("sadoh")));
	}

	@Override
	public int getMinAmbientSoundDelay() {
		return 220;
	}

	@Override
	public boolean canImmediatelyDespawn(double distanceSquared) {
		return false;
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
		AnimationController<JennyEntity> movementController = new AnimationController<>(this, "movement", 4, state -> {
			if (getActionState() != ActionState.NONE) {
				return state.setAndContinue(getActionState().animation);
			}

			if (getNpcMode() == NpcMode.STAY) {
				return state.setAndContinue(SIT);
			}

			if (!state.isMoving()) {
				return state.setAndContinue(IDLE);
			}

			if (state.getLimbSwingAmount() > 0.7f) {
				return state.setAndContinue(RUN);
			}

			if (state.getLimbSwingAmount() > 0.35f) {
				return state.setAndContinue(FAST_WALK);
			}

			return state.setAndContinue(WALK);
		});

		movementController.setSoundKeyframeHandler(event -> {
			String marker = event.getKeyframeData().getSound();

			switch (marker) {
				case "idle" -> playJennySound(random.nextInt(4) == 0 ? "sigh" : "lightbreathing");
				case "paymentMSG4" -> playMiscSound("plob", 0.25f);
				case "paymentMSG1", "paymentMSG2", "paymentMSG3",
					"bjiMSG1", "bjiMSG2", "bjiMSG3", "bjiMSG4", "bjiMSG5",
					"bjiMSG6", "bjiMSG7", "bjiMSG8", "bjiMSG9", "bjiMSG10",
					"doggyGoOnBedMSG2", "doggyGoOnBedMSG3", "boobjob_camera" -> {
					// These are fired on the authoritative server tick so every
					// nearby player receives one, and only one, copy.
				}
				case "bjiMSG11", "bjiMSG12" -> {
					if (random.nextInt(5) == 0) {
						playJennySound("bjmoan");
					}
					playJennySound("lipsound");
				}
				case "bjtMSG1" -> {
					playJennySound("mmm");
					playJennySound("lipsound");
				}
				case "bjcMSG1" -> playJennySound("bjmoan", 1);
				case "bjcMSG2" -> playJennySound("bjmoan", 7);
				case "bjcMSG3" -> playJennySound("aftersessionmoan", 1);
				case "bjcMSG4" -> playJennySound("lightbreathing", 0);
				case "bjcMSG5" -> playJennySound("lightbreathing", 1);
				case "bjcMSG6" -> playJennySound("lightbreathing", 2);
				case "bjcMSG7" -> playJennySound("lightbreathing", 3);
				case "stripMSG1" -> playJennySound("huh");
				case "becomeNude" -> playJennySound("sigh");
				case "doggyGoOnBedMSG1" -> playMiscSound("bedrustle", 1.0f);
				case "doggyGoOnBedMSG4" -> playMiscSound("slap", 0.75f);
				case "doggystartMSG1" -> playMiscSound("slap", 0.75f);
				case "doggystartMSG3" -> playSound(ModSounds.misc("touch", 0), 1.0f, 1.0f);
				case "doggystartMSG4" -> playSound(ModSounds.misc("touch", 1), 1.0f, 1.0f);
				case "doggystartMSG5" -> {
					playSound(ModSounds.misc("bedrustle", 1), 0.5f, 1.0f);
					playJennySound("mmm", 1);
				}
				case "doggyslowMSG1" -> {
					playMiscSound("smallinserts", 1.0f);
					playJennySound("mmm", 1);
				}
				case "doggyslowMSG2" -> {
					playMiscSound("pounding", 0.33f);
					playJennySound("moan");
				}
				case "doggyfastMSG1" -> {
					playMiscSound("pounding", 0.75f);

					if (random.nextBoolean()) {
						playJennySound("ahh");
					} else {
						playJennySound(random.nextBoolean() ? "moan" : "heavybreathing");
					}
				}
				case "doggycumMSG1" -> {
					playSound(ModSounds.misc("cuminflation", 0), 2.0f, 1.0f);
					playMiscSound("pounding", 2.0f);
					playJennySound("moan");
				}
				case "doggycumMSG2" -> playJennySound("heavybreathing", 4);
				case "doggycumMSG3" -> playJennySound("heavybreathing", 5);
				case "doggycumMSG4" -> playJennySound("heavybreathing", 6);
				case "doggycumMSG5" -> playJennySound("heavybreathing", 7);
				case "paizuriFastMSG1" -> {
					playMiscSound("pounding", 1.0f);
					playJennySound(random.nextBoolean() ? "mmm" : "ahh");
				}
				case "paizuriSlowMSG1", "paizuriStartMSG1" -> playMiscSound("pounding", 1.0f);
				case "attackSound" ->
					playSound(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 0.8f, 0.95f + random.nextFloat() * 0.1f);
				default -> {
				}
			}
		});

		controllers.add(movementController);
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return animationCache;
	}

	public enum NpcMode {
		WANDER("mode.sexmod.jenny.wander"),
		FOLLOW("mode.sexmod.jenny.follow"),
		STAY("mode.sexmod.jenny.stay");

		private final String translationKey;

		NpcMode(String translationKey) {
			this.translationKey = translationKey;
		}

		private NpcMode next() {
			return values()[(ordinal() + 1) % values().length];
		}

		private static NpcMode byOrdinal(int ordinal) {
			NpcMode[] values = values();
			return ordinal >= 0 && ordinal < values.length ? values[ordinal] : WANDER;
		}
	}

	public enum ActionState {
		NONE(0, IDLE),
		WAVE(72, JennyEntity.WAVE),
		PAYMENT(187, JennyEntity.PAYMENT),
		THROW_PEARL(92, JennyEntity.THROW_PEARL),
		ATTACK_0(8, JennyEntity.ATTACK_0),
		ATTACK_1(11, JennyEntity.ATTACK_1),
		ATTACK_2(11, JennyEntity.ATTACK_2),
		STRIP(101, JennyEntity.STRIP),
		BLOWJOB_INTRO(986, JennyEntity.BLOWJOB_INTRO),
		BLOWJOB_SUCK(160, JennyEntity.BLOWJOB_SUCK),
		BLOWJOB_THRUST(35, JennyEntity.BLOWJOB_THRUST),
		BLOWJOB_CUM(236, JennyEntity.BLOWJOB_CUM),
		PAIZURI_START(174, JennyEntity.PAIZURI_START),
		PAIZURI_SLOW(160, JennyEntity.PAIZURI_SLOW),
		PAIZURI_FAST(22, JennyEntity.PAIZURI_FAST),
		PAIZURI_CUM(230, JennyEntity.PAIZURI_CUM),
		DOGGY_GO_BED(131, JennyEntity.DOGGY_GO_BED),
		DOGGY_START(199, JennyEntity.DOGGY_START),
		DOGGY_SLOW(160, JennyEntity.DOGGY_SLOW),
		DOGGY_FAST(22, JennyEntity.DOGGY_FAST),
		DOGGY_CUM(134, JennyEntity.DOGGY_CUM);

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

		public boolean isPartnerScene() {
			return switch (this) {
				case BLOWJOB_INTRO, BLOWJOB_SUCK, BLOWJOB_THRUST, BLOWJOB_CUM,
					PAIZURI_START, PAIZURI_SLOW, PAIZURI_FAST, PAIZURI_CUM,
					DOGGY_GO_BED, DOGGY_START, DOGGY_SLOW, DOGGY_FAST, DOGGY_CUM -> true;
				default -> false;
			};
		}

		public boolean isDoggyScene() {
			return switch (this) {
				case DOGGY_GO_BED, DOGGY_START, DOGGY_SLOW, DOGGY_FAST, DOGGY_CUM -> true;
				default -> false;
			};
		}

		public boolean isControllableLoop() {
			return switch (this) {
				case BLOWJOB_SUCK, BLOWJOB_THRUST,
					PAIZURI_SLOW, PAIZURI_FAST,
					DOGGY_SLOW, DOGGY_FAST -> true;
				default -> false;
			};
		}

		public boolean isSlowLoop() {
			return this == BLOWJOB_SUCK || this == PAIZURI_SLOW || this == DOGGY_SLOW;
		}

		public boolean isFastLoop() {
			return this == BLOWJOB_THRUST || this == PAIZURI_FAST || this == DOGGY_FAST;
		}

		private int loopPeriodTicks() {
			return switch (this) {
				case BLOWJOB_SUCK -> 121;
				case BLOWJOB_THRUST -> 35;
				case PAIZURI_SLOW -> 68;
				case PAIZURI_FAST, DOGGY_FAST -> 22;
				case DOGGY_SLOW -> 46;
				default -> 1;
			};
		}

		private ActionState slowVariant() {
			return switch (this) {
				case BLOWJOB_THRUST -> BLOWJOB_SUCK;
				case PAIZURI_FAST -> PAIZURI_SLOW;
				case DOGGY_FAST -> DOGGY_SLOW;
				default -> this;
			};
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

	public enum MenuAction {
		FOLLOW,
		STOP_FOLLOWING,
		GO_HOME,
		SET_HOME,
		BLOWJOB,
		BOOBJOB,
		DOGGY,
		STRIP_OR_DRESS;

		@Nullable
		public static MenuAction byId(int id) {
			MenuAction[] values = values();
			return id >= 0 && id < values.length ? values[id] : null;
		}
	}

	private enum Service {
		NONE,
		BLOWJOB,
		BOOBJOB,
		DOGGY,
		STRIP;

		private boolean isPartnerScene() {
			return this == BLOWJOB || this == BOOBJOB || this == DOGGY;
		}
	}

	private final class ActionLockGoal extends Goal {
		private ActionLockGoal() {
			setControls(EnumSet.of(Control.MOVE, Control.LOOK, Control.JUMP));
		}

		@Override
		public boolean canStart() {
			return getActionState() != ActionState.NONE;
		}

		@Override
		public boolean shouldContinue() {
			return getActionState() != ActionState.NONE;
		}

		@Override
		public void start() {
			getNavigation().stop();
		}

		@Override
		public void tick() {
			getNavigation().stop();
		}
	}

	private final class JennyMeleeAttackGoal extends MeleeAttackGoal {
		private JennyMeleeAttackGoal() {
			super(JennyEntity.this, 0.5, true);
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
			return attacker.isAlive() && attacker != JennyEntity.this;
		}

		@Override
		public void start() {
			PlayerEntity owner = getOwner();

			if (owner != null && attacker != null) {
				setTarget(attacker);
				lastOwnerAttackedTime = owner.getLastAttackedTime();
			}
		}

		@Override
		public boolean shouldContinue() {
			return attacker != null
				&& attacker.isAlive()
				&& getTarget() == attacker
				&& squaredDistanceTo(attacker) < 1024.0;
		}

		@Override
		public void stop() {
			attacker = null;
		}
	}

	private final class StayGoal extends Goal {
		private StayGoal() {
			setControls(EnumSet.of(Control.MOVE, Control.JUMP));
		}

		@Override
		public boolean canStart() {
			return getNpcMode() == NpcMode.STAY;
		}

		@Override
		public boolean shouldContinue() {
			return getNpcMode() == NpcMode.STAY;
		}

		@Override
		public void start() {
			getNavigation().stop();
		}

		@Override
		public void tick() {
			getNavigation().stop();
		}
	}

	private final class FollowOwnerGoal extends Goal {
		@Nullable
		private PlayerEntity owner;

		private FollowOwnerGoal() {
			setControls(EnumSet.of(Control.MOVE, Control.LOOK));
		}

		@Override
		public boolean canStart() {
			owner = getOwner();
			return getNpcMode() == NpcMode.FOLLOW
				&& owner != null
				&& !owner.isSpectator()
				&& squaredDistanceTo(owner) > 9.0;
		}

		@Override
		public boolean shouldContinue() {
			return getNpcMode() == NpcMode.FOLLOW
				&& owner != null
				&& owner.isAlive()
				&& squaredDistanceTo(owner) > 4.0;
		}

		@Override
		public void stop() {
			owner = null;
			getNavigation().stop();
		}

		@Override
		public void tick() {
			if (owner == null) {
				return;
			}

			getLookControl().lookAt(owner, 10.0f, getMaxLookPitchChange());

			if (squaredDistanceTo(owner) > 1024.0 && owner instanceof ServerPlayerEntity) {
				refreshPositionAndAngles(owner.getX(), owner.getY(), owner.getZ(), getYaw(), getPitch());
				getNavigation().stop();
			} else {
				// Matches the original Jenny tempt/follow navigation speed.
				getNavigation().startMovingTo(owner, 0.4);
			}
		}
	}

	private final class ReturnHomeGoal extends Goal {
		private ReturnHomeGoal() {
			setControls(EnumSet.of(Control.MOVE));
		}

		@Override
		public boolean canStart() {
			return getNpcMode() == NpcMode.WANDER
				&& homePos != null
				&& getBlockPos().getSquaredDistance(homePos) > 256.0;
		}

		@Override
		public boolean shouldContinue() {
			return getNpcMode() == NpcMode.WANDER
				&& !getNavigation().isIdle()
				&& getBlockPos().getSquaredDistance(homePos) > 16.0;
		}

		@Override
		public void start() {
			Vec3d target = Vec3d.ofBottomCenter(homePos);
			getNavigation().startMovingTo(target.x, target.y, target.z, 0.55);
		}
	}

	private final class ModeWanderGoal extends WanderAroundFarGoal {
		private ModeWanderGoal() {
			super(JennyEntity.this, 0.35);
		}

		@Override
		public boolean canStart() {
			return getNpcMode() == NpcMode.WANDER && super.canStart();
		}

		@Override
		public boolean shouldContinue() {
			return getNpcMode() == NpcMode.WANDER && super.shouldContinue();
		}
	}
}
