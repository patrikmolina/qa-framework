package io.github.patrikmolina.api;

import io.github.patrikmolina.api.model.Booking;
import io.github.patrikmolina.api.model.BookingDates;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.specification.RequestSpecification;
import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.Map;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;

public class BookingTest {

    private static final RequestSpecification requestSpec = new RequestSpecBuilder()
                .setBaseUri("https://restful-booker.herokuapp.com")
                .setContentType("application/json")
                .setAccept("application/json")
                .build();
    @Test
    void listBookingsReturnsNonEmptyList() {
        given()
                .spec(requestSpec)
        .when()
                .get("/booking")
        .then()
                .statusCode(200)
                .body("size()", greaterThan(0));
    }

    @Test
    void getBookingByIdReturnsBookingData(){

        int bookingId =
                given()
                        .spec(requestSpec)
                        .when()
                        .get("/booking")
                .then()
                        .statusCode(200)
                        .extract().path("[0].bookingid");

        given()
                .spec(requestSpec)
                .pathParam("id", bookingId)

        .when()
                .get("/booking/{id}")
        .then()
                .statusCode(200)
                .body("firstname", notNullValue())
                .body("bookingdates.checkin", notNullValue());
    }

    @Test
    void filterBookingByUnknownNameReturnsEmptyList(){
        given()
                .spec(requestSpec)
                .queryParam("firstname", "ricardoruben")
        .when()
                .get("/booking")
        .then()
                .statusCode(200)
                .body("size()", equalTo(0));

    }

    @Test
    void createBookingReturnsCreatedBooking() {

        BookingDates bookingDates = new BookingDates("2027-11-11", "2027-11-20");
        Booking booking = new Booking("John", "Bonachon", 444, false, bookingDates, "breakfast with eggs");

        given()
                .spec(requestSpec)
                .body(booking)
        .when()
                .post("/booking")
        .then()
                .statusCode(200)
                .body("bookingid", notNullValue())
                .body("booking.firstname", equalTo(booking.getFirstname()));
    }

    @Test
    void createdBookingCanBeRetrievedById(){

        BookingDates bookingDates = new BookingDates("2027-11-11", "2027-11-20");
        Booking booking = new Booking("John", "Bonachon", 444, false, bookingDates, "breakfast with eggs");

        int bookingId = createBooking(booking);

        Booking retrievedBooking =
        given()
                .spec(requestSpec)
                .pathParam("id", bookingId)
        .when()
                .get("/booking/{id}")
        .then()
                .statusCode(200)
                .extract().as(Booking.class);

                assertEquals(booking.getFirstname(), retrievedBooking.getFirstname());
                assertEquals(booking.getLastname(), retrievedBooking.getLastname());
                assertEquals(booking.getAdditionalneeds(), retrievedBooking.getAdditionalneeds());
                assertEquals(booking.getTotalprice(), retrievedBooking.getTotalprice());
                assertEquals(booking.getDepositpaid(), retrievedBooking.getDepositpaid());
                assertEquals(booking.getBookingdates().getCheckin(), retrievedBooking.getBookingdates().getCheckin());
                assertEquals(booking.getBookingdates().getCheckout(), retrievedBooking.getBookingdates().getCheckout());
    }

    @Test
    void loginWithValidCredentialsReturnsToken(){
        String credentials = """
                {
                 "username": "admin",
                 "password": "password123"
                }
                """;

        given()
                .spec(requestSpec)
                .body(credentials)
        .when().post("/auth")
        .then()
                .statusCode(200)
                .body("token", notNullValue());

    }

    @ParameterizedTest
    @CsvSource({
        "admin, wrong",
        "unknown, password123",
        " '' , '' ",
        "admin, '' ",
        " '' , password123"
    })
    void loginWithInvalidCredentialsDoesNotReturnToken(String username, String password) {
        Map<String, Object> credentials = Map.of(
                "username", username,
                "password", password
        );
        given()
                .spec(requestSpec)
                .body(credentials)
                .when()
                .post("/auth")
                .then()
                .statusCode(200) // API issue: should be 401
                .body("reason", equalTo("Bad credentials"))
                .body("token", nullValue());
    }

