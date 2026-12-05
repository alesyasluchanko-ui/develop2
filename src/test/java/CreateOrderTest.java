import client.OrderClient;
import client.UserClient;
import com.github.javafaker.Faker;
import io.qameta.allure.junit4.DisplayName;
import io.restassured.response.ValidatableResponse;
import models.Order;
import models.User;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Collections;
import java.util.List;

import static org.apache.http.HttpStatus.SC_BAD_REQUEST;
import static org.apache.http.HttpStatus.SC_INTERNAL_SERVER_ERROR;
import static org.apache.http.HttpStatus.SC_OK;
import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.CoreMatchers.notNullValue;

public class CreateOrderTest {

    private OrderClient orderClient;
    private UserClient userClient;
    private String accessToken;
    private List<String> validIngredients;
    private final Faker faker = new Faker();

    @Before
    public void setUp() {
        orderClient = new OrderClient();
        userClient = new UserClient();

        List<String> allIds = orderClient.getIngredients().extract().path("data._id");
        validIngredients = allIds.subList(0, 2);

        User user = new User(
                faker.internet().emailAddress(),
                faker.internet().password(6, 12),
                faker.name().firstName()
        );
        ValidatableResponse registerResponse = userClient.createUser(user);
        accessToken = registerResponse.extract().path("accessToken");
    }

    @After
    public void tearDown() {
        if (accessToken != null) {
            userClient.deleteUser(accessToken);
        }
    }

    @Test
    @DisplayName("Создание заказа с авторизацией и ингредиентами")
    public void createOrderWithAuthAndIngredientsSuccess() {
        Order order = new Order(validIngredients);

        orderClient.createOrderWithAuth(order, accessToken)
                .statusCode(SC_OK)
                .body("success", equalTo(true))
                .body("order.number", notNullValue());
    }

    @Test
    @DisplayName("Создание заказа без авторизации с ингредиентами")
    public void createOrderWithoutAuthAndWithIngredientsSuccess() {
        Order order = new Order(validIngredients);

        orderClient.createOrderWithoutAuth(order)
                .statusCode(SC_OK)
                .body("success", equalTo(true))
                .body("order.number", notNullValue());
    }

    @Test
    @DisplayName("Создание заказа без ингредиентов")
    public void createOrderWithoutIngredientsReturnsError() {
        Order emptyOrder = new Order(Collections.emptyList());

        orderClient.createOrderWithAuth(emptyOrder, accessToken)
                .statusCode(SC_BAD_REQUEST)
                .body("success", equalTo(false))
                .body("message", equalTo("Ingredient ids must be provided"));
    }

    @Test
    @DisplayName("Создание заказа с неверным хешем ингредиентов")
    public void createOrderWithInvalidHashReturns500() {
        Order invalidOrder = new Order(List.of("invalid_ingredient_hash_12345"));

        orderClient.createOrderWithAuth(invalidOrder, accessToken)
                .statusCode(SC_INTERNAL_SERVER_ERROR);
    }
}
