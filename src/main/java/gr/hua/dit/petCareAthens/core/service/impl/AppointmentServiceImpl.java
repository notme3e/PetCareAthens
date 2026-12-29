package gr.hua.dit.petCareAthens.core.service.impl;

import gr.hua.dit.petCareAthens.core.model.Appointment;
import gr.hua.dit.petCareAthens.core.model.AppointmentStatus;
import gr.hua.dit.petCareAthens.core.repository.AppointmentRepository;
import gr.hua.dit.petCareAthens.core.repository.PersonRepository;
import gr.hua.dit.petCareAthens.core.security.CurrentUser;
import gr.hua.dit.petCareAthens.core.security.CurrentUserProvider;
import gr.hua.dit.petCareAthens.core.service.AppointmentService;
import gr.hua.dit.petCareAthens.core.service.mapper.AppointmentMapper;
import gr.hua.dit.petCareAthens.core.service.model.AppointmentView;
import gr.hua.dit.petCareAthens.core.service.model.CompleteAppointmentRequest;
import gr.hua.dit.petCareAthens.core.service.model.OpenAppointmentRequest;
import gr.hua.dit.petCareAthens.core.service.model.StartAppointmentRequest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;

@Service
@Validated
@Transactional
public class AppointmentServiceImpl implements AppointmentService {

    private static final Set<AppointmentStatus> ACTIVE = Set.of(AppointmentStatus.QUEUED, AppointmentStatus.SCHEDULED);
    private final AppointmentMapper appointmentMapper;
    private final AppointmentRepository appointmentRepository;
    private final PersonRepository personRepository;
    private final CurrentUserProvider currentUserProvider;
    private final ApplicationEventPublisher events;

    public AppointmentServiceImpl(final AppointmentMapper appointmentMapper,
                                  final AppointmentRepository appointmentRepository,
                                  final PersonRepository personRepository,
                                  final CurrentUserProvider currentUserProvider,
                                  final ApplicationEventPublisher events){
        this.appointmentMapper = appointmentMapper;
        this.appointmentRepository = appointmentRepository;
        this.personRepository = personRepository;
        this.currentUserProvider = currentUserProvider;
        this.events = events;
    }


    @Override
    public Optional<AppointmentView> getAppointment(Long id) {
        if(id == null) throw new NullPointerException();
        if(id <= 0) throw  new IllegalArgumentException();

        //security CurrentUserProvider requireCurrentUser has not been implemented yet
        //final CurrentUser currentUser = this.currentUserProvider.requireCurrentUser();
        final Appointment appointment = this.appointmentRepository.findById(id).orElse(null);
        if(appointment == null) return Optional.empty();

        final long AppointmentPersonId;
        /* currentUser variable required
        * if(currentUser.type() == PersonType.VET){
        *   appointmentPersonId = appointment.getVet().getId();
        * }else if(currentUser.type() == PersonType.OWNER){
        *   appointmentPersonId = appointment.getOwner().getId();
        * }else{
        *   throw new SecurityException("unsupported persontype");
        * }
        * if(currentUser.id() != appointmentPersonId){
        *   return Optional.empty();
        * } */

        final AppointmentView appointmentView = this.appointmentMapper.convertAppointmentToAppointmentView(appointment);
        return Optional.of(appointmentView);
    }

    //security CurrentUserProvider requireCurrentUser has not been implemented yet
    @Override
    public List<AppointmentView> getAppointments(final Long id) {
        return List.of();
    }

    //security CurrentUserProvider requireCurrentUser has not been implemented yet
    @Override
    public AppointmentView openAppointment(OpenAppointmentRequest openAppointmentRequest, boolean notify) {
        return null;
    }

    @Override
    public AppointmentView openAppointment(final OpenAppointmentRequest request) {
        return openAppointment(request, true);
    }

    @Override
    public AppointmentView startAppointment(StartAppointmentRequest startAppointmentRequest) {
        if(startAppointmentRequest == null) throw new NullPointerException();
        final long appointmentId = startAppointmentRequest.id();

        final Appointment appointment = assignedAppointment(appointmentId);

        if(appointment.getStatus() != AppointmentStatus.QUEUED) throw new Exception("only QUEUED appointments can be started") //AppointmentConlfictException not implemented yet/ might not implement

        appointment.setStatus(AppointmentStatus.SCHEDULED);
        //appointment.setInProgressAt(Instant.now()); //not implemented yet

        final Appointment savedAppointment = this.appointmentRepository.save(appointment);
        final AppointmentView appointmentView = this.appointmentMapper.convertAppointmentToAppointmentView(savedAppointment);
        return  appointmentView;
    }

    //Appointment assignedAppointment not implemented yet
    @Override
    public AppointmentView completeAppointment(CompleteAppointmentRequest completeAppointmentRequest) {
        return null;
    }

    private Appointment assignedAppointment(long appointmentId){
        final Appointment appointment = this.appointmentRepository.lockById(appointmentId).orElseThrow(() -> new NoSuchElementException("appointment not found"));

        final long vetId = appointment.getVet().getId();

        //security CurrentUserProvider requireCurrentUser has not been implemented yet
        /*
        * final CurrentUser currentUser = this.currentUserProvider.requireCurrentUser();
        * if(currentUser.type() != PersonType.VET){
        *   throw new SecurityException("vet type required");
        * }
        * if(currentUser.id() != vetId){
        *   throw new NoSuchElementException("appointment not found");
        * }*/

        return appointment;
    }
}
