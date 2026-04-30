package be.kuleuven.distributedsystems.cloud.managers;

import be.kuleuven.distributedsystems.cloud.entities.Flight;
import be.kuleuven.distributedsystems.cloud.entities.Seat;
import be.kuleuven.distributedsystems.cloud.entities.SeatClassesList;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.hateoas.CollectionModel;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.util.retry.Retry;

import javax.annotation.Resource;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class FlightManager {

    @Resource(name = "webClientBuilder")
    private WebClient.Builder webClientBuilder;
    @Value("${airlines.key}")
    private String AIRLINE_KEY;
    @Value("${airlines.protocolprefix}")
    private String AIRLINE_URL_PREFIX;
    @Value("${retry.maxattempts}")
    private int RETRY_MAX_ATTEMPTS;
    @Value("${retry.backoff}")
    private int RETRY_DELAY;
    @Value("${logger.general.enabled}")
    private boolean LOGGER;

    public List<Flight> getFlights(String airlines) {
        List<Flight> rv = webClientBuilder.baseUrl(AIRLINE_URL_PREFIX + airlines).build().get().uri(uriBuilder -> uriBuilder
                        .path("/flights")
                        .queryParam("key", this.AIRLINE_KEY)
                        .build())
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<CollectionModel<Flight>>() {})
                .doOnError(throwable -> {
                    if(LOGGER) logFailure(throwable);
                })
                .retryWhen(Retry.fixedDelay(RETRY_MAX_ATTEMPTS, Duration.ofMillis(RETRY_DELAY)))
                .block()
                .getContent()
                .stream().toList();

        if(LOGGER) {
            System.out.println("FlightManager\t: getFlights:\t");
            for(Flight f : rv)
                System.out.println("\t\t" + f.toString());
        }
        return rv;
    }

    public Flight getFlight(String airline, String flightId) {
        Flight flight = webClientBuilder.baseUrl(AIRLINE_URL_PREFIX + airline).build().get().uri(uriBuilder -> uriBuilder
                        .path("/flights" + "/" + flightId)
                        .queryParam("key", this.AIRLINE_KEY)
                        .build())
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<Flight>() {})
                .doOnError(throwable -> {
                    if(LOGGER) logFailure(throwable);
                })
                .retryWhen(Retry.fixedDelay(RETRY_MAX_ATTEMPTS, Duration.ofMillis(RETRY_DELAY)))
                .block();

        if(LOGGER) {
            System.out.println("FlightManager\t: getFlight:\t");
            System.out.println("\t\t" + flight.toString());
        }
        return flight;
    }

    public List<LocalDateTime> getFlightTime(String airline, String flightId){
        List<LocalDateTime> flightTimes = webClientBuilder.baseUrl(AIRLINE_URL_PREFIX + airline).build().get().uri(uriBuilder -> uriBuilder
                        .path("/flights/"+ flightId + "/times")
                        .queryParam("key", this.AIRLINE_KEY)
                        .build())
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<CollectionModel<LocalDateTime>>() {})
                .doOnError(throwable -> {
                    if(LOGGER) logFailure(throwable);
                })
                .retryWhen(Retry.fixedDelay(RETRY_MAX_ATTEMPTS, Duration.ofMillis(RETRY_DELAY)))
                .block()
                .getContent()
                .stream().toList();
        ArrayList<LocalDateTime> flightTimesSorted = new ArrayList<>(flightTimes);
        Collections.sort(flightTimesSorted);


        if(LOGGER) {
            System.out.println("FlightManager\t: getFlightTime:\t");
            for( LocalDateTime ldt : flightTimesSorted)
                System.out.print("\t" + ldt);
        }

        return flightTimesSorted;
    }

    public SeatClassesList getAvailableSeats(String airline, String flightId, String time) {
        List<Seat> availableSeats = webClientBuilder.baseUrl(AIRLINE_URL_PREFIX + airline).build().get().uri(uriBuilder -> uriBuilder
                        .path("/flights/"+ flightId + "/seats")
                        .queryParam("time", time)
                        .queryParam("available", true)
                        .queryParam("key", AIRLINE_KEY)
                        .build())
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<CollectionModel<Seat>>() {})
                .doOnError(throwable -> {
                    if(LOGGER) logFailure(throwable);
                })
                .retryWhen(Retry.fixedDelay(RETRY_MAX_ATTEMPTS, Duration.ofMillis(RETRY_DELAY)))
                .block()
                .getContent()
                .stream().toList();
        List<Seat> sortableSeats = new ArrayList<>(availableSeats);
        Collections.sort(sortableSeats);

        SeatClassesList sortedAndSeparatedSeats = new SeatClassesList(sortableSeats);
        if(LOGGER) {
            System.out.println("FlightManager\t: getAvailableSeats:\t");
            for(Seat seat : sortedAndSeparatedSeats.getFirst())
                System.out.print("\t" + seat.toString());
            for(Seat seat : sortedAndSeparatedSeats.getBusiness())
                System.out.print("\t" + seat.toString());
            for(Seat seat : sortedAndSeparatedSeats.getEconomy())
                System.out.print("\t" + seat.toString());
        }
        return sortedAndSeparatedSeats;
    }

    public Seat getSeat(String airline, String flightId, String seatId) {
        Seat seat = webClientBuilder.baseUrl(AIRLINE_URL_PREFIX + airline).build().get().uri(uriBuilder -> uriBuilder
                        .path("/flights/" + flightId + "/seats/" + seatId)
                        .queryParam("key", AIRLINE_KEY)
                        .build()
                )
                .retrieve()
                .bodyToMono(Seat.class)
                .doOnError(throwable -> {
                    if(LOGGER) logFailure(throwable);
                })
                .retryWhen(Retry.fixedDelay(RETRY_MAX_ATTEMPTS, Duration.ofMillis(RETRY_DELAY)))
                .block();

        if(LOGGER) {
            System.out.println("FlightManager\t: getSeat");
            System.out.println("\t\t" + seat.toString());
        }
        return seat;
    }

        private void logFailure(Throwable throwable) {
            System.out.println("!!! FAILED Request to Airline: " + throwable.getMessage() + "!!!");
        }
}
