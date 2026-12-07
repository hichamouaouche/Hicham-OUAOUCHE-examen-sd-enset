package ma.enset.exam.beneficiary;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.axonframework.serialization.Serializer;
import org.axonframework.serialization.json.JacksonSerializer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Les messages (commandes / requêtes / réponses) utilisent Jackson avec « default typing » afin de conserver
 * le type des éléments des listes retournées par les requêtes. Les événements restent en JSON « propre ».
 */
@Configuration
public class AxonConfig {

    @Bean
    @Qualifier("messageSerializer")
    public Serializer messageSerializer(ObjectMapper objectMapper) {
        return JacksonSerializer.builder().objectMapper(objectMapper.copy()).defaultTyping().build();
    }
}
