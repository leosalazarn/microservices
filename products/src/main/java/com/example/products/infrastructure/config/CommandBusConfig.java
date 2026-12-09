package com.example.products.infrastructure.config;

import com.example.products.command.*;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class CommandBusConfig {

    private final CommandBus commandBus;
    private final CreateProductCommandHandler createProductCommandHandler;
    private final UpdateProductCommandHandler updateProductCommandHandler;
    private final DeleteProductCommandHandler deleteProductCommandHandler;

    @PostConstruct
    public void registerHandlers() {
        commandBus.registerHandler(CreateProductCommand.class, createProductCommandHandler);
        commandBus.registerHandler(UpdateProductCommand.class, updateProductCommandHandler);
        commandBus.registerHandler(DeleteProductCommand.class, deleteProductCommandHandler);
    }
}