    @Test
    void updateBookingWithTokenReturnsUpdatedBooking() {
        String token = getAccessToken();

        int bookingId = createBooking();

        BookingDates updateBookingDates = new BookingDates("2027-05-05","2027-05-06" );
        Booking updateBooking = new Booking("Peter", "Grifin", 5555, true, updateBookingDates, "late checkout");


        given()
                .spec(requestSpec)
                .cookie("token", token)
                .pathParam("id", bookingId)
                .body(updateBooking)
        .when()
                .put("/booking/{id}")
        .then()
                .statusCode(200)
                .body("firstname", equalTo(updateBooking.getFirstname()))
                .body("lastname", equalTo(updateBooking.getLastname()))
                .body("bookingdates.checkin", equalTo(updateBookingDates.getCheckin()))
                .body("bookingdates.checkout", equalTo(updateBookingDates.getCheckout()))
                .body("totalprice", equalTo(updateBooking.getTotalprice()));
    }

    @Test
    void updateBookingWithoutTokenReturnsForbidden() {

        int bookingId = createBooking();

        BookingDates updateBookingDates = new BookingDates("2027-05-05","2027-05-06" );
        Booking updateBooking = new Booking("Peter", "Grifin", 5555, true, updateBookingDates, "late checkout");

        given()
                .spec(requestSpec)
                .pathParam("id", bookingId)
                .body(updateBooking)
                .when()
                .put("/booking/{id}")
                .then()
                .statusCode(403);
    }

    @Test
    void deleteBookingWithTokenRemovesBooking() {
        String token = getAccessToken();

        int bookingId = createBooking();


        given()
                .spec(requestSpec)
                .cookie("token", token)
                .pathParam("id", bookingId)
        .when()
                .delete("/booking/{id}")
        .then()
                .statusCode(201);

        given()
                .spec(requestSpec)
                .pathParam("id",bookingId)
        .when()
                .get("/booking/{id}")
        .then()
                .statusCode(404);
    }

    @Test
    void partialUpdateBookingChangesOnlySentFields(){
        String token = getAccessToken();
        BookingDates bookingDates = new BookingDates("2027-11-11", "2027-11-20");
        Booking booking = new Booking("John", "Bonachon", 444, false, bookingDates, "breakfast with eggs");
        int bookingId = createBooking(booking);

        Map<String, Object> changes = Map.of(
                "firstname", "Lorenzo",
                "depositpaid", true
        );

        given()
                .spec(requestSpec)
                .cookie("token", token)
                .pathParam("id", bookingId)
                .body(changes)
                .when()
                .patch("/booking/{id}")
                .then()
                .statusCode(200)
                .body("firstname", equalTo(changes.get("firstname")))
                .body("depositpaid", equalTo(changes.get("depositpaid")))
                .body("lastname", equalTo(booking.getLastname()))
                .body("bookingdates.checkin", equalTo(bookingDates.getCheckin()))
                .body("bookingdates.checkout", equalTo(bookingDates.getCheckout()));
    }

    @Test
    void getBookingMatchesSchema() {
        int bookingId = createBooking();

        given()
                .spec(requestSpec)
                .pathParam("id", bookingId)
                .when()
                .get("/booking/{id}")
                .then()
                .statusCode(200)
                .body(matchesJsonSchemaInClasspath("schemas/booking-schema.json"));
    }

    private String getAccessToken(){
        return given()
                .spec(requestSpec)
                .body("""
                {
                 "username": "admin",
                 "password": "password123"
                }
                """)
                .when()
                .post("/auth")
                .then()
                .statusCode(200)
                .body("token", notNullValue())
                .extract().path("token");
    }

    private int createBooking(Booking booking){
        return given()
                .spec(requestSpec)
                .body(booking)
                .when()
                .post("/booking")
                .then()
                .statusCode(200)
                .extract().path("bookingid");
    }

    private int createBooking(){

        BookingDates bookingDates = new BookingDates("2027-11-11", "2027-11-20");
        Booking booking = new Booking("John", "Bonachon", 444, false, bookingDates, "breakfast with eggs");

        return createBooking(booking);
    }
}
