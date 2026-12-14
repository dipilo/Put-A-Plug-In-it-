/*
 * This file is part of Put A Plug In it! - https://github.com/dipilo/Put-A-Plug-In-it
 * Copyright (C) 2023-2026 dipilo and contributors
 *
 * Derived from AllTheLeaks (MIT) by Uncandango - the technique of draining
 * DebugSampleSubscriptionTracker's request queue after it is applied. See NOTICE.md.
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU Lesser General Public License as published by the Free
 * Software Foundation; either version 3 of the License, or (at your option) any
 * later version. See <http://www.gnu.org/licenses/>.
 */
package com.dipilodopilasaurus.putapluginit.mixin.alltheleaks;

//? if >=1.21 && <1.21.9 {
import com.dipilodopilasaurus.putapluginit.Config;
import net.minecraft.util.debugchart.DebugSampleSubscriptionTracker;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Queue;

/**
 * Drains {@code subscriptionRequestQueue} once {@code handleSubscriptions} has applied it. Vanilla
 * walks the queue with {@code iterator()} and never removes anything, so every debug-chart
 * subscription request ever made is re-applied on every tick with a fresh timestamp - which also
 * defeats {@code handleUnsubscriptions}, whose 200-tick / 10-second expiry can then never fire. An
 * operator who opens an F3 chart once is subscribed for the life of the process, and their
 * {@code ServerPlayer} - and through it the level - is pinned after they log out.
 *
 * <p>Clearing at {@code RETURN} is equivalent to upstream's {@code Iterator#remove} after each
 * {@code next()}: the loop always runs to completion, so everything in the queue has been written
 * into the subscription map by then. It needs no MixinExtras {@code @Local} capture and no ordinal,
 * so there is no injection point to drift.
 *
 * <p>The class exists only in 1.20.5-1.21.8 - 1.21.9 replaced the whole subscription system with
 * {@code net.minecraft.util.debug} - so the target is gated out of the source rather than skipped at
 * runtime, and {@code PapiMixinConfigPlugin#getMixins} adds the mixin only on the nodes that have it.
 */
@Mixin(DebugSampleSubscriptionTracker.class)
public abstract class DebugSampleSubscriptionTrackerMixin {
    @Shadow
    @Final
    private Queue<?> subscriptionRequestQueue;

    @Inject(method = "handleSubscriptions", at = @At("RETURN"))
    @SuppressWarnings("java:S100") // Mixin requires the papi$ prefix to keep injected members unique.
    private void papi$drainSubscriptionRequests(CallbackInfo ci) {
        if (!this.subscriptionRequestQueue.isEmpty() && Config.isDrainDebugSampleRequestsEnabled()) {
            this.subscriptionRequestQueue.clear();
        }
    }
}
//?}
