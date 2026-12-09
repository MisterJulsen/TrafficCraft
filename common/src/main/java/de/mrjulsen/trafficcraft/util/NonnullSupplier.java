/*
 * TrafficCraft 1.20.1-DL3
 * Copyright (c) 2026 MrJulsen
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package de.mrjulsen.trafficcraft.util;

import java.util.Objects;
import java.util.function.Supplier;

@FunctionalInterface
public interface NonnullSupplier<T> extends Supplier<T> {

    T getNonnull();

    @Override
    default T get() {
        return Objects.requireNonNull(getNonnull(), "Item must not be null.");
    }
}
