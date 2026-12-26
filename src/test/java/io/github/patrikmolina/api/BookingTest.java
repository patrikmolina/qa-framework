package io.github.patrikmolina.api;

import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.specification.RequestSpecification;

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
        String requestBody = """
                    {
                        "firstname" : "John",
                        "lastname" : "Bonachon",
                        "totalprice" : 333,
                        "depositpaid" : true,
                        "bookingdates" : {
                            "checkin" : "2026-11-11",
                            "checkout" : "2026-11-21"
                        },
                        "additionalneeds" : "Breakfast with eggs"
                    }
                """;

        given()
                .spec(requestSpec)
                .body(requestBody)
        .when()
                .post("/booking")
        .then()
                .statusCode(200)
                .body("bookingid", notNullValue())
                .body("booking.firstname", equalTo("John"));
    }

    @Test
    void createdBookingCanBeRetrievedById(){
        String requestBody = """
                    {
                        "firstname" : "Ricardo",
                        "lastname" : "Ruben",
                        "totalprice" : 333,
                        "depositpaid" : true,
                        "bookingdates" : {
                            "checkin" : "2026-11-11",
                            "checkout" : "2002-11-21"
                        },
                        "additionalneeds" : "Breakfast with eggs"
                    }
                """;
        int bookingId =
        given()
                .spec(requestSpec)
                .body(requestBody)
        .when()
                .post("/booking")
        .then()
                .statusCode(200)
                .extract().path("bookingid");

        given()
                .spec(requestSpec)
                .pathParam("id", bookingId)
        .when()
                .get("/booking/{id}")
        .then()
                .statusCode(200)
                .body("firstname", equalTo("Ricardo"))
                .body("lastname", equalTo("Ruben"))
                .body("bookingdates.checkin", equalTo("2026-11-11"))
                .body("bookingdates.checkout", equalTo("2002-11-21"))
                .body("totalprice", equalTo(333));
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

    @Test
    void updateBookingWithTokenReturnsUpdatedBooking() {
        String token = getAccessToken();

        int bookingId = createBooking();

        String updatedBody = """
                                { "firstname" : "Peter2",
                                  "lastname" : "Griffin",
                                  "totalprice" : 6666,
                                   "depositpaid" : true,
                                   "bookingdates" : {
                                                     "checkin" : "2020-02-02",
                                                     "checkout" : "2027-02-02"
                                                     },
                                   "additionalneeds" : "Late checkout" }
                                """;

        given()
                .spec(requestSpec)
                .cookie("token", token)
                .pathParam("id", bookingId)
                .body(updatedBody)
        .when()
                .put("/booking/{id}")
        .then()
                .statusCode(200)
                .body("firstname", equalTo("Peter2"))
                .body("lastname", equalTo("Griffin"))
                .body("bookingdates.checkin", equalTo("2020-02-02"))
                .body("totalprice", equalTo(6666));
    }

    @Test
    void updateBookingWithoutTokenReturnsForbidden() {

        int bookingId = createBooking();

        String updatedBody = """
                                { "firstname" : "Peter2",
                                  "lastname" : "Griffin",
                                  "totalprice" : 6666,
                                   "depositpaid" : true,
                                   "bookingdates" : {
                                                     "checkin" : "2020-02-02",
                                                     "checkout" : "2027-02-02"
                                                     },
                                   "additionalneeds" : "Late checkout" }
                                """;

        given()
                .spec(requestSpec)
                .pathParam("id", bookingId)
                .body(updatedBody)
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

    private String getAccessToken(){
        return given()
                .spec(requestSpec)
                .body("""
                {
                 "username": "admin",
                 "password": "password123"
                }
                """)
                .when().post("/auth")
                .then()
                .statusCode(200)
                .body("token", notNullValue())
                .extract().path("token");
    }

    private int createBooking(){
        return  given()
                .spec(requestSpec)
                .body("""
                                { "firstname" : "Peter",
                                  "lastname" : "Parker",
                                  "totalprice" : 5555,
                                   "depositpaid" : true,
                                   "bookingdates" : {
                                                     "checkin" : "2020-01-01",
                                                     "checkout" : "2027-01-01"
                                                     },
                                   "additionalneeds" : "Breakfast" }
                                """)
                .when()
                .post("/booking")
                .then()
                .statusCode(200)
                .extract().path("bookingid");
    }
}
