package com.example.dispatch.dispatch.consumer;

import com.example.dispatch.dispatch.DispatchService;
import com.example.dispatch.dispatch.dto.DispatchRequestDto;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRebalanceListener;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.MessageListener;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;

class DispatchKafkaConsumerIntegrationTest {

    private static final String TOPIC = "ride-requests";

    @Test
    void consumerStartsDispatchFromTheRideRequestPayload() throws Exception {
        DispatchService dispatchService = mock(DispatchService.class);
        DispatchKafkaConsumer consumer = new DispatchKafkaConsumer(dispatchService);
        JsonMapper mapper = JsonMapper.builder().build();
        CountDownLatch assigned = new CountDownLatch(1);

        Map<String, Object> properties = new HashMap<>();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092");
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, "dispatch-kafka-it-" + UUID.randomUUID());
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "latest");
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);

        ContainerProperties containerProperties = new ContainerProperties(TOPIC);
        containerProperties.setMessageListener((MessageListener<String, String>) record -> {
            DispatchRequestDto request = mapper.readValue(record.value(), DispatchRequestDto.class);
            consumer.consumeRideRequest(request);
        });
        containerProperties.setConsumerRebalanceListener(new ConsumerRebalanceListener() {
            @Override
            public void onPartitionsRevoked(Collection<TopicPartition> partitions) {
            }

            @Override
            public void onPartitionsAssigned(Collection<TopicPartition> partitions) {
                if (!partitions.isEmpty()) {
                    assigned.countDown();
                }
            }
        });

        ConcurrentMessageListenerContainer<String, String> container =
                new ConcurrentMessageListenerContainer<>(
                        new DefaultKafkaConsumerFactory<>(properties),
                        containerProperties);
        container.start();
        try {
            assertThat(assigned.await(20, TimeUnit.SECONDS)).isTrue();

            UUID rideId = UUID.randomUUID();
            String json = """
                    {"rideId":"%s","pickupLatitude":12.5,"pickupLongitude":77.25}
                    """.formatted(rideId);
            try (KafkaProducer<String, String> producer = new KafkaProducer<>(Map.of(
                    ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092",
                    ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName(),
                    ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, StringSerializer.class.getName()
            ))) {
                ProducerRecord<String, String> record = new ProducerRecord<>(TOPIC, rideId.toString(), json);
                record.headers().add(
                        "__TypeId__",
                        "com.example.rider_service.rider.dto.DispatchRequestDto".getBytes(StandardCharsets.UTF_8));
                producer.send(record).get(10, TimeUnit.SECONDS);
            }

            verify(dispatchService, timeout(20_000)).startDispatch(argThat(request ->
                    rideId.equals(request.getRideId())
                            && Double.valueOf(12.5).equals(request.getPickupLatitude())
                            && Double.valueOf(77.25).equals(request.getPickupLongitude())));
        } finally {
            container.stop();
        }
    }
}
