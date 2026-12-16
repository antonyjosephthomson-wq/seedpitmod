package com.antony.smartseed;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.Set;

@Mod(SmartSeedMod.MOD_ID)
public class SmartSeedMod {
    public static final String MOD_ID = "smartseed";

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    // --- BLOCKS (Omni > Nokia > Bedrock > Obsidian > False Bedrock) ---
    public static final RegistryObject<Block> OMNI_BLOCK = BLOCKS.register("omni_block",
        () -> new Block(BlockBehaviour.Properties.of().strength(2000.0F, 10000000.0F).requiresCorrectToolForDrops().sound(SoundType.AMETHYST)));
    public static final RegistryObject<Block> NOKIA_BLOCK = BLOCKS.register("nokia_block",
        () -> new Block(BlockBehaviour.Properties.of().strength(800.0F, 5000000.0F).requiresCorrectToolForDrops().sound(SoundType.ANVIL)));
    public static final RegistryObject<Block> FALSE_BEDROCK = BLOCKS.register("false_bedrock",
        () -> new Block(BlockBehaviour.Properties.of().strength(0.1F, 0.1F).sound(SoundType.WOOL)));

    // --- PICKAXES ---
    public static final Tier NOKIA_TIER = new ForgeTier(5, 9999, 45.0F, 6.0F, 20, null, () -> Ingredient.EMPTY);
    public static final Tier OMNI_TIER = new ForgeTier(6, 99999, 2500.0F, 12.0F, 30, null, () -> Ingredient.EMPTY);

    public static final RegistryObject<Item> NOKIA_PICKAXE = ITEMS.register("nokia_pickaxe",
        () -> new PickaxeItem(NOKIA_TIER, 2, -2.4F, new Item.Properties()) {
            @Override public float getDestroySpeed(ItemStack s, BlockState st) {
                if (st.is(Blocks.BEDROCK)) return 1800.0F;
                if (st.is(NOKIA_BLOCK.get())) return 900.0F;
                return super.getDestroySpeed(s, st);
            }
        });

    public static final RegistryObject<Item> OMNI_PICKAXE = ITEMS.register("omni_pickaxe",
        () -> new PickaxeItem(OMNI_TIER, 4, -2.0F, new Item.Properties()) {
            @Override public float getDestroySpeed(ItemStack s, BlockState st) {
                if (st.is(OMNI_BLOCK.get()) || st.is(NOKIA_BLOCK.get()) || st.is(Blocks.BEDROCK)) return 6000.0F;
                return super.getDestroySpeed(s, st);
            }
        });

    // --- BLOCK ITEMS ---
    public static final RegistryObject<Item> OMNI_BLOCK_ITEM = ITEMS.register("omni_block", () -> new BlockItem(OMNI_BLOCK.get(), new Item.Properties()));
    public static final RegistryObject<Item> NOKIA_BLOCK_ITEM = ITEMS.register("nokia_block", () -> new BlockItem(NOKIA_BLOCK.get(), new Item.Properties()));
    public static final RegistryObject<Item> FALSE_BEDROCK_ITEM = ITEMS.register("false_bedrock", () -> new BlockItem(FALSE_BEDROCK.get(), new Item.Properties()));

    // --- ENTITIES ---
    public static final RegistryObject<EntityType<SeedMob>> SEED = ENTITIES.register("seed",
        () -> EntityType.Builder.of(SeedMob::new, MobCategory.CREATURE).sized(0.85F, 0.85F).build("seed"));
    public static final RegistryObject<EntityType<KevinMob>> KEVIN = ENTITIES.register("kevin",
        () -> EntityType.Builder.of(KevinMob::new, MobCategory.MONSTER).sized(0.85F, 0.85F).build("kevin"));
    public static final RegistryObject<EntityType<SeedVillagerMob>> SEED_VILLAGER = ENTITIES.register("seed_villager",
        () -> EntityType.Builder.of(SeedVillagerMob::new, MobCategory.CREATURE).sized(0.85F, 0.85F).build("seed_villager"));
    public static final RegistryObject<EntityType<SeedPersonMob>> SEED_PERSON = ENTITIES.register("seed_person",
        () -> EntityType.Builder.of(SeedPersonMob::new, MobCategory.CREATURE).sized(0.9F, 1.0F).build("seed_person"));

