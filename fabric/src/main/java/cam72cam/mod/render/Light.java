package cam72cam.mod.render;

import cam72cam.mod.MinecraftClient;
import cam72cam.mod.event.ClientEvents;
import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.world.World;
//? if lambdynlights {
import dev.lambdaurora.lambdynlights.api.DynamicLightsInitializer;
//?}
//? if lambdynlights && !lambdynlights_old {
import dev.lambdaurora.lambdynlights.api.DynamicLightsContext;
import dev.lambdaurora.lambdynlights.api.item.ItemLightSourceManager;
//?}
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Objects;
import java.util.concurrent.ConcurrentLinkedDeque;

public class Light {
    private static final ConcurrentLinkedDeque<LightEntity> lights = new ConcurrentLinkedDeque<>();

    private static final EntityType<LightEntity>[] types = new EntityType[16];

    private LightEntity internal;
    private double lightLevel;

    public Light(World world, Vec3d pos, double lightLevel) {
        init(world.internal, pos.internal(), lightLevel);
    }

    public void remove() {
        internal.remove(Entity.RemovalReason.KILLED);
        lights.remove(internal);
        internal = null;
    }

    public void setPosition(Vec3d pos) {
        internal.setPos(pos.x, pos.y, pos.z);
    }

    public void setLightLevel(double lightLevel) {
        init(internal.level(), internal.position(), lightLevel);
    }

    private void init(Level world, Vec3 pos, double lightLevel) {
        if (lightLevel == this.lightLevel) {
            // NOP
            return;
        }
        if (internal != null) {
            internal.remove(Entity.RemovalReason.KILLED);
            lights.remove(internal);
        }
        int ll = (int) Math.ceil((lightLevel * 15));
        ll = Math.min(ll, 15);
        ll = Math.max(ll, 1);
        EntityType<LightEntity> type = types[ll];
        internal = type.create(world/*? if >=1.21.4 {*//*, net.minecraft.world.entity.EntitySpawnReason.COMMAND*//*?}*/);
        internal.setPos(pos.x, pos.y, pos.z);
//        world.addFreshEntity(internal);
        this.lightLevel = lightLevel;
        lights.add(internal);
    }

    public static void register() {
        CommonEvents.Entity.REGISTER.subscribe(helper -> {
            for (int i = 1; i <= 15; i++) {
                //? if <1.16 {
                /*EntityType<LightEntity> et = new cam72cam.mod.platform.TrackedEntityType<>(LightEntity::new, 5, 3, true,
                        net.minecraft.world.entity.EntityDimensions.scalable(0, 0));
                *///?} else {
                EntityType.Builder<LightEntity> builder = EntityType.Builder.of(LightEntity::new, MobCategory.MISC);
                builder.fireImmune();
                builder.sized(0, 0);

                EntityType<LightEntity> et = builder.build(/*? if >=1.21.4 {*//*net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("universalmodcore", "light" + i))*//*?} else {*/"light" + i/*?}*/);
                //?}
                helper.register(Objects.requireNonNull(ResourceLocation.tryParse("universalmodcore:light" + i)), et);
                types[i] = et;
            }
        });
    }

    //? if <1.17 {
    /*/^* The game refuses to start without a renderer for everything, even though these are never part of the world ^/
    static void registerRenderers() {
        for (int i = 1; i <= 15; i++) {
            EntityRenderer.registerInvisible(types[i], LightEntity.class);
        }
    }
    *///?}

    public static void registerClient() {
        if(isLDLInstalled()) {
            ClientEvents.TICK.subscribe(Light::onClientTick);
        }
    }

    public static void onClientTick() {
        if(MinecraftClient.isPaused()) return;
        for (LightEntity light : lights) {
            ClientLevel level = (ClientLevel) light.level();
            level.guardEntityTick(level::tickNonPassenger, light);
        }
    }

    // Client only
    private static class LightEntity extends Entity {
        public LightEntity(EntityType<?> entityTypeIn, Level world) {
            super(entityTypeIn, world);
            super.noPhysics = true;
        }

        //? if <1.19.3 {
        /*@Override
        public net.minecraft.network.protocol.Packet<?> getAddEntityPacket() {
            return new net.minecraft.network.protocol.game.ClientboundAddEntityPacket(this);
        }
        *///?}

        @Override
        //? if >=1.20.5 {
        protected void defineSynchedData(SynchedEntityData.Builder builder) {
        //?} else {
        /*protected void defineSynchedData() {
        *///?}

        }

        //? if >=1.21.4 {
        /*@Override
        public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
            return false;
        }
        *///?}

        @Override
        protected void readAdditionalSaveData(/*? if >=1.21.11 {*//*net.minecraft.world.level.storage.ValueInput*//*?} else {*/CompoundTag/*?}*/ p_20052_) {

        }

        @Override
        protected void addAdditionalSaveData(/*? if >=1.21.11 {*//*net.minecraft.world.level.storage.ValueOutput*//*?} else {*/CompoundTag/*?}*/ p_20139_) {

        }
    }

    public static boolean enabled() {
        boolean flag = isLDLInstalled();
        if (flag) {
            try {
                //TODO Optimize me!
                Class<?> ldl = Class.forName("dev.lambdaurora.lambdynlights.LambDynLights");
                Method getInstance = ldl.getDeclaredMethod("get");
                Object inst = getInstance.invoke(null);
                Field field = ldl.getDeclaredField("config");
                field.setAccessible(true);
                Object cfg = field.get(inst);
                Class<?> config = Class.forName("dev.lambdaurora.lambdynlights.DynamicLightsConfig");
                Method entities = config.getDeclaredMethod("getEntitiesLightSource");
                Class<?> setting = Class.forName("dev.lambdaurora.lambdynlights.config.SettingEntry");
                Method get = setting.getDeclaredMethod("get");
                return (Boolean) get.invoke(setting.cast(entities.invoke(cfg)));
            } catch (ClassNotFoundException | NoSuchMethodException | InvocationTargetException |
                     IllegalAccessException | NoSuchFieldException e) {
                return true;
            }
        }
        return false;
    }

    private static boolean isLDLInstalled() {
        try {
            Class<?> cls = Class.forName("dev.lambdaurora.lambdynlights.LambDynLights");
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        }
    }

    //? if lambdynlights {
    public static class UMCDynLightInitializer implements DynamicLightsInitializer {
        //? if !lambdynlights_old {
        @Override
        public void onInitializeDynamicLights(DynamicLightsContext lightCtx) {
            lightCtx.entityLightSourceManager().onRegisterEvent().register(context -> {
                for (int i = 1; i <= 15; i++) {
                    EntityType<LightEntity> et = types[i];
                    context.register(et, i);
                }
            });
        }
        //?}

        //? if >=1.21 && <1.21.4 {
        @Deprecated(forRemoval = true)
        @Override
        public void onInitializeDynamicLights(ItemLightSourceManager itemLightSourceManager) {
            //Deprecated
        }
        //?} else if <1.21 {
        /*@Override
        public void onInitializeDynamicLights() {
            //? if lambdynlights_old {
            for (int i = 1; i <= 15; i++) {
                int level = i;
                dev.lambdaurora.lambdynlights.api.DynamicLightHandler<LightEntity> handler = entity -> level;
                dev.lambdaurora.lambdynlights.api.DynamicLightHandlers.registerDynamicLightHandler(types[i], handler);
            }
            //?}
        }
        *///?}
    }
    //?}
}
