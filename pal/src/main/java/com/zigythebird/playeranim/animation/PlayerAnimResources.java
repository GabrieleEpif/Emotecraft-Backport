// Modified for Minecraft 1.19.2 Fabric by Vorian, 2026-12-22.
package com.zigythebird.playeranim.animation;

import com.zigythebird.playeranim.PlayerAnimLibMod;
import com.zigythebird.playeranimcore.PlayerAnimLib;
import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.loading.UniversalAnimLoader;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.util.Identifier;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceReloader;
import net.minecraft.util.profiler.Profiler;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.InputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Cache class for holding loaded {@link Animation Animations}
 */
public class PlayerAnimResources implements SimpleSynchronousResourceReloadListener {
	public static final Identifier KEY = PlayerAnimLibMod.id("animation");
	private static final Map<Identifier, Animation> ANIMATIONS = new Object2ObjectOpenHashMap<>();

	/**
	 * Get an animation from the registry, using Identifier(mod_id, animation_name) as the key.
	 * @return animation, <code>null</code> if no animation
	 */
	public static @Nullable Animation getAnimation(Identifier id) {
		return ANIMATIONS.get(id);
	}

	/**
	 * Get Optional animation from registry
	 * @param identifier identifier
	 * @return Optional animation
	 */
	@NotNull
	public static Optional<Animation> getAnimationOptional(@NotNull Identifier identifier) {
		return Optional.ofNullable(getAnimation(identifier));
	}

	/**
	 * @return an unmodifiable map of all the animations
	 */
	public static Map<Identifier, Animation> getAnimations() {
		return Collections.unmodifiableMap(ANIMATIONS);
	}

	/**
	 * Returns the animations of a specific mod/namespace
	 * @param modid namespace (assets/modid)
	 * @return map of path and animations
	 */
	@NotNull
	public static Map<String, Animation> getModAnimations(@NotNull String modid) {
		HashMap<String, Animation> map = new HashMap<>();
		for (Map.Entry<Identifier, Animation> entry: ANIMATIONS.entrySet()) {
			if (entry.getKey().getNamespace().equals(modid)) {
				map.put(entry.getKey().getPath(), entry.getValue());
			}
		}
		return map;
	}

	/**
	 * @param id ID of the desired animation.
	 * @return Returns true if that animation is available.
	 */
	public static boolean hasAnimation(Identifier id) {
		return ANIMATIONS.containsKey(id);
	}

	/**
	 * Load animations using ResourceManager
	 * Internal use only!
	 */
	@Override
	public void reload(ResourceManager manager) {
		publish(prepare(manager));
	}

	@Override
	public CompletableFuture<Void> reload(ResourceReloader.Synchronizer barrier, ResourceManager manager,
			Profiler prepareProfiler, Profiler applyProfiler, Executor backgroundExecutor, Executor gameExecutor) {
		// PAL prepares resources off-thread. Publish on the 1.19.2 apply executor so
		// the existing live, unmodifiable registry never exposes a partially parsed pack.
		return CompletableFuture.supplyAsync(() -> prepare(manager), backgroundExecutor)
				.thenCompose(barrier::whenPrepared)
				.thenAcceptAsync(PlayerAnimResources::publish, gameExecutor);
	}

	private static void publish(Map<Identifier, Animation> loaded) {
		ANIMATIONS.clear();
		ANIMATIONS.putAll(loaded);
	}

	private static Map<Identifier, Animation> prepare(ResourceManager manager) {
		Map<Identifier, Animation> loaded = new Object2ObjectOpenHashMap<>();

		for (var resource : manager.findResources("player_animations", resourceLocation -> resourceLocation.getPath().endsWith(".json")).entrySet()) {
			String namespace = resource.getKey().getNamespace();
			try (InputStream is = resource.getValue().getInputStream()) {
				for (var entry : UniversalAnimLoader.loadAnimations(is).entrySet()) {
					loaded.put(new Identifier(namespace, entry.getKey()), entry.getValue());
				}
			} catch (Exception e) {
				PlayerAnimLib.LOGGER.error("Player Animation Library failed to load animation {} because:", resource.getKey(), e);
			}
		}
		return loaded;
	}

	@Override
	public Identifier getFabricId() { return KEY; }
}