    // --- SPAWN EGGS ---
    public static final RegistryObject<Item> SEED_SPAWN_EGG = ITEMS.register("seed_spawn_egg",
        () -> new ForgeSpawnEggItem(SEED, 0xFBE38D, 0x291B12, new Item.Properties()));
    public static final RegistryObject<Item> KEVIN_SPAWN_EGG = ITEMS.register("kevin_spawn_egg",
        () -> new ForgeSpawnEggItem(KEVIN, 0x1C1212, 0xEF4444, new Item.Properties()));
    public static final RegistryObject<Item> SEED_VILLAGER_SPAWN_EGG = ITEMS.register("seed_villager_spawn_egg",
        () -> new ForgeSpawnEggItem(SEED_VILLAGER, 0xA678F2, 0x38BDF8, new Item.Properties()));
    public static final RegistryObject<Item> SEED_PERSON_SPAWN_EGG = ITEMS.register("seed_person_spawn_egg",
        () -> new ForgeSpawnEggItem(SEED_PERSON, 0xFBCFE8, 0x99F6E4, new Item.Properties()));

    // --- CREATIVE MODE TAB ---
    public static final RegistryObject<CreativeModeTab> SEEDPIT_TAB = TABS.register("seedpit_tab",
        () -> CreativeModeTab.builder()
            .title(Component.literal("Seedpit Mod"))
            .icon(() -> new ItemStack(OMNI_PICKAXE.get()))
            .displayItems((params, output) -> {
                output.accept(OMNI_BLOCK_ITEM.get());
                output.accept(NOKIA_BLOCK_ITEM.get());
                output.accept(FALSE_BEDROCK_ITEM.get());
                output.accept(OMNI_PICKAXE.get());
                output.accept(NOKIA_PICKAXE.get());
                output.accept(SEED_SPAWN_EGG.get());
                output.accept(KEVIN_SPAWN_EGG.get());
                output.accept(SEED_VILLAGER_SPAWN_EGG.get());
                output.accept(SEED_PERSON_SPAWN_EGG.get());
            }).build());

