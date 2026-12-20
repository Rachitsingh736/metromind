package com.metromind.network;

/**
 * Collision-safe stop index for a line whose stop numbers are unique.
 */
public final class StopPlacement {

    private StopPlacement() {
    }

    public static int targetOrder(String placement, int neighborOrder, int currentMax) {
        int max = Math.max(0, currentMax);
        if (placement == null) {
            throw new IllegalArgumentException("Choose where the stop is placed.");
        }
        return switch (placement) {
            case "BEGINNING" -> 1;
            case "END" -> max + 1;
            case "AFTER" -> {
                if (neighborOrder < 1 || neighborOrder > max) {
                    throw new IllegalArgumentException("Choose a stop that is already on this line.");
                }
                yield neighborOrder + 1;
            }
            case "BEFORE" -> {
                if (neighborOrder < 1 || neighborOrder > max) {
                    throw new IllegalArgumentException("Choose a stop that is already on this line.");
                }
                yield neighborOrder;
            }
            default -> throw new IllegalArgumentException("Unknown placement.");
        };
    }
}
