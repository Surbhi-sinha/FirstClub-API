package com.firstclub.membership.config;

//registers explicit Date ↔ LocalDateTime converters with Spring Data MongoDB. In Spring Boot 3.5.x / Spring Data MongoDB 4.5.x, entities with @Version trigger a post-insert read to populate the version field; without explicit converters, the LocalDateTime fields come back as null from that read.

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.data.convert.ReadingConverter;
import org.springframework.data.convert.WritingConverter;
import org.springframework.data.mongodb.core.convert.MongoCustomConversions;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.List;

@Configuration
public class MongoConfig {

    @Bean
    public MongoCustomConversions mongoCustomConversions() {
        return new MongoCustomConversions(List.of(
                new DateToLocalDateTime(),
                new LocalDateTimeToDate()
        ));
    }

    @ReadingConverter
    static class DateToLocalDateTime implements Converter<Date, LocalDateTime> {
        @Override
        public LocalDateTime convert(Date source) {
            return source.toInstant().atZone(ZoneOffset.UTC).toLocalDateTime();
        }
    }

    @WritingConverter
    static class LocalDateTimeToDate implements Converter<LocalDateTime, Date> {
        @Override
        public Date convert(LocalDateTime source) {
            return Date.from(source.toInstant(ZoneOffset.UTC));
        }
    }
}
