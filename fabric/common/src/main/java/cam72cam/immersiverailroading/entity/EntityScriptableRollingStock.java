package cam72cam.immersiverailroading.entity;

import cam72cam.immersiverailroading.Config;
import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.items.ItemTypewriter;
import cam72cam.immersiverailroading.library.KeyTypes;
import cam72cam.immersiverailroading.library.Permissions;
import cam72cam.immersiverailroading.registry.EntityRollingStockDefinition;
import cam72cam.immersiverailroading.script.*;
import cam72cam.immersiverailroading.script.library.ILuaEvent;
import cam72cam.immersiverailroading.script.library.LuaSerialization;
import cam72cam.immersiverailroading.script.modules.*;
import cam72cam.immersiverailroading.script.sound.SoundConfig;
import cam72cam.immersiverailroading.textfield.TextFieldConfig;
import cam72cam.immersiverailroading.textfield.library.TextFieldClientPacket;
import cam72cam.immersiverailroading.textfield.library.TextFieldMapMapper;
import cam72cam.mod.ModCore;
import cam72cam.mod.entity.Player;
import cam72cam.mod.entity.sync.TagSync;
import cam72cam.mod.item.ClickResult;
import cam72cam.mod.resource.Identifier;
import cam72cam.mod.serialization.TagCompound;
import cam72cam.mod.serialization.TagField;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaValue;

import java.util.*;
import java.util.stream.Collectors;

public abstract class EntityScriptableRollingStock extends EntityCoupleableRollingStock implements ILuaEvent {
    /**
     * Lazily initialised. Stocks without their own script never allocate a context from {@link #onTick()}.
     * External callers (e.g. the {@code LUA_SCRIPTER} augment via {@link #getGlobals()}) trigger
     * {@link #ensureContext()} on demand, so a stock only pays the LuaJ-VM cost when something actually
     * touches its globals.
     * @see cam72cam.immersiverailroading.tile.TileRailBase
     */
    private LuaContext context;
    /**
     * Cached result of {@link #hasOwnScript()}. {@code null} = not yet computed.
     */
    private Boolean hasOwnScript;
    /**
     * Used by {@link IRModule}
     */
    // TagSync is actually a terrible idea in this case. Due to it creating an instance of TextFieldConfig every tick, the memory usage will go up by around 1GB before the GC erases it.
    // @TagSync
    @TagField(mapper = TextFieldMapMapper.class)
    public Map<String, TextFieldConfig> textFields = new HashMap<>();
    public Map<String, SoundConfig> sounds = new HashMap<>();
    /**
     * Used by {@link EventModule}
     */
    public final Map<String, List<LuaValue>> luaEventCallbacks = new HashMap<>();
    /**
     * Used by {@link LuaContext}
     */
    @TagSync
    @TagField(value = "luaTagField", mapper = LuaSerialization.LuaMapper.class)
    private Map<String, LuaValue> tagFields = new HashMap<>();

    /**
     * Pending {@code Utils.wait(...)} callbacks bucketed by absolute tick at which they should fire.
     * O(1) per-tick lookup beats the previous {@code HashSet#removeIf} pass that allocated an iterator
     * and decremented every entry on every tick.
     */
    protected final Map<Long, List<Runnable>> schedule = new HashMap<>();
    
    @TagSync
    @TagField(value = "LUAGUITEXT", mapper = LuaSerialization.LuaTextMapper.class)
    private Map<String, String> luaGuiText = new HashMap<>();

    /**
     * <h2>Overrides</h2>
     */

    @Override
    public void onTick() {
        super.onTick();

        if (getWorld().isClient) {
            return;
        }

        if (Config.ConfigPerformance.disableLuaScript) {
            return;
        }

        // Skip the entire Lua pipeline for stocks without a script of their own.
        // External callers can still trigger lazy context creation via getGlobals().
        if (!hasOwnScript()) {
            return;
        }

        ensureContext();

        if (!schedule.isEmpty()) {
            List<Runnable> due = schedule.remove((long) getTickCount());
            if (due != null) {
                for (int i = 0; i < due.size(); i++) {
                    due.get(i).run();
                }
            }
        }

        triggerEvent("onTick");
    }

    @Override
    public ClickResult onClick(Player player, Player.Hand hand) {
        if (player.getHeldItem(hand).is(IRItems.ITEM_TYPEWRITER) && !textFields.isEmpty() && player.hasPermission(Permissions.LOCOMOTIVE_CONTROL)) {
            ItemTypewriter.onStockInteract(this, player, hand);
            return ClickResult.ACCEPTED;
        }
        return super.onClick(player, hand);
    }

    @Override
    public void kill() {
        super.kill();
        getDefinition().inputs.remove(getUUID());
    }

    @Override
    public Map<String, List<LuaValue>> getLuaEventCallbacks() {
        return luaEventCallbacks;
    }

    @Override
    public void handleKeyPress(Player source, KeyTypes key, boolean disableIndependentThrottle) {
        boolean hasPermission;
        switch (key) {
            case INDEPENDENT_BRAKE_UP:
            case INDEPENDENT_BRAKE_DOWN:
            case INDEPENDENT_BRAKE_ZERO:
                hasPermission = source.hasPermission(Permissions.BRAKE_CONTROL);
                break;
            default:
                hasPermission = source.hasPermission(Permissions.LOCOMOTIVE_CONTROL);
                break;
        }
        if (getWorld().isServer) {
            triggerEvent("onKeyPress", LuaValue.valueOf(key.toString()), LuaValue.valueOf(hasPermission));
        }

        super.handleKeyPress(source, key, disableIndependentThrottle);
    }

