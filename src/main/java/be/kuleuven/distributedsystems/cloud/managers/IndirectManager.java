package be.kuleuven.distributedsystems.cloud.managers;

import be.kuleuven.distributedsystems.cloud.auth.WebSecurityConfig;
import be.kuleuven.distributedsystems.cloud.entities.Quote;
import be.kuleuven.distributedsystems.cloud.entities.User;
import com.google.api.core.ApiFuture;
import com.google.cloud.pubsub.v1.Publisher;
import com.google.gson.Gson;
import com.google.protobuf.ByteString;
import com.google.pubsub.v1.PubsubMessage;
import net.minidev.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class IndirectManager {

    @Value("${logger.general.enabled}")
    private boolean LOGGER;
    @Autowired
    Publisher publisher;
    @Autowired
    Gson gson;

    public void publishQuotes(Quote[] quotes) {
        if(LOGGER) {
            System.out.println("IndirectManager\t: publishQuotes");
        }
        User user = WebSecurityConfig.getUser();

        JSONObject jsonObject = new JSONObject();
        jsonObject.appendField("Quotes", gson.toJson(quotes));
        jsonObject.appendField("CustomerEmail", gson.toJson(user.getEmail()));

        String data = gson.toJson(jsonObject);
        ByteString dataBytes = ByteString.copyFromUtf8(data);

        PubsubMessage message = PubsubMessage.newBuilder().setData(dataBytes).build();

        ApiFuture<String> futureRef = publisher.publish(message);

        if(LOGGER) {
            System.out.println("\t\t\tCreated a JSON Object : ");
            System.out.println(jsonObject);
        }
    }
}
