package io.github.patrikmolina.api.model;

public class BookingDates {

    private String checkin;
    private String checkout;

    public BookingDates(){

    }

    public BookingDates(String checkIn, String checkOut) {
        this.checkin = checkIn;
        this.checkout = checkOut;
    }

    public String getCheckin() {
        return checkin;
    }

    public String getCheckout() {
        return checkout;
    }
}
