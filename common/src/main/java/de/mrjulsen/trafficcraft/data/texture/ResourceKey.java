/*
 * TrafficCraft 1.20.1-DL3
 * Copyright (c) 2026 MrJulsen
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package de.mrjulsen.trafficcraft.data.texture;

public record ResourceKey<M>(TextureType<M> type, ResourceId id) {
}
