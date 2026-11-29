package com.example.rider_service.rider.service;

import com.example.rider_service.rider.dto.DispatchRequestDto;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.Serializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class RideEventProducerIntegrationTest {

    private static final String TOPIC = "ride-requests";

    @Test
    void publishRideRequestedLandsOnRideRequestsWithTheRideIdAsKey() {
        UUID rideId = UUID.randomUUID();
        DispatchRequestDto request = new DispatchRequestDto(rideId, 12.5, 77.25);
        DefaultKafkaProducerFactory<String, DispatchRequestDto> factory = new DefaultKafkaProducerFactory<>(
                Map.of(org.apache.kafka.clients.producer.ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092"),
                new StringSerializer(),
                new DispatchRequestJsonSerializer());
        KafkaTemplate<String, DispatchRequestDto> kafkaTemplate = new KafkaTemplate<>(factory);
        RideEventProducer rideEventProducer = new RideEventProducer(kafkaTemplate);

        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(Map.of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, "localhost:9092",
                ConsumerConfig.GROUP_ID_CONFIG, "ride-requests-it-" + UUID.randomUUID(),
                ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "latest",
                ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName(),
                ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName()
        ))) {
            consumer.subscribe(List.of(TOPIC));
            long assignmentDeadline = System.currentTimeMillis() + 10_000;
            while (consumer.assignment().isEmpty() && System.currentTimeMillis() < assignmentDeadline) {
                consumer.poll(Duration.ofMillis(200));
            }
            assertThat(consumer.assignment()).as("ride-requests partition assignment").isNotEmpty();

            rideEventProducer.publishRideRequested(rideId, request);
            kafkaTemplate.flush();

            String payload = null;
            long readDeadline = System.currentTimeMillis() + 15_000;
            while (payload == null && System.currentTimeMillis() < readDeadline) {
                ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(500));
                for (ConsumerRecord<String, String> record : records) {
                    if (rideId.toString().equals(record.key())) {
                        payload = record.value();
                    }
                }
            }

            assertThat(payload).contains(rideId.toString());
            assertThat(payload).contains("12.5");
            assertThat(payload).contains("77.25");
        } finally {
            factory.destroy();
        }
    }

    /**
     * Spring Kafka's JsonSerializer needs Jackson 2, which this Boot 4 build does not ship.
     * Jackson 3 is what the service can actually load, so the broker assertion uses that.
     */
    private static final class DispatchRequestJsonSerializer implements Serializer<DispatchRequestDto> {

        private final JsonMapper mapper = JsonMapper.builder().build();

        @Override
        public byte[] serialize(String topic, DispatchRequestDto data) {
            return mapper.writeValueAsBytes(data);
        }
    }
}
