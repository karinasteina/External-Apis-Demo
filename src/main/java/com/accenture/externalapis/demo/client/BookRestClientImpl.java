package com.accenture.externalapis.demo.client;

import com.accenture.externalapis.demo.config.ExternalServiceProperties;
import com.accenture.externalapis.demo.dto.BookApiResponse;
import com.accenture.externalapis.demo.dto.BookDto;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;

import java.util.ArrayList;
import java.util.List;

@Component
public class BookRestClientImpl implements BookRestClient{

    private final RestClient restClient;

    public BookRestClientImpl(RestClient.Builder builder, ExternalServiceProperties properties) {
        this.restClient = builder
                .baseUrl(properties.baseUrl())
                //.defaultHeader("Authorization", "Bearer " + token)
                .build();
    }

    @Override
    public BookDto getBook(Long id) {
        BookApiResponse bookResponse;
        try{
            bookResponse = restClient.get()
                    .uri("/books/{id}", id)
                    .retrieve()
                    .body(BookApiResponse.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ClientException("Product not found: " + id, e);
        } catch (HttpClientErrorException e) {
            throw new ClientException("Client error: " + e.getStatusCode(), e);
        }catch (HttpServerErrorException e) {
            throw new ClientException("External service error: " + e.getStatusCode(), e);
        }catch (UnknownContentTypeException e){
            throw new ClientException("Unexpected content type: " + e.getContentType(), e);
        } catch (ResourceAccessException e){
            throw new ClientException("External service is unreachable: " + e.getMessage(), e);
        }

        if(bookResponse == null){
            throw new ClientException("Product with product id : " + id + " is null");
        }
        return mapToDto(bookResponse);
    }

    @Override
    public List<BookDto> getAllBooks() {
       List<BookApiResponse> bookApiResponses;
       List<BookDto> result = new ArrayList<>();
       try{
           bookApiResponses = restClient.get()
                   .uri("/books")
                   .retrieve()
                   .body(new ParameterizedTypeReference<List<BookApiResponse>>() {});
       } catch (HttpClientErrorException.NotFound e) {
           throw new ClientException("Products not found", e);
       }catch (HttpClientErrorException e) {
           throw new ClientException("Client error: " + e.getStatusCode(), e);
       }catch (HttpServerErrorException e) {
           throw new ClientException("External service error: " + e.getStatusCode(), e);
       }catch (UnknownContentTypeException e){
           throw new ClientException("Unexpected content type: " + e.getContentType(), e);
       }catch (ResourceAccessException e){
           throw new ClientException("External service is unreachable: " + e.getMessage(), e);
       }
       if(bookApiResponses == null){
           throw new ClientException("Product list is null");
       }
       for (BookApiResponse response: bookApiResponses){
           result.add(mapToDto(response));
       }

       return result;

    }

    private BookDto mapToDto(BookApiResponse response){
        return new BookDto(response.title(), response.author(), response.genre(), response.price(), response.publishedYear());
    }


}
