package com.accenture.externalapis.demo.client;

import com.accenture.externalapis.demo.config.ExternalServiceProperties;
import com.accenture.externalapis.demo.dto.BookApiResponse;
import com.accenture.externalapis.demo.dto.BookDto;

import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import org.springframework.web.reactive.function.client.WebClientRequestException;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;

@Component
public class BookWebClientImpl implements BookWebClient{

    private WebClient webClient;

    public BookWebClientImpl(WebClient.Builder builder, ExternalServiceProperties properties) {
        this.webClient = builder.baseUrl(properties.baseUrl())
              //  .defaultHeader("Authorization", "Bearer " + token)
                .build();
    }

    @Override
    public Mono<BookDto> getBookAsync(Long id) {
        Mono<BookApiResponse> response = webClient.get()
                    .uri("/books/{id}", id)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, clientResponse ->
                            Mono.error(new ClientException("Book not found " + clientResponse.statusCode())))
                    .onStatus(HttpStatusCode::is5xxServerError, clientResponse ->
                            Mono.error(new ClientException("External service error " + clientResponse.statusCode())))
                    .bodyToMono(BookApiResponse.class)
                    .timeout(Duration.ofSeconds(5))
                    .retry(2);

        return response.map(this::mapToDto).onErrorMap(WebClientRequestException.class, e->
                new ClientException("External service is unreachable ", e));
    }

    @Override
    public Flux<BookDto> getAllBooksAsync() {
        Flux<BookApiResponse> response = webClient.get()
                .uri("/books")
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, clientResponse ->
                    Mono.error(new ClientException("Books not found " + clientResponse.statusCode())))
                .onStatus(HttpStatusCode::is5xxServerError, clientResponse ->
                        Mono.error(new ClientException("External service error " + clientResponse.statusCode())))
                .bodyToFlux(BookApiResponse.class)
                .timeout(Duration.ofSeconds(5))
                .retry(2);

        return response.map(this::mapToDto).onErrorMap(WebClientRequestException.class, e->
                new ClientException("External service is unreachable", e));
    }

    @Override
    public Mono<List<BookDto>> getBooksInParallel(Long id1, Long id2) {
        Mono<BookDto> product1 = getBookAsync(id1);
        Mono<BookDto> product2 = getBookAsync(id2);

        return Mono.zip(product1, product2)
                .map(tuple -> List.of(
                        tuple.getT1(),
                        tuple.getT2()
                ));
    }

    private BookDto mapToDto(BookApiResponse response){
        return new BookDto(response.title(), response.author(), response.genre(), response.price(), response.publishedYear());
    }
}
