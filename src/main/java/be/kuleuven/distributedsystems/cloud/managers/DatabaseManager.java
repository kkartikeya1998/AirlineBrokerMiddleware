package be.kuleuven.distributedsystems.cloud.managers;

import be.kuleuven.distributedsystems.cloud.entities.Booking;
import be.kuleuven.distributedsystems.cloud.entities.Ticket;
import com.google.api.core.ApiFuture;
import com.google.cloud.firestore.*;
import com.google.gson.Gson;
import net.minidev.json.JSONArray;
import net.minidev.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ExecutionException;

@Repository
public class DatabaseManager {
    @Value ("${logger.general.enabled}")
    private boolean LOGGER;
    @Value("${core.projectid}")
    private String PROJECT_ID;
    private Firestore database;
    private CollectionReference collectionReference;
    @Autowired
    private Gson gson;

    public DatabaseManager() {
        FirestoreOptions firestoreOptions = FirestoreOptions.getDefaultInstance().toBuilder()
                .setProjectId(PROJECT_ID)
                .setEmulatorHost("0.0.0.0:8084")
                .setCredentials(new FirestoreOptions.EmulatorCredentials())
                .build();
        this.database = firestoreOptions.getService();
        this.collectionReference = this.database.collection("AllBookings");
    }

    public void addBooking(Booking booking) {
        if (LOGGER) {
            System.out.println("DatabaseManager\t: addBooking");
        }

        JSONArray ticketsArray = new JSONArray();
        for (Ticket ticket : booking.getTickets()) {
            ticketsArray.add(gson.toJson(ticket));
        }
        JSONObject jsonObject = new JSONObject();
        jsonObject.appendField("id", booking.getId().toString());
        jsonObject.appendField("customer", booking.getCustomer());
        jsonObject.appendField("time", booking.getTime().toString());
        jsonObject.appendField("tickets", ticketsArray);


        if (LOGGER) {
            System.out.println("\tWriting to firestore: " + jsonObject);
        }

        try{
            ApiFuture<DocumentReference> result = collectionReference.add(jsonObject);
            DocumentReference docRef = result.get();
            if(LOGGER) System.out.println("\t\tWritten document to database : " + docRef);
        } catch (InterruptedException | ExecutionException e) {
            if(LOGGER) System.out.println("\t!!!Failed to write to firestore: " + e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private List<Booking> executeQuery(Query query) {
        if(LOGGER) {
            System.out.println("\tDatabaseManager\t: executeQuery");
        }
        List<Booking> knownBookings = new ArrayList<>();

        ApiFuture<QuerySnapshot> querySnapshotFuture = query.get();

        try{
            QuerySnapshot querySnapshot = querySnapshotFuture.get();

            for (QueryDocumentSnapshot document : querySnapshot) {
                UUID bookingId = UUID.fromString((String)document.get("id"));
                String customerEmail = (String)document.get("customer");
                LocalDateTime time = LocalDateTime.parse((String) document.get("time"));
                List<String> jsonTickets = (ArrayList<String>) document.get("tickets");
                List<Ticket> tickets = new ArrayList<>();
                for(String t : jsonTickets)
                    tickets.add(gson.fromJson(t, Ticket.class));

                Booking documentBooking = new Booking(bookingId, time, tickets, customerEmail);
                knownBookings.add(documentBooking);
            }
        }catch (Exception e) {
            System.out.println("\tFailed to read from firestore: " + e.getMessage());
        }
        return knownBookings;
    }

    public List<Booking> getCustomerBookings (String customerEmail) {
        if(LOGGER) {
            System.out.println("DatabaseManager\t: getCustomerBookings");
        }
        return executeQuery(collectionReference.whereEqualTo("customer", customerEmail));
    }

    public List<Booking> getAllBookings() {
        if(LOGGER) {
            System.out.println("DatabaseManager\t: getAllBookings");
        }
        return executeQuery(collectionReference);
    }
}
