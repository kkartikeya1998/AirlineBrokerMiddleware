package be.kuleuven.distributedsystems.cloud.managers;

import be.kuleuven.distributedsystems.cloud.auth.SecurityFilter;
import be.kuleuven.distributedsystems.cloud.auth.WebSecurityConfig;
import be.kuleuven.distributedsystems.cloud.entities.Booking;
import be.kuleuven.distributedsystems.cloud.entities.Quote;
import be.kuleuven.distributedsystems.cloud.entities.Ticket;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.util.retry.Retry;

import javax.annotation.Resource;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class BookingManager {

    @Value("${logger.general.enabled}")
    private boolean LOGGER;
    @Value("${airlines.protocolprefix}")
    private String AIRLINE_URI_PREFIX;
    @Value("${airlines.key}")
    private String AIRLINE_KEY;
    @Value("${retry.maxattempts}")
    private int RETRY_MAX_ATTEMPTS;
    @Value("${retry.backoff}")
    private int RETRY_DELAY;
    @Resource(name = "webClientBuilder")
    private WebClient.Builder webClientBuilder;
    @Resource(name="databaseManager")
    private DatabaseManager databaseManager;
    @Autowired
    SecurityFilter securityFilter;


    public boolean bookQuotes(Quote[] quotes, String userEmail) {
        if(LOGGER) {
            System.out.println("BookingManager\t: bookQuotes");
        }

        if(quotes == null) {
            if(LOGGER) {
                System.out.println("\t>> Quotes persisted on pubsub endpoint were null.");
            }
            return false;
        }

        List<Ticket> bookedTickets = new ArrayList<>();
        UUID bookingRef = UUID.randomUUID();

        boolean failure = false;
        for(Quote q : quotes) {

            Ticket oldTicket = getSingleTicket(q.getAirline(), q.getFlightId().toString(), q.getSeatId().toString());
            if(oldTicket == null) {
                Ticket ticket = bookSingleTicket(q.getAirline(), q.getFlightId().toString()
                        , q.getSeatId().toString(), userEmail,
                        bookingRef.toString());

                bookedTickets.add(ticket);

                if(LOGGER) {
                    System.out.println("\t\tCreated ticket with {BookingRef:TicketId} : {" + bookingRef + " : " + ticket.getTicketId() + "}");
                }
            }else {
                failure = true;
                break;
            }
            Ticket ticketConfirmation = getSingleTicket(q.getAirline(), q.getFlightId().toString(), q.getSeatId().toString());
            if(ticketConfirmation.getBookingReference().equals(bookingRef)) {
                failure = true;
                break;
            }
        }

        if(failure) {
            for(Ticket ticket : bookedTickets) {
                cancelTicket(ticket.getAirline(), ticket.getFlightId().toString(), ticket.getSeatId().toString(), ticket.getTicketId().toString());
                bookedTickets.clear();
            }

            if(LOGGER) {
                System.out.println("\t\tQuote cannot be confirmed!");
            }
            return false;
        }
        Booking bookingCreated = new Booking(bookingRef, LocalDateTime.now(), bookedTickets, userEmail);
        databaseManager.addBooking(bookingCreated);

        if(LOGGER) {
            System.out.println("\tBooking successfully made for user \""  + userEmail + "\" with Ref : " + bookingRef);
        }
        return true;
    }

    public List<Booking> getBookingsForCustomer() {
        String userEmail = WebSecurityConfig.getUser().getEmail();
        List<Booking> bookings = databaseManager.getCustomerBookings(userEmail);

        if(LOGGER) {
            System.out.println("BookingManager\t: getBookingsForCustomer");
            System.out.println("\tBookings for the user \"" + userEmail +  "\" are:");
            if(bookings != null && bookings.size() > 0) {
                for (Booking b : bookings) {
                    System.out.println("\t\tBooking ID: " + b.getId());
                }
            }
        }

        return bookings;
    }

    public List<Booking> getAllBookings() {
        if(LOGGER) {
            System.out.println("BookingManager\t: getAllBookings");
        }

        List<Booking> allBookings = new ArrayList<>();

        try {
            allBookings = databaseManager.getAllBookings();
        } catch(Exception e) {
            System.out.println("\t Failed read from firestore: " + e.getMessage());
        }
        return allBookings;
    }

    public List<String> getBestCustomers() {
        if(LOGGER) {
            System.out.println("BookingManager\t: getBestCustomers");
        }


        List<String> bestCustomers = new ArrayList<>();
        int maxTicketCount = 0;

        HashMap<String, Integer> customerTicketCounts = new HashMap<>();
        List<Booking> allBookings = databaseManager.getAllBookings();
        for(Booking booking : allBookings) {
            String customerEmail= booking.getCustomer();
            Integer ticketsCount = booking.getTickets().size();

            if(!customerTicketCounts.containsKey(customerEmail))
                customerTicketCounts.put(customerEmail, ticketsCount);
            else
                customerTicketCounts.put(customerEmail, customerTicketCounts.get(customerEmail) + ticketsCount);

            if(customerTicketCounts.get(customerEmail) > maxTicketCount) {
                bestCustomers.clear();
                maxTicketCount = customerTicketCounts.get(customerEmail);
            }

            if(customerTicketCounts.get(customerEmail) == maxTicketCount)
                bestCustomers.add(customerEmail);
        }
        return bestCustomers;

    }

    private Ticket bookSingleTicket(String airline, String flightId, String seatId, String customerName, String bookingRef) {
        return webClientBuilder.baseUrl(AIRLINE_URI_PREFIX + airline).build().put().uri(uriBuilder -> uriBuilder
                        .path("/flights/" + flightId + "/seats/" + seatId + "/ticket")
                        .queryParam("customer", customerName)
                        .queryParam("bookingReference", bookingRef)
                        .queryParam("key", AIRLINE_KEY)
                        .build()
                )
                .retrieve()
                .bodyToMono(Ticket.class)
                .doOnError(throwable -> {
                    if(LOGGER) System.out.println("\t\t\tFailed to book ticket : " + throwable.getMessage());
                })
                .retryWhen(Retry.fixedDelay(RETRY_MAX_ATTEMPTS, Duration.ofMillis(RETRY_DELAY)))
                .block();
    }

    private Ticket getSingleTicket(String airline, String flightId, String seatId) {
        try {
            return webClientBuilder.baseUrl(AIRLINE_URI_PREFIX + airline).build().get().uri(uriBuilder -> uriBuilder
                            .path("/flights/" + flightId + "/seats/" + seatId + "/ticket")
                            .queryParam("key", AIRLINE_KEY)
                            .build()
                    )
                    .retrieve()
                    .bodyToMono(Ticket.class)
                    .retryWhen(Retry.fixedDelay(RETRY_MAX_ATTEMPTS, Duration.ofMillis(50)))
                    .block();
        } catch (Exception e){
              if(LOGGER)
                  System.out.println("\t\tFailed to get ticket: " + e.getMessage());
              return null;
        }
    }

    private boolean cancelTicket(String airline, String flightId, String seatId, String ticketId) {
        webClientBuilder.baseUrl(AIRLINE_URI_PREFIX+airline).build().put().uri(uriBuilder -> uriBuilder
                .path("/flights/" + flightId + "/seats/" + seatId + "/ticket/" + ticketId)
                .queryParam("key", AIRLINE_KEY)
                .build()
            )
            .retrieve()
            .bodyToMono(String.class)
            .retryWhen(Retry.fixedDelay(RETRY_MAX_ATTEMPTS, Duration.ofMillis(50)))
            .block();
        if(LOGGER) {
            System.out.println("\t\tCancelled ticket for {flightId:seatId:ticketId} : {" + flightId + ":" + seatId + ":" + ticketId + "}" );
        }
        return true;
    }
}
