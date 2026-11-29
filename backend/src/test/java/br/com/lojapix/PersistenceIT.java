package br.com.lojapix;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.lojapix.order.Order;
import br.com.lojapix.order.OrderRepository;
import br.com.lojapix.payment.Payment;
import br.com.lojapix.payment.PaymentRepository;
import br.com.lojapix.payment.PaymentStatus;
import br.com.lojapix.product.ProductRepository;
import jakarta.persistence.EntityManager;

import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = "gateway.token=integration-test")
class PersistenceIT {
    private static PostgreSQLContainer container;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private ProductRepository products;

    @Autowired
    private OrderRepository orders;

    @Autowired
    private PaymentRepository payments;

    @Autowired
    private EntityManager entityManager;

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        String url = System.getenv("TEST_DB_URL");
        String username = System.getenv("TEST_DB_USER");
        String password = System.getenv("TEST_DB_PASSWORD");

        if (url == null || url.isBlank()) {
            container = new PostgreSQLContainer("postgres:17.12");
            container.start();
            url = container.getJdbcUrl();
            username = container.getUsername();
            password = container.getPassword();
        }

        String schema = "test_" + UUID.randomUUID().toString().replace("-", "");
        String jdbcUrl = url + (url.contains("?") ? "&" : "?") + "currentSchema=" + schema;
        String dbUser = username;
        String dbPassword = password;
        registry.add("spring.datasource.url", () -> jdbcUrl);
        registry.add("spring.datasource.username", () -> dbUser);
        registry.add("spring.datasource.password", () -> dbPassword);
        registry.add("spring.flyway.default-schema", () -> schema);
    }

    @AfterAll
    static void stopContainer() {
        if (container != null) {
            container.stop();
        }
    }

    @Test
    void flywayCreatesTablesAndSeedsTheCatalog() {
        var jdbc = JdbcClient.create(dataSource);

        assertThat(jdbc.sql("select price_cents from products where active order by price_cents")
            .query(Long.class).list()).containsExactly(1990L, 2990L, 3990L);
        assertThat(jdbc.sql("select count(*) from orders").query(Long.class).single()).isZero();
        assertThat(jdbc.sql("select count(*) from payments").query(Long.class).single()).isZero();
    }

    @Test
    @Transactional
    void persistsAnOrderAndPaymentWithTheCatalogPrice() {
        var product = products.findAllByActiveTrueOrderByIdAsc().getFirst();
        var order = orders.saveAndFlush(new Order(product));
        var payment = payments.saveAndFlush(new Payment(order, "checkout-payment"));
        entityManager.clear();

        var storedOrder = orders.findById(order.getId()).orElseThrow();
        var storedPayment = payments.findByIdempotencyKey("checkout-payment").orElseThrow();

        assertThat(storedOrder.getAmountCents()).isEqualTo(1990);
        assertThat(storedOrder.getStatus()).isEqualTo(PaymentStatus.PENDING);
        assertThat(storedPayment.getId()).isEqualTo(payment.getId());
        assertThat(storedPayment.getAmountCents()).isEqualTo(storedOrder.getAmountCents());
        assertThat(storedPayment.getStatus()).isEqualTo(PaymentStatus.PENDING);

        storedOrder.transitionTo(PaymentStatus.PAID);
        storedPayment.transitionTo(PaymentStatus.PAID);
        entityManager.flush();
        entityManager.clear();

        assertThat(orders.findById(order.getId()).orElseThrow().getStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(payments.findById(payment.getId()).orElseThrow().getStatus()).isEqualTo(PaymentStatus.PAID);
    }

    @Test
    @Transactional
    void rejectsAnIdempotencyKeyAlreadyUsedByAnotherOrder() {
        var product = products.findAllByActiveTrueOrderByIdAsc().getFirst();
        var firstOrder = orders.saveAndFlush(new Order(product));
        var secondOrder = orders.saveAndFlush(new Order(product));
        payments.saveAndFlush(new Payment(firstOrder, "duplicate-key"));

        assertThatThrownBy(() -> payments.saveAndFlush(new Payment(secondOrder, "duplicate-key")))
            .isInstanceOf(DataIntegrityViolationException.class)
            .hasStackTraceContaining("payments_idempotency_key_key");
    }

    @Test
    @Transactional
    void rejectsASecondPendingPaymentForTheSameOrder() {
        var product = products.findAllByActiveTrueOrderByIdAsc().getFirst();
        var order = orders.saveAndFlush(new Order(product));
        payments.saveAndFlush(new Payment(order, "first-attempt"));

        assertThatThrownBy(() -> payments.saveAndFlush(new Payment(order, "second-attempt")))
            .isInstanceOf(DataIntegrityViolationException.class)
            .hasStackTraceContaining("payments_one_pending_per_order");
    }
}
