package com.campus.trade.config;

import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 统一序列化约定：
 * - 时间：yyyy-MM-dd HH:mm:ss（spec §11.1 / §6.3）；
 * - 金额：BigDecimal 一律字符串化输出（spec §11.1「金额后端返回字符串化 BigDecimal」，避免 JS 精度丢失）。
 */
@Configuration
public class JacksonConfig {

    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer localDateTimeCustomizer() {
        return builder -> {
            builder.serializers(new LocalDateTimeSerializer(DATE_TIME));
            builder.deserializers(new LocalDateTimeDeserializer(DATE_TIME));
            builder.simpleDateFormat("yyyy-MM-dd HH:mm:ss");
            builder.serializerByType(BigDecimal.class, ToStringSerializer.instance);
        };
    }
}
