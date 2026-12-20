package com.metromind;

import com.metromind.util.DatabaseProbe;

public class DBTest {
    public static void main(String[] args) {
        DatabaseProbe.Result result = DatabaseProbe.probe();
        System.out.println(result.message());
        if (!result.ok()) {
            System.exit(1);
        }
    }
}
