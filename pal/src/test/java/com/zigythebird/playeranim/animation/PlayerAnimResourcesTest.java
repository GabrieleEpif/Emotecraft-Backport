package com.zigythebird.playeranim.animation;

import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceReloader;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayDeque;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class PlayerAnimResourcesTest {
    private static ResourceManager resources(Runnable read) {
        return (ResourceManager)Proxy.newProxyInstance(ResourceManager.class.getClassLoader(),
                new Class<?>[]{ResourceManager.class}, (proxy,method,args) -> {
                    assertEquals("findResources",method.getName());
                    assertEquals("player_animations",args[0]);
                    read.run();
                    return Map.of();
                });
    }

    private static ResourceReloader.Synchronizer barrier(CompletableFuture<Void> ready) {
        return new ResourceReloader.Synchronizer() {
            @Override public <T> CompletableFuture<T> whenPrepared(T data) {
                return ready.thenApply(ignored -> data);
            }
        };
    }

    @Test void prepareWaitPublish() {
        var prepare = new ArrayDeque<Runnable>();
        var main = new ArrayDeque<Runnable>();
        var ready = new CompletableFuture<Void>();
        var reads = new AtomicInteger();
        var result = new PlayerAnimResources().reload(barrier(ready),resources(reads::incrementAndGet),
                null,null,prepare::add,main::add);
        assertEquals(0,reads.get());
        prepare.remove().run();
        assertEquals(1,reads.get());
        assertTrue(main.isEmpty());
        ready.complete(null);
        assertFalse(result.isDone());
        main.remove().run();
        result.join();
        assertThrows(UnsupportedOperationException.class, () -> PlayerAnimResources.getAnimations().clear());
    }

    @Test void failureDoesNotPublish() {
        var main = new ArrayDeque<Runnable>();
        var result = new PlayerAnimResources().reload(barrier(CompletableFuture.completedFuture(null)),
                resources(() -> { throw new IllegalStateException("pack closed"); }),
                null,null,Runnable::run,main::add);
        assertThrows(CompletionException.class,result::join);
        assertTrue(main.isEmpty());
    }
}
