package dev.manoj.springbootdemo;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

class Vehicle {
    private String make;
    private String model;
    private  int year;
    public Vehicle(String make, String model, int year) {
        this.make = make;
        this.model = model;
        this.year = year;
    }

    public String getMake() {
        return make;
    }
    public void setMake(String make) {
        this.make = make;
    }
    public String getModel() {
        return model;
    }
    public void setModel(String model) {
        this.model = model;
    }
    public int getYear() {
        return year;
    }
    public void setYear(int year) {
        this.year = year;
    }
}

public class TestDemo {
    public static void main(String[] args) {
        List<Vehicle> vehicles = new ArrayList<>();
        vehicles.add(new Vehicle("Ford", "Mustang", 2020));
        vehicles.add(new Vehicle("Chevrolet", "Camaro", 2020));
        vehicles.add(new Vehicle("Toyota", "Camry", 2021));
        vehicles.add(new Vehicle("Honda", "Civic", 2021));
        vehicles.add(new Vehicle("BMW", "X5", 2020));
        vehicles.add(new Vehicle("Audi", "A4", 2021));

        // Group by year, then sort each group by make
        Map<Integer, List<Vehicle>> vehiclesByYear = vehicles.stream()
                .collect(Collectors.groupingBy(
                        Vehicle::getYear,
                        Collectors.collectingAndThen(
                                Collectors.toList(),
                                list -> list.stream()
                                        .sorted(Comparator.comparing(Vehicle::getMake))
                                        .collect(Collectors.toList())
                        )
                ));

        // Print the result
        vehiclesByYear.forEach((year, vList) -> {
            System.out.println("Year: " + year);
            vList.forEach(v -> System.out.println("  " + v.getMake() + " " + v.getModel()));
        });
    }
}


