
package com.metromind.model;

public class Train {

    private int trainId;
    private String trainNumber;
    private String trainName;
    private int capacity;
    private String status;
    private Integer currentStationId;

    // Default constructor
    public Train() {
    }

    // Constructor without train ID
    public Train(String trainNumber, String trainName,
                 int capacity, String status,
                 Integer currentStationId) {
        this.trainNumber = trainNumber;
        this.trainName = trainName;
        this.capacity = capacity;
        this.status = status;
        this.currentStationId = currentStationId;
    }

    // Constructor with train ID
    public Train(int trainId, String trainNumber,
                 String trainName, int capacity,
                 String status, Integer currentStationId) {
        this.trainId = trainId;
        this.trainNumber = trainNumber;
        this.trainName = trainName;
        this.capacity = capacity;
        this.status = status;
        this.currentStationId = currentStationId;
    }

    public int getTrainId() {
        return trainId;
    }

    public void setTrainId(int trainId) {
        this.trainId = trainId;
    }

    public String getTrainNumber() {
        return trainNumber;
    }

    public void setTrainNumber(String trainNumber) {
        this.trainNumber = trainNumber;
    }

    public String getTrainName() {
        return trainName;
    }

    public void setTrainName(String trainName) {
        this.trainName = trainName;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getCurrentStationId() {
        return currentStationId;
    }

    public void setCurrentStationId(Integer currentStationId) {
        this.currentStationId = currentStationId;
    }

    @Override
    public String toString() {
        return "Train{" +
                "trainId=" + trainId +
                ", trainNumber='" + trainNumber + '\'' +
                ", trainName='" + trainName + '\'' +
                ", capacity=" + capacity +
                ", status='" + status + '\'' +
                ", currentStationId=" + currentStationId +
                '}';
    }
}
