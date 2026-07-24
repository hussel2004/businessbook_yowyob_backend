package com.businessbook.backend.infrastructure.kernel;

import com.businessbook.backend.infrastructure.config.KernelProperties;
import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;
import io.netty.resolver.DefaultAddressResolverGroup;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

@Configuration
@RequiredArgsConstructor
public class KernelWebClient {

    private final KernelProperties kernelProperties;

    @Bean("kernelClient")
    public WebClient kernelClient(WebClient.Builder builder) {
        HttpClient httpClient = HttpClient.create()
                // Utilise le resolver JDK (DNS système) au lieu du resolver async Netty
                // qui peut échouer sur certains réseaux (hotspot, VPN, réseau d'entreprise)
                .resolver(DefaultAddressResolverGroup.INSTANCE)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 10_000)
                .responseTimeout(Duration.ofSeconds(30))
                .doOnConnected(conn -> conn
                        .addHandlerLast(new ReadTimeoutHandler(30, TimeUnit.SECONDS))
                        .addHandlerLast(new WriteTimeoutHandler(10, TimeUnit.SECONDS)));

        return builder
                .baseUrl(kernelProperties.getBaseUrl())
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .defaultHeader("X-Client-Id", kernelProperties.getClientId())
                .defaultHeader("X-Api-Key", kernelProperties.getApiKey())
                .defaultHeader("Content-Type", "application/json")
                .build();
    }
}
