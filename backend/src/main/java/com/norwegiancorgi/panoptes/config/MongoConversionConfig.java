package com.norwegiancorgi.panoptes.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.bson.Document;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.data.convert.ReadingConverter;
import org.springframework.data.convert.WritingConverter;
import org.springframework.data.mongodb.core.convert.MongoCustomConversions;

import java.util.List;

@Configuration
public class MongoConversionConfig {

    @Bean
    public MongoCustomConversions mongoCustomConversions(ObjectMapper mapper) {
        return new MongoCustomConversions(List.of(
                new JsonNodeToDocumentConverter(mapper),
                new DocumentToJsonNodeConverter(mapper)
        ));
    }

    @WritingConverter
    static class JsonNodeToDocumentConverter implements Converter<JsonNode, Document> {
        private final ObjectMapper mapper;

        JsonNodeToDocumentConverter(ObjectMapper mapper) {
            this.mapper = mapper;
        }

        @Override
        public Document convert(JsonNode source) {
            try {
                return Document.parse(mapper.writeValueAsString(source));
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("Failed to serialize JsonNode to BSON", e);
            }
        }
    }

    @ReadingConverter
    static class DocumentToJsonNodeConverter implements Converter<Document, JsonNode> {
        private final ObjectMapper mapper;

        DocumentToJsonNodeConverter(ObjectMapper mapper) {
            this.mapper = mapper;
        }

        @Override
        public JsonNode convert(Document source) {
            return mapper.valueToTree(source);
        }
    }
}
