package com.antony.smartseed;

import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.network.syncher.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.*;
import net.minecraft.core.BlockPos;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.*;
import javax.annotation.Nullable;

@Mod(SmartSeedMod.MOD_ID)
public class SmartSeedMod {
    public static final String MOD_ID = "smartseed";

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MOD_ID);

    // --- BLOCKS (Omni > Nokia > Bedrock > Obsidian > False Bedrock) ---
    public static final RegistryObject<Block> OMNI_BLOCK = BLOCKS.register("omni_block",
        () -> new Block(BlockBehaviour.Properties.of().strength(2000.0F, 10000000.0F).requiresCorrectToolForDrops().sound(SoundType.AMETHYST)));
    public static final RegistryObject<Block> NOKIA_BLOCK = BLOCKS.register("nokia_block",
        () -> new Block(BlockBehaviour.Properties.of().strength(800.0F, 5000000.0F).requiresCorrectToolForDrops().sound(SoundType.ANVIL)));
    public static final RegistryObject<Block> FALSE_BEDROCK = BLOCKS.register("false_bedrock",
        () -> new Block(BlockBehaviour.Properties.of().strength(0.1F, 0.1F).sound(SoundType.WOOL)));

    // --- PICKAXES (Nokia Pickaxe & Omni Pickaxe) ---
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

    // --- ENTITIES (Seed, Kevin, Random-Color Villagers, Random-Shape People) ---
    public static final RegistryObject<EntityType<SeedMob>> SEED = ENTITIES.register("seed",
        () -> EntityType.Builder.of(SeedMob::new, MobCategory.CREATURE).sized(0.8F, 0.8F).build("seed"));
    public static final RegistryObject<EntityType<KevinMob>> KEVIN = ENTITIES.register("kevin",
        () -> EntityType.Builder.of(KevinMob::new, MobCategory.MONSTER).sized(0.8F, 0.8F).build("kevin"));
    public static final RegistryObject<EntityType<SeedVillagerMob>> SEED_VILLAGER = ENTITIES.register("seed_villager",
        () -> EntityType.Builder.of(SeedVillagerMob::new, MobCategory.CREATURE).sized(0.8F, 0.8F).build("seed_villager"));
    public static final RegistryObject<EntityType<SeedPersonMob>> SEED_PERSON = ENTITIES.register("seed_person",
        () -> EntityType.Builder.of(SeedPersonMob::new, MobCategory.CREATURE).sized(0.85F, 0.95F).build("seed_person"));

    public SmartSeedMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        bus.addListener(this::registerAttributes);
    }

    private void registerAttributes(EntityAttributeCreationEvent e) {
        e.put(SEED.get(), PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.ATTACK_DAMAGE, 3).build());
        e.put(KEVIN.get(), PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.34).add(Attributes.ATTACK_DAMAGE, 5).build());
        e.put(SEED_VILLAGER.get(), PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.25).build());
        e.put(SEED_PERSON.get(), PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.26).build());
    }

    // ========================================================================
    // 2. SeedMob (Overcharge Zap + Series 1 Emotions)
    // ========================================================================
    public static class SeedMob extends PathfinderMob {
        private static final EntityDataAccessor<Integer> EMOTION = SynchedEntityData.defineId(SeedMob.class, EntityDataSerializers.INT);
        public SeedMob(EntityType<? extends PathfinderMob> t, Level l) { super(t, l); }

        @Override protected void defineSynchedData() { super.defineSynchedData(); this.entityData.define(EMOTION, 1); }
        @Override protected void registerGoals() {
            this.goalSelector.addGoal(0, new FloatGoal(this));
            this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.1D, false));
            this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 1.0D));
            this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
            this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, KevinMob.class, true));
        }

        @Override public boolean doHurtTarget(Entity target) {
            this.entityData.set(EMOTION, 4); // #04 Cool Seed when zapping!
            this.level().explode(this, target.getX(), target.getY(), target.getZ(), 1.5F, Level.ExplosionInteraction.NONE);
            return super.doHurtTarget(target);
        }
    }

    // ========================================================================
    // 3. KevinMob (Places False Bedrock Traps + Furious Rage Mode)
    // ========================================================================
    public static class KevinMob extends PathfinderMob {
        private static final EntityDataAccessor<Integer> EMOTION = SynchedEntityData.defineId(KevinMob.class, EntityDataSerializers.INT);
        private int trapCooldown = 100;
        public KevinMob(EntityType<? extends PathfinderMob> t, Level l) { super(t, l); }

        @Override protected void defineSynchedData() { super.defineSynchedData(); this.entityData.define(EMOTION, 8); }
        @Override protected void registerGoals() {
            this.goalSelector.addGoal(0, new FloatGoal(this));
            this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2D, false));
            this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 1.0D));
            this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, SeedMob.class, true));
        }

        @Override public void tick() {
            super.tick();
            if (!this.level().isClientSide) {
                if (this.getHealth() < this.getMaxHealth() * 0.5F) this.entityData.set(EMOTION, 7); // #07 Furious Kevin
                if (--trapCooldown <= 0) {
                    trapCooldown = 160;
                    BlockPos below = this.blockPosition().below();
                    if (!this.level().getBlockState(below).isAir()) {
                        this.level().setBlock(below, FALSE_BEDROCK.get().defaultBlockState(), 3); // Places False Bedrock!
                    }
                }
            }
        }
    }

    // ========================================================================
    // 4. SeedVillagerMob (Sphere Villagers with Random Colors)
    // ========================================================================
    public static class SeedVillagerMob extends PathfinderMob {
        private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(SeedVillagerMob.class, EntityDataSerializers.INT);
        public static final int[] COLORS = {0x6BD968, 0xA678F2, 0xF59E42, 0x38BDF8, 0x3B82F6, 0xF472B6};
        public SeedVillagerMob(EntityType<? extends PathfinderMob> t, Level l) { super(t, l); }

        @Override protected void defineSynchedData() { super.defineSynchedData(); this.entityData.define(COLOR, COLORS[0]); }
        public int getColor() { return this.entityData.get(COLOR); }

        @Override protected void registerGoals() {
            this.goalSelector.addGoal(0, new FloatGoal(this));
            this.goalSelector.addGoal(1, new WaterAvoidingRandomStrollGoal(this, 0.9D));
            this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8.0F));
        }

        @Nullable @Override
        public SpawnGroupData finalizeSpawn(ServerLevelAccessor l, DifficultyInstance d, MobSpawnType r, @Nullable SpawnGroupData g, @Nullable CompoundTag t) {
            this.entityData.set(COLOR, COLORS[this.random.nextInt(COLORS.length)]);
            return super.finalizeSpawn(l, d, r, g, t);
        }

        @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag); tag.putInt("Color", getColor()); }
        @Override public void readAdditionalSaveData(CompoundTag tag) { super.readAdditionalSaveData(tag); if (tag.contains("Color")) this.entityData.set(COLOR, tag.getInt("Color")); }
    }

    // ========================================================================
    // 5. SeedPersonMob (Other People: Random Colors + Random Shapes!)
    // Shapes: 0 = Rounded Square, 1 = Teardrop, 2 = Pill/Bean, 3 = Circle
    // ========================================================================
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
}
