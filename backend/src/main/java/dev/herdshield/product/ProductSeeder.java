package dev.herdshield.product;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ProductSeeder {

    @Bean
    CommandLineRunner seedProducts(ProductRepository repository) {
        return ignored -> {
            if (repository.count() > 0) {
                return;
            }
            List<Product> products = new ArrayList<>();
            for (int index = 1; index <= 250; index++) {
                products.add(new Product(
                        "Lab Product " + index,
                        "Seeded origin record used for controlled cache experiments.",
                        BigDecimal.valueOf(2499L + index * 17L, 2),
                        20 + (index * 13 % 180)));
            }
            repository.saveAll(products);
        };
    }
}
