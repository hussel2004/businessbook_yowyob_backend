package com.businessbook.backend.infrastructure.config;

import io.netty.channel.ChannelOption;
import io.netty.resolver.DefaultAddressResolverGroup;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;

@Configuration
public class KernelJwtConfig {

    @Value("${kernel.jwks-uri}")
    private String kernelJwksUri;

    @Bean
    ReactiveJwtDecoder kernelJwtDecoder() {
        // Le NimbusReactiveJwtDecoder doit utiliser le même resolver JDK que le kernelClient
        // pour éviter les échecs DNS de Netty sur hotspot/WiFi/VPN (cf. KernelWebClient)
        HttpClient httpClient = HttpClient.create()
                .resolver(DefaultAddressResolverGroup.INSTANCE)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 10_000)
                .responseTimeout(Duration.ofSeconds(15));

        WebClient webClient = WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .build();

        return NimbusReactiveJwtDecoder.withJwkSetUri(kernelJwksUri)
                .webClient(webClient)
                .build();
    }
}
