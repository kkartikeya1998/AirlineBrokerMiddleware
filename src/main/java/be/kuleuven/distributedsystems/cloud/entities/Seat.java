package be.kuleuven.distributedsystems.cloud.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class Seat implements Comparable<Seat>{
    private String airline;
    private UUID flightId;
    private UUID seatId;
    private LocalDateTime time;
    private String type;
    private String name;
    private double price;

    public Seat() {
    }

    public Seat(String airline, UUID flightId, UUID seatId, LocalDateTime time, String type, String name, double price) {
        this.airline = airline;
        this.flightId = flightId;
        this.seatId = seatId;
        this.time = time;
        this.type = type;
        this.name = name;
        this.price = price;
    }

    public String getAirline() {
        return airline;
    }

    public UUID getFlightId() {
        return flightId;
    }

    public UUID getSeatId() {
        return this.seatId;
    }

    public LocalDateTime getTime() {
        return this.time;
    }

    public String getType() {
        return this.type;
    }

    public String getName() {
        return this.name;
    }

    public double getPrice() {
        return this.price;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Seat)) {
            return false;
        }
        var other = (Seat) o;
        return this.airline.equals(other.airline)
                && this.flightId.equals(other.flightId)
                && this.seatId.equals(other.seatId);
    }

    @Override
    public int compareTo(Seat b){
        String n_a = this.name;
        String n_b = b.name;

        int r_a = Integer.parseInt(n_a.substring(0, n_a.length()-1));
        int r_b = Integer.parseInt(n_b.substring(0, n_b.length()-1));

        int t_a = typePriority(this.type.charAt(0));
        int t_b = typePriority(b.type.charAt(0));
        if(t_a != t_b)
            return (t_b - t_a);

        if(r_a > r_b) return 1;
        else if(r_a < r_b) return -1;

        char c_a = n_a.charAt(n_a.length()-1);
        char c_b = n_b.charAt(n_b.length()-1);
        if(c_a == c_b) {
            //     throw new Exception();
            return 0;
        }
        return (c_a - c_b > 0? 1 : -1);
    }

    private int typePriority(char a){
        if(a == 'E')
            return 1;
        if(a == 'B')
            return 2;
        if(a == 'F')
            return 3;
        return 0;
    }

    @Override
    public int hashCode() {
        return this.airline.hashCode() * this.flightId.hashCode() * this.seatId.hashCode();
    }

    @Override
    public String toString() {
        return (this.getSeatId() + "\t" + this.getName() + "\t" + this.getType() + "\t" + this.getPrice());
    }
}
