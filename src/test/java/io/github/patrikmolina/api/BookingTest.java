package io.github.patrikmolina.api;

import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;


public class BookingTest {

    @Test
    void listBookingsReturnsNonEmptyList() {
        given()
                .baseUri("https://restful-booker.herokuapp.com")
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
                        .baseUri("https://restful-booker.herokuapp.com")
                .when()
                        .get("/booking")
                .then()
                        .statusCode(200)
                        .extract().path("[0].bookingid");

        given()
                .baseUri("https://restful-booker.herokuapp.com")
                .pathParam("id", bookingId)
                .accept("application/json")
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
                .baseUri("https://restful-booker.herokuapp.com")
                .accept("application/json")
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
                .baseUri("https://restful-booker.herokuapp.com")
                .contentType("application/json")
                .accept("application/json")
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
                .baseUri("https://restful-booker.herokuapp.com")
                .contentType("application/json")
                .accept("application/json")
                .body(requestBody)
        .when()
                .post("/booking")
        .then()
                .statusCode(200)
                .extract().path("bookingid");

        given()
                .baseUri("https://restful-booker.herokuapp.com")
                .accept("application/json")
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
                .baseUri("https://restful-booker.herokuapp.com")
                .contentType("application/json")
                .body(credentials)
        .when().post("/auth")
        .then()
                .statusCode(200)
                .body("token", notNullValue());

    }

    @Test
    void updateBookingWithTokenReturnsUpdatedBooking() {
        String token =
                given()
                        .baseUri("https://restful-booker.herokuapp.com")
                        .contentType("application/json")
                        .body("""
                            { "username": "admin", "password": "password123" }
                            """)
                        .when()
                        .post("/auth")
                        .then()
                        .statusCode(200)
                        .extract().path("token");

        int bookingId =
                given()
                        .baseUri("https://restful-booker.herokuapp.com")
                        .contentType("application/json")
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
                .baseUri("https://restful-booker.herokuapp.com")
                .contentType("application/json")
                .accept("application/json")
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

        int bookingId =
                given()
                        .baseUri("https://restful-booker.herokuapp.com")
                        .contentType("application/json")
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
                .baseUri("https://restful-booker.herokuapp.com")
                .contentType("application/json")
                .accept("application/json")
                .pathParam("id", bookingId)
                .body(updatedBody)
                .when()
                .put("/booking/{id}")
                .then()
                .statusCode(403);
    }

    @Test
    void deleteBookingWithTokenRemovesBooking() {
        String token =
                given()
                        .baseUri("https://restful-booker.herokuapp.com")
                        .contentType("application/json")
                        .body("""
                            { "username": "admin", "password": "password123" }
                            """)
                        .when()
                        .post("/auth")
                        .then()
                        .statusCode(200)
                        .extract().path("token");

        int bookingId =
                given()
                        .baseUri("https://restful-booker.herokuapp.com")
                        .contentType("application/json")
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

        given()
                .baseUri("https://restful-booker.herokuapp.com")
                .cookie("token", token)
                .pathParam("id", bookingId)
        .when()
                .delete("/booking/{id}")
        .then()
                .statusCode(201);

        given()
                .baseUri("https://restful-booker.herokuapp.com")
                .pathParam("id",bookingId)
        .when()
                .get("/booking/{id}")
        .then()
                .statusCode(404);
    }
}
