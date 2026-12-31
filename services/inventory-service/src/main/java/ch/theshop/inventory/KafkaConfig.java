package ch.theshop.inventory;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.support.converter.RecordMessageConverter;
import org.springframework.kafka.support.converter.StringJacksonJsonMessageConverter;

/** Kafka messages are JSON texts, this turns them into the parameter type of the listener. */
@Configuration
public class KafkaConfig {

  @Bean
  RecordMessageConverter jsonMessageConverter() {
    return new StringJacksonJsonMessageConverter();
  }
}