    private void registerModules() {
        context.registerLibrary(new ScriptVectorUtil.VectorLibrary());
        context.registerLibrary(new MarkupModule());

        context.registerLibrary(new IRModule(this));
        context.registerLibrary(new WorldModule(getWorld()));
        context.registerLibrary(new StockDebugModule(this));
        context.registerLibrary(new EventModule(this));
    }

    private void loadLuaScript() {
        Identifier script = getDefinition().script;

        List<String> modules = getDefinition().addScripts;
        if (modules != null && !modules.isEmpty() && script != null) {
            context.loadModules(modules, script);
        }

        if (script != null && script.canLoad()) {
            context.loadScript(script);
        }
    }

    /**
     * @return {@code true} if this stock's definition references at least one Lua resource
     *         (a {@code script} identifier that resolves, or a non-empty {@code add_scripts} list).
     *         Cached after the first successful read of the definition.
     */
    private boolean hasOwnScript() {
        if (hasOwnScript == null) {
            EntityRollingStockDefinition def = getDefinition();
            if (def == null) {
                // Definition not ready yet; recompute next tick instead of caching false.
                return false;
            }
            Identifier script = def.script;
            List<String> modules = def.addScripts;
            hasOwnScript = (script != null && script.canLoad())
                        || (modules != null && !modules.isEmpty());
        }
        return hasOwnScript;
    }

    private void ensureContext() {
        if (context != null) {
            return;
        }
        context = LuaContext.create(this);
        registerModules();
        loadLuaScript();
        context.refreshSerialization(tagFields);
    }

    public Globals getGlobals() {
        ensureContext();
        return context.getGlobals();
    }

    public Map<String, TextFieldConfig> getTextFieldConfig() {
        return this.textFields;
    }

    /** Sets a field of this vehicle and changes all others that depend on it */
    public void initTextField(TextFieldConfig config) {
        config.setStock(this);
        textFields.put(config.getObject(), config);
        updateDependentTextFields(config, Collections.newSetFromMap(new IdentityHashMap<>()));
    }

    /** Called on the server whenever a player or a script has changed something */
    public void onTextFieldChange(TextFieldConfig config) {
        new TextFieldClientPacket(this, config).sendToObserving(this);
        if (textFields.get(config.getObject()) == config) {
            updateDependentTextFields(config, Collections.newSetFromMap(new IdentityHashMap<>()));
        }
    }

    /** @param done Fields can be linked to each other, but each of them changes only once */
    private void updateDependentTextFields(TextFieldConfig config, Set<TextFieldConfig> done) {
        done.add(config);

        if (config.isGlobal()) {
            mapTrain(this, false, stock -> {
                EntityScriptableRollingStock next = (EntityScriptableRollingStock) stock;
                TextFieldConfig same = next.textFields.get(config.getObject());
                if (same != null && done.add(same)) {
                    next.updateTextField(same, same.copyChanges(config, next), done);
                }
            });
        }

        if (config.getLinked() != null) {
            for (String linkedObject : config.getLinked()) {
                TextFieldConfig linked = textFields.get(linkedObject);
                if (linked != null && done.add(linked)) {
                    updateTextField(linked, linked.copyLinked(config), done);
                }
            }
        }
    }

    private void updateTextField(TextFieldConfig config, boolean changed, Set<TextFieldConfig> done) {
        config.setStock(this);
        if (changed) {
            if (getWorld().isServer) {
                rememberUniqueText(config);
                new TextFieldClientPacket(this, config).sendToObserving(this);
            } else {
                config.markDirty(true);
            }
        }
        updateDependentTextFields(config, done);
    }

    public void rememberUniqueText(TextFieldConfig config) {
        if (config.isUnique()) {
            getDefinition().inputs.put(getUUID(), Collections.singletonMap(config.getObject(), config.getText()));
        }
    }

    @Override
    public void load(TagCompound data) {
        super.load(data);
        // Otherwise nobody would see later changes by scripts
        textFields.values().forEach(config -> config.setStock(this));
    }

    @LuaFunction(module = "")
    private LuaValue getName() {
        return LuaValue.valueOf(getDefinition().name());
    }

    @LuaFunction(module = "")
    public void print(LuaValue... str) {
        List<String> args = Arrays.stream(str).map(LuaValue::tojstring).collect(Collectors.toList());
        String formatedArgs = String.join("    ", args);
        ModCore.info("[Lua, %s] %s", getDefinition().name(), formatedArgs);
    }


    @LuaFunction(module = "Utils")
    public void wait(LuaValue sec, LuaValue func) {
        float seconds = sec.tofloat();
        // Clamp to >= 1 so wait(0, fn) still fires on a future tick (matches the previous
        // semantics of 'ticks-- ... if (ticks <= 0)' which always required at least one
        // onTick pass after the wait() call before firing).
        int delayTicks = Math.max(1, Math.round(seconds * 20));
        long fireAt = (long) getTickCount() + delayTicks;

        Runnable runnable = () -> {
            try {
                func.call();
            } catch (Exception e) {
                ModCore.error("[Lua] Error while executing scheduled wait function: " + e.getMessage());
            }
        };

        schedule.computeIfAbsent(fireAt, k -> new ArrayList<>(2)).add(runnable);
    }

    public void setGuiText(LuaValue id, LuaValue value) {
        luaGuiText.put(id.toString(), value.toString());
    }

    public Map<String, String> getLuaGuiText() {
        return luaGuiText;
    }
}
