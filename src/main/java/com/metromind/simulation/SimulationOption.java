package com.metromind.simulation;

public record SimulationOption(int id, String label) {

    @Override
    public String toString() {
        return label;
    }
}
