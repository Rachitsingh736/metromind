package com.metromind;

import com.metromind.service.DelhiMetroSeedService;
import com.metromind.util.DatabaseProbe;

/**
 * Opt-in academic seed. Does not run at application startup.
 */
public final class DelhiMetroSeed {

    public static void main(String[] args) throws Exception {
        System.out.println("MetroMind Delhi Metro sample seed (academic, opt-in)");
        DatabaseProbe.Result probe = DatabaseProbe.probe();
        if (!probe.ok()) {
            System.err.println(probe.message());
            System.exit(1);
        }
        DelhiMetroSeedService.Result result = new DelhiMetroSeedService().seed();
        System.out.println("Inserted stations: " + result.insertedStations());
        System.out.println("Reused stations: " + result.reusedStations());
        System.out.println("Lines: " + result.lines());
        System.out.println("New trains: " + result.trains());
        result.notes().forEach(System.out::println);
    }
}
