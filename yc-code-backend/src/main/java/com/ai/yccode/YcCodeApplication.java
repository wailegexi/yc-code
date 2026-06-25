package com.ai.yccode;

import dev.langchain4j.community.store.embedding.redis.spring.RedisEmbeddingStoreAutoConfiguration;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@EnableCaching
@SpringBootApplication(exclude = { RedisEmbeddingStoreAutoConfiguration.class})
@MapperScan("com.ai.yccode.mapper")
public class YcCodeApplication {

    public static void main(String[] args) {
        SpringApplication.run(YcCodeApplication.class, args);
    }

}
