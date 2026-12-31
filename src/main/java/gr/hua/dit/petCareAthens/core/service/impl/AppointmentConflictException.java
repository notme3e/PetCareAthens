package gr.hua.dit.petCareAthens.core.service.impl;

public class AppointmentConflictException extends RuntimeException{
    public AppointmentConflictException(String message){
        super(message);
    }
}