    public SmartSeedMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        TABS.register(bus);
        bus.addListener(this::registerAttributes);
    }

    private void registerAttributes(EntityAttributeCreationEvent e) {
        e.put(SEED.get(), PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.ATTACK_DAMAGE, 4).build());
        e.put(KEVIN.get(), Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 35).add(Attributes.MOVEMENT_SPEED, 0.35).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.FOLLOW_RANGE, 32.0).build());
        e.put(SEED_VILLAGER.get(), PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.25).build());
        e.put(SEED_PERSON.get(), PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.26).build());
    }

    // ========================================================================
    // 2. MOBS (Stage 0 -> 5 -> Overworld -> Nether -> End -> Seedpit Planet!)
    // ========================================================================
    public static class SeedMob extends PathfinderMob {
        private static final EntityDataAccessor<Integer> SHELL_STAGE = SynchedEntityData.defineId(SeedMob.class, EntityDataSerializers.INT);
        public SeedMob(EntityType<? extends PathfinderMob> t, Level l) { super(t, l); }

        @Override protected void defineSynchedData() {
            super.defineSynchedData();
            this.entityData.define(SHELL_STAGE, 0);
        }

        public int getShellStage() { return this.entityData.get(SHELL_STAGE); }
        public void setShellStage(int stage) { this.entityData.set(SHELL_STAGE, Math.max(0, Math.min(5, stage))); }

        @Override protected void registerGoals() {
            this.goalSelector.addGoal(0, new FloatGoal(this));
            this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.15D, false));
            this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 1.0D));
            this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
            this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
            this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, KevinMob.class, true));
        }

        private void buildSeedpitPlanet(ServerLevel world, BlockPos center) {
            // Build a 3D spherical Seedpit Planet (radius 7) in the Seedpit Universe!
            int radius = 7;
            BlockState[] planetPalette = {
                Blocks.YELLOW_CONCRETE.defaultBlockState(),
                Blocks.GOLD_BLOCK.defaultBlockState(),
                Blocks.AMETHYST_BLOCK.defaultBlockState(),
                Blocks.PRISMARINE.defaultBlockState(),
                Blocks.EMERALD_BLOCK.defaultBlockState()
            };
            BlockState crust = planetPalette[this.random.nextInt(planetPalette.length)];

            for (int dx = -radius; dx <= radius; dx++) {
                for (int dy = -radius; dy <= radius; dy++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                        BlockPos pos = center.offset(dx, dy - radius, dz);
                        if (dist <= radius) {
                            if (dy >= radius - 1 && Math.abs(dx) <= 4 && Math.abs(dz) <= 4) {
                                world.setBlock(pos, Blocks.GRASS_BLOCK.defaultBlockState(), 3);
                            } else if (dist >= radius - 1.5) {
                                world.setBlock(pos, crust, 3);
                            } else {
                                world.setBlock(pos, Blocks.GLOWSTONE.defaultBlockState(), 3);
                            }
                        }
                    }
                }
            }
            // Clear air dome above the Seedpit Planet landing zone
            for (int dx = -5; dx <= 5; dx++) {
                for (int dy = 0; dy <= 5; dy++) {
                    for (int dz = -5; dz <= 5; dz++) {
                        world.setBlock(center.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
            // Populate the Seedpit Planet with Seed Villagers & Seed People!
            for (int i = 0; i < 3; i++) {
                SeedVillagerMob villager = SEED_VILLAGER.get().create(world);
                if (villager != null) {
                    villager.moveTo(center.getX() + (i - 1) * 2.0, center.getY(), center.getZ() - 2.0, 0, 0);
                    world.addFreshEntity(villager);
                }
                SeedPersonMob person = SEED_PERSON.get().create(world);
                if (person != null) {
                    person.moveTo(center.getX() + (i - 1) * 2.0, center.getY(), center.getZ() + 2.0, 0, 0);
                    world.addFreshEntity(person);
                }
            }
        }

        private void warpToNextWorld(ServerLevel currentLevel) {
            int rx = this.random.nextInt(20000) - 10000;
            int rz = this.random.nextInt(20000) - 10000;
            ServerLevel targetWorld;
            int ry;
            boolean isSeedpitPlanet = false;
            String worldName;

            // Progress through vanilla dimensions: Overworld -> Nether -> End -> Seedpit Planet!
            if (currentLevel.dimension() == Level.OVERWORLD) {
                targetWorld = currentLevel.getServer().getLevel(Level.NETHER);
                if (targetWorld == null) targetWorld = currentLevel;
                ry = 75;
                worldName = "The Nether";
            } else if (currentLevel.dimension() == Level.NETHER) {
                targetWorld = currentLevel.getServer().getLevel(Level.END);
                if (targetWorld == null) targetWorld = currentLevel;
                ry = 70;
                worldName = "The End";
            } else {
                // Out of vanilla dimensions -> Launch to a Seedpit Planet in the Seedpit Universe!
                targetWorld = currentLevel.getServer().getLevel(Level.END);
                if (targetWorld == null) targetWorld = currentLevel;
                ry = 240;
                isSeedpitPlanet = true;
                worldName = "Seedpit Planet (Seedpit Universe)";
            }

            targetWorld.getChunk(rx >> 4, rz >> 4);
            BlockPos dest = new BlockPos(rx, ry, rz);

            if (isSeedpitPlanet) {
                buildSeedpitPlanet(targetWorld, dest);
            } else {
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        targetWorld.setBlock(dest.offset(dx, -1, dz), Blocks.GRASS_BLOCK.defaultBlockState(), 3);
                        for (int dy = 0; dy <= 3; dy++) {
                            targetWorld.setBlock(dest.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                        }
                    }
                }
            }

            // Teleport nearby players
            AABB searchBox = this.getBoundingBox().inflate(12.0D);
            for (ServerPlayer player : currentLevel.getEntitiesOfClass(ServerPlayer.class, searchBox)) {
                player.teleportTo(targetWorld, rx + 0.5, ry, rz + 2.5, Set.of(), player.getYRot(), player.getXRot());
                player.displayClientMessage(Component.literal("Cracked Shell 6! Warped to: " + worldName), true);
            }

            // Spawn fresh Stage 0 Normal Seed & Kevin
            SeedMob freshSeed = SEED.get().create(targetWorld);
            if (freshSeed != null) {
                freshSeed.setShellStage(0);
                freshSeed.moveTo(rx + 0.5, ry, rz + 0.5, 0, 0);
                targetWorld.addFreshEntity(freshSeed);
            }
            KevinMob freshKevin = KEVIN.get().create(targetWorld);
            if (freshKevin != null) {
                freshKevin.moveTo(rx - 1.5, ry, rz + 0.5, 0, 0);
                targetWorld.addFreshEntity(freshKevin);
            }
            targetWorld.playSound(null, dest, SoundEvents.END_PORTAL_SPAWN, SoundSource.NEUTRAL, 1.2F, 1.1F);
        }

        @Override public boolean hurt(DamageSource source, float amount) {
            int stage = getShellStage();
            if (!this.level().isClientSide && this.level() instanceof ServerLevel serverLevel) {
                if (stage < 5) {
                    setShellStage(stage + 1);
                    this.setHealth(this.getMaxHealth());
                    serverLevel.playSound(null, this.blockPosition(), SoundEvents.TURTLE_EGG_CRACK, SoundSource.NEUTRAL, 1.4F, 0.9F + (stage * 0.15F));
                    serverLevel.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 0.5, this.getZ(), 1, 0, 0, 0, 0);
                    serverLevel.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, this.getX(), this.getY() + 0.5, this.getZ(), 20, 0.35, 0.35, 0.35, 0.15);
                    if (source.getEntity() instanceof LivingEntity attacker) {
                        double dx = attacker.getX() - this.getX();
                        double dz = attacker.getZ() - this.getZ();
                        attacker.knockback(1.2D, -dx, -dz);
                    }
                    return false;
                } else {
                    serverLevel.playSound(null, this.blockPosition(), SoundEvents.END_PORTAL_SPAWN, SoundSource.NEUTRAL, 1.2F, 1.2F);
                    serverLevel.sendParticles(ParticleTypes.PORTAL, this.getX(), this.getY() + 0.5, this.getZ(), 60, 0.6, 0.6, 0.6, 0.3);
                    warpToNextWorld(serverLevel);
                    this.discard();
                    return false;
                }
            }
            return false;
        }

        @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag); tag.putInt("ShellStage", getShellStage()); }
        @Override public void readAdditionalSaveData(CompoundTag tag) { super.readAdditionalSaveData(tag); if (tag.contains("ShellStage")) setShellStage(tag.getInt("ShellStage")); }

        @Override public boolean doHurtTarget(Entity target) {
            this.level().explode(this, target.getX(), target.getY(), target.getZ(), 1.5F, Level.ExplosionInteraction.NONE);
            return super.doHurtTarget(target);
        }
    }

    public static class KevinMob extends Monster {
        private static final EntityDataAccessor<Integer> EMOTION = SynchedEntityData.defineId(KevinMob.class, EntityDataSerializers.INT);
        private int trapCooldown = 100;
        public KevinMob(EntityType<? extends Monster> t, Level l) { super(t, l); }
        @Override protected void defineSynchedData() { super.defineSynchedData(); this.entityData.define(EMOTION, 8); }
        public int getEmotion() { return this.entityData.get(EMOTION); }
        @Override protected void registerGoals() {
            this.goalSelector.addGoal(0, new FloatGoal(this));
            this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.25D, true));
            this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 1.0D));
            this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 12.0F));
            this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
            this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
            this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, SeedMob.class, true));
            this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, true));
            this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, SeedVillagerMob.class, true));
        }
        @Override public void tick() {
            super.tick();
            if (!this.level().isClientSide) {
                if (this.getHealth() < this.getMaxHealth() * 0.5F) this.entityData.set(EMOTION, 7);
                if (--trapCooldown <= 0) {
                    trapCooldown = 120;
                    BlockPos below = this.blockPosition().below();
                    if (!this.level().getBlockState(below).isAir() && !this.level().getBlockState(below).is(Blocks.BEDROCK)) {
                        this.level().setBlock(below, FALSE_BEDROCK.get().defaultBlockState(), 3);
                    }
                }
            }
        }
    }

    public static class SeedVillagerMob extends PathfinderMob {
        private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(SeedVillagerMob.class, EntityDataSerializers.INT);
        public static final int[] COLORS = {0x6BD968, 0xA678F2, 0xF59E42, 0x38BDF8, 0x3B82F6, 0xF472B6};
        public SeedVillagerMob(EntityType<? extends PathfinderMob> t, Level l) { super(t, l); }
        @Override protected void defineSynchedData() { super.defineSynchedData(); this.entityData.define(COLOR, COLORS[0]); }
        public int getColor() { return this.entityData.get(COLOR); }
        @Override protected void registerGoals() {
            this.goalSelector.addGoal(0, new FloatGoal(this));
            this.goalSelector.addGoal(1, new AvoidEntityGoal<>(this, KevinMob.class, 10.0F, 1.1D, 1.3D));
            this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.9D));
            this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
        }
        @Nullable @Override
        public SpawnGroupData finalizeSpawn(ServerLevelAccessor l, DifficultyInstance d, MobSpawnType r, @Nullable SpawnGroupData g, @Nullable CompoundTag t) {
            this.entityData.set(COLOR, COLORS[this.random.nextInt(COLORS.length)]);
            return super.finalizeSpawn(l, d, r, g, t);
        }
        @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag); tag.putInt("Color", getColor()); }
        @Override public void readAdditionalSaveData(CompoundTag tag) { super.readAdditionalSaveData(tag); if (tag.contains("Color")) this.entityData.set(COLOR, tag.getInt("Color")); }
    }

    public static class SeedPersonMob extends SeedVillagerMob {
        private static final EntityDataAccessor<Integer> SHAPE = SynchedEntityData.defineId(SeedPersonMob.class, EntityDataSerializers.INT);
        public static final int[] PASTEL_COLORS = {0xC4B5FD, 0x99F6E4, 0xFDBA74, 0xFBCFE8, 0xFDE68A, 0xBAE6FD};
        public SeedPersonMob(EntityType<? extends PathfinderMob> t, Level l) { super(t, l); }
        @Override protected void defineSynchedData() { super.defineSynchedData(); this.entityData.define(SHAPE, 0); }
        public int getShape() { return this.entityData.get(SHAPE); }
        @Nullable @Override
        public SpawnGroupData finalizeSpawn(ServerLevelAccessor l, DifficultyInstance d, MobSpawnType r, @Nullable SpawnGroupData g, @Nullable CompoundTag t) {
            SpawnGroupData data = super.finalizeSpawn(l, d, r, g, t);
            this.entityData.set(SeedVillagerMob.COLOR, PASTEL_COLORS[this.random.nextInt(PASTEL_COLORS.length)]);
            this.entityData.set(SHAPE, this.random.nextInt(4));
            return data;
        }
        @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag); tag.putInt("Shape", getShape()); }
        @Override public void readAdditionalSaveData(CompoundTag tag) { super.readAdditionalSaveData(tag); if (tag.contains("Shape")) this.entityData.set(SHAPE, tag.getInt("Shape")); }
    }

    // ========================================================================
    // 3. HIGH-QUALITY 3D SPHERE & 6-SHELL RENDERER
    // ========================================================================
    public static class SeedpitModel<T extends PathfinderMob> extends EntityModel<T> {
        public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(MOD_ID, "seedpit_character"), "main");
        private final ModelPart body;
        private final ModelPart glossHighlight;
        private final ModelPart outerRim;
        private final ModelPart whiteStickerRim;
        private final ModelPart eyes;
        private final ModelPart seedArchEyes;
        private final ModelPart seedMouth;
        private final ModelPart seedTongue;
        private final ModelPart kevinIrises;
        private final ModelPart kevinPupils;
        private final ModelPart kevinBrows;
        private final ModelPart kevinMouth;

        private float r = 1.0F, g = 1.0F, b = 1.0F;
        private float eyeR = 0.08F, eyeG = 0.08F, eyeB = 0.08F;
        private int mode = 0;

        public SeedpitModel(ModelPart root) {
            this.body = root.getChild("body");
            this.glossHighlight = root.getChild("gloss_highlight");
            this.outerRim = root.getChild("outer_rim");
            this.whiteStickerRim = root.getChild("white_sticker_rim");
            this.eyes = root.getChild("eyes");
            this.seedArchEyes = root.getChild("seed_arch_eyes");
            this.seedMouth = root.getChild("seed_mouth");
            this.seedTongue = root.getChild("seed_tongue");
            this.kevinIrises = root.getChild("kevin_irises");
            this.kevinPupils = root.getChild("kevin_pupils");
            this.kevinBrows = root.getChild("kevin_brows");
            this.kevinMouth = root.getChild("kevin_mouth");
        }

        private static CubeListBuilder buildSmoothSphere(float offset) {
            CubeListBuilder sphere = CubeListBuilder.create();
            float[] radii = {7.2F, 7.0F, 6.6F, 6.0F, 5.2F, 4.2F, 3.0F};
            float[] heights = {2.0F, 4.0F, 6.0F, 8.0F, 10.0F, 12.0F, 13.6F};
            for (int i = 0; i < radii.length; i++) {
                float rad = radii[i] + offset;
                float h = heights[i] + (offset * 2.0F);
                float yTop = 17.5F - (h / 2.0F);
                sphere.texOffs(0, 0).addBox(-rad, yTop, -rad, rad * 2.0F, h, rad * 2.0F);
            }
            return sphere;
        }

        public static LayerDefinition createBodyLayer() {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition part = mesh.getRoot();

            part.addOrReplaceChild("body", buildSmoothSphere(0.0F), PartPose.ZERO);

            part.addOrReplaceChild("gloss_highlight", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.8F, 12.4F, -6.6F, 2.6F, 1.8F, 1.4F)
                .texOffs(0, 0).addBox(-4.2F, 12.0F, -6.2F, 1.6F, 2.4F, 1.4F), PartPose.ZERO);

            part.addOrReplaceChild("outer_rim", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.6F, 15.8F, -3.5F, 15.2F, 3.4F, 7.0F)
                .texOffs(0, 0).addBox(-7.1F, 13.8F, -3.5F, 14.2F, 7.4F, 7.0F)
                .texOffs(0, 0).addBox(-5.8F, 11.8F, -3.5F, 11.6F, 11.4F, 7.0F)
                .texOffs(0, 0).addBox(-3.8F, 10.3F, -3.5F, 7.6F, 14.4F, 7.0F), PartPose.ZERO);

            part.addOrReplaceChild("white_sticker_rim", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.1F, 15.6F, -2.5F, 16.2F, 3.8F, 5.0F)
                .texOffs(0, 0).addBox(-7.6F, 13.5F, -2.5F, 15.2F, 8.0F, 5.0F)
                .texOffs(0, 0).addBox(-6.2F, 11.4F, -2.5F, 12.4F, 12.2F, 5.0F)
                .texOffs(0, 0).addBox(-4.0F, 9.8F, -2.5F, 8.0F, 15.4F, 5.0F), PartPose.ZERO);

            part.addOrReplaceChild("eyes", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.2F, 15.2F, -7.4F, 2.8F, 2.8F, 0.8F)
                .texOffs(0, 0).addBox(1.4F, 15.2F, -7.4F, 2.8F, 2.8F, 0.8F), PartPose.ZERO);

            PartDefinition seedEyeGroup = part.addOrReplaceChild("seed_arch_eyes", CubeListBuilder.create(), PartPose.ZERO);
            seedEyeGroup.addOrReplaceChild("seed_eye_l_top",
                CubeListBuilder.create().texOffs(0, 0).addBox(-3.7F, 15.0F, -7.5F, 1.8F, 0.75F, 0.8F), PartPose.ZERO);
            seedEyeGroup.addOrReplaceChild("seed_eye_l_mid",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.2F, 15.5F, -7.5F, 0.85F, 0.8F, 0.8F)
                .texOffs(0, 0).addBox(-2.25F, 15.5F, -7.5F, 0.85F, 0.8F, 0.8F), PartPose.ZERO);
            seedEyeGroup.addOrReplaceChild("seed_eye_l_tips",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, 16.1F, -7.5F, 0.75F, 0.7F, 0.8F)
                .texOffs(0, 0).addBox(-1.85F, 16.1F, -7.5F, 0.75F, 0.7F, 0.8F), PartPose.ZERO);

            seedEyeGroup.addOrReplaceChild("seed_eye_r_top",
                CubeListBuilder.create().texOffs(0, 0).addBox(1.9F, 15.0F, -7.5F, 1.8F, 0.75F, 0.8F), PartPose.ZERO);
            seedEyeGroup.addOrReplaceChild("seed_eye_r_mid",
                CubeListBuilder.create().texOffs(0, 0).addBox(1.4F, 15.5F, -7.5F, 0.85F, 0.8F, 0.8F)
                .texOffs(0, 0).addBox(3.35F, 15.5F, -7.5F, 0.85F, 0.8F, 0.8F), PartPose.ZERO);
            seedEyeGroup.addOrReplaceChild("seed_eye_r_tips",
                CubeListBuilder.create().texOffs(0, 0).addBox(1.1F, 16.1F, -7.5F, 0.75F, 0.7F, 0.8F)
                .texOffs(0, 0).addBox(3.75F, 16.1F, -7.5F, 0.75F, 0.7F, 0.8F), PartPose.ZERO);

            part.addOrReplaceChild("seed_mouth", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2.6F, 18.8F, -7.45F, 5.2F, 0.9F, 0.8F)
                .texOffs(0, 0).addBox(-2.2F, 19.6F, -7.45F, 4.4F, 0.9F, 0.8F)
                .texOffs(0, 0).addBox(-1.5F, 20.4F, -7.45F, 3.0F, 0.7F, 0.8F), PartPose.ZERO);
            part.addOrReplaceChild("seed_tongue", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-1.3F, 19.9F, -7.6F, 2.6F, 0.9F, 0.8F), PartPose.ZERO);

            part.addOrReplaceChild("kevin_irises", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.8F, 15.6F, -7.6F, 1.8F, 2.0F, 0.8F)
                .texOffs(0, 0).addBox(1.8F, 15.6F, -7.6F, 1.8F, 2.0F, 0.8F), PartPose.ZERO);
            part.addOrReplaceChild("kevin_pupils", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.4F, 16.0F, -7.8F, 1.0F, 1.1F, 0.8F)
                .texOffs(0, 0).addBox(2.2F, 16.0F, -7.8F, 1.0F, 1.1F, 0.8F)
                .texOffs(0, 0).addBox(-4.3F, 14.8F, -7.7F, 3.0F, 0.9F, 0.9F)
                .texOffs(0, 0).addBox(1.3F, 14.8F, -7.7F, 3.0F, 0.9F, 0.9F), PartPose.ZERO);

            PartDefinition browGroup = part.addOrReplaceChild("kevin_brows", CubeListBuilder.create(), PartPose.ZERO);
            browGroup.addOrReplaceChild("left_brow",
                CubeListBuilder.create().texOffs(0, 0).addBox(-2.6F, -0.7F, -0.6F, 5.2F, 1.4F, 1.2F),
                PartPose.offsetAndRotation(-3.0F, 13.8F, -7.8F, 0.0F, 0.0F, 0.42F));
            browGroup.addOrReplaceChild("right_brow",
                CubeListBuilder.create().texOffs(0, 0).addBox(-2.6F, -0.7F, -0.6F, 5.2F, 1.4F, 1.2F),
                PartPose.offsetAndRotation(3.0F, 13.8F, -7.8F, 0.0F, 0.0F, -0.42F));

            PartDefinition mouthGroup = part.addOrReplaceChild("kevin_mouth", CubeListBuilder.create(), PartPose.ZERO);
            mouthGroup.addOrReplaceChild("mouth_center",
                CubeListBuilder.create().texOffs(0, 0).addBox(-2.2F, 20.6F, -7.5F, 4.4F, 1.0F, 0.8F), PartPose.ZERO);
            mouthGroup.addOrReplaceChild("mouth_left",
                CubeListBuilder.create().texOffs(0, 0).addBox(-1.4F, -0.5F, -0.4F, 2.2F, 1.0F, 0.8F),
                PartPose.offsetAndRotation(-2.6F, 20.4F, -7.5F, 0.0F, 0.0F, 0.45F));
            mouthGroup.addOrReplaceChild("mouth_right",
                CubeListBuilder.create().texOffs(0, 0).addBox(-0.8F, -0.5F, -0.4F, 2.2F, 1.0F, 0.8F),
                PartPose.offsetAndRotation(2.6F, 20.4F, -7.5F, 0.0F, 0.0F, -0.45F));

            return LayerDefinition.create(mesh, 16, 16);
        }

        public void setStyle(int bodyHex, int eyeHex, int charMode) {
            this.r = ((bodyHex >> 16) & 0xFF) / 255.0F;
            this.g = ((bodyHex >> 8) & 0xFF) / 255.0F;
            this.b = (bodyHex & 0xFF) / 255.0F;
            this.eyeR = ((eyeHex >> 16) & 0xFF) / 255.0F;
            this.eyeG = ((eyeHex >> 8) & 0xFF) / 255.0F;
            this.eyeB = (eyeHex & 0xFF) / 255.0F;
            this.mode = charMode;
        }

        @Override
        public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
            float bounce = (float) Math.abs(Math.sin(limbSwing * 0.6662F)) * 1.5F * limbSwingAmount;
            this.body.y = -bounce;
            this.glossHighlight.y = -bounce;
            this.outerRim.y = -bounce;
            this.whiteStickerRim.y = -bounce;
            this.eyes.y = -bounce;
            this.seedArchEyes.y = -bounce;
            this.seedMouth.y = -bounce;
            this.seedTongue.y = -bounce;
            this.kevinIrises.y = -bounce;
            this.kevinPupils.y = -bounce;
            this.kevinBrows.y = -bounce;
            this.kevinMouth.y = -bounce;
        }

        @Override
        public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
            if (this.mode == 1) {
                this.whiteStickerRim.render(poseStack, buffer, packedLight, packedOverlay, 0.98F, 0.98F, 0.98F, alpha);
                this.outerRim.render(poseStack, buffer, packedLight, packedOverlay, 0.16F, 0.10F, 0.06F, alpha);
                this.body.render(poseStack, buffer, packedLight, packedOverlay, this.r, this.g, this.b, alpha);
                this.glossHighlight.render(poseStack, buffer, packedLight, packedOverlay, 1.0F, 0.97F, 0.85F, alpha);
                this.seedArchEyes.render(poseStack, buffer, packedLight, packedOverlay, 0.16F, 0.10F, 0.06F, alpha);
                this.seedMouth.render(poseStack, buffer, packedLight, packedOverlay, 0.24F, 0.11F, 0.07F, alpha);
                this.seedTongue.render(poseStack, buffer, packedLight, packedOverlay, 0.88F, 0.48F, 0.42F, alpha);
            } else if (this.mode == 2) {
                this.outerRim.render(poseStack, buffer, packedLight, packedOverlay, 0.94F, 0.27F, 0.22F, alpha);
                this.body.render(poseStack, buffer, packedLight, packedOverlay, 0.11F, 0.07F, 0.07F, alpha);
                this.glossHighlight.render(poseStack, buffer, packedLight, packedOverlay, 0.26F, 0.20F, 0.20F, alpha);
                this.eyes.render(poseStack, buffer, packedLight, packedOverlay, 0.98F, 0.92F, 0.92F, alpha);
                this.kevinIrises.render(poseStack, buffer, packedLight, packedOverlay, 0.94F, 0.27F, 0.22F, alpha);
                this.kevinPupils.render(poseStack, buffer, packedLight, packedOverlay, 0.04F, 0.04F, 0.04F, alpha);
                this.kevinBrows.render(poseStack, buffer, packedLight, packedOverlay, 0.03F, 0.03F, 0.03F, alpha);
                this.kevinMouth.render(poseStack, buffer, packedLight, packedOverlay, 0.90F, 0.45F, 0.45F, alpha);
            } else {
                this.body.render(poseStack, buffer, packedLight, packedOverlay, this.r, this.g, this.b, alpha);
                this.eyes.render(poseStack, buffer, packedLight, packedOverlay, this.eyeR, this.eyeG, this.eyeB, alpha);
            }
        }
    }

    public static class SeedpitRenderer<T extends PathfinderMob> extends MobRenderer<T, SeedpitModel<T>> {
        private static final ResourceLocation WHITE_TEX = new ResourceLocation("minecraft", "textures/misc/white.png");

        public SeedpitRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new SeedpitModel<>(ctx.bakeLayer(SeedpitModel.LAYER)), 0.48F);
        }

        @Override
        protected void scale(T entity, PoseStack poseStack, float partialTick) {
            if (entity instanceof SeedMob seed) {
                float[] scales = {1.35F, 1.20F, 1.05F, 0.90F, 0.75F, 0.45F};
                float s = scales[seed.getShellStage()];
                poseStack.scale(s, s, s);
            } else if (entity instanceof SeedPersonMob person) {
                int shape = person.getShape();
                if (shape == 0) poseStack.scale(1.05F, 1.05F, 1.05F);
                else if (shape == 1) poseStack.scale(0.85F, 1.25F, 0.85F);
                else if (shape == 2) poseStack.scale(1.15F, 0.85F, 0.90F);
                else poseStack.scale(0.95F, 0.95F, 0.95F);
            }
        }

        @Override
        public void render(T entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
            if (entity instanceof SeedMob seed) {
                int[] shellColors = {0xFBE38D, 0xFACC15, 0xF97316, 0xE879F9, 0x38BDF8, 0xFEF08A};
                this.model.setStyle(shellColors[seed.getShellStage()], 0x291B12, 1);
            } else if (entity instanceof KevinMob) {
                this.model.setStyle(0x1C1212, 0xEF4444, 2);
            } else if (entity instanceof SeedVillagerMob villager) {
                this.model.setStyle(villager.getColor(), 0x111827, 0);
            }
            super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return WHITE_TEX;
        }
    }

    @Mod.EventBusSubscriber(modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientEvents {
        @SubscribeEvent
        public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
            event.registerLayerDefinition(SeedpitModel.LAYER, SeedpitModel::createBodyLayer);
        }

        @SubscribeEvent
        public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(SEED.get(), SeedpitRenderer::new);
            event.registerEntityRenderer(KEVIN.get(), SeedpitRenderer::new);
            event.registerEntityRenderer(SEED_VILLAGER.get(), SeedpitRenderer::new);
            event.registerEntityRenderer(SEED_PERSON.get(), SeedpitRenderer::new);
        }
    }
}
