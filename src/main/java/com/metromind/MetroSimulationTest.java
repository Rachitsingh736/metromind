package com.metromind;

import java.sql.SQLException;

import com.metromind.service.MetroSimulationService;
import com.metromind.simulation.SimulationStepResult;

public class MetroSimulationTest {

    public static void main(String[] args) {

        MetroSimulationService simulation =
                new MetroSimulationService();

        if (args.length != 2 || !com.metromind.simulation.DemoMode.enabled()) {
            System.out.println("On a disposable database, enable METROMIND_DEMO_MODE and specify train ID and route ID.");
            return;
        }
        int trainId = Integer.parseInt(args[0]);
        int routeId = Integer.parseInt(args[1]);

        try {
            for (int i = 1; i <= 5; i++) {

                SimulationStepResult result =
                        simulation.moveTrainToNextStation(trainId, routeId);

                System.out.println(
                        "Simulation Step " + i + ": "
                        + result.outcome() + " - "
                        + result.message());

                if (result.routeCompleted() || result.rejected()) {
                    break;
                }
            }

        } catch (SQLException e) {
            System.out.println("Simulation Error: " + e.getMessage());
        }
    }
}
