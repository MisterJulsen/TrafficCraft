/*
 * TrafficCraft 1.20.1-DL3
 * Copyright (c) 2026 MrJulsen
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package de.mrjulsen.trafficcraft.util;

import com.mojang.serialization.Codec;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;

import java.util.Collection;
import java.util.EnumSet;

public enum RelativeDirection implements StringRepresentable {
    TOP("top"),
    BOTTOM("bottom"),
    RIGHT("right"),
    LEFT("left"),
    FRONT("front"),
    BACK("back");

    public static final Codec<RelativeDirection> CODEC = StringRepresentable.fromEnum(RelativeDirection::values);

    private final String name;

    RelativeDirection(String name) {
        this.name = name;
    }

    public Direction toDirection(Direction facing) {
        return switch (this) {
            case TOP -> Direction.UP;
            case BOTTOM -> Direction.DOWN;
            case RIGHT -> facing.getCounterClockWise(Direction.Axis.Y);
            case LEFT -> facing.getClockWise(Direction.Axis.Y);
            case FRONT -> facing;
            case BACK -> facing.getOpposite();
        };
    }

    public static EnumSet<Direction> toDirections(Direction facing, Collection<RelativeDirection> relDirs) {
        EnumSet<Direction> dirs = EnumSet.noneOf(Direction.class);
        for (RelativeDirection dir : relDirs) {
            dirs.add(dir.toDirection(facing));
        }
        return dirs;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
