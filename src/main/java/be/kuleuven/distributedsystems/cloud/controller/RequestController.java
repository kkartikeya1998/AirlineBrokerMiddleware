package be.kuleuven.distributedsystems.cloud.controller;

import be.kuleuven.distributedsystems.cloud.entities.*;
import be.kuleuven.distributedsystems.cloud.managers.BookingManager;
import be.kuleuven.distributedsystems.cloud.managers.FlightManager;
import be.kuleuven.distributedsystems.cloud.managers.IndirectManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestController
public class RequestController {
    final String BASE_URI_RELIABLE = "reliable-airline.com";
    final String BASE_URI_UNRELIABLE = "unreliable-airline.com";

    @Value("${logger.general.enabled}")
    private boolean LOGGER;
    @Resource(name="flightManager")
    private FlightManager flightManager;
    @Resource(name="bookingManager")
    private BookingManager bookingManager;

    @Resource(name="indirectManager")
    private IndirectManager indirectManager;

    @GetMapping("/api/getFlights")
    public ResponseEntity<List<Flight>> getFlights() {
        if (LOGGER) {
            System.out.println("------------------------------------");
            System.out.println("RequestController\t: getFlights");
        }
        try {
            List<Flight> reliableFlights = flightManager.getFlights(BASE_URI_RELIABLE);
            List<Flight> unreliableFlights = flightManager.getFlights(BASE_URI_UNRELIABLE);
            List<Flight> flights = new ArrayList<>();
            flights.addAll(reliableFlights);
            flights.addAll(unreliableFlights);
            return ResponseEntity.status(HttpStatus.OK).body(flights);
        } catch (Exception e) {
            System.out.println("BigOops");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @GetMapping("/api/getFlight")
    public ResponseEntity<Flight> getFlight(@RequestParam("airline") String airline, @RequestParam("flightId") UUID flightId) {
        if(LOGGER) {
            System.out.println("------------------------------------");
            System.out.println("RequestController\t: getFlight: " + airline);
        }
        try{
            Flight flight = flightManager.getFlight(airline, flightId.toString());
            return ResponseEntity.status(HttpStatus.OK).body(flight);
        } catch (Exception e) {
            System.out.println("BigOops");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @GetMapping("/api/getFlightTimes")
    public ResponseEntity<List<LocalDateTime>> getFlightTimes(@RequestParam("airline") String airline, @RequestParam("flightId") UUID flightId) {
        if(LOGGER) {
            System.out.println("------------------------------------");
            System.out.println("RequestController\t: getFlightTimes");
        }
        try {
            List<LocalDateTime> schedules = flightManager.getFlightTime(airline, flightId.toString());
            return ResponseEntity.status(HttpStatus.OK).body(schedules);
        } catch (Exception e) {
            System.out.println("BigOops");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }

    }

    @GetMapping("/api/getAvailableSeats")
    public ResponseEntity<SeatClassesList> getAvailableSeats(@RequestParam("airline") String airline, @RequestParam("flightId") UUID flightId, @RequestParam("time") String time) {
        if(LOGGER) {
            System.out.println("------------------------------------");
            System.out.println("RequestController\t: getAvailableSeats");
        }
        try{
            SeatClassesList seats = flightManager.getAvailableSeats(airline, flightId.toString(), time);
            return ResponseEntity.status(HttpStatus.OK).body(seats);
        } catch (Exception e) {
            System.out.println("BigOops");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @GetMapping("/api/getSeat")
    public ResponseEntity<Seat> getSeat(@RequestParam("airline") String airline, @RequestParam("flightId") UUID flightId, @RequestParam("seatId") UUID seatId) {
        if(LOGGER) {
            System.out.println("------------------------------------");
            System.out.println("RequestController\t: getSeat");
        }
        try{
            Seat seat = flightManager.getSeat(airline, flightId.toString(), seatId.toString());
            return ResponseEntity.status(HttpStatus.OK).body(seat);
        } catch (Exception e) {
            System.out.println("BigOops");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @PostMapping("/api/confirmQuotes")
    public void confirmQuotes(@RequestBody Quote[] quotes) {
        if(LOGGER) {
            System.out.println("------------------------------------");
            System.out.println("RequestController\t: confirmQuotes");
        }
        indirectManager.publishQuotes(quotes);
    }

    @GetMapping("/api/getBookings")
    public ResponseEntity<List<Booking>> getBookings() {
        if(LOGGER) {
            System.out.println("------------------------------------");
            System.out.println("RequestController\t: getBookings");
        }
        try{
            List<Booking> bookings = bookingManager.getBookingsForCustomer();
            return ResponseEntity.status(HttpStatus.MULTI_STATUS).body(bookings);
        } catch (Exception e) {
            System.out.println("BigOops");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @GetMapping("/api/getAllBookings")
    public ResponseEntity<List<Booking>> getAllBookings() {
        if(LOGGER) {
            System.out.println("------------------------------------");
            System.out.println("RequestController\t: getAllBookings");
        }
        try{
            List<Booking> allBookings = bookingManager.getAllBookings();
            return ResponseEntity.status(HttpStatus.OK).body(allBookings);

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }

    @GetMapping("/api/getBestCustomers")
    public ResponseEntity<List<String>> getBestCustomers() {
        if(LOGGER) {
            System.out.println("------------------------------------");
            System.out.println("RequestController\t: getBestCustomers");
        }
        try {
            List<String> bestCustomers = bookingManager.getBestCustomers();
            return ResponseEntity.status(HttpStatus.OK).body(bestCustomers);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(null);
        }
    }
}
