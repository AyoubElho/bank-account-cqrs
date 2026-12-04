package ma.enset.bank.config;

import ma.enset.bank.common.*;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.commandhandling.CommandBus;
import org.axonframework.modelling.command.AggregateNotFoundException;
import org.axonframework.queryhandling.QueryExecutionException;
import org.axonframework.queryhandling.QueryBus;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MessageErrorConfiguration {
    @Bean
    public SmartInitializingSingleton errorDetails(CommandBus commands, QueryBus queries) {
        // Java exception classes do not cross gRPC; explicit details preserve the API error contract.
        return () -> {
            commands.registerHandlerInterceptor((unit, chain) -> {
                try { return chain.proceed(); }
                catch (BusinessException exception) {
                    throw new CommandExecutionException(exception.getMessage(), exception, new FailureDetails(400, exception.getMessage()));
                }
                catch (AggregateNotFoundException exception) {
                    throw new CommandExecutionException("Account not found", exception, new FailureDetails(404, "Account not found"));
                }
            });
            queries.registerHandlerInterceptor((unit, chain) -> {
                try { return chain.proceed(); }
                catch (AccountNotFoundException exception) {
                    throw new QueryExecutionException(exception.getMessage(), exception, new FailureDetails(404, exception.getMessage()));
                }
            });
        };
    }
}
