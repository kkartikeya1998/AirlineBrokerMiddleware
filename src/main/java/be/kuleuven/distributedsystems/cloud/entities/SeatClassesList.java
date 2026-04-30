package be.kuleuven.distributedsystems.cloud.entities;

import java.util.ArrayList;
import java.util.List;

public class SeatClassesList {
    List<Seat> First;
    List<Seat> Business;
    List<Seat> Economy;

    public SeatClassesList(List<Seat> mixed) {
        this.First = new ArrayList<>();
        this.Business = new ArrayList<>();
        this.Economy = new ArrayList<>();
        for(Seat s : mixed) {
            if(s.getType().compareTo("Economy") == 0)
                this.Economy.add(s);
            else if(s.getType().compareTo("Business") == 0)
                this.Business.add(s);
            else
                this.First.add(s);
        }
    }

    public List<Seat> getFirst(){ return this.First;}
    public List<Seat> getBusiness(){ return this.Business;}
    public List<Seat> getEconomy(){ return this.Economy;}

}
