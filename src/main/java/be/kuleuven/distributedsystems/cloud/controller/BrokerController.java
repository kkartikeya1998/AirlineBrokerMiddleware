package be.kuleuven.distributedsystems.cloud.controller;

import be.kuleuven.distributedsystems.cloud.entities.Quote;
import be.kuleuven.distributedsystems.cloud.managers.BookingManager;
import com.google.gson.*;
import net.minidev.json.JSONObject;
import net.minidev.json.parser.JSONParser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.util.Base64;

@RestController
@RequestMapping("/broker")
public class BrokerController {

    @Value("${logger.general.enabled}")
    private boolean LOGGER;

    @Autowired
    Gson gson;

    @Resource(name="bookingManager")
    BookingManager bookingManager;

    @PostMapping("/confirmQuotes")
    public void confirmQuotes (@RequestBody String body) throws UnsupportedEncodingException, ParseException {
        if(LOGGER) {
            System.out.println("BrokerController\t: confirmQuotes");
        }
        Quote[] quotes = null;
        String customerEmail = "";
        try {
            String res = new String (body.getBytes());
            JSONParser parser = new JSONParser();
            JSONObject json = (JSONObject) parser.parse(res);
            String encoded_message = (((JSONObject)parser.parse(json.get("message").toString())).get("data").toString());
            String decoded_message = new String(Base64.getDecoder().decode(encoded_message), StandardCharsets.UTF_8);
            JSONObject jsonObject = gson.fromJson(decoded_message, JSONObject.class);

            customerEmail = jsonObject.getAsString("CustomerEmail");
            String jsonQuotesString = jsonObject.getAsString("Quotes");

            JsonArray jsonQuotesArray = gson.fromJson(jsonQuotesString, JsonArray.class);
            quotes = new Quote[jsonQuotesArray.size()];
            int ind = 0;
            for (JsonElement jsonQuoteElement : jsonQuotesArray) {
                Quote latest = gson.fromJson(jsonQuoteElement, Quote.class);
                quotes[ind++] = latest;
                if (LOGGER) {
                    System.out.println("\t\t\t" + latest.getAirline() + "\t" + latest.getSeatId().toString() + "\t" + latest.getFlightId().toString());
                }
            }
        } catch(Exception e) {
            System.out.println("You (probably) messed up PubSub! " + e.getMessage());
        }
        bookingManager.bookQuotes(quotes, customerEmail.substring(1, customerEmail.length()-1));
    }
}
