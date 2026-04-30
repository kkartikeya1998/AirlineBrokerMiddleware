package be.kuleuven.distributedsystems.cloud;

import com.google.api.gax.core.CredentialsProvider;
import com.google.api.gax.core.NoCredentialsProvider;
import com.google.api.gax.grpc.GrpcTransportChannel;
import com.google.api.gax.rpc.FixedTransportChannelProvider;
import com.google.api.gax.rpc.TransportChannelProvider;
import com.google.cloud.pubsub.v1.*;
import com.google.pubsub.v1.*;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.hateoas.config.EnableHypermediaSupport;
import org.springframework.hateoas.config.HypermediaWebClientConfigurer;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.security.web.firewall.DefaultHttpFirewall;
import org.springframework.security.web.firewall.HttpFirewall;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.io.IOException;
import java.util.Objects;

@EnableHypermediaSupport(type = EnableHypermediaSupport.HypermediaType.HAL)
@SpringBootApplication
public class Application {

    @Value("${logger.general.enabled}")
    private static boolean LOGGER;
    @Value("${core.projectid}")
    private static String CORE_PROJECT_ID;
    final private static String projectID = "flight-project-id";
    final private static String topicID = "flight-topic-id";
    final private static String subscriptionId = "flight-subscription-id";
    final private static String pushEndpoint = "http://localhost:8080/broker/confirmQuotes";

    private static TransportChannelProvider channelProvider;
    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws IOException {
        System.setProperty("server.port", System.getenv().getOrDefault("PORT", "8080"));

        // PubSub Setup
        ManagedChannel channel = ManagedChannelBuilder.forTarget("localhost:8083").usePlaintext().build();

        channelProvider = FixedTransportChannelProvider.create(GrpcTransportChannel.create(channel));
        CredentialsProvider credintialsProvider = NoCredentialsProvider.create();

        createTopic(credintialsProvider);
        createPushSubscription(credintialsProvider);

        // TEST code

        // TEST code end
        ApplicationContext context = SpringApplication.run(Application.class, args);

        // TODO: (level 2) load this data into Firestore
        String data = new String(new ClassPathResource("data.json").getInputStream().readAllBytes());
    }

    public static void createTopic(CredentialsProvider credentialsProvider) throws IOException {
        try (TopicAdminClient topicAdminClient = TopicAdminClient.create(
                TopicAdminSettings.newBuilder().setTransportChannelProvider(channelProvider).setCredentialsProvider(credentialsProvider).build()
        )) {
            TopicName topicName = TopicName.of(projectID, topicID);
            Topic topic = topicAdminClient.createTopic(topicName);

            if(LOGGER) {
                System.out.println("Created topic: " + topic.getName());
            }
        }catch (Exception e){
            if(LOGGER) {
                System.out.println("Topic already existed : " + e.getMessage());
            }
        }
    }

    public static void createPushSubscription(CredentialsProvider credentialsProvider) throws IOException {
        try (SubscriptionAdminClient subscriptionAdminClient = SubscriptionAdminClient.create(
                SubscriptionAdminSettings.newBuilder().setTransportChannelProvider(channelProvider)
                        .setCredentialsProvider(credentialsProvider).build()
        )) {
            TopicName topicName = TopicName.of(projectID, topicID);
            SubscriptionName subscriptionName = SubscriptionName.of(projectID, subscriptionId);
            PushConfig pushConfig = PushConfig.newBuilder().setPushEndpoint(pushEndpoint).build();

            Subscription subscription =
                    subscriptionAdminClient.createSubscription(subscriptionName, topicName, pushConfig, 60);

            if(LOGGER) {
                System.out.println("Created push subscription: " + subscription.getName());
            }
        } catch (Exception e){
            if(LOGGER) {
                System.out.println("Subscription already exists : " + e.getMessage());
            }
        }
    }

    @Bean
    public Publisher publisher() throws IOException {
        ManagedChannel channel = ManagedChannelBuilder.forTarget("localhost:8083").usePlaintext().build();
        try {
            CredentialsProvider credentialsProvider = NoCredentialsProvider.create();
            TopicAdminClient topicClient =
                    TopicAdminClient.create(
                            TopicAdminSettings.newBuilder()
                                    .setTransportChannelProvider(channelProvider)
                                    .setCredentialsProvider(credentialsProvider)
                                    .build());

            TopicName topicName = TopicName.of(projectID, topicID);

            return Publisher.newBuilder(topicName)
                    .setChannelProvider(channelProvider)
                    .setCredentialsProvider(credentialsProvider)
                    .build();
        } finally {
            channel.shutdown();
        }
    }


    @Bean
    public boolean isProduction() {
        return Objects.equals(System.getenv("GAE_ENV"), "standard");
    }

    @Bean
    public String projectId() {
        return CORE_PROJECT_ID;
    }

    /*
     * You can use this builder to create a Spring WebClient instance which can be used to make REST-calls.
     */
    @Bean
    WebClient.Builder webClientBuilder(HypermediaWebClientConfigurer configurer) {
        return configurer.registerHypermediaTypes(WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(HttpClient.create()))
                .codecs(clientCodecConfigurer -> clientCodecConfigurer.defaultCodecs().maxInMemorySize(100 * 1024 * 1024)));
    }

    @Bean
    HttpFirewall httpFirewall() {
        DefaultHttpFirewall firewall = new DefaultHttpFirewall();
        firewall.setAllowUrlEncodedSlash(true);
        return firewall;
    }
}
